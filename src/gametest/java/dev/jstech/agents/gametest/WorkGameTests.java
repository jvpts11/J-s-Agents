/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.gametest;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.net.AskStanding;
import dev.jstech.agents.net.At;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.run.IHands;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.agents.yard.AgentsYard;
import dev.jstech.agents.yard.Listener;
import dev.jstech.agents.yard.YardSetup;
import dev.jstech.computers.api.machine.IComputerFiles;
import dev.jstech.computers.api.machine.PaintPicture;
import dev.jstech.computers.blockentity.PersonalComputerBlockEntity;
import dev.jstech.computers.program.cli.SigmaCommands;
import dev.jstech.testkit.gametest.ScenarioBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What an agent does on a computer: its files, its prompt and its wallpaper, for a player who is at it. */
@GameTestHolder(JsAgents.MODID)
@PrefixGameTestTemplate(false)
public final class WorkGameTests {

    private static final int LONG = 2_400;
    private static final int A_WHILE = 20;
    private static final String FOLDER = "C:/work/shop";
    private static final String FILE = FOLDER + "/Orders.sgs";

    private WorkGameTests() {
    }

    /** Files are written with the folders they need, read, listed and deleted, and never over what changed since. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void files_areWrittenReadListedAndDeleted(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-files");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.open().ready(), "the computer comes up"))
                .thenExecute(() -> {
                    final IComputerFiles files = yard.open().files();
                    does(helper, yard, player, DoWork.Kind.WRITE, FILE, "one\ntwo\n", null, true, "");
                    helper.assertTrue(files.read(FILE).content().equals("one\ntwo\n"), "the file is on the disk");
                    does(helper, yard, player, DoWork.Kind.READ, FILE, "", null, true, "one\ntwo\n");
                    does(helper, yard, player, DoWork.Kind.WRITE, FILE, "three\n", "one\ntwo\n", true, "");
                    does(helper, yard, player, DoWork.Kind.WRITE, FILE, "four\n", "one\ntwo\n", false, "changed");
                    does(helper, yard, player, DoWork.Kind.WRITE, FILE, "four\n", null, false, "changed");
                    helper.assertTrue(files.read(FILE).content().equals("three\n"), "nothing was written over it");
                    does(helper, yard, player, DoWork.Kind.FOLDER, FOLDER + "/pages", "", null, true, "");
                    does(helper, yard, player, DoWork.Kind.LIST, FOLDER, "", null, true, "pages/\nOrders.sgs");
                    does(helper, yard, player, DoWork.Kind.DELETE, FILE, "", null, true, "");
                    helper.assertTrue(!files.exists(FILE), "the file is gone");
                    does(helper, yard, player, DoWork.Kind.READ, FILE, "", null, false, IHands.NO_FILE);
                    does(helper, yard, player, DoWork.Kind.READ, "C:/Frames/INF/setupapi.inf", "", null, false,
                            "binary");
                    does(helper, yard, player, DoWork.Kind.LIST, "C:/nowhere", "", null, false, "no such folder");
                    player.close();
                })
                .thenSucceed();
    }

    /** A search says in which file and on which line, under the folder and everything in it. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void search_saysWhereItStands(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-search");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.open().ready(), "the computer comes up"))
                .thenExecute(() -> {
                    does(helper, yard, player, DoWork.Kind.WRITE, FILE, "one\n  the STOCK of iron\n", null, true, "");
                    for (int i = 0; i < A_WHILE; i++) {
                        does(helper, yard, player, DoWork.Kind.WRITE, FOLDER + "/pages/p" + i + ".blz", "page " + i,
                                null, true, "");
                    }
                    does(helper, yard, player, DoWork.Kind.WRITE, FOLDER + "/pages/last.blz", "stock\n", null, true,
                            "");
                    ask(yard, player, DoWork.Kind.SEARCH, FOLDER, "stock", null);
                })
                .thenWaitUntil(() -> {
                    final String found = done(player).text();
                    helper.assertTrue(found.contains(FILE + ":2: the STOCK of iron\n")
                            && found.contains(FOLDER + "/pages/last.blz:1: stock\n") && found.lines().count() == 2L,
                            "both lines are found, and nothing else: " + found);
                })
                .thenExecute(player::close)
                .thenSucceed();
    }

    /** A command runs in the folder the agent works in, and what it printed comes back with how it went. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void command_runsInItsFolder(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-run");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.open().ready(), "the computer comes up"))
                .thenExecute(() -> {
                    does(helper, yard, player, DoWork.Kind.WRITE, FILE, "one\n", null, true, "");
                    // Typed in their name, with what they carry in reach: it waits for them to be at the computer.
                    ask(yard, player, DoWork.Kind.RUN, FOLDER, "dir", null);
                    helper.assertTrue(!done(player).ok() && done(player).text().contains("left the computer"),
                            "nobody is at it: " + done(player));
                    player.sits(yard);
                    ask(yard, player, DoWork.Kind.RUN, FOLDER, "dir", null);
                })
                .thenWaitUntil(() -> helper.assertTrue(done(player).ok() && done(player).text().contains("Orders.sgs"),
                        "the folder's list is what it printed: " + done(player)))
                .thenExecute(() -> ask(yard, player, DoWork.Kind.RUN, FOLDER, "nosuchthing", null))
                .thenWaitUntil(() -> helper.assertTrue(!done(player).ok() && done(player).text()
                        .contains("nosuchthing"), "a command there is not says so: " + done(player)))
                .thenExecute(() -> ask(yard, player, DoWork.Kind.RUN, "C:/nowhere", "dir", null))
                .thenWaitUntil(() -> helper.assertTrue(!done(player).ok(), "nor is anything run in no folder: "
                        + done(player)))
                .thenExecute(player::close)
                .thenSucceed();
    }

    /** Two commands asked for at once run one after the other, as two helpers may ask. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void commands_askedForAtOnceTakeTurns(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-both");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> {
                    player.sits(yard);
                    // A command that holds the prompt for a while, and one asked for right behind it.
                    ask(yard, player, 1, DoWork.Kind.RUN, "C:/", "ping " + yard.open().name(), null);
                    ask(yard, player, 2, DoWork.Kind.RUN, "C:/", "dir", null);
                })
                .thenWaitUntil(() -> helper.assertTrue(player.all(WorkDone.class).size() == 2, "both are over: "
                        + player.all(WorkDone.class)))
                .thenExecute(() -> {
                    helper.assertTrue(player.all(WorkDone.class).stream().allMatch(WorkDone::ok)
                            && player.all(WorkDone.class).stream().map(WorkDone::id).toList().equals(List.of(1, 2)),
                            "in the order they were asked: " + player.all(WorkDone.class));
                    player.close();
                })
                .thenSucceed();
    }

    /** What the model builds is built as the player would build it, and the errors come back to it. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void command_buildsAProgram(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-build");
        final String source = "using System.IO.*;\nnamespace Mine;\nclass Program {\n    static void Main() {\n"
                + "        %s\n    }\n}\n";
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.open().ready(), "the computer comes up"))
                .thenExecute(() -> {
                    final PersonalComputerBlockEntity computer = helper.getBlockEntity(AgentsYard.COMPUTER);
                    computer.console().install(SigmaCommands.COMPILER);
                    computer.console().install(SigmaCommands.RUNTIME);
                    player.sits(yard);
                    does(helper, yard, player, DoWork.Kind.WRITE, FOLDER + "/Hello.sgs",
                            source.formatted("Console.PrintLine(\"hello there\");"), null, true, "");
                    ask(yard, player, DoWork.Kind.RUN, FOLDER, "sigma build Hello.sgs", null);
                })
                .thenWaitUntil(() -> helper.assertTrue(done(player).ok() && done(player).text()
                        .contains("Hello.exe"), "it is built: " + done(player)))
                .thenExecute(() -> ask(yard, player, DoWork.Kind.RUN, FOLDER, "sigma run Hello.sgs", null))
                .thenWaitUntil(() -> helper.assertTrue(done(player).ok() && done(player).text()
                        .contains("hello there"), "it runs, and what it wrote comes back: " + done(player)))
                .thenExecute(player::close)
                .thenSucceed();
    }

    /**
     * One left in the background that is over at once says so, as a program with a window does when its window opens; and
     * looking for a run nobody started tells how such a program is ended.
     */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void command_leftRunningSaysWhenItIsOver(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-apart");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.open().ready(), "the computer comes up"))
                .thenExecute(() -> {
                    player.sits(yard);
                    does(helper, yard, player, DoWork.Kind.WRITE, FILE, "class Orders { }", null, true, "");
                    ask(yard, player, DoWork.Kind.START, FOLDER, "echo hello", null);
                })
                .thenWaitUntil(() -> helper.assertTrue(done(player).ok() && done(player).text().contains("hello")
                        && done(player).text().contains("no run to check"), "it is over: " + done(player)))
                .thenExecute(() -> ask(yard, player, DoWork.Kind.CHECK, "1677", "", DoWork.STOP))
                .thenWaitUntil(() -> helper.assertTrue(!done(player).ok() && done(player).text()
                        .contains("sigma stop"), "it tells how a program is ended: " + done(player)))
                .thenExecute(player::close)
                .thenSucceed();
    }

