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
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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

/** Anthropic's Messages, which several providers speak besides Anthropic. */
final class AnthropicWire implements IWire {

    /** The name what this form's models think is kept under. */
    static final String NAME = "anthropic";

    /* The version of the form every provider that speaks it knows; nothing sent here changed in the later one. */
    private static final String VERSION = "2023-06-01";
    private static final String TYPE = "type";
    private static final String TEXT = "text";
    private static final String TOOL_USE = "tool_use";

    @Override
    public URI address(final String url) {
        return Endpoint.of(url, "messages", true);
    }

    @Override
    public Map<String, String> headers(final String key) {
        return key.isEmpty() ? Map.of("anthropic-version", VERSION)
                : Map.of("anthropic-version", VERSION, "x-api-key", key);
    }

    @Override
    public String body(final Question question, final String model, final String effort) {
        final JsonObject out = new JsonObject();
        out.addProperty("model", model);
        out.addProperty("max_tokens", question.mostAnswer());
        out.addProperty("stream", true);
        if (!effort.isEmpty()) {
            final JsonObject config = new JsonObject();
            config.addProperty("effort", effort);
            out.add("output_config", config);
        }
        final JsonObject system = block(TEXT);
        system.addProperty(TEXT, question.system());
        system.add("cache_control", kept());
        final JsonArray who = new JsonArray();
        who.add(system);
        out.add("system", who);
        if (!question.tools().isEmpty()) {
            final JsonArray tools = new JsonArray();
            for (final ToolSpec tool : question.tools()) {
                final JsonObject one = new JsonObject();
                one.addProperty("name", tool.name());
                one.addProperty("description", tool.description());
                one.add("input_schema", JsonParser.parseString(tool.schema()));
                tools.add(one);
            }
            out.add("tools", tools);
        }
        final JsonArray messages = new JsonArray();
        for (final Message message : question.messages()) {
            final JsonArray content = content(message);
            if (!content.isEmpty()) {
                final JsonObject one = new JsonObject();
                one.addProperty("role", message.role() == Role.AGENT ? "assistant" : "user");
                one.add("content", content);
                messages.add(one);
            }
        }
        keepSoFar(messages);
        out.add("messages", messages);
        return out.toString();
    }

    @Override
    public IReading reading() {
        return new Reading();
    }

    private static JsonArray content(final Message message) {
        final JsonArray out = new JsonArray();
        // What came of the actions stands first in its message, as the form wants it.
        message.pieces().stream().filter(Piece.Came.class::isInstance).map(AnthropicWire::json).forEach(out::add);
        for (final Piece piece : message.pieces()) {
            // Empty words are refused, and what another provider's model thought means nothing here.
            final boolean left = piece instanceof Piece.Came
                    || piece instanceof Piece.Words words && words.text().isBlank()
                    || piece instanceof Piece.Thought thought && !thought.wire().equals(NAME);
            if (!left) {
                out.add(json(piece));
            }
        }
        return out;
    }

    private static JsonElement json(final Piece piece) {
        return switch (piece) {
            case Piece.Words words -> {
                final JsonObject out = block(TEXT);
                out.addProperty(TEXT, words.text());
                yield out;
            }
            case Piece.Picture picture -> {
                final JsonObject source = block("base64");
                source.addProperty("media_type", "image/png");
                source.addProperty("data", Base64.getEncoder().encodeToString(picture.png()));
                final JsonObject out = block("image");
                out.add("source", source);
                yield out;
            }
            case Piece.Asks asks -> {
                final JsonObject out = block(TOOL_USE);
                out.addProperty("id", asks.id());
                out.addProperty("name", asks.tool());
                out.add("input", JsonParser.parseString(asks.input()));
                yield out;
            }
            case Piece.Came came -> {
                final JsonObject out = block("tool_result");
                out.addProperty("tool_use_id", came.id());
                out.addProperty("content", came.text().isEmpty() ? "(nothing)" : came.text());
                out.addProperty("is_error", came.failed());
                yield out;
            }
            case Piece.Thought thought -> JsonParser.parseString(thought.json());
        };
    }

    /*
     * Asks the provider to keep what it has read up to the last message, so the next step of the same conversation,
     * which begins with all of it, is read from there: the same answer for a tenth of the price.
     */
    private static void keepSoFar(final JsonArray messages) {
        if (messages.isEmpty()) {
            return;
        }
        final JsonArray content = messages.get(messages.size() - 1).getAsJsonObject().getAsJsonArray("content");
        final JsonObject last = content.get(content.size() - 1).getAsJsonObject();
        if (!last.get(TYPE).getAsString().endsWith("thinking")) {
            last.add("cache_control", kept());
        }
    }

    private static JsonObject kept() {
        return block("ephemeral");
    }

    private static JsonObject block(final String type) {
        final JsonObject out = new JsonObject();
        out.addProperty(TYPE, type);
        return out;
    }

