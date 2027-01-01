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
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Nesting;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.TurnMarks;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

/**
 * Asks providers, each question on a virtual thread of its own, so nothing of the game ever waits for one. A provider
 * busy for a moment is asked again; one that says nothing for too long is given up on.
 *
 * <p>A key goes to the address its player typed and to nowhere else: a provider that points somewhere else is not
 * followed, and no key leaves this machine's own network where anybody on its way could read it.
 */
public final class ProviderClient {

    private final HttpClient encrypted;
    private final HttpClient plain;
    private final Patience patience;
    private final Taken taken = new Taken();
    /* What tells one provider's thoughts from another's, made anew each time the game runs so it says nothing else. */
    private final byte[] salt = new byte[SALT];

    private static final int SALT = 16;
    private static final int MAKER = 8;
    private static final String LOCALHOST = "localhost";
    private static final String OLDER = "127.0.0.1";
    private static final String NEWER = "[::1]";
    private static final int MOST_ERROR = 65_536;
    /* A picture of a megapixel or two, as text. */
    private static final int MOST_PICTURE = 32 * 1024 * 1024;
    private static final int LETTERS_PER_TOKEN = 4;
    private static final int BLOCK = 16_384;
    /* How often the same question is put another way before it is told as refused. */
    private static final int MOST_WAYS = 12;

    /**
     * How long a provider is waited for. A model may think for minutes before a word of it is seen, and one on a
     * player's own machine may be read from a disk first; the player stops what takes them too long.
     *
     * @param connect how long to reach it
     * @param begin   how long until it begins to answer
     * @param silent  how long it may say nothing once it began
     * @param longest how long one answer may take in all
     * @param again   how long before it is asked again the first time, four times that the second
     * @param tries   how many times it is asked in all
     */
    public record Patience(Duration connect, Duration begin, Duration silent, Duration longest, Duration again,
                           int tries) {

        /** What a player waits for. */
        public static final Patience USUAL = new Patience(Duration.ofSeconds(10), Duration.ofMinutes(10),
                Duration.ofMinutes(10), Duration.ofHours(1), Duration.ofSeconds(1), 3);
        /* A provider that asks for a longer pause than this is said to be busy instead. */
        private static final Duration LONGEST_PAUSE = Duration.ofSeconds(20);
    }

    public ProviderClient(final Patience patience) {
        this.patience = patience;
        this.encrypted = client(HttpClient.Version.HTTP_2, patience);
        // Unencrypted, HTTP/2 is asked for with an upgrade that many servers on a player's own machine choke on.
        this.plain = client(HttpClient.Version.HTTP_1_1, patience);
        new SecureRandom().nextBytes(salt);
    }

    /** Asks {@code provider}, whose answer goes to {@code to}; what comes back stops it. */
    public Call ask(final Provider provider, final Question question, final IAnswerListener to) {
        final Call call = new Call();
        final IAnswerListener safe = new Hiding(to, provider.key());
        call.start("asks", () -> {
            try {
                safe.done(tried(provider, own(provider, TurnMarks.broken(question)), safe, call));
            } catch (final ProviderException refused) {
                safe.failed(call.stopped() ? Failure.of(Failure.Kind.STOPPED) : refused.failure());
            } catch (final RuntimeException | StackOverflowError broken) {
                // Whoever waits is always told: an answer nobody ever hears of keeps an agent waiting for good.
                safe.failed(Failure.of(call.stopped() ? Failure.Kind.STOPPED : Failure.Kind.BROKEN));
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
            final byte[] made;
            try {
                made = drawn(provider, words, wide, call);
            } catch (final ProviderException refused) {
                failed.accept((call.stopped() ? Failure.of(Failure.Kind.STOPPED) : refused.failure())
                        .hiding(provider.key()));
                return;
            } catch (final RuntimeException | StackOverflowError broken) {
                failed.accept(Failure.of(call.stopped() ? Failure.Kind.STOPPED : Failure.Kind.BROKEN));
                return;
            }
            to.accept(made);
        });
        return call;
    }

    /** Whether that provider refused to look at a picture before: its model is told their names since, and no more. */
    public boolean isBlind(final Provider provider) {
        return taken.isBlind(provider);
    }

    /** Forgets what each provider was found to take: they were set anew. */
    public void forget() {
        taken.clear();
    }

    /** One question under way. */
    public static final class Call {

        private final AtomicBoolean stopped = new AtomicBoolean();
        private final AtomicLong heardAt = new AtomicLong(System.nanoTime());
        private final long begunAt = System.nanoTime();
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

        private Duration lasted() {
            return Duration.ofNanos(System.nanoTime() - begunAt);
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
            final Thread asking = thread;
            if (asking != null) {
                asking.interrupt();
            }
        }
    }

    /*
     * The question with nothing in it that another provider's model thought: signed for another key or address, it is
     * refused, and so is everything asked with it.
     */
    private Question own(final Provider provider, final Question question) {
        final String mine = maker(provider);
        return question.over(question.messages().stream().map(message -> new Message(message.role(),
                message.pieces().stream().filter(piece -> !(piece instanceof Piece.Thought thought)
                        || thought.maker().equals(mine)).toList(), message.aside())).toList());
    }

    private String maker(final Provider provider) {
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            digest.update((provider.format().id() + '\n' + provider.url() + '\n' + provider.model() + '\n'
                    + provider.key()).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest.digest(), 0, MAKER);
        } catch (final NoSuchAlgorithmException never) {
            throw new IllegalStateException(never);
        }
    }