    /** A picture written is a file Paint opens, and hangs on the desktop when it is asked to. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void picture_isKeptAndHung(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-paint");
        final String path = "C:/work/moon." + PaintPicture.EXTENSION;
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.open().ready(), "the computer comes up"))
                .thenExecute(() -> {
                    final int[] pixels = new int[16 * 8];
                    Arrays.fill(pixels, 0xFF << 24 | 0x204080);
                    does(helper, yard, player, DoWork.Kind.KEEP, path, PaintPicture.of(16, 8, pixels).file(), null,
                            true, "");
                    does(helper, yard, player, DoWork.Kind.WALLPAPER, path, "", null, true, "");
                    does(helper, yard, player, DoWork.Kind.WALLPAPER, "C:/work/none.pix", "", null, false, "");
                    player.close();
                })
                .thenSucceed();
    }

    /** A message about a computer the player has no screen of is never heard. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void message_fromSomebodyElsewhereIsNotHeard(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        final Listener player = new Listener(helper, "agents-far");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.open().ready(), "the computer comes up"))
                .thenExecute(() -> {
                    player.player().connection.handleCustomPayload(new ServerboundCustomPayloadPacket(
                            new AskStanding(yard.host())));
                    player.player().connection.handleCustomPayload(new ServerboundCustomPayloadPacket(new DoWork(
                            At.of(yard.open()), 1, DoWork.number(DoWork.Kind.WRITE), FILE, "mine", Optional.empty())));
                })
                .thenIdle(A_WHILE)
                .thenExecute(() -> {
                    helper.assertTrue(player.everything().isEmpty(), "nothing is told: " + player.everything());
                    helper.assertTrue(!yard.open().files().exists(FILE), "and nothing is done");
                    player.close();
                })
                .thenSucceed();
    }

    private static void does(final GameTestHelper helper, final AgentsYard yard, final Listener player,
                             final DoWork.Kind kind, final String path, final String text, final String before,
                             final boolean ok, final String says) {
        ask(yard, player, kind, path, text, before);
        final WorkDone done = done(player);
        helper.assertTrue(done.ok() == ok && done.text().contains(says), kind + " of " + path + ": " + done);
    }

    private static void ask(final AgentsYard yard, final Listener player, final DoWork.Kind kind, final String path,
                            final String text, final String before) {
        ask(yard, player, player.all(WorkDone.class).size() + 1, kind, path, text, before);
    }

    private static void ask(final AgentsYard yard, final Listener player, final int id, final DoWork.Kind kind,
                            final String path, final String text, final String before) {
        AgentsServer.now().orElseThrow().work().does(player.player(), yard.open(), new DoWork(At.of(yard.open()), id,
                DoWork.number(kind), path, text, Optional.ofNullable(before)));
    }

    /* What came of the last thing asked, or an answer that is none while there is none yet. */
    private static WorkDone done(final Listener player) {
        return player.last(WorkDone.class).orElse(new WorkDone(0, false, "nothing yet"));
    }
}