    /** One answer: its blocks as they open, grow and close. */
    private static final class Reading implements IReading {

        /* The blocks by their place in the answer, each grown by its pieces. */
        private final Map<Integer, JsonObject> blocks = new TreeMap<>();
        private final Map<Integer, StringBuilder> grown = new TreeMap<>();
        private String why = "";
        private long read;
        private long written;
        private boolean over;

        @Override
        public void event(final String name, final String data, final IAnswerListener to) throws ProviderException {
            final JsonObject in = JsonParser.parseString(data).getAsJsonObject();
            switch (in.has(TYPE) ? in.get(TYPE).getAsString() : name) {
                case "message_start" -> usage(in.getAsJsonObject("message"));
                case "content_block_start" -> opened(in.get("index").getAsInt(),
                        in.getAsJsonObject("content_block"), to);
                case "content_block_delta" -> grew(in.get("index").getAsInt(), in.getAsJsonObject("delta"), to);
                case "message_delta" -> {
                    if (in.get("delta") instanceof JsonObject delta && delta.has("stop_reason")
                            && !delta.get("stop_reason").isJsonNull()) {
                        why = delta.get("stop_reason").getAsString();
                    }
                    usage(in);
                }
                case "message_stop" -> over = true;
                case "error" -> throw new ProviderException(Failures.inStream(data));
                default -> {
                    // A ping, or an event this form gained since: nothing in it is needed.
                }
            }
        }

        @Override
        public boolean over() {
            return over;
        }

        @Override
        public Answer answer() {
            final List<Piece> pieces = new ArrayList<>();
            final boolean acts = TOOL_USE.equals(why);
            blocks.forEach((at, block) -> {
                final String so = grown.get(at).toString();
                switch (block.get(TYPE).getAsString()) {
                    case TEXT -> {
                        if (!so.isEmpty()) {
                            pieces.add(new Piece.Words(so));
                        }
                    }
                    case TOOL_USE -> {
                        // An answer cut in the middle of asking for an action asked for nothing.
                        if (acts) {
                            pieces.add(new Piece.Asks(block.get("id").getAsString(), block.get("name").getAsString(),
                                    so.isBlank() ? "{}" : so));
                        }
                    }
                    case "thinking" -> {
                        block.addProperty("thinking", so);
                        pieces.add(new Piece.Thought(NAME, block.toString()));
                    }
                    case "redacted_thinking" -> pieces.add(new Piece.Thought(NAME, block.toString()));
                    default -> {
                        // A block of a tool of the provider's own, none of which was offered.
                    }
                }
            });
            return new Answer(new Message(Role.AGENT, pieces), switch (why) {
                case TOOL_USE -> Answer.End.ACTS;
                case "max_tokens", "model_context_window_exceeded" -> Answer.End.CUT;
                case "refusal" -> Answer.End.DECLINED;
                default -> Answer.End.DONE;
            }, read, written);
        }

        private void opened(final int at, final JsonObject block, final IAnswerListener to) {
            blocks.put(at, block);
            grown.put(at, new StringBuilder());
            final String type = block.get(TYPE).getAsString();
            if (TOOL_USE.equals(type)) {
                to.asking(block.get("name").getAsString());
            } else if (type.endsWith("thinking")) {
                to.thinking();
            } else if (TEXT.equals(type) && !block.get(TEXT).getAsString().isEmpty()) {
                grown.get(at).append(block.get(TEXT).getAsString());
                to.words(block.get(TEXT).getAsString());
            }
        }

        private void grew(final int at, final JsonObject delta, final IAnswerListener to) {
            final StringBuilder so = grown.get(at);
            if (so == null) {
                return;
            }
            switch (delta.get(TYPE).getAsString()) {
                case "text_delta" -> {
                    so.append(delta.get(TEXT).getAsString());
                    to.words(delta.get(TEXT).getAsString());
                }
                case "input_json_delta" -> so.append(delta.get("partial_json").getAsString());
                case "thinking_delta" -> {
                    so.append(delta.get("thinking").getAsString());
                    to.thinking();
                }
                case "signature_delta" -> blocks.get(at).add("signature", delta.get("signature"));
                default -> {
                    // A delta of a kind that was not asked for.
                }
            }
        }

        private void usage(final JsonObject in) {
            if (in != null && in.get("usage") instanceof JsonObject usage) {
                read = Math.max(read, count(usage, "input_tokens") + count(usage, "cache_read_input_tokens")
                        + count(usage, "cache_creation_input_tokens"));
                written = Math.max(written, count(usage, "output_tokens"));
            }
        }

        private static long count(final JsonObject usage, final String key) {
            final JsonElement found = usage.get(key);
            return found != null && found.isJsonPrimitive() ? found.getAsLong() : 0L;
        }
    }
}
