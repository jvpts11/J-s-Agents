/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.gametest;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.book.ProviderBook;
import dev.jstech.agents.fake.FakeProvider;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.net.At;
import dev.jstech.agents.net.RelayOver;
import dev.jstech.agents.net.RelayPart;
import dev.jstech.agents.net.RelayWords;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.TakeTurn;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.WireFormat;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.TalkJson;
import dev.jstech.agents.yard.AgentsYard;
import dev.jstech.agents.yard.Listener;
import dev.jstech.agents.yard.YardSetup;
import dev.jstech.testkit.gametest.ScenarioBuilder;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Questions a server asks with its own keys for the players who have none: answered through it, counted, and the key
 * told to nobody. Each is a batch of its own, since a server has one book of providers.
 */
@GameTestHolder(JsAgents.MODID)
@PrefixGameTestTemplate(false)
public final class RelayGameTests {

    private static final int LONG = 2_400;
    private static final long A_MOMENT = 5L;
    private static final AgentModel ODE = AgentModels.of("ode").orElseThrow();
    private static final String KEY = "sk-the-servers-own";
    private static final String ANSWER = "Forty-two chests, and the last one is locked.";

    private RelayGameTests() {
    }

    /** The answer comes through the server, words first, and nothing the player's game is told holds the key. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG, batch = "jsagents_relay_answers")
    public static void relay_answersWithTheServersKey(final GameTestHelper helper) {
        final FakeProvider fake = new FakeProvider().says(ANSWER);
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-relay");
        final UUID turn = UUID.randomUUID();
        provider(new Provider(WireFormat.ANTHROPIC, fake.url(), KEY, "real-model", ""));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> yard.load(ODE))
                .thenWaitUntil(() -> helper.assertTrue(yard.loaded(ODE) != null, "the model is loaded"))
                .thenExecute(() -> {
                    server().tellStanding(player.player(), yard.open());
                    final Standing standing = player.must(Standing.class);
                    helper.assertTrue(standing.served().getFirst().keyed() && standing.rules().questions()
                            == ProviderBook.QUESTIONS_AN_HOUR, "the server says it can answer: " + standing);
                    helper.assertTrue(standing.programs().contains("files") && standing.programs().size()
                            == yard.open().programs().size(), "and which programs are there: " + standing.programs());
                    ask(yard, player, turn, "How many chests are there?", 7);
                })
                .thenWaitUntil(() -> {
                    aMoment();
                    helper.assertTrue(player.last(RelayOver.class).isPresent(), "the answer is over");
                })
                .thenExecute(() -> {
                    final RelayOver over = player.must(RelayOver.class);
                    helper.assertTrue(over.ok() && TalkJson.question(over.text()).messages().getFirst().words()
                            .equals(ANSWER), "the whole answer comes last: " + over.how() + " " + over.text());
                    helper.assertTrue(player.all(RelayWords.class).stream().map(RelayWords::words)
                            .collect(Collectors.joining()).equals(ANSWER), "its words came before");
                    helper.assertTrue(fake.last().header("x-api-key").equals(KEY) && fake.last().body().toString()
                            .contains("How many chests are there?"), "the provider was asked with the server's key");
                    helper.assertTrue(!player.everything().toString().contains(KEY)
                            && !over.text().contains(KEY), "which nobody was told");
                    server().tellStanding(player.player(), yard.open());
                    helper.assertTrue(player.must(Standing.class).rules().questions()
                            == ProviderBook.QUESTIONS_AN_HOUR - 1, "and the question was counted");
                    over(player, fake);
                })
                .thenSucceed();
    }

    /** What a tool is given is seen as it is written, and apart from the agent's own words. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG, batch = "jsagents_relay_writes")
    public static void relay_showsAFileAsItIsWritten(final GameTestHelper helper) {
        final String input = "{\"path\":\"a.txt\",\"content\":\"one, two and three\"}";
        final FakeProvider fake = new FakeProvider().asks("I write it.", new FakeProvider.Act("write_file", input));
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-writes");
        provider(new Provider(WireFormat.OPENAI, fake.url(), KEY, "real-model", ""));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> yard.load(ODE))
                .thenWaitUntil(() -> helper.assertTrue(yard.loaded(ODE) != null, "the model is loaded"))
                .thenExecute(() -> ask(yard, player, UUID.randomUUID(), "Write it.", 1))
                .thenWaitUntil(() -> {
                    aMoment();
                    helper.assertTrue(player.last(RelayOver.class).isPresent(), "the answer is over");
                })
                .thenExecute(() -> {
                    final List<RelayWords> all = player.all(RelayWords.class);
                    helper.assertTrue(all.stream().filter(each -> each.tool().isEmpty()).map(RelayWords::words)
                            .collect(Collectors.joining()).equals("I write it."), "its words by themselves: " + all);
                    final List<RelayWords> file = all.stream().filter(each -> !each.tool().isEmpty()).toList();
                    helper.assertTrue(file.getFirst().words().isEmpty() && file.stream()
                            .allMatch(each -> each.tool().equals("write_file")) && file.stream().map(RelayWords::words)
                            .collect(Collectors.joining()).equals(input), "and the file as it grows: " + file);
                    over(player, fake);
                })
                .thenSucceed();
    }

    /** What goes wrong is told by its kind alone: a provider's own words may say whose account it is. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG, batch = "jsagents_relay_fails")
    public static void relay_tellsOnlyTheKindOfAFailure(final GameTestHelper helper) {
        final FakeProvider fake = new FakeProvider().fails(401,
                "{\"error\":{\"type\":\"authentication_error\",\"message\":\"the key of somebody@somewhere\"}}");
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-fails");
        final UUID turn = UUID.randomUUID();
        provider(new Provider(WireFormat.ANTHROPIC, fake.url(), KEY, "real-model", ""));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> yard.load(ODE))
                .thenWaitUntil(() -> helper.assertTrue(yard.loaded(ODE) != null, "the model is loaded"))
                .thenExecute(() -> {
                    // A turn nobody gave them asks nothing.
                    server().relay().part(player.player(), new RelayPart(turn, turn, true, new byte[] {1}));
                    failed(helper, player, Failure.Kind.LOST);
                    ask(yard, player, turn, "Hello?", 1);
                })
                .thenWaitUntil(() -> {
                    aMoment();
                    failed(helper, player, Failure.Kind.KEY_REFUSED);
                })
                .thenExecute(() -> {
                    helper.assertTrue(player.must(RelayOver.class).text().isEmpty(),
                            "with none of the provider's words");
                    provider(Provider.NONE);
                    ask(yard, player, UUID.randomUUID(), "Hello?", 1);
                    failed(helper, player, Failure.Kind.NO_PROVIDER);
                    over(player, fake);
                })
                .thenSucceed();
    }

    /** A server's owner says how many questions an hour, and has the file read again with a command. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG, batch = "jsagents_relay_limit")
    public static void relay_keepsToTheLimitOfItsFile(final GameTestHelper helper) {
        final FakeProvider fake = new FakeProvider().says("One.").says("Two.").says("Two and a half.");
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-limit");
        final UUID question = UUID.randomUUID();
        write("questions_an_hour = 2\n[brent.ode]\nformat = \"openai\"\nurl = \"" + fake.url()
                + "\"\nkey = \"" + KEY + "\"\nmodel = \"real-model\"\n");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> yard.load(ODE))
                .thenWaitUntil(() -> helper.assertTrue(yard.loaded(ODE) != null, "the model is loaded"))
                .thenExecute(() -> {
                    helper.getLevel().getServer().getCommands().performPrefixedCommand(helper.getLevel().getServer()
                            .createCommandSourceStack(), "jsagents reload");
                    helper.assertTrue(server().book().ready().equals(List.of(ODE.id())), "the file was read again: "
                            + server().book().ready());
                    ask(yard, player, UUID.randomUUID(), "One?", 1);
                })
                .thenWaitUntil(() -> answers(helper, player, 1))
                .thenExecute(() -> ask(yard, player, UUID.randomUUID(), question, "Two?", 1))
                .thenWaitUntil(() -> answers(helper, player, 2))
                // The same question's next step is no other question.
                .thenExecute(() -> ask(yard, player, UUID.randomUUID(), question, "And?", 1))
                .thenWaitUntil(() -> answers(helper, player, 3))
                .thenExecute(() -> {
                    ask(yard, player, UUID.randomUUID(), "Three?", 1);
                    failed(helper, player, Failure.Kind.OUT_OF_QUESTIONS);
                    helper.assertTrue(fake.asked().size() == 3 && fake.last().header("Authorization").equals(
                            "Bearer " + KEY), "and the provider was not asked it: " + fake.asked().size());
                    over(player, fake);
                })
                .thenSucceed();
    }

    /*
     * A server of tests ticks as fast as it can, and a provider answers in its own time: without this a whole test's
     * ticks are over before the first word is.
     */
    private static void aMoment() {
        try {
            Thread.sleep(A_MOMENT);
        } catch (final InterruptedException stopping) {
            Thread.currentThread().interrupt();
        }
    }

