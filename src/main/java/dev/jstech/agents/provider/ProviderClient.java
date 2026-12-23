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
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.jstech.agents.talk.Question;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Asks providers, each question on a virtual thread of its own, so nothing of the game ever waits for one. A provider
 * busy for a moment is asked again; one that says nothing for too long is given up on.
 *
 * <p>A key goes to the address its player typed and to nowhere else: a provider that points somewhere else is not
 * followed.
 */
public final class ProviderClient {

    private final HttpClient encrypted;
    private final HttpClient plain;
    private final Patience patience;
    private final Taken taken = new Taken();

    private static final String LOCALHOST = "localhost";
    private static final String OLDER = "127.0.0.1";
    private static final String NEWER = "[::1]";
    private static final int MOST_ERROR = 65_536;
    /* A picture of a megapixel or two, as text. */
    private static final int MOST_PICTURE = 32 * 1024 * 1024;
    private static final int LETTERS_PER_TOKEN = 4;

    /**
     * How long a provider is waited for.
     *
     * @param connect how long to reach it
     * @param begin   how long until it begins to answer, which a model thinking first takes its time to
     * @param silent  how long it may say nothing once it began
     * @param again   how long before it is asked again the first time, four times that the second
     * @param tries   how many times it is asked in all
     */
    public record Patience(Duration connect, Duration begin, Duration silent, Duration again, int tries) {

        /** What a player waits for. */
        public static final Patience USUAL = new Patience(Duration.ofSeconds(10), Duration.ofSeconds(120),
                Duration.ofSeconds(90), Duration.ofSeconds(1), 3);
        /* A provider that asks for a longer pause than this is said to be busy instead. */
        private static final Duration LONGEST_PAUSE = Duration.ofSeconds(20);
    }

    public ProviderClient(final Patience patience) {
        this.patience = patience;
        this.encrypted = client(HttpClient.Version.HTTP_2, patience);
        // Unencrypted, HTTP/2 is asked for with an upgrade that many servers on a player's own machine choke on.
        this.plain = client(HttpClient.Version.HTTP_1_1, patience);
    }

    /** Asks {@code provider}, whose answer goes to {@code to}; what comes back stops it. */
    public Call ask(final Provider provider, final Question question, final IAnswerListener to) {
        final Call call = new Call();
        final IAnswerListener safe = new Hiding(to, provider.key());
        call.start("asks", () -> {
            try {
                safe.done(tried(provider, question, safe, call));
            } catch (final ProviderException refused) {
                safe.failed(call.stopped() ? Failure.of(Failure.Kind.STOPPED) : refused.failure());
            }
        });
        return call;
    }

    /**
     * Asks {@code provider}'s model of pictures for one, as a PNG or whatever image it makes, for {@code to}; what
     * comes back stops it. {@code failed} is told instead when there is none.
     */
    public Call picture(final Provider provider, final String words, final boolean wide, final Consumer<byte[]> to,
                        final Consumer<Failure> failed) {
        final Call call = new Call();
        call.start("draws", () -> {
            try {
                to.accept(drawn(provider, words, wide, call));
            } catch (final ProviderException refused) {
                failed.accept((call.stopped() ? Failure.of(Failure.Kind.STOPPED) : refused.failure())
                        .hiding(provider.key()));
            }
        });
        return call;
    }

    /** One question under way. */
    public static final class Call {

        private final AtomicBoolean stopped = new AtomicBoolean();
        private final AtomicLong heardAt = new AtomicLong(System.nanoTime());
        private volatile Thread thread;
        private volatile InputStream reading;

        private Call() {
        }

        /** Stops it; whoever listens is told it was stopped. Nothing happens to one that is over. */
        public void stop() {
            stopped.set(true);
            giveUp();
        }

        public boolean stopped() {
            return stopped.get();
        }

        private void start(final String does, final Runnable work) {
            thread = Thread.ofVirtual().name("J's Agents " + does).start(work);
        }

