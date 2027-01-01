/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.gametest;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.net.At;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.TakeTurn;
import dev.jstech.agents.net.TurnStands;
import dev.jstech.agents.net.TurnsKept;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.agents.server.Serving;
import dev.jstech.agents.yard.AgentsYard;
import dev.jstech.agents.yard.Campus;
import dev.jstech.agents.yard.Listener;
import dev.jstech.agents.yard.YardSetup;
import dev.jstech.computers.api.ai.ITokenLease;
import dev.jstech.computers.api.ai.LanguageModels;
import dev.jstech.computers.api.ai.LoadedLanguageModel;
import dev.jstech.computers.neural.ModelTalks;
import dev.jstech.computers.neural.NeuralState;
import dev.jstech.computers.wan.WanRight;
import dev.jstech.testkit.gametest.ScenarioBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Whose turn it is with the models of a network, and what a player's game is told of the computer it is at. */
@GameTestHolder(JsAgents.MODID)
@PrefixGameTestTemplate(false)
public final class TurnGameTests {

    private static final int LONG = 2_400;
    private static final AgentModel ODE = AgentModels.of("ode").orElseThrow();
    private static final AgentModel LEGEND = AgentModels.of("legend").orElseThrow();

    private TurnGameTests() {
    }

    /** An answer holds the machine's tokens; with none left the next ones wait in order, told how many are ahead. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void turns_goInTheOrderTheyWereAsked(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener first = new Listener(helper, "agents-first");
        final Listener second = new Listener(helper, "agents-second");
        final UUID ones = UUID.randomUUID();
        final UUID others = UUID.randomUUID();
        final List<ITokenLease> talks = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> yard.load(ODE))
                .thenWaitUntil(() -> helper.assertTrue(yard.loaded(ODE) != null, "the model is loaded"))
                .thenExecute(() -> {
                    for (int room = yard.loaded(ODE).roomFor(); room > 0; room--) {
                        talks.add(LanguageModels.hold(yard.loaded(ODE), "somebody else").orElseThrow());
                    }
                    takes(first, yard, ones, ODE.id());
                    takes(second, yard, others, ODE.id());
                    told(helper, first, ones, TurnStands.WAITS, 0);
                    told(helper, second, others, TurnStands.WAITS, 1);
                    helper.assertTrue(!server().turns().holds(first.id(), ones), "waiting is not holding");
                    talks.removeLast().release();
                })
                .thenWaitUntil(() -> told(helper, first, ones, TurnStands.GRANTED, 0))
                .thenExecute(() -> {
                    helper.assertTrue(server().turns().holds(first.id(), ones)
                            && !server().turns().holds(second.id(), ones), "a turn is its player's alone");
                    helper.assertTrue(server().turns().holding(first.id(), ones).equals(Optional.of(ODE)),
                            "and of its model");
                })
                .thenWaitUntil(() -> told(helper, second, others, TurnStands.WAITS, 0))
                // The first one's answer is over: its game no longer needs the turn.
                .thenExecute(() -> server().kept(first.id(), List.of()))
                .thenExecute(() -> told(helper, second, others, TurnStands.GRANTED, 0))
                .thenExecute(() -> {
                    second.close();
                    helper.assertTrue(server().turns().all().stream().noneMatch(others::equals),
                            "who leaves the world lets go of what they held");
                    helper.assertTrue(yard.loaded(ODE).roomFor() == 1, "and the machine has room again");
                    talks.forEach(ITokenLease::release);
                    first.close();
                })
                .thenSucceed();
    }

    /** With the model nowhere there is no turn, and one held is lost when the model goes. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void turns_goWithTheirModel(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-lost");
        final UUID none = UUID.randomUUID();
        final UUID turn = UUID.randomUUID();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> {
                    takes(player, yard, none, LEGEND.id());
                    told(helper, player, none, TurnStands.NOT_SERVED, 0);
                    takes(player, yard, none, "nobody");
                    told(helper, player, none, TurnStands.NOT_SERVED, 0);
                    yard.load(ODE);
                })
                .thenWaitUntil(() -> helper.assertTrue(yard.loaded(ODE) != null, "the model is loaded"))
                .thenExecute(() -> {
                    takes(player, yard, turn, ODE.id());
                    told(helper, player, turn, TurnStands.GRANTED, 0);
                    yard.unload(ODE);
                })
                .thenWaitUntil(() -> told(helper, player, turn, TurnStands.LOST, 0))
                .thenExecute(() -> {
                    helper.assertTrue(!server().turns().holds(player.id(), turn), "it holds nothing any more");
                    player.close();
                })
                .thenSucceed();
    }

    /** The machine that answers keeps the thread of a conversation, as long as it is by now, until it is over. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void turns_keepTheThreadOfTheirConversation(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-thread");
        final UUID turn = UUID.randomUUID();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> yard.load(ODE))
                .thenWaitUntil(() -> helper.assertTrue(yard.loaded(ODE) != null, "the model is loaded"))
                .thenExecute(() -> {
                    takes(player, yard, turn, ODE.id());
                    told(helper, player, turn, TurnStands.GRANTED, 0);
                    helper.assertTrue(thread(yard, turn).filter(talk -> talk.title().equals("A shop")
                            && talk.tokens() == 1_000L).isPresent(), "it takes its room: " + thread(yard, turn));
                    server().kept(player.id(), List.of(new TurnsKept.Turn(turn, 2_500L)));
                    helper.assertTrue(thread(yard, turn).filter(talk -> talk.tokens() == 2_500L).isPresent(),
                            "and more as it grows: " + thread(yard, turn));
                    server().kept(player.id(), List.of());
                    helper.assertTrue(thread(yard, turn).isPresent(), "an answer over, the talk is not");
                    server().turns().over(yard.open(), turn);
                    helper.assertTrue(thread(yard, turn).isEmpty(), "until it is forgotten");
                    player.close();
                })
                .thenSucceed();
    }

    /** A model as a chest holds it, with a window no desk has memory for, loads on one and remembers less there. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void model_foundInAChestLoadsOnADesk(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> yard.load(ODE, ODE.window()))
                .thenWaitUntil(() -> helper.assertTrue(yard.loaded(ODE) != null, "the model is loaded"))
                .thenExecute(() -> {
                    final long window = yard.loaded(ODE).window();
                    helper.assertTrue(window >= 4_096L && window < ODE.window(), "with a part of its window: "
                            + window);
                    helper.assertTrue(yard.loaded(ODE).roomFor() > 0, "and room to talk");
                    final LoadedLanguageModel here = yard.loaded(ODE);
                    helper.assertTrue(!Serving.tooSlow(List.of(here)), "it is fast enough for an answer");
                    helper.assertTrue(Serving.tooSlow(List.of(new LoadedLanguageModel(here.model(), here.computer(),
                            here.window(), here.model().tokens() - 1L, 0L))), "and one that never is says so");
                })
                .thenSucceed();
    }

    /** The player's game is told of the computer, its folders and the models its network has loaded. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void standing_saysWhatTheNetworkServes(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-stand");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> {
                    server().tellStanding(player.player(), yard.open());
                    final Standing before = player.must(Standing.class);
                    helper.assertTrue(before.networked() && before.served().isEmpty() && before.system()
                            .equals("Frames 12") && before.host().equals(yard.host()) && before.at().is(yard.open())
                            && before.commands().contains("dir") && !before.commands().contains("ls"),
                            "nothing is served yet, and its prompt says what it knows: "
                            + before);
                    helper.assertTrue(before.home().startsWith("C:/") && before.documents().startsWith(before.home())
                            && before.pictures().startsWith(before.home()), "with the person's folders: "
                            + before.folders());
                    yard.load(ODE);
                })
                .thenWaitUntil(() -> helper.assertTrue(yard.loaded(ODE) != null, "the model is loaded"))
                .thenExecute(() -> {
                    server().tellStanding(player.player(), yard.open());
                    final Standing.Served served = player.must(Standing.class).served().getFirst();
                    helper.assertTrue(served.model().equals(ODE.id()) && served.window() == AgentsYard.WINDOW
                            && served.room() > 0 && served.host().equals(yard.open().name()) && !served.keyed(),
                            "and then the model is: " + served);
                    player.close();
                })
                .thenSucceed();
    }

    /** A model of a federated network that lets this one call it answers here too, and it is said whose it is. */
    @GameTest(template = YardSetup.CAMPUS, timeoutTicks = LONG)
    public static void turns_areTakenOnAFederatedNetworkThatLetsThem(final GameTestHelper helper) {
        final Campus campus = Campus.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-far");
        final UUID before = UUID.randomUUID();
        final UUID turn = UUID.randomUUID();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(campus.stands(), "the two networks come up and federate"))
                .thenExecute(() -> campus.there().load(ODE))
                .thenWaitUntil(() -> helper.assertTrue(campus.there().loaded(ODE) != null, "the model is loaded there"))
                .thenExecute(() -> {
                    takes(player, campus.here(), before, ODE.id());
                    told(helper, player, before, TurnStands.NOT_SERVED, 0);
                    campus.lets(WanRight.CALL, true);
                })
                .thenWaitUntil(() -> {
                    server().tellStanding(player.player(), campus.here().open());
                    final List<Standing.Served> served = player.must(Standing.class).served();
                    helper.assertTrue(served.size() == 1 && served.getFirst().network()
                            .equals(campus.far().orElseThrow().name()) && served.getFirst().model().equals(ODE.id()),
                            "the model of the other network, by its name: " + served);
                })
                .thenExecute(() -> {
                    takes(player, campus.here(), turn, ODE.id());
                    told(helper, player, turn, TurnStands.GRANTED, 0);
                    player.close();
                })
                .thenSucceed();
    }

    private static void takes(final Listener player, final AgentsYard yard, final UUID turn, final String model) {
        server().turns().take(player.player(), yard.open(), new TakeTurn(At.of(yard.open()), turn, model, turn,
                "A shop", 1_000L));
    }

    private static Optional<ModelTalks.Talk> thread(final AgentsYard yard, final UUID talk) {
        return yard.open().node().flatMap(node -> NeuralState.of(yard.level().getServer()).talks().find(node, talk));
    }

    private static AgentsServer server() {
        return AgentsServer.now().orElseThrow();
    }

    private static void told(final GameTestHelper helper, final Listener player, final UUID turn, final int how,
                             final int before) {
        final List<TurnStands> all = player.all(TurnStands.class).stream().filter(each -> each.turn().equals(turn))
                .toList();
        helper.assertTrue(!all.isEmpty() && all.getLast().how() == how && all.getLast().before() == before,
                "told " + how + " with " + before + " ahead, not " + all);
    }
}