    private static AgentsServer server() {
        return AgentsServer.now().orElseThrow();
    }

    /* A server with that provider for the model, and nothing else that another test may have left. */
    private static void provider(final Provider provider) {
        write("");
        server().book().load();
        server().book().own(ODE, provider);
    }

    private static void ask(final AgentsYard yard, final Listener player, final UUID turn, final String words,
                            final int parts) {
        ask(yard, player, turn, UUID.randomUUID(), words, parts);
    }

    /* Takes a turn and sends the question over in that many parts, as the player's game does a long one. */
    private static void ask(final AgentsYard yard, final Listener player, final UUID turn, final UUID about,
                            final String words, final int parts) {
        server().turns().take(player.player(), yard.open(), new TakeTurn(At.of(yard.open()), turn, ODE.id(),
                about, words, 100L));
        final byte[] whole = TalkJson.write(new Question("You are a test.", List.of(Message.said(words)), List.of(),
                100, Effort.MEDIUM)).getBytes(StandardCharsets.UTF_8);
        for (int part = 0; part < parts; part++) {
            final int from = whole.length * part / parts;
            final int to = whole.length * (part + 1) / parts;
            server().relay().part(player.player(), new RelayPart(turn, about, part == parts - 1,
                    Arrays.copyOfRange(whole, from, to)));
        }
    }