        private void heard() {
            heardAt.set(System.nanoTime());
        }

        private Duration silence() {
            return Duration.ofNanos(System.nanoTime() - heardAt.get());
        }

        /* A read under way is woken by closing what it reads; a wait, by the interrupt. */
        private void giveUp() {
            final InputStream open = reading;
            if (open != null) {
                try {
                    open.close();
                } catch (final IOException alreadyClosed) {
                    // Nothing is left to close.
                }
            }
            final Thread working = thread;
            if (working != null) {
                working.interrupt();
            }
        }
    }

    private Answer tried(final Provider provider, final Question question, final IAnswerListener to, final Call call)
            throws ProviderException {
        final Once once = new Once(to);
        for (int turn = 1; ; turn++) {
            try {
                return answered(provider, question, once, call);
            } catch (final Pausing refused) {
                if (!call.stopped() && !once.begun() && taken.learns(provider, question, refused.failure())) {
                    // The same question in words it takes is not another try.
                    turn--;
                    continue;
                }
                final Duration pause = refused.pause(patience.again().multipliedBy(turn * turn));
                // Once the player has read some of an answer, beginning another would be answering twice.
                if (call.stopped() || once.begun() || turn >= patience.tries() || !refused.passes()
                        || pause.compareTo(Patience.LONGEST_PAUSE) > 0) {
                    throw new ProviderException(refused.failure());
                }
                sleep(pause);
            }
        }
    }

    private Answer answered(final Provider provider, final Question question, final IAnswerListener to,
                            final Call call) throws Pausing, ProviderException {
        final IWire wire = provider.format().wire();
        final HttpResponse<InputStream> response = sent(provider, wire.address(provider.url()),
                wire.body(question.within(taken.answer(provider, question.mostAnswer())), provider.model(),
                        taken.effort(provider, question.effort())), "text/event-stream", call);
        final IWire.IReading reading = wire.reading();
        final long most = (long) question.mostAnswer() * LETTERS_PER_TOKEN * 2;
        final Counting counting = new Counting(to);
        try (InputStream in = response.body(); Watch ignored = new Watch(call, patience.silent())) {
            call.reading = in;
            EventStream.read(in, call::heard, (name, data) -> {
                reading.event(name, data, counting);
                return counting.letters <= most;
            });
        } catch (final ProviderException refused) {
            throw new Pausing(refused.failure(), null, true);
        } catch (final JsonParseException | IllegalStateException | NullPointerException garbled) {
            throw new ProviderException(Failure.of(Failure.Kind.BROKEN));
        } catch (final IOException broke) {
            throw new Pausing(Failure.of(call.silence().compareTo(patience.silent()) >= 0 ? Failure.Kind.TOO_SLOW
                    : Failure.Kind.UNREACHABLE), null, true);
        } finally {
            call.reading = null;
        }
        if (call.stopped()) {
            throw new ProviderException(Failure.of(Failure.Kind.STOPPED));
        }
        if (counting.letters > most) {
            final Answer cut = reading.answer();
            return new Answer(cut.message().withoutAsking(), Answer.End.CUT, cut.read(), cut.written());
        }
        if (!reading.over()) {
            throw new Pausing(Failure.of(Failure.Kind.UNREACHABLE), null, true);
        }
        return reading.answer();
    }

