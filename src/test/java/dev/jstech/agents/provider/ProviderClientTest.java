/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.jstech.agents.fake.FakeProvider;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.Role;
import dev.jstech.agents.talk.ToolSpec;
import java.io.UncheckedIOException;
import java.net.SocketException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProviderClientTest {

    private static final String KEY = "sk-the-players-own";
    private static final ToolSpec LIST = new ToolSpec("list_files", "Lists a folder.",
            "{\"type\":\"object\",\"properties\":{\"path\":{\"type\":\"string\"}}}");

    private FakeProvider fake;
    private ProviderClient client;

    @BeforeEach
    void open() {
        fake = new FakeProvider();
        client = new ProviderClient(new ProviderClient.Patience(Duration.ofSeconds(2), Duration.ofSeconds(5),
                Duration.ofMillis(400), Duration.ofSeconds(20), Duration.ofMillis(5), 3));
    }

    @AfterEach
    void close() {
        fake.close();
    }

    @Test
    void ask_streamsWhatTheProviderSaysInBothForms() {
        for (final WireFormat format : WireFormat.values()) {
            fake.says("Here is a Sales page.");

            final Heard heard = ask(format, said("hello"));

            assertEquals("Here is a Sales page.", heard.answer().message().words());
            assertEquals("Here is a Sales page.", heard.words.toString());
            assertTrue(heard.pieces > 1, "the words came as they were written");
            assertEquals(Answer.End.DONE, heard.answer().end());
            assertEquals(125L, heard.answer().read());
            assertEquals(15L, heard.answer().written());
        }
    }

    @Test
    void ask_sendsTheKeyWhereEachFormWantsIt() {
        fake.says("a").says("b");

        ask(WireFormat.ANTHROPIC, said("hello"));
        assertEquals(KEY, fake.last().header("x-api-key"));
        assertEquals("/v1/messages", fake.last().path());
        ask(WireFormat.OPENAI, said("hello"));
        assertEquals("Bearer " + KEY, fake.last().header("Authorization"));
        assertEquals("/v1/chat/completions", fake.last().path());
        assertFalse(fake.last().body().toString().contains(KEY));
    }

    @Test
    void ask_saysHowHardToTryAsEachFormHasIt() {
        fake.says("a").says("b");

        ask(WireFormat.ANTHROPIC, said("hello"));
        assertEquals("high", fake.last().body().getAsJsonObject("output_config").get("effort").getAsString());
        ask(WireFormat.OPENAI, said("hello").trying(Effort.LOW));
        assertEquals("low", fake.last().body().get("reasoning_effort").getAsString());
    }

    @Test
    void ask_stepsTheEffortDownForAProviderThatKnowsLessOfIt() {
        final String no = "{\"error\":{\"type\":\"invalid_request_error\","
                + "\"message\":\"reasoning_effort: unsupported\"}}";
        final Question hard = new Question("who", List.of(Message.said("hello")), List.of(), 1_000, Effort.MAX);
        fake.fails(400, no).fails(400, no).says("At last.").says("At once.");

        assertEquals("At last.", ask(WireFormat.OPENAI, hard).answer().message().words());
        assertEquals(List.of("max", "xhigh", "high"), fake.asked().stream().map(each -> each.body()
                .get("reasoning_effort").getAsString()).toList());
        assertEquals("At once.", ask(WireFormat.OPENAI, hard).answer().message().words());
        assertEquals("high", fake.last().body().get("reasoning_effort").getAsString(), "and it is not forgotten");
    }

    @Test
    void ask_asksForLessWhereAnAnswerIsTooLong() {
        fake.fails(400, "{\"type\":\"error\",\"error\":{\"type\":\"invalid_request_error\",\"message\":"
                + "\"max_tokens: 16384 > 8192\"}}").says("Shorter.");

        final Heard heard = ask(WireFormat.ANTHROPIC, new Question("who", List.of(Message.said("hello")), List.of(),
                16_384, Effort.HIGH));

        assertEquals("Shorter.", heard.answer().message().words());
        assertEquals(8_192, fake.last().body().get("max_tokens").getAsInt());
        assertEquals("high", fake.last().body().getAsJsonObject("output_config").get("effort").getAsString());
    }

    @Test
    void ask_readsTheActionsAnAgentAsksFor() {
        for (final WireFormat format : WireFormat.values()) {
            fake.asks("Let me look.", new FakeProvider.Act("list_files", "{\"path\":\"/home/player\"}"),
                    new FakeProvider.Act("list_files", ""));

            final Answer answer = ask(format, said("what is here?")).answer();

            assertEquals(Answer.End.ACTS, answer.end());
            assertEquals(2, answer.message().asks().size());
            assertEquals("{\"path\":\"/home/player\"}", answer.message().asks().getFirst().input());
            assertEquals("{}", answer.message().asks().get(1).input());
        }
    }

    @Test
    void ask_givesBackWhatTheModelThoughtExactlyAsItCame() {
        fake.thinksAndSays("hmm", "Let me look.", new FakeProvider.Act("list_files", "{}")).says("Two files.");
        final Answer first = ask(WireFormat.ANTHROPIC, said("look")).answer();
        final Piece.Asks asks = first.message().asks().getFirst();

        ask(WireFormat.ANTHROPIC, new Question("who", List.of(Message.said("look"), first.message(),
                new Message(Role.PLAYER, List.of(new Piece.Came(asks.id(), "a.txt", false)))), List.of(LIST), 100,
                Effort.HIGH));

        final JsonArray messages = fake.last().body().getAsJsonArray("messages");
        final JsonObject thought = messages.get(1).getAsJsonObject().getAsJsonArray("content").get(0)
                .getAsJsonObject();
        assertEquals("{\"type\":\"thinking\",\"thinking\":\"hmm\",\"signature\":\"signed\"}", thought.toString());
        final JsonObject came = messages.get(2).getAsJsonObject().getAsJsonArray("content").get(0).getAsJsonObject();
        assertEquals("tool_result", came.get("type").getAsString());
        assertEquals(asks.id(), came.get("tool_use_id").getAsString());
    }

    @Test
    void ask_writesWhatCameOfAnActionAsAToolsMessageInOpenAisForm() {
        fake.thinksAndSays("hmm", "", new FakeProvider.Act("list_files", "{}")).says("Two files.");
        final Answer first = ask(WireFormat.OPENAI, said("look")).answer();

        ask(WireFormat.OPENAI, new Question("who", List.of(Message.said("look"), first.message(),
                new Message(Role.PLAYER, List.of(new Piece.Came(first.message().asks().getFirst().id(),
                        "no such folder", true)))), List.of(LIST),
                100, Effort.HIGH));

        final JsonArray messages = fake.last().body().getAsJsonArray("messages");
        assertEquals("system", messages.get(0).getAsJsonObject().get("role").getAsString());
        assertEquals("hmm", messages.get(2).getAsJsonObject().get("reasoning_content").getAsString());
        assertTrue(messages.get(2).getAsJsonObject().get("content").isJsonNull());
        assertEquals("tool", messages.get(3).getAsJsonObject().get("role").getAsString());
        assertEquals("Failed: no such folder", messages.get(3).getAsJsonObject().get("content").getAsString());
        assertEquals("hello", fake.asked().getFirst().body().getAsJsonArray("messages").get(1).getAsJsonObject()
                .get("content").getAsString().replace("look", "hello"));
    }

    @Test
    void ask_triesAgainWhenTheProviderIsBusyForAMoment() {
        fake.fails(529, "{\"error\":{\"type\":\"overloaded_error\",\"message\":\"Overloaded\"}}").says("Now I can.");

        assertEquals("Now I can.", ask(WireFormat.ANTHROPIC, said("hello")).answer().message().words());
        assertEquals(2, fake.asked().size());
    }

    @Test
    void ask_doesNotTryAgainWithAKeyThatWasRefused() {
        fake.fails(401, "{\"error\":{\"message\":\"bad key " + KEY + "\"}}").says("never");

        final Failure failure = ask(WireFormat.OPENAI, said("hello")).failure();

        assertEquals(Failure.Kind.KEY_REFUSED, failure.kind());
        assertFalse(failure.detail().contains(KEY));
        assertEquals(1, fake.asked().size());
    }

    @Test
    void ask_doesNotAnswerTwiceWhenTheLineBreaksMidway() {
        fake.breaksAfter("Here is a Sa").says("Here is a Sales page.");

        final Heard heard = ask(WireFormat.ANTHROPIC, said("hello"));

        assertEquals(Failure.Kind.UNREACHABLE, heard.failure().kind());
        assertEquals("Here is a Sa", heard.words.toString());
    }

    @Test
    void ask_givesUpOnAProviderThatGoesSilent() {
        fake.saysSlowly("one two three four", 2_000L);

        assertEquals(Failure.Kind.TOO_SLOW, ask(WireFormat.OPENAI, said("hello")).failure().kind());
    }

    @Test
    void ask_saysNobodyIsThereWhenNobodyIs() {
        final Provider provider = new Provider(WireFormat.OPENAI, fake.url(), "", "m", "");
        fake.close();
        final Heard heard = new Heard();

        client.ask(provider, said("hello"), heard);

        assertEquals(Failure.Kind.UNREACHABLE, heard.failure().kind());
    }

    @Test
    void ask_stopsReadingAnAnswerFarPastWhatItMayTake() {
        fake.says("x".repeat(4_000));

        final Answer answer = ask(WireFormat.OPENAI, new Question("who", List.of(Message.said("hi")), List.of(), 100,
                Effort.HIGH))
                .answer();

        assertEquals(Answer.End.CUT, answer.end());
        assertTrue(answer.message().words().length() < 1_000);
    }

    @Test
    void stop_endsAnAnswerBeingWritten() throws InterruptedException {
        fake.saysSlowly("one two three four five six", 100L);
        final Heard heard = new Heard();

        final ProviderClient.Call call = client.ask(provider(WireFormat.ANTHROPIC), said("hello"), heard);
        for (int i = 0; i < 200 && heard.words.isEmpty(); i++) {
            Thread.sleep(10L);
        }
        call.stop();

        assertEquals(Failure.Kind.STOPPED, heard.failure().kind());
    }

    @Test
    void picture_isThePictureTheProviderMade() throws Exception {
        fake.draws(new byte[] {5, 6, 7});
        final CompletableFuture<byte[]> made = new CompletableFuture<>();

        client.picture(new Provider(WireFormat.OPENAI, fake.url(), KEY, "m", "painter"), "a base at sunset", true,
                made::complete, failure -> made.completeExceptionally(new AssertionError(failure.kind())));

        assertArrayEquals(new byte[] {5, 6, 7}, made.get(5L, TimeUnit.SECONDS));
        assertEquals("painter", fake.last().body().get("model").getAsString());
        assertEquals("/v1/images/generations", fake.last().path());
    }

    @Test
    void ask_findsLocalhostAtEitherOfItsAddresses() {
        fake.says("here");
        assertEquals("here", ask(new Provider(WireFormat.OPENAI, fake.localUrl(), "", "a-real-model", ""),
                said("hello")).answer().message().words());
        try (FakeProvider newer = new FakeProvider("::1")) {
            newer.says("here too");
            assertEquals("here too", ask(new Provider(WireFormat.OPENAI, newer.localUrl(), "", "a-real-model", ""),
                    said("hello")).answer().message().words());
        } catch (final UncheckedIOException noSuchAddress) {
            // A machine with no IPv6 has the one address alone.
            assertTrue(noSuchAddress.getCause() instanceof SocketException, noSuchAddress.toString());
        }
    }

    private Heard ask(final WireFormat format, final Question question) {
        return ask(provider(format), question);
    }

    private Heard ask(final Provider provider, final Question question) {
        final Heard heard = new Heard();
        client.ask(provider, question, heard);
        heard.over.orTimeout(10L, TimeUnit.SECONDS).join();
        return heard;
    }

    private Provider provider(final WireFormat format) {
        return new Provider(format, fake.url(), KEY, "a-real-model", "");
    }

    private static Question said(final String words) {
        return new Question("who", List.of(Message.said(words)), List.of(LIST), 1_000, Effort.HIGH);
    }

    /** What was heard of an answer. */
    private static final class Heard implements IAnswerListener {

        private final CompletableFuture<Object> over = new CompletableFuture<>();
        private final StringBuffer words = new StringBuffer();
        private volatile int pieces;

        @Override
        public void words(final String more) {
            words.append(more);
            pieces++;
        }

        @Override
        public void done(final Answer answer) {
            over.complete(answer);
        }

        @Override
        public void failed(final Failure failure) {
            over.complete(failure);
        }

        Answer answer() {
            return (Answer) over.orTimeout(10L, TimeUnit.SECONDS).join();
        }

        Failure failure() {
            return (Failure) over.orTimeout(10L, TimeUnit.SECONDS).join();
        }
    }
}
