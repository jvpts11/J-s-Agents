/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.jstech.agents.model.Effort;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A conversation as JSON, for the computer's disk and for the way to the server. What the model thought goes to the
 * server, whose provider wants it back, and never to a disk.
 */
public final class TalkJson {

    private static final String ROLE = "role";
    private static final String PIECES = "pieces";
    private static final String KIND = "kind";
    private static final String TEXT = "text";
    private static final String FROM = "from";
    private static final String ASIDE = "aside";
    /* What a tool of the agents is called, which is all a server lets a player's game offer its model. */
    private static final Pattern TOOL = Pattern.compile("[a-z_]{1,40}");
    /** What the name of a picture is said to be from, where its name is all that is kept of it. */
    public static final String PICTURE = "a picture";
    /** Where what came of an action was from, in a conversation kept before that was kept with it. */
    static final String EARLIER = "an earlier conversation";

    private TalkJson() {
    }

    /** A message as one line of JSON for a disk: no pictures' bytes, only their names, and nothing thought. */
    public static String line(final Message message) {
        final JsonObject out = new JsonObject();
        out.addProperty(ROLE, name(message.role()));
        if (message.aside()) {
            out.addProperty(ASIDE, true);
        }
        final JsonArray pieces = new JsonArray();
        for (final Piece piece : message.pieces()) {
            if (piece instanceof Piece.Picture picture) {
                pieces.add(json(new Piece.Words("[picture: " + picture.name() + "]", PICTURE)));
            } else if (!(piece instanceof Piece.Thought)) {
                pieces.add(json(piece));
            }
        }
        out.add(PIECES, pieces);
        return out.toString();
    }

    /** The message such a line holds, or empty when it is no message: a disk is written by anybody. */
    public static Optional<Message> read(final String line) {
        if (Nesting.isDeep(line)) {
            return Optional.empty();
        }
        try {
            final Message read = message(JsonParser.parseString(line).getAsJsonObject());
            // No thought is ever kept on a disk, so one found there is somebody else's.
            return Optional.of(new Message(read.role(), read.withoutThoughts().pieces().stream()
                    .map(TalkJson::sourced).toList(), read.aside()));
        } catch (final JsonParseException | IllegalStateException | IllegalArgumentException | ClassCastException
                       | UnsupportedOperationException | NullPointerException spoiled) {
            return Optional.empty();
        }
    }

    /** A whole question, as it goes to the server. */
    public static String write(final Question question) {
        final JsonObject out = new JsonObject();
        out.addProperty("system", question.system());
        out.addProperty("most", question.mostAnswer());
        out.addProperty("effort", question.effort().id());
        final JsonArray messages = new JsonArray();
        for (final Message message : question.messages()) {
            final JsonObject one = new JsonObject();
            one.addProperty(ROLE, name(message.role()));
            if (message.aside()) {
                one.addProperty(ASIDE, true);
            }
            final JsonArray pieces = new JsonArray();
            message.pieces().forEach(piece -> pieces.add(json(piece)));
            one.add(PIECES, pieces);
            messages.add(one);
        }
        out.add("messages", messages);
        final JsonArray tools = new JsonArray();
        for (final ToolSpec tool : question.tools()) {
            final JsonObject one = new JsonObject();
            one.addProperty("name", tool.name());
            one.addProperty("description", tool.description());
            one.addProperty("schema", tool.schema());
            tools.add(one);
        }
        out.add("tools", tools);
        return out.toString();
    }

    /**
     * The question such a text holds.
     *
     * @throws IllegalArgumentException when it holds none
     */
    public static Question question(final String text) {
        if (Nesting.isDeep(text)) {
            throw new IllegalArgumentException("not a question");
        }
        try {
            final JsonObject in = JsonParser.parseString(text).getAsJsonObject();
            final List<Message> messages = new ArrayList<>();
            in.getAsJsonArray("messages").forEach(each -> messages.add(message(each.getAsJsonObject())));
            final List<ToolSpec> tools = new ArrayList<>();
            for (final JsonElement each : in.getAsJsonArray("tools")) {
                tools.add(tool(each.getAsJsonObject()));
            }
            return new Question(text(in, "system"), messages, tools, in.get("most").getAsInt(),
                    Effort.of(text(in, "effort")).orElse(Effort.MEDIUM));
        } catch (final JsonParseException | IllegalStateException | UnsupportedOperationException | ClassCastException
                       | NullPointerException spoiled) {
            throw new IllegalArgumentException("not a question", spoiled);
        }
    }

