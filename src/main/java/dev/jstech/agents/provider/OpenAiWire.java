/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.Role;
import dev.jstech.agents.talk.ToolSpec;
import java.net.URI;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** OpenAI's chat completions, which most providers speak, those on the player's own machine among them. */
final class OpenAiWire implements IWire {

    /** The name what this form's models think is kept under. */
    static final String NAME = "openai";

    private static final String REASONING = "reasoning_content";
    private static final String CONTENT = "content";
    private static final String FUNCTION = "function";
    /* What ends the stream, an event that is no JSON. */
    private static final String LAST = "[DONE]";

    @Override
    public URI address(final String url) {
        return Endpoint.of(url, "chat/completions", false);
    }

    @Override
    public Map<String, String> headers(final String key) {
        return key.isEmpty() ? Map.of() : Map.of("Authorization", "Bearer " + key);
    }

    /**
     * The most an answer takes is left out: the providers that speak this form call it by two names, and each refuses
     * the other's. {@link ProviderClient} stops reading an answer that goes past it.
     */
    @Override
    public String body(final Question question, final String model, final String effort) {
        final JsonObject out = new JsonObject();
        out.addProperty("model", model);
        out.addProperty("stream", true);
        if (!effort.isEmpty()) {
            out.addProperty("reasoning_effort", effort);
        }
        final JsonObject options = new JsonObject();
        options.addProperty("include_usage", true);
        out.add("stream_options", options);
        final JsonArray messages = new JsonArray();
        messages.add(said("system", question.system()));
        for (final Message message : question.messages()) {
            if (message.role() == Role.AGENT) {
                messages.add(agent(message));
            } else {
                player(message, messages);
            }
        }
        out.add("messages", messages);
        if (!question.tools().isEmpty()) {
            final JsonArray tools = new JsonArray();
            for (final ToolSpec tool : question.tools()) {
                final JsonObject function = new JsonObject();
                function.addProperty("name", tool.name());
                function.addProperty("description", tool.description());
                function.add("parameters", JsonParser.parseString(tool.schema()));
                final JsonObject one = new JsonObject();
                one.addProperty("type", FUNCTION);
                one.add(FUNCTION, function);
                tools.add(one);
            }
            out.add("tools", tools);
        }
        return out.toString();
    }

    @Override
    public IReading reading() {
        return new Reading();
    }

    private static JsonObject agent(final Message message) {
        final JsonObject out = said("assistant", message.words());
        final JsonArray calls = new JsonArray();
        for (final Piece.Asks asks : message.asks()) {
            final JsonObject function = new JsonObject();
            function.addProperty("name", asks.tool());
            function.addProperty("arguments", asks.input());
            final JsonObject one = new JsonObject();
            one.addProperty("id", asks.id());
            one.addProperty("type", FUNCTION);
            one.add(FUNCTION, function);
            calls.add(one);
        }
        if (!calls.isEmpty()) {
            out.add("tool_calls", calls);
            if (message.words().isEmpty()) {
                out.add(CONTENT, JsonNull.INSTANCE);
            }
            // Providers that say what their model thought want it back beside the actions it asked for, and only there.
            message.pieces().stream().filter(piece -> piece instanceof Piece.Thought thought
                            && thought.wire().equals(NAME)).map(piece -> ((Piece.Thought) piece).json()).findFirst()
                    .ifPresent(json -> out.add(REASONING, JsonParser.parseString(json)));
        }
        return out;
    }

    private static void player(final Message message, final JsonArray to) {
        final JsonArray parts = new JsonArray();
        for (final Piece piece : message.pieces()) {
            switch (piece) {
                case Piece.Came came -> {
                    final JsonObject one = said("tool", (came.failed() ? "Failed: " : "") + came.text());
                    one.addProperty("tool_call_id", came.id());
                    to.add(one);
                }
                case Piece.Words words -> {
                    final JsonObject one = new JsonObject();
                    one.addProperty("type", "text");
                    one.addProperty("text", words.text());
                    parts.add(one);
                }
                case Piece.Picture picture -> {
                    final JsonObject at = new JsonObject();
                    at.addProperty("url", "data:image/png;base64," + Base64.getEncoder().encodeToString(picture.png()));
                    final JsonObject one = new JsonObject();
                    one.addProperty("type", "image_url");
                    one.add("image_url", at);
                    parts.add(one);
                }
                case Piece.Asks ignored -> {
                    // Only an agent asks for actions.
                }
                case Piece.Thought ignored -> {
                    // And only an agent thinks.
                }
            }
        }
        if (parts.isEmpty()) {
            return;
        }
        final boolean wordsAlone = message.pieces().stream().noneMatch(Piece.Picture.class::isInstance);
        // Many servers on a player's own machine take words alone as a plain text, and no list of parts.
        final JsonObject out = said("user", message.words());
        if (!wordsAlone) {
            out.add(CONTENT, parts);
        }
        to.add(out);
    }