    private Answer tried(final Provider provider, final Question question, final IAnswerListener to, final Call call)
            throws ProviderException {
        final Once once = new Once(to);
        Manners manners = taken.of(provider, question);
        int ways = 0;
        for (int turn = 1; ; turn++) {
            try {
                final Answer answer = answered(provider, question, manners, once, call);
                taken.answered(provider, question, manners);
                return made(answer, maker(provider));
            } catch (final Pausing refused) {
                if (!call.stopped() && !once.begun() && ways++ < MOST_WAYS) {
                    final Optional<Manners> other = manners.after(refused.refusal(), question, true);
                    if (other.isPresent()) {
                        // The same question in words it takes is not another try.
                        manners = other.get();
                        turn--;
                        continue;
                    }
                }
                final Duration pause = refused.pause(patience.again().multipliedBy(turn * turn));
                // Once anything of an answer has come, beginning another would be answering, and paying, twice.
                if (call.stopped() || once.begun() || turn >= patience.tries() || !refused.passes()
                        || pause.compareTo(Patience.LONGEST_PAUSE) > 0) {
                    throw new ProviderException(refused.refusal());
                }
                sleep(pause);
            }
        }
    }

    private static Answer made(final Answer answer, final String by) {
        final Message message = answer.message();
        return new Answer(new Message(message.role(), message.pieces().stream().map(piece ->
                piece instanceof Piece.Thought thought ? new Piece.Thought(thought.wire(), thought.json(), by)
                        : piece).toList(), message.aside()), answer.end(), answer.read(), answer.written());
    }

    private Answer answered(final Provider provider, final Question question, final Manners manners,
                            final Once to, final Call call) throws Pausing, ProviderException {
        final IWire wire = provider.format().wire();
        final Question so = manners.of(question);
        final HttpResponse<InputStream> response = sent(provider, wire.address(provider.url()),
                wire.body(so, provider.model(), manners), "text/event-stream", call);
        final IWire.IReading reading = wire.reading();
        final long most = (long) so.mostAnswer() * LETTERS_PER_TOKEN * 2;
        String instead = "";
        // How long it took to begin is no part of how long it may stay silent.
        call.heard();
        try (InputStream in = response.body(); Watch ignored = new Watch(call, patience)) {
            call.reading = in;
            instead = EventStream.read(in, call::heard, (name, data) -> reading.event(name, data, to)
                    && reading.letters() <= most);
        } catch (final ProviderException refused) {
            throw new Pausing(refused.refusal(), null, true);
        } catch (final JsonParseException | IllegalStateException | NullPointerException | ClassCastException
                       | UnsupportedOperationException | NumberFormatException garbled) {
            throw new ProviderException(Failure.of(Failure.Kind.BROKEN));
        } catch (final IOException broke) {
            // An answer that said it was over is one, however the line ended after it.
            if (!reading.over() || call.stopped()) {
                throw new Pausing(Refusal.of(slow(call) ? Failure.Kind.TOO_SLOW : Failure.Kind.UNREACHABLE), null,
                        true);
            }
        } finally {
            call.reading = null;
        }
        if (call.stopped()) {
            throw new ProviderException(Failure.of(Failure.Kind.STOPPED));
        }
        if (reading.letters() > most) {
            final Answer cut = reading.answer();
            return new Answer(cut.message().withoutAsking(), Answer.End.CUT, cut.read(), cut.written());
        }
        if (reading.over()) {
            return reading.answer();
        }
        if (to.begun()) {
            throw new Pausing(Refusal.of(Failure.Kind.UNREACHABLE), null, true);
        }
        return whole(wire, instead, to);
    }

    /* What a provider that was asked for a stream gave in its place: the answer whole, an error, or a page of its own. */
    private static Answer whole(final IWire wire, final String body, final IAnswerListener to)
            throws Pausing, ProviderException {
        final Optional<JsonObject> read = Nesting.object(body);
        final Optional<Answer> answer = read.flatMap(wire::whole);
        if (answer.isPresent()) {
            final String words = answer.get().message().words();
            if (!words.isEmpty()) {
                to.words(words);
            }
            return answer.get();
        }
        if (body.isBlank()) {
            throw new Pausing(Refusal.of(Failure.Kind.UNREACHABLE), null, true);
        }
        if (read.filter(in -> in.has("error")).isPresent()) {
            throw new Pausing(Failures.inStream(body), null, false);
        }
        throw new ProviderException(Failure.of(Failure.Kind.NO_MODEL));
    }