    private static ToolSpec tool(final JsonObject in) {
        final ToolSpec read = new ToolSpec(text(in, "name"), text(in, "description"), text(in, "schema"));
        if (!TOOL.matcher(read.name()).matches() || Nesting.object(read.schema()).isEmpty()) {
            throw new IllegalArgumentException("not a tool: " + read.name());
        }
        return read;
    }

    private static Message message(final JsonObject in) {
        final List<Piece> pieces = new ArrayList<>();
        in.getAsJsonArray(PIECES).forEach(each -> pieces.add(piece(each.getAsJsonObject())));
        return new Message("agent".equals(text(in, ROLE)) ? Role.AGENT : Role.PLAYER, pieces,
                in.has(ASIDE) && in.get(ASIDE).getAsBoolean());
    }

    /* What came of an action was from a computer; kept without saying so, it may be anybody's words. */
    private static Piece sourced(final Piece piece) {
        return piece instanceof Piece.Came came && came.from().isEmpty()
                ? new Piece.Came(came.id(), came.text(), came.failed(), EARLIER) : piece;
    }

    private static JsonObject json(final Piece piece) {
        final JsonObject out = new JsonObject();
        switch (piece) {
            case Piece.Words words -> {
                out.addProperty(KIND, "words");
                out.addProperty(TEXT, words.text());
                from(out, words.from());
            }
            case Piece.Picture picture -> {
                out.addProperty(KIND, "picture");
                out.addProperty("name", picture.name());
                out.addProperty("png", Base64.getEncoder().encodeToString(picture.png()));
            }
            case Piece.Asks asks -> {
                out.addProperty(KIND, "asks");
                out.addProperty("id", asks.id());
                out.addProperty("tool", asks.tool());
                out.addProperty("input", asks.input());
            }
            case Piece.Came came -> {
                out.addProperty(KIND, "came");
                out.addProperty("id", came.id());
                out.addProperty(TEXT, came.text());
                out.addProperty("failed", came.failed());
                from(out, came.from());
            }
            case Piece.Thought thought -> {
                out.addProperty(KIND, "thought");
                out.addProperty("wire", thought.wire());
                out.addProperty("json", thought.json());
                out.addProperty("maker", thought.maker());
            }
        }
        return out;
    }

    private static Piece piece(final JsonObject in) {
        final String kind = text(in, KIND);
        return switch (kind) {
            case "words" -> new Piece.Words(text(in, TEXT), in.has(FROM) ? text(in, FROM) : "");
            case "picture" -> new Piece.Picture(text(in, "name"), Base64.getDecoder().decode(text(in, "png")));
            case "asks" -> new Piece.Asks(text(in, "id"), text(in, "tool"), text(in, "input"));
            case "came" -> new Piece.Came(text(in, "id"), text(in, TEXT), in.get("failed").getAsBoolean(),
                    in.has(FROM) ? text(in, FROM) : "");
            case "thought" -> new Piece.Thought(text(in, "wire"), text(in, "json"),
                    in.has("maker") ? text(in, "maker") : "");
            default -> throw new IllegalArgumentException("no such piece: " + kind);
        };
    }

    private static void from(final JsonObject to, final String source) {
        if (!source.isEmpty()) {
            to.addProperty(FROM, source);
        }
    }

    private static String name(final Role role) {
        return role == Role.AGENT ? "agent" : "player";
    }

    private static String text(final JsonObject in, final String key) {
        return in.get(key).getAsString();
    }
}