    private static JsonObject said(final String role, final String words) {
        final JsonObject out = new JsonObject();
        out.addProperty("role", role);
        out.addProperty(CONTENT, words);
        return out;
    }

    /** One answer: its words, and the actions it asks for, each growing by its place. */
    private static final class Reading implements IReading {

        private final StringBuilder words = new StringBuilder();
        private final StringBuilder thought = new StringBuilder();
        private final Map<Integer, Call> calls = new TreeMap<>();
        private String why = "";
        private long read;
        private long written;
        private boolean over;

        @Override
        public void event(final String name, final String data, final IAnswerListener to) throws ProviderException {
            if (LAST.equals(data.strip())) {
                over = true;
                return;
            }
            final JsonObject in = JsonParser.parseString(data).getAsJsonObject();
            if (in.has("error") && !in.get("error").isJsonNull()) {
                throw new ProviderException(Failures.inStream(data));
            }
            if (in.get("usage") instanceof JsonObject usage) {
                read = count(usage, "prompt_tokens");
                written = count(usage, "completion_tokens");
            }
            if (!(in.get("choices") instanceof JsonArray choices) || choices.isEmpty()) {
                return;
            }
            final JsonObject choice = choices.get(0).getAsJsonObject();
            if (choice.get("delta") instanceof JsonObject delta) {
                grew(delta, to);
            }
            final String finished = text(choice, "finish_reason");
            if (!finished.isEmpty()) {
                why = finished;
                // Some servers end here and send no last event.
                over = true;
            }
        }

        @Override
        public boolean over() {
            return over;
        }

        @Override
        public Answer answer() {
            final List<Piece> pieces = new ArrayList<>();
            final boolean cut = "length".equals(why);
            if (!thought.isEmpty()) {
                pieces.add(new Piece.Thought(NAME, new JsonPrimitive(thought.toString()).toString()));
            }
            if (!words.isEmpty()) {
                pieces.add(new Piece.Words(words.toString()));
            }
            // Some providers finish with "stop" though they ask for actions, so the actions themselves say it.
            if (!cut) {
                calls.forEach((at, call) -> pieces.add(new Piece.Asks(call.id.isEmpty() ? "call_" + at : call.id,
                        call.name, call.input.toString().isBlank() ? "{}" : call.input.toString())));
            }
            final Message message = new Message(Role.AGENT, pieces);
            final Answer.End end = cut ? Answer.End.CUT : !message.asks().isEmpty() ? Answer.End.ACTS
                    : "content_filter".equals(why) ? Answer.End.DECLINED : Answer.End.DONE;
            return new Answer(message, end, read, written);
        }

        private void grew(final JsonObject delta, final IAnswerListener to) {
            final String more = text(delta, CONTENT);
            if (!more.isEmpty()) {
                words.append(more);
                to.words(more);
            }
            final String thinks = text(delta, REASONING);
            if (!thinks.isEmpty()) {
                thought.append(thinks);
                to.thinking();
            }
            if (delta.get("tool_calls") instanceof JsonArray asked) {
                for (final JsonElement each : asked) {
                    final JsonObject one = each.getAsJsonObject();
                    final int at = one.has("index") ? one.get("index").getAsInt() : calls.size();
                    final Call call = calls.computeIfAbsent(at, any -> new Call());
                    call.id = text(one, "id").isEmpty() ? call.id : text(one, "id");
                    if (one.get(FUNCTION) instanceof JsonObject function) {
                        final String named = text(function, "name");
                        if (!named.isEmpty()) {
                            call.name = named;
                            to.asking(named);
                        }
                        call.input.append(text(function, "arguments"));
                    }
                }
            }
        }

        private static long count(final JsonObject usage, final String key) {
            final JsonElement found = usage.get(key);
            return found != null && found.isJsonPrimitive() ? found.getAsLong() : 0L;
        }

        private static String text(final JsonObject in, final String key) {
            final JsonElement found = in.get(key);
            return found != null && found.isJsonPrimitive() ? found.getAsString() : "";
        }

        /** An action being asked for, piece by piece. */
        private static final class Call {

            private final StringBuilder input = new StringBuilder();
            private String id = "";
            private String name = "";
        }
    }
}
