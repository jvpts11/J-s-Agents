/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.fake;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A provider for the tests, on this machine alone: it answers what it was told to, in whichever of the two forms it is
 * asked, and remembers what it was asked. It takes only what the real ones take: a question that breaks a rule both
 * forms share is refused as they refuse it, since what passes here and not there breaks a player's conversation for
 * good. No test ever reaches a real provider.
 */
public final class FakeProvider implements AutoCloseable {

    private final HttpServer server;
    private final Voice everybody = new Voice("");
    private final List<Voice> voices = new CopyOnWriteArrayList<>();
    private final List<Asked> asked = new CopyOnWriteArrayList<>();
    private final AtomicInteger ids = new AtomicInteger();
    private volatile byte[] picture = {};

    private static final String LOOPBACK = "127.0.0.1";
    private static final int CHUNK = 7;

    /** What it was asked: where, with which headers and what. */
    public record Asked(String path, Map<String, List<String>> headers, JsonObject body) {

        /** The first value of a header, or an empty text. */
        public String header(final String name) {
            return headers.entrySet().stream().filter(each -> each.getKey().equalsIgnoreCase(name)).findFirst()
                    .map(each -> each.getValue().getFirst()).orElse("");
        }
    }

    /** An action it asks for in a reply. */
    public record Act(String tool, String input) {
    }

    /** One reply it gives, in the order they were told to it. */
    private record Reply(String words, String thought, List<Act> acts, int status, String error, long pause,
                         boolean breaks, boolean cut) {
    }

    /** What it says to one of those who ask it, or to all of them. */
    public static final class Voice {

        private final String marker;
        private final ConcurrentLinkedDeque<Reply> replies = new ConcurrentLinkedDeque<>();

        private Voice(final String marker) {
            this.marker = marker;
        }

        /** Next it says these words. */
        public Voice says(final String words) {
            return asks(words);
        }

        /** Next it says these words and asks for these actions. */
        public Voice asks(final String words, final Act... acts) {
            replies.add(new Reply(words, "", List.of(acts), 200, "", 0L, false, false));
            return this;
        }
    }

    /** One where most of a player's own are: at the older of the machine's two addresses for itself. */
    public FakeProvider() {
        this(LOOPBACK);
    }

    /** @param at the address of this machine it listens at */
    public FakeProvider(final String at) {
        try {
            server = HttpServer.create(new InetSocketAddress(at, 0), 0);
        } catch (final IOException noPort) {
            throw new UncheckedIOException(noPort);
        }
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", this::answer);
        server.start();
    }

    /** Where it is, as a player would type it. */
    public String url() {
        return "http://" + LOOPBACK + ":" + server.getAddress().getPort();
    }

    /** The same, by the name a machine has for itself. */
    public String localUrl() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    /**
     * What it says to whoever is told {@code marker} of itself, apart from everybody else: agents that work at the same
     * time ask in no set order.
     */
    public Voice to(final String marker) {
        final Voice voice = new Voice(marker);
        voices.add(voice);
        return voice;
    }

    /** Next it says these words. */
    public FakeProvider says(final String words) {
        everybody.replies.add(new Reply(words, "", List.of(), 200, "", 0L, false, false));
        return this;
    }

    /** Next it thinks, and says these words. */
    public FakeProvider thinksAndSays(final String thought, final String words, final Act... acts) {
        everybody.replies.add(new Reply(words, thought, List.of(acts), 200, "", 0L, false, false));
        return this;
    }

    /** Next it says these words and asks for these actions. */
    public FakeProvider asks(final String words, final Act... acts) {
        everybody.replies.add(new Reply(words, "", List.of(acts), 200, "", 0L, false, false));
        return this;
    }

    /** Next it says these words, {@code millis} after each few letters. */
    public FakeProvider saysSlowly(final String words, final long millis) {
        everybody.replies.add(new Reply(words, "", List.of(), 200, "", millis, false, false));
        return this;
    }

    /** Next it says these words and asks for these actions, {@code millis} after each few letters of all of it. */
    public FakeProvider asksSlowly(final String words, final long millis, final Act... acts) {
        everybody.replies.add(new Reply(words, "", List.of(acts), 200, "", millis, false, false));
        return this;
    }