    /* Sends it and gives the response back once it is a good one, its body still to be read. */
    private HttpResponse<InputStream> sent(final Provider provider, final URI address, final String body,
                                           final String wants, final Call call) throws Pausing, ProviderException {
        if (!provider.key().isEmpty() && Endpoint.inTheClear(provider.url())) {
            throw new ProviderException(Failure.of(Failure.Kind.IN_THE_CLEAR));
        }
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
            final String said = new String(read(response.body(), MOST_ERROR, call), StandardCharsets.UTF_8);
            throw new Pausing(Failures.of(response.statusCode(), said), response.headers()
                    .firstValue("retry-after").orElse(null), response.headers().firstValue("x-should-retry")
                    .filter("false"::equals).isEmpty());
        } catch (final Pausing refused) {
            throw refused;
        } catch (final HttpTimeoutException slow) {
            throw new ProviderException(Failure.of(Failure.Kind.TOO_SLOW));
        } catch (final IOException none) {
            throw new Pausing(new Refusal(new Failure(Failure.Kind.UNREACHABLE, none.getMessage() == null
                    ? none.getClass().getSimpleName() : none.getMessage()), "", ""), null, true);
        } catch (final InterruptedException stopped) {
            throw new ProviderException(Failure.of(Failure.Kind.STOPPED));
        }
    }

    /* All of a body that is no stream, {@code most} bytes of it at most, given up on like one when it goes silent. */
    private byte[] read(final InputStream body, final int most, final Call call) throws IOException {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final byte[] some = new byte[BLOCK];
        call.heard();
        try (InputStream in = body; Watch ignored = new Watch(call, patience)) {
            call.reading = in;
            for (int read = in.read(some); read >= 0 && out.size() < most; read = in.read(some)) {
                call.heard();
                out.write(some, 0, Math.min(read, most - out.size()));
            }
        } catch (final IOException broke) {
            // An error whose page never ends is that error all the same.
            if (out.size() == 0 && slow(call)) {
                throw new HttpTimeoutException("silent");
            }
        } finally {
            call.reading = null;
        }
        return out.toByteArray();
    }

    private boolean slow(final Call call) {
        return call.silence().compareTo(patience.silent()) >= 0 || call.lasted().compareTo(patience.longest()) >= 0;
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
        try {
            told = new String(read(sent(provider, Endpoint.of(provider.url(), "images/generations", false),
                    body.toString(), "application/json", call).body(), MOST_PICTURE, call), StandardCharsets.UTF_8);
        } catch (final Pausing refused) {
            throw new ProviderException(refused.refusal());
        } catch (final ProviderException refused) {
            throw refused;
        } catch (final IOException broke) {
            throw new ProviderException(Failure.of(Failure.Kind.UNREACHABLE));
        }
        if (call.stopped()) {
            throw new ProviderException(Failure.of(Failure.Kind.STOPPED));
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
                       | IndexOutOfBoundsException | ClassCastException garbled) {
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

        private final transient Refusal refusal;
        @Nullable
        private final String after;
        private final boolean mayTry;

        Pausing(final Refusal refusal, @Nullable final String after, final boolean mayTry) {
            super(refusal.failure().kind().toString());
            this.refusal = refusal;
            this.after = after;
            this.mayTry = mayTry;
        }

        Refusal refusal() {
            return refusal;
        }

        boolean passes() {
            return mayTry && refusal.failure().kind().passing();
        }

        Duration pause(final Duration otherwise) {
            try {
                return after == null ? otherwise
                        : Duration.ofMillis(Math.max(0L, Math.round(Double.parseDouble(after) * 1_000.0)));
            } catch (final NumberFormatException aDate) {
                return otherwise;
            }
        }
    }

    /** Gives up on a call whose provider went silent, or talks for ever; closed once the answer is read. */
    private static final class Watch implements AutoCloseable {

        private final Thread watching;

        Watch(final Call call, final Patience patience) {
            this.watching = Thread.ofVirtual().name("J's Agents waits").start(() -> {
                try {
                    Duration left = left(call, patience);
                    while (left.isPositive()) {
                        Thread.sleep(Duration.ofMillis(Math.max(10L, left.toMillis())));
                        left = left(call, patience);
                    }
                    call.giveUp();
                } catch (final InterruptedException answered) {
                    // The answer is in: there is nothing left to wait for.
                }
            });
        }

        private static Duration left(final Call call, final Patience patience) {
            final Duration silent = patience.silent().minus(call.silence());
            final Duration whole = patience.longest().minus(call.lasted());
            return silent.compareTo(whole) < 0 ? silent : whole;
        }

        @Override
        public void close() {
            watching.interrupt();
        }
    }

    /** Remembers whether anything of the answer has come already. */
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
            begun = true;
            to.thinking();
        }

        @Override
        public void asking(final String tool) {
            begun = true;
            to.asking(tool);
        }

        @Override
        public void giving(final String more) {
            begun = true;
            to.giving(more);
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
        public void giving(final String more) {
            to.giving(more);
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
