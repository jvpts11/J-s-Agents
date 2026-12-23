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

/**
 * A conversation as JSON, for the computer's disk and for the way to the server. What the model thought goes to the
 * server, whose provider wants it back, and never to a disk.
 */
public final class TalkJson {

    private static final String ROLE = "role";
    private static final String PIECES = "pieces";
    private static final String KIND = "kind";

    private TalkJson() {
    }

    /** A message as one line of JSON for a disk: no pictures' bytes, only their names, and nothing thought. */
    public static String line(final Message message) {
        final JsonObject out = new JsonObject();
        out.addProperty(ROLE, name(message.role()));
        final JsonArray pieces = new JsonArray();
        for (final Piece piece : message.pieces()) {
            if (piece instanceof Piece.Picture picture) {
                final JsonObject words = new JsonObject();
                words.addProperty(KIND, "words");
                words.addProperty("text", "[picture: " + picture.name() + "]");
                pieces.add(words);
            } else if (!(piece instanceof Piece.Thought)) {
                pieces.add(json(piece));
            }
        }
        out.add(PIECES, pieces);
        return out.toString();
    }

    /** The message such a line holds, or empty when it is no message: a disk is written by anybody. */
    public static Optional<Message> read(final String line) {
        try {
            return Optional.of(message(JsonParser.parseString(line).getAsJsonObject()));
        } catch (final JsonParseException | IllegalStateException | IllegalArgumentException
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
        try {
            final JsonObject in = JsonParser.parseString(text).getAsJsonObject();
            final List<Message> messages = new ArrayList<>();
            in.getAsJsonArray("messages").forEach(each -> messages.add(message(each.getAsJsonObject())));
            final List<ToolSpec> tools = new ArrayList<>();
            for (final JsonElement each : in.getAsJsonArray("tools")) {
                final JsonObject tool = each.getAsJsonObject();
                tools.add(new ToolSpec(text(tool, "name"), text(tool, "description"), text(tool, "schema")));
            }
            return new Question(text(in, "system"), messages, tools, in.get("most").getAsInt(),
                    Effort.of(text(in, "effort")).orElse(Effort.MEDIUM));
        } catch (final JsonParseException | IllegalStateException | UnsupportedOperationException
                       | NullPointerException spoiled) {
            throw new IllegalArgumentException("not a question", spoiled);
        }
    }

    private static Message message(final JsonObject in) {
        final List<Piece> pieces = new ArrayList<>();
        in.getAsJsonArray(PIECES).forEach(each -> pieces.add(piece(each.getAsJsonObject())));
        return new Message("agent".equals(text(in, ROLE)) ? Role.AGENT : Role.PLAYER, pieces);
    }

    private static JsonObject json(final Piece piece) {
        final JsonObject out = new JsonObject();
        switch (piece) {
            case Piece.Words words -> {
                out.addProperty(KIND, "words");
                out.addProperty("text", words.text());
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
                out.addProperty("text", came.text());
                out.addProperty("failed", came.failed());
            }
            case Piece.Thought thought -> {
                out.addProperty(KIND, "thought");
                out.addProperty("wire", thought.wire());
                out.addProperty("json", thought.json());
            }
        }
        return out;
    }

    private static Piece piece(final JsonObject in) {
        final String kind = text(in, KIND);
        return switch (kind) {
            case "words" -> new Piece.Words(text(in, "text"));
            case "picture" -> new Piece.Picture(text(in, "name"), Base64.getDecoder().decode(text(in, "png")));
            case "asks" -> new Piece.Asks(text(in, "id"), text(in, "tool"), text(in, "input"));
            case "came" -> new Piece.Came(text(in, "id"), text(in, "text"), in.get("failed").getAsBoolean());
            case "thought" -> new Piece.Thought(text(in, "wire"), text(in, "json"));
            default -> throw new IllegalArgumentException("no such piece: " + kind);
        };
    }

    private static String name(final Role role) {
        return role == Role.AGENT ? "agent" : "player";
    }

    private static String text(final JsonObject in, final String key) {
        return in.get(key).getAsString();
    }
}