    /** Next it says these words, and stops there for having said as much as it says at once. */
    public FakeProvider cuts(final String words) {
        everybody.replies.add(new Reply(words, "", List.of(), 200, "", 0L, false, true));
        return this;
    }

    /** Next it begins with these words and closes the line on them. */
    public FakeProvider breaksAfter(final String words) {
        everybody.replies.add(new Reply(words, "", List.of(), 200, "", 0L, true, false));
        return this;
    }

    /** Next it answers with an error of that status, saying {@code body}. */
    public FakeProvider fails(final int status, final String body) {
        everybody.replies.add(new Reply("", "", List.of(), status, body, 0L, false, false));
        return this;
    }

    /** The picture it makes whenever it is asked for one. */
    public FakeProvider draws(final byte[] png) {
        picture = png.clone();
        return this;
    }

    /** Everything it was asked so far, in order. */
    public List<Asked> asked() {
        return List.copyOf(asked);
    }

    /** What it was asked last. */
    public Asked last() {
        return asked.getLast();
    }

    /** Forgets what it was asked and what it was told to answer. */
    public void clear() {
        everybody.replies.clear();
        voices.clear();
        asked.clear();
    }

    @Override
    public void close() {
        server.stop(0);
    }

    private void answer(final HttpExchange exchange) throws IOException {
        try (exchange) {
            final String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            final JsonObject question = JsonParser.parseString(body).getAsJsonObject();
            asked.add(new Asked(exchange.getRequestURI().getPath(), Map.copyOf(exchange.getRequestHeaders()),
                    question));
            if (exchange.getRequestURI().getPath().endsWith("/images/generations")) {
                whole(exchange, 200, "{\"data\":[{\"b64_json\":\"" + Base64.getEncoder().encodeToString(picture)
                        + "\"}]}");
                return;
            }
            final String broken = Rules.broken(question);
            if (!broken.isEmpty()) {
                whole(exchange, 400, "{\"error\":{\"type\":\"invalid_request_error\",\"message\":" + quoted(broken)
                        + "}}");
                return;
            }
            final Reply next = voices.stream().filter(voice -> told(body).contains(voice.marker)).findFirst()
                    .orElse(everybody).replies.poll();
            // Asked once more than it was told of: what costs a player money is never let pass unseen.
            final Reply reply = next == null ? new Reply("", "", List.of(), 418, "{\"error\":{\"message\":"
                    + "\"nobody told this test's provider what to answer\"}}", 0L, false, false) : next;
            if (reply.status() != 200) {
                whole(exchange, reply.status(), reply.error());
                return;
            }
            exchange.getResponseHeaders().add("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, 0L);
            final OutputStream out = exchange.getResponseBody();
            for (final String event : exchange.getRequestURI().getPath().endsWith("/messages") ? anthropic(reply)
                    : openAi(reply)) {
                out.write(event.getBytes(StandardCharsets.UTF_8));
                out.flush();
                if (reply.pause() > 0L) {
                    Thread.sleep(reply.pause());
                }
            }
        } catch (final InterruptedException closing) {
            Thread.currentThread().interrupt();
        }
    }

    /* What whoever asks is told of itself: a part of its own in the one form, the first message in the other. */
    private static String told(final String body) {
        final JsonObject in = JsonParser.parseString(body).getAsJsonObject();
        return in.has("system") ? in.getAsJsonArray("system").get(0).getAsJsonObject().get("text").getAsString()
                : in.getAsJsonArray("messages").get(0).getAsJsonObject().get("content").getAsString();
    }

    private static void whole(final HttpExchange exchange, final int status, final String body) throws IOException {
        final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private List<String> anthropic(final Reply reply) {
        final List<String> out = new ArrayList<>();
        out.add(named("message_start", "{\"type\":\"message_start\",\"message\":{\"role\":\"assistant\",\"content\":[],"
                + "\"usage\":{\"input_tokens\":25,\"cache_read_input_tokens\":100,\"output_tokens\":1}}}"));
        out.add(named("ping", "{\"type\": \"ping\"}"));
        int at = 0;
        if (!reply.thought().isEmpty()) {
            out.add(opened(at, "{\"type\":\"thinking\",\"thinking\":\"\",\"signature\":\"\"}"));
            out.add(grew(at, "{\"type\":\"thinking_delta\",\"thinking\":" + quoted(reply.thought()) + "}"));
            out.add(grew(at, "{\"type\":\"signature_delta\",\"signature\":\"signed\"}"));
            out.add(shut(at++));
        }
        if (!reply.words().isEmpty()) {
            out.add(opened(at, "{\"type\":\"text\",\"text\":\"\"}"));
            for (final String some : pieces(reply.words())) {
                out.add(grew(at, "{\"type\":\"text_delta\",\"text\":" + quoted(some) + "}"));
            }
            if (reply.breaks()) {
                return out;
            }
            out.add(shut(at++));
        }
        for (final Act act : reply.acts()) {
            out.add(opened(at, "{\"type\":\"tool_use\",\"id\":\"toolu_" + ids.incrementAndGet()
                    + "\",\"name\":" + quoted(act.tool())
                    + ",\"input\":{}}"));
            for (final String some : pieces(act.input())) {
                out.add(grew(at, "{\"type\":\"input_json_delta\",\"partial_json\":" + quoted(some) + "}"));
            }
            out.add(shut(at++));
        }
        out.add(named("message_delta", "{\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\""
                + (reply.cut() ? "max_tokens" : reply.acts().isEmpty() ? "end_turn" : "tool_use")
                + "\"},\"usage\":{\"output_tokens\":15}}"));
        out.add(named("message_stop", "{\"type\":\"message_stop\"}"));
        return out;
    }

    private List<String> openAi(final Reply reply) {
        final List<String> out = new ArrayList<>();
        if (!reply.thought().isEmpty()) {
            out.add(delta("{\"reasoning_content\":" + quoted(reply.thought()) + "}"));
        }
        for (final String some : pieces(reply.words())) {
            out.add(delta("{\"content\":" + quoted(some) + "}"));
        }
        if (reply.breaks()) {
            return out;
        }
        for (int i = 0; i < reply.acts().size(); i++) {
            final Act act = reply.acts().get(i);
            out.add(delta("{\"tool_calls\":[{\"index\":" + i + ",\"id\":\"call_" + ids.incrementAndGet()
                    + "\",\"type\":\"function\","
                    + "\"function\":{\"name\":" + quoted(act.tool()) + ",\"arguments\":\"\"}}]}"));
            for (final String some : pieces(act.input())) {
                out.add(delta("{\"tool_calls\":[{\"index\":" + i + ",\"function\":{\"arguments\":" + quoted(some)
                        + "}}]}"));
            }
        }
        out.add("data: {\"choices\":[{\"index\":0,\"delta\":{},\"finish_reason\":\""
                + (reply.cut() ? "length" : reply.acts().isEmpty() ? "stop" : "tool_calls") + "\"}]}\n\n");
        out.add("data: {\"choices\":[],\"usage\":{\"prompt_tokens\":125,\"completion_tokens\":15}}\n\n");
        out.add("data: [DONE]\n\n");
        return out;
    }

    private static List<String> pieces(final String words) {
        final List<String> out = new ArrayList<>();
        for (int at = 0; at < words.length(); at += CHUNK) {
            out.add(words.substring(at, Math.min(words.length(), at + CHUNK)));
        }
        return out;
    }

    private static String delta(final String delta) {
        final JsonObject choice = new JsonObject();
        choice.addProperty("index", 0);
        choice.add("delta", JsonParser.parseString(delta));
        final JsonArray choices = new JsonArray();
        choices.add(choice);
        final JsonObject out = new JsonObject();
        out.add("choices", choices);
        return "data: " + out + "\n\n";
    }

    private static String opened(final int at, final String block) {
        return named("content_block_start", "{\"type\":\"content_block_start\",\"index\":" + at
                + ",\"content_block\":" + block + "}");
    }

    private static String grew(final int at, final String delta) {
        return named("content_block_delta", "{\"type\":\"content_block_delta\",\"index\":" + at + ",\"delta\":" + delta
                + "}");
    }

    private static String shut(final int at) {
        return named("content_block_stop", "{\"type\":\"content_block_stop\",\"index\":" + at + "}");
    }

    private static String named(final String name, final String data) {
        return "event: " + name + "\ndata: " + data + "\n\n";
    }

    private static String quoted(final String words) {
        return new JsonPrimitive(words).toString();
    }
}