    private static void answers(final GameTestHelper helper, final Listener player, final int many) {
        aMoment();
        helper.assertTrue(player.all(RelayOver.class).stream().filter(RelayOver::ok).count() == many,
                "answered " + many + " times: " + player.all(RelayOver.class).stream().map(RelayOver::how).toList());
        // Each answer over, the player's game lets go of its turn.
        server().kept(player.id(), List.of());
    }

    private static void failed(final GameTestHelper helper, final Listener player, final Failure.Kind kind) {
        final RelayOver over = player.last(RelayOver.class).orElse(null);
        helper.assertTrue(over != null && !over.ok() && over.how().equals(kind.name()), "it fails as " + kind
                + ", not " + (over == null ? "not at all" : over.how()));
    }

    private static void write(final String file) {
        final Path path = FMLPaths.CONFIGDIR.get().resolve(ProviderBook.Side.SERVER.file());
        try {
            Files.writeString(path, file, StandardCharsets.UTF_8);
        } catch (final IOException unwritten) {
            throw new UncheckedIOException(unwritten);
        }
    }

    /* The server is left with no provider, on its disk too, as the next test finds a fresh one. */
    private static void over(final Listener player, final FakeProvider fake) {
        write("");
        server().book().load();
        player.close();
        fake.close();
    }
}
