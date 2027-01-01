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

/** OpenAI's chat completions, which most providers speak, those on the player's own machine among them. */
final class OpenAiWire implements IWire {

    /** The name what this form's models think is kept under. */
    static final String NAME = "openai";
    private static final String REASONING = "reasoning_content";
    /* What the models think comes under one of these, each provider its own; the second is a list of its parts. */
    private static final List<String> THOUGHTS = List.of(REASONING, "reasoning");
    private static final String DETAILS = "reasoning_details";
    private static final String EXTRA = "extra_content";
    private static final String CALL = "call";
    private static final String ROLE = "role";
    private static final String CONTENT = "content";
    private static final String FUNCTION = "function";
    private static final String CALLS = "tool_calls";
    /* What ends the stream, an event that is no JSON. */
    private static final String LAST = "[DONE]";
    /* What an agent is said to have said where a provider wants it to speak between what its tools gave and the player. */
    private static final String TURN = "Understood.";
    /* Whoever hears an answer that came whole: there is nothing to tell on the way. */
    private static final IAnswerListener NOBODY = new IAnswerListener() {

        @Override
        public void words(final String more) {
            // It is all in the answer.
        }

        @Override
        public void done(final Answer answer) {
            // Nobody waits for it here.
        }

        @Override
        public void failed(final Failure failure) {
            // Nor for this.
        }
    };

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
    public String body(final Question question, final String model, final Manners manners) {
        final JsonObject out = new JsonObject();
        out.addProperty("model", model);
        out.addProperty("stream", true);
        if (!manners.effort().isEmpty()) {
            out.addProperty("reasoning_effort", manners.effort());
        }
        final JsonObject options = new JsonObject();
        options.addProperty("include_usage", true);
        out.add("stream_options", options);
        final JsonArray messages = new JsonArray();
        messages.add(said("system", question.system()));
        for (final Message message : question.messages()) {
            if (message.role() == Role.AGENT) {
                agent(message, manners).ifPresent(messages::add);
            } else {
                player(message, manners, messages);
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

    @Override
    public Optional<Answer> whole(final JsonObject body) {
        if (!(body.get("choices") instanceof JsonArray choices) || choices.isEmpty()
                || !(choices.get(0) instanceof JsonObject choice) || !(choice.get("message") instanceof JsonObject)) {
            return Optional.empty();
        }
        final Reading reading = new Reading();
        reading.took(body, NOBODY);
        return Optional.of(reading.answer());
    }

    /* What the agent said and asked for; nothing at all is refused, so such a message is left out. */
    private static Optional<JsonObject> agent(final Message message, final Manners manners) {
        final JsonObject out = said("assistant", message.words());
        final JsonArray calls = new JsonArray();
        for (final Piece.Asks asks : message.asks()) {
            final JsonObject function = new JsonObject();
            function.addProperty("name", asks.tool());
            function.addProperty("arguments", IWire.input(asks.input()).toString());
            final JsonObject one = new JsonObject();
            one.addProperty("id", asks.id());
            one.addProperty("type", FUNCTION);
            one.add(FUNCTION, function);
            calls.add(one);
        }
        if (calls.isEmpty()) {
            return message.words().isBlank() ? Optional.empty() : Optional.of(out);
        }
        out.add(CALLS, calls);
        if (message.words().isEmpty()) {
            out.add(CONTENT, JsonNull.INSTANCE);
        }
        // Providers that say what their model thought want it back beside the actions it asked for, and only there.
        if (manners.thinks()) {
            out.addProperty(REASONING, "");
        }
        message.pieces().stream().filter(Piece.Thought.class::isInstance).map(Piece.Thought.class::cast)
                .filter(thought -> thought.wire().equals(NAME)).map(thought -> Nesting.object(thought.json()))
                .flatMap(Optional::stream).forEach(thought -> thinks(thought, out, calls));
        return Optional.of(out);
    }

    private static void thinks(final JsonObject thought, final JsonObject to, final JsonArray calls) {
        THOUGHTS.stream().filter(name -> thought.get(name) instanceof JsonElement some && some.isJsonPrimitive())
                .forEach(name -> to.addProperty(name, thought.get(name).getAsString()));
        if (thought.get(DETAILS) instanceof JsonArray details) {
            to.add(DETAILS, details);
        }
        // What one of them hangs on a call goes back on that very call, by its place.
        if (thought.get(EXTRA) instanceof JsonObject extra && thought.has(CALL)
                && thought.get(CALL).getAsInt() < calls.size() && thought.get(CALL).getAsInt() >= 0) {
            calls.get(thought.get(CALL).getAsInt()).getAsJsonObject().add(EXTRA, extra);
        }
    }

    private static void player(final Message message, final Manners manners, final JsonArray to) {
        JsonObject result = null;
        final StringBuilder words = new StringBuilder();
        final JsonArray parts = new JsonArray();
        for (final Piece piece : message.pieces()) {
            switch (piece) {
                case Piece.Came came -> {
                    result = said("tool", (came.failed() ? "Failed: " : "") + came.text());
                    result.addProperty("tool_call_id", came.id());
                    to.add(result);
                }
                case Piece.Words some -> {
                    if (result != null && parts.isEmpty() && !pictured(message)) {
                        // Said beside what the tools gave, it goes with the last of it: a turn of its own is refused.
                        result.addProperty(CONTENT, result.get(CONTENT).getAsString() + "\n\n" + some.text());
                    } else {
                        words.append(words.isEmpty() ? "" : "\n").append(some.text());
                        final JsonObject one = new JsonObject();
                        one.addProperty("type", "text");
                        one.addProperty("text", some.text());
                        parts.add(one);
                    }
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
        final JsonObject before = to.get(to.size() - 1).getAsJsonObject();
        // Many servers on a player's own machine take words alone as a plain text, and no list of parts.
        if (!pictured(message) && "user".equals(before.get(ROLE).getAsString())
                && before.get(CONTENT).isJsonPrimitive()) {
            // And some take no two messages of the player's in a row, as after an answer that was stopped.
            before.addProperty(CONTENT, before.get(CONTENT).getAsString() + "\n\n" + words);
            return;
        }
        if (manners.turns() && !"assistant".equals(before.get(ROLE).getAsString())
                && !"system".equals(before.get(ROLE).getAsString())) {
            to.add(said("assistant", TURN));
        }
        final JsonObject out = said("user", words.toString());
        if (pictured(message)) {
            out.add(CONTENT, parts);
        }
        to.add(out);
    }

    private static boolean pictured(final Message message) {
        return message.pieces().stream().anyMatch(Piece.Picture.class::isInstance);
    }

    private static JsonObject said(final String role, final String words) {
        final JsonObject out = new JsonObject();
        out.addProperty(ROLE, role);
        out.addProperty(CONTENT, words);
        return out;
    }

    /** One answer: its words, and the actions it asks for, each growing by its place. */
    private static final class Reading implements IReading {

        private final StringBuilder words = new StringBuilder();
        private final StringBuilder thought = new StringBuilder();
        private final JsonArray details = new JsonArray();
        private final List<Call> calls = new ArrayList<>();
        private String thoughtAs = REASONING;
        private String why = "";
        private long read;
        private long written;
        private long given;
        private boolean over;

        @Override
        public boolean event(final String name, final String data, final IAnswerListener to) throws ProviderException {
            if (LAST.equals(data.strip())) {
                over = true;
                return false;
            }
            final JsonObject in = Nesting.object(data).orElseThrow(() -> new IllegalStateException("not an event"));
            if (in.has("error") && !in.get("error").isJsonNull()) {
                throw new ProviderException(Failures.inStream(data));
            }
            took(in, to);
            if ("insufficient_system_resource".equals(why) || "error".equals(why)) {
                throw new ProviderException(Failure.of(Failure.Kind.OVERLOADED));
            }
            return true;
        }

        @Override
        public boolean over() {
            return over;
        }

        @Override
        public long letters() {
            return words.length() + thought.length() + given;
        }

        @Override
        public Answer answer() {
            final List<Piece> pieces = new ArrayList<>();
            final boolean cut = "length".equals(why);
            final boolean declined = "content_filter".equals(why);
            // Some providers finish with "stop" though they ask for actions, so the actions themselves say it.
            final List<Call> asked = cut || declined ? List.of() : calls;
            if (!thought.isEmpty() || !details.isEmpty()) {
                final JsonObject kept = new JsonObject();
                if (!thought.isEmpty()) {
                    kept.addProperty(thoughtAs, thought.toString());
                }
                if (!details.isEmpty()) {
                    kept.add(DETAILS, details);
                }
                pieces.add(new Piece.Thought(NAME, kept.toString()));
            }
            for (int at = 0; at < asked.size(); at++) {
                if (asked.get(at).extra != null) {
                    final JsonObject kept = new JsonObject();
                    kept.addProperty(CALL, at);
                    kept.add(EXTRA, asked.get(at).extra);
                    pieces.add(new Piece.Thought(NAME, kept.toString()));
                }
            }
            if (!words.isEmpty()) {
                pieces.add(new Piece.Words(words.toString()));
            }
            for (int at = 0; at < asked.size(); at++) {
                final Call call = asked.get(at);
                pieces.add(new Piece.Asks(call.id.isEmpty() ? "call_" + at : call.id, call.name,
                        call.input.toString().isBlank() ? "{}" : call.input.toString()));
            }
            final Answer.End end = cut ? Answer.End.CUT : declined ? Answer.End.DECLINED
                    : !asked.isEmpty() ? Answer.End.ACTS : Answer.End.DONE;
            return new Answer(new Message(Role.AGENT, pieces), end, read, written);
        }

        private void took(final JsonObject in, final IAnswerListener to) {
            if (in.get("usage") instanceof JsonObject usage) {
                read = count(usage, "prompt_tokens");
                written = count(usage, "completion_tokens");
            }
            if (!(in.get("choices") instanceof JsonArray choices) || choices.isEmpty()
                    || !(choices.get(0) instanceof JsonObject choice)) {
                return;
            }
            if (choice.get("delta") instanceof JsonObject delta) {
                grew(delta, to);
            } else if (choice.get("message") instanceof JsonObject message) {
                grew(message, to);
            }
            final String finished = text(choice, "finish_reason");
            if (!finished.isEmpty()) {
                why = finished;
                // Some servers end here and send no last event.
                over = true;
            }
        }

        private void grew(final JsonObject delta, final IAnswerListener to) {
            final String more = text(delta, CONTENT);
            if (!more.isEmpty()) {
                words.append(more);
                to.words(more);
            }
            for (final String name : THOUGHTS) {
                final String thinks = text(delta, name);
                if (!thinks.isEmpty()) {
                    // One that says it under both names says the same twice.
                    thoughtAs = name;
                    thought.append(thinks);
                    to.thinking();
                    break;
                }
            }
            if (delta.get(DETAILS) instanceof JsonArray some) {
                details.addAll(some);
                given += some.toString().length();
            }
            if (delta.get(CALLS) instanceof JsonArray asked) {
                asked.forEach(each -> {
                    if (each instanceof JsonObject one) {
                        asked(one, to);
                    }
                });
            }
        }

        private void asked(final JsonObject one, final IAnswerListener to) {
            final Call call = call(one);
            if (one.get(EXTRA) instanceof JsonObject extra) {
                call.extra = extra;
            }
            if (one.get(FUNCTION) instanceof JsonObject function) {
                final String named = text(function, "name");
                if (!named.isEmpty()) {
                    call.name = named;
                    to.asking(named);
                }
                // Most send it as a text that grows; some, the object itself at once.
                final String some = function.get("arguments") instanceof JsonObject object ? object.toString()
                        : text(function, "arguments");
                call.input.append(some);
                given += some.length();
                to.giving(some);
            }
        }

        /*
         * The call a piece belongs to. The place it says is not to be trusted alone: some say 0 for every one, and some
         * say none; another id than the one there is another call.
         */
        private Call call(final JsonObject one) {
            final String id = text(one, "id");
            final Call at = one.has("index") && one.get("index").isJsonPrimitive()
                    ? calls.stream().filter(each -> each.place == one.get("index").getAsInt()).reduce((a, b) -> b)
                    .orElse(null) : id.isEmpty() ? calls.isEmpty() ? null : calls.getLast()
                    : calls.stream().filter(each -> each.id.equals(id)).findFirst().orElse(null);
            if (at != null && (id.isEmpty() || at.id.isEmpty() || at.id.equals(id))) {
                at.id = at.id.isEmpty() ? id : at.id;
                return at;
            }
            final Call fresh = new Call();
            fresh.id = id;
            fresh.place = one.has("index") && one.get("index").isJsonPrimitive() ? one.get("index").getAsInt()
                    : calls.size();
            calls.add(fresh);
            return fresh;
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
            private JsonObject extra;
            private int place;
            private String id = "";
            private String name = "";
        }
    }
}
