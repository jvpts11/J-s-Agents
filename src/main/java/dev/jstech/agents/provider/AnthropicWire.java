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
import dev.jstech.agents.talk.Nesting;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.Role;
import dev.jstech.agents.talk.ToolSpec;
import java.net.URI;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    private static final String THINKING = "thinking";
    private static final String REDACTED = "redacted_thinking";
    private static final String SIGNATURE = "signature";
    private static final String DATA = "data";
    private static final String CONTENT = "content";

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
    public String body(final Question question, final String model, final Manners manners) {
        final JsonObject out = new JsonObject();
        out.addProperty("model", model);
        out.addProperty("max_tokens", question.mostAnswer());
        out.addProperty("stream", true);
        if (!manners.effort().isEmpty()) {
            final JsonObject config = new JsonObject();
            config.addProperty("effort", manners.effort());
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
                one.add(CONTENT, content);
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

    @Override
    public Optional<Answer> whole(final JsonObject body) {
        if (!(body.get(CONTENT) instanceof JsonArray content) || !"message".equals(text(body, TYPE))) {
            return Optional.empty();
        }
        final Reading reading = new Reading();
        for (int at = 0; at < content.size(); at++) {
            if (content.get(at) instanceof JsonObject block) {
                reading.whole(at, block);
            }
        }
        reading.why = text(body, "stop_reason");
        reading.usage(body);
        return Optional.of(reading.answer());
    }

    private static JsonArray content(final Message message) {
        final JsonArray out = new JsonArray();
        // What came of the actions stands first in its message, as the form wants it.
        message.pieces().stream().filter(Piece.Came.class::isInstance).map(AnthropicWire::json)
                .flatMap(Optional::stream).forEach(out::add);
        for (final Piece piece : message.pieces()) {
            // Only an agent thinks, and what another provider's model thought means nothing here.
            final boolean left = piece instanceof Piece.Came || piece instanceof Piece.Thought thought
                    && (message.role() != Role.AGENT || !thought.wire().equals(NAME));
            if (!left) {
                json(piece).ifPresent(out::add);
            }
        }
        // A message that ends in a thought was cut before it said anything: it is refused, and holds nothing.
        while (!out.isEmpty() && isThought(out.get(out.size() - 1))) {
            out.remove(out.size() - 1);
        }
        return out;
    }

    /* The piece as this form writes it, or empty for one it would refuse. */
    private static Optional<JsonObject> json(final Piece piece) {
        return switch (piece) {
            case Piece.Words words when words.text().isBlank() -> Optional.empty();
            case Piece.Words words -> {
                final JsonObject out = block(TEXT);
                out.addProperty(TEXT, words.text());
                yield Optional.of(out);
            }
            case Piece.Picture picture -> {
                final JsonObject source = block("base64");
                source.addProperty("media_type", "image/png");
                source.addProperty(DATA, Base64.getEncoder().encodeToString(picture.png()));
                final JsonObject out = block("image");
                out.add("source", source);
                yield Optional.of(out);
            }
            case Piece.Asks asks -> {
                final JsonObject out = block(TOOL_USE);
                out.addProperty("id", asks.id());
                out.addProperty("name", asks.tool());
                out.add("input", IWire.input(asks.input()));
                yield Optional.of(out);
            }
            case Piece.Came came -> {
                final JsonObject out = block("tool_result");
                out.addProperty("tool_use_id", came.id());
                out.addProperty(CONTENT, came.text().isBlank() ? "(nothing)" : came.text());
                out.addProperty("is_error", came.failed());
                yield Optional.of(out);
            }
            case Piece.Thought thought -> thought(thought);
        };
    }

    /*
     * A thought is written afresh from the few texts one has, never copied: what stands there may come from a player's
     * game, and any other block would be asked of the provider in the name of whoever pays for it.
     */
    private static Optional<JsonObject> thought(final Piece.Thought thought) {
        return Nesting.object(thought.json()).map(in -> {
            final String type = text(in, TYPE);
            if (THINKING.equals(type) && !text(in, SIGNATURE).isEmpty()) {
                final JsonObject out = block(THINKING);
                out.addProperty(THINKING, text(in, THINKING));
                out.addProperty(SIGNATURE, text(in, SIGNATURE));
                return out;
            }
            if (REDACTED.equals(type) && !text(in, DATA).isEmpty()) {
                final JsonObject out = block(REDACTED);
                out.addProperty(DATA, text(in, DATA));
                return out;
            }
            return null;
        });
    }

    /*
     * Asks the provider to keep what it has read up to the last message, so the next step of the same conversation,
     * which begins with all of it, is read from there: the same answer for a tenth of the price. It looks back only so
     * far for what it kept, so where the step before had its mark there is one still.
     */
    private static void keepSoFar(final JsonArray messages) {
        int marks = 0;
        for (int at = messages.size() - 1; at >= 0 && marks < 2; at--) {
            final JsonObject message = messages.get(at).getAsJsonObject();
            final JsonArray content = message.getAsJsonArray(CONTENT);
            final JsonElement last = content.get(content.size() - 1);
            if ("user".equals(text(message, "role")) && !isThought(last)) {
                last.getAsJsonObject().add("cache_control", kept());
                marks++;
            }
        }
    }

    private static boolean isThought(final JsonElement block) {
        return text(block.getAsJsonObject(), TYPE).endsWith(THINKING);
    }

    private static JsonObject kept() {
        return block("ephemeral");
    }

    private static JsonObject block(final String type) {
        final JsonObject out = new JsonObject();
        out.addProperty(TYPE, type);
        return out;
    }

    private static String text(final JsonObject in, final String key) {
        final JsonElement found = in.get(key);
        return found != null && found.isJsonPrimitive() ? found.getAsString() : "";
    }

    /** One answer: its blocks as they open, grow and close. */
    private static final class Reading implements IReading {

        /* The blocks by their place in the answer, each grown by its pieces. */
        private final Map<Integer, JsonObject> blocks = new TreeMap<>();
        private final Map<Integer, StringBuilder> grown = new TreeMap<>();
        private String why = "";
        private long read;
        private long written;
        private long letters;
        private boolean over;

        @Override
        public boolean event(final String name, final String data, final IAnswerListener to) throws ProviderException {
            final JsonObject in = Nesting.object(data).orElseThrow(() -> new IllegalStateException("not an event"));
            switch (in.has(TYPE) ? text(in, TYPE) : name) {
                case "message_start" -> {
                    if (in.get("message") instanceof JsonObject message) {
                        usage(message);
                    }
                }
                case "content_block_start" -> {
                    if (in.get("content_block") instanceof JsonObject block) {
                        opened(place(in), block, to);
                    }
                }
                case "content_block_delta" -> {
                    if (in.get("delta") instanceof JsonObject delta) {
                        grew(place(in), delta, to);
                    }
                }
                case "message_delta" -> {
                    if (in.get("delta") instanceof JsonObject delta && !text(delta, "stop_reason").isEmpty()) {
                        why = text(delta, "stop_reason");
                    }
                    usage(in);
                }
                case "message_stop" -> {
                    over = true;
                    return false;
                }
                case "error" -> throw new ProviderException(Failures.inStream(data));
                default -> {
                    // A ping, or an event this form gained since: nothing in it is needed.
                }
            }
            return true;
        }

        @Override
        public boolean over() {
            return over;
        }

        @Override
        public long letters() {
            return letters;
        }

        @Override
        public Answer answer() {
            final List<Piece> pieces = new ArrayList<>();
            final boolean cut = "max_tokens".equals(why) || "model_context_window_exceeded".equals(why);
            blocks.forEach((at, block) -> {
                final String so = grown.get(at).toString();
                switch (text(block, TYPE)) {
                    case TEXT -> {
                        if (!so.isEmpty()) {
                            pieces.add(new Piece.Words(so));
                        }
                    }
                    case TOOL_USE -> {
                        // An answer cut in the middle of asking for an action asked for nothing.
                        if (!cut) {
                            pieces.add(new Piece.Asks(text(block, "id"), text(block, "name"),
                                    so.isBlank() ? "{}" : so));
                        }
                    }
                    case THINKING -> {
                        // One with no signature was cut before its end, and is refused.
                        if (!text(block, SIGNATURE).isEmpty()) {
                            block.addProperty(THINKING, so);
                            pieces.add(new Piece.Thought(NAME, block.toString()));
                        }
                    }
                    case REDACTED -> pieces.add(new Piece.Thought(NAME, block.toString()));
                    default -> {
                        // A block of a tool of the provider's own, none of which was offered.
                    }
                }
            });
            final Message message = new Message(Role.AGENT, pieces);
            // Some that speak this form say it another way than it is, so what was asked for says it.
            return new Answer(message, cut ? Answer.End.CUT : "refusal".equals(why) ? Answer.End.DECLINED
                    : message.asks().isEmpty() ? Answer.End.DONE : Answer.End.ACTS, read, written);
        }

        /* A block of an answer that came whole, what a tool is given among it as the object it is. */
        private void whole(final int at, final JsonObject block) {
            blocks.put(at, block);
            grown.put(at, new StringBuilder(TOOL_USE.equals(text(block, TYPE)) && block.has("input")
                    ? block.get("input").toString() : text(block, THINKING.equals(text(block, TYPE)) ? THINKING : TEXT)));
        }

        private void opened(final int at, final JsonObject block, final IAnswerListener to) {
            blocks.put(at, block);
            grown.put(at, new StringBuilder());
            final String type = text(block, TYPE);
            if (TOOL_USE.equals(type)) {
                to.asking(text(block, "name"));
            } else if (type.endsWith(THINKING)) {
                to.thinking();
            } else if (TEXT.equals(type) && !text(block, TEXT).isEmpty()) {
                grow(at, text(block, TEXT));
                to.words(text(block, TEXT));
            }
        }

        private void grew(final int at, final JsonObject delta, final IAnswerListener to) {
            if (!blocks.containsKey(at)) {
                return;
            }
            switch (text(delta, TYPE)) {
                case "text_delta" -> {
                    grow(at, text(delta, TEXT));
                    to.words(text(delta, TEXT));
                }
                case "input_json_delta" -> {
                    grow(at, text(delta, "partial_json"));
                    to.giving(text(delta, "partial_json"));
                }
                case "thinking_delta" -> {
                    grow(at, text(delta, THINKING));
                    to.thinking();
                }
                case "signature_delta" -> blocks.get(at).addProperty(SIGNATURE, text(delta, SIGNATURE));
                default -> {
                    // A delta of a kind that was not asked for.
                }
            }
        }

        private void grow(final int at, final String more) {
            grown.get(at).append(more);
            letters += more.length();
        }

        private void usage(final JsonObject in) {
            if (in.get("usage") instanceof JsonObject usage) {
                read = Math.max(read, count(usage, "input_tokens") + count(usage, "cache_read_input_tokens")
                        + count(usage, "cache_creation_input_tokens"));
                written = Math.max(written, count(usage, "output_tokens"));
            }
        }

        private static int place(final JsonObject in) {
            return in.get("index") instanceof JsonElement at && at.isJsonPrimitive() ? at.getAsInt() : 0;
        }

        private static long count(final JsonObject usage, final String key) {
            final JsonElement found = usage.get(key);
            return found != null && found.isJsonPrimitive() ? found.getAsLong() : 0L;
        }
    }
}