    /* Sends it and gives the response back once it is a good one, its body still to be read. */
    private HttpResponse<InputStream> sent(final Provider provider, final URI address, final String body,
                                           final String wants, final Call call) throws Pausing, ProviderException {
        final HttpRequest.Builder request = HttpRequest.newBuilder(address).timeout(patience.begin())
                .header("Content-Type", "application/json").header("Accept", wants)
                .header("User-Agent", "Minecraft mod")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        for (final Map.Entry<String, String> header : provider.format().wire().headers(provider.key()).entrySet()) {
            header(request, header);
        }
        call.heard();
        try {
            final HttpResponse<InputStream> response = reached(address, request);
            if (response.statusCode() / 100 == 2) {
                return response;
            }
            try (InputStream in = response.body()) {
                final String said = new String(in.readNBytes(MOST_ERROR), StandardCharsets.UTF_8);
                throw new Pausing(Failures.of(response.statusCode(), said), response.headers()
                        .firstValue("retry-after").orElse(null), !response.headers().firstValue("x-should-retry")
                        .filter("false"::equals).isPresent());
            }
        } catch (final Pausing refused) {
            throw refused;
        } catch (final HttpTimeoutException slow) {
            throw new ProviderException(Failure.of(Failure.Kind.TOO_SLOW));
        } catch (final IOException none) {
            throw new Pausing(new Failure(Failure.Kind.UNREACHABLE, none.getMessage() == null
                    ? none.getClass().getSimpleName() : none.getMessage()), null, true);
        } catch (final InterruptedException stopped) {
            throw new ProviderException(Failure.of(Failure.Kind.STOPPED));
        }
    }

    /*
     * The game asks for the newer of a name's two addresses first, and most of what a player runs on their own machine
     * listens at the older one alone: there "localhost" is looked for at both.
     */
    private HttpResponse<InputStream> reached(final URI address, final HttpRequest.Builder request)
            throws IOException, InterruptedException {
        final HttpClient client = clientOf(address);
        if (client == plain && LOCALHOST.equalsIgnoreCase(address.getHost())) {
            try {
                return client.send(request.uri(local(address, OLDER)).build(),
                        HttpResponse.BodyHandlers.ofInputStream());
            } catch (final ConnectException notThere) {
                request.uri(local(address, NEWER));
            }
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofInputStream());
    }

    private static URI local(final URI address, final String at) {
        return URI.create(address.toString().replaceFirst("(?i)" + LOCALHOST, at));
    }

    /* A key with a line break in it, pasted so, is no header; it is refused as the key it is not. */
    private static void header(final HttpRequest.Builder request, final Map.Entry<String, String> header)
            throws ProviderException {
        try {
            request.header(header.getKey(), header.getValue());
        } catch (final IllegalArgumentException noHeader) {
            throw new ProviderException(Failure.of(Failure.Kind.KEY_REFUSED));
        }
    }

    private byte[] drawn(final Provider provider, final String words, final boolean wide, final Call call)
            throws ProviderException {
        final JsonObject body = new JsonObject();
        body.addProperty("model", provider.pictureModel());
        body.addProperty("prompt", words);
        body.addProperty("n", 1);
        body.addProperty("size", wide ? "1536x1024" : "1024x1024");
        final String told;
        try (InputStream in = sent(provider, Endpoint.of(provider.url(), "images/generations", false), body.toString(),
                "application/json", call).body()) {
            told = new String(in.readNBytes(MOST_PICTURE), StandardCharsets.UTF_8);
        } catch (final Pausing refused) {
            throw new ProviderException(refused.failure());
        } catch (final ProviderException refused) {
            throw refused;
        } catch (final IOException broke) {
            throw new ProviderException(Failure.of(Failure.Kind.UNREACHABLE));
        }
        try {
            final JsonArray data = JsonParser.parseString(told).getAsJsonObject().getAsJsonArray("data");
            final JsonElement picture = data.get(0).getAsJsonObject().get("b64_json");
            // One that answers with an address of the picture instead is not followed there.
            if (picture == null || picture.isJsonNull()) {
                throw new ProviderException(new Failure(Failure.Kind.REFUSED, "the picture came as a link"));
            }
            return Base64.getDecoder().decode(picture.getAsString());
        } catch (final JsonParseException | IllegalStateException | IllegalArgumentException | NullPointerException
                       | IndexOutOfBoundsException garbled) {
            throw new ProviderException(Failure.of(Failure.Kind.BROKEN));
        }
    }

    private HttpClient clientOf(final URI address) {
        return "https".equalsIgnoreCase(address.getScheme()) ? encrypted : plain;
    }

    private static HttpClient client(final HttpClient.Version version, final Patience patience) {
        return HttpClient.newBuilder().version(version).connectTimeout(patience.connect())
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    private static void sleep(final Duration pause) throws ProviderException {
        try {
            Thread.sleep(pause);
        } catch (final InterruptedException stopped) {
            throw new ProviderException(Failure.of(Failure.Kind.STOPPED));
        }
    }

    /** A provider that did not answer this time, and what it says of trying again. */
    private static final class Pausing extends IOException {

        private final transient Failure failure;
        private final String after;
        private final boolean mayTry;

        Pausing(final Failure failure, final String after, final boolean mayTry) {
            super(failure.kind().toString());
            this.failure = failure;
            this.after = after;
            this.mayTry = mayTry;
        }

        Failure failure() {
            return failure;
        }

        boolean passes() {
            return mayTry && failure.kind().passing();
        }

        Duration pause(final Duration otherwise) {
            try {
                return after == null ? otherwise : Duration.ofMillis(Math.round(Double.parseDouble(after) * 1_000.0));
            } catch (final NumberFormatException aDate) {
                return otherwise;
            }
        }
    }

    /** Gives up on a call whose provider went silent; closed once the answer is read. */
    private static final class Watch implements AutoCloseable {

        private final Thread watching;

        Watch(final Call call, final Duration most) {
            this.watching = Thread.ofVirtual().name("J's Agents waits").start(() -> {
                try {
                    while (call.silence().compareTo(most) < 0) {
                        Thread.sleep(Duration.ofMillis(Math.max(10L, most.minus(call.silence()).toMillis())));
                    }
                    call.giveUp();
                } catch (final InterruptedException answered) {
                    // The answer is in: there is nothing left to wait for.
                }
            });
        }

        @Override
        public void close() {
            watching.interrupt();
        }
    }

    /** Remembers whether anything of the answer was passed on already. */
    private static final class Once implements IAnswerListener {

        private final IAnswerListener to;
        private boolean begun;

        Once(final IAnswerListener to) {
            this.to = to;
        }

        boolean begun() {
            return begun;
        }

        @Override
        public void words(final String more) {
            begun = true;
            to.words(more);
        }

        @Override
        public void thinking() {
            to.thinking();
        }

        @Override
        public void asking(final String tool) {
            to.asking(tool);
        }

        @Override
        public void done(final Answer answer) {
            to.done(answer);
        }

        @Override
        public void failed(final Failure failure) {
            to.failed(failure);
        }
    }

    /** Counts what an answer has written so far. */
    private static final class Counting implements IAnswerListener {

        private final IAnswerListener to;
        private long letters;

        Counting(final IAnswerListener to) {
            this.to = to;
        }

        @Override
        public void words(final String more) {
            letters += more.length();
            to.words(more);
        }

        @Override
        public void thinking() {
            to.thinking();
        }

        @Override
        public void asking(final String tool) {
            to.asking(tool);
        }

        @Override
        public void done(final Answer answer) {
            to.done(answer);
        }

        @Override
        public void failed(final Failure failure) {
            to.failed(failure);
        }
    }

    /** Passes everything on with the key taken out of whatever the provider says went wrong. */
    private record Hiding(IAnswerListener to, String key) implements IAnswerListener {

        @Override
        public void words(final String more) {
            to.words(more);
        }

        @Override
        public void thinking() {
            to.thinking();
        }

        @Override
        public void asking(final String tool) {
            to.asking(tool);
        }

        @Override
        public void done(final Answer answer) {
            to.done(answer);
        }

        @Override
        public void failed(final Failure failure) {
            to.failed(failure.hiding(key));
        }
    }
}
