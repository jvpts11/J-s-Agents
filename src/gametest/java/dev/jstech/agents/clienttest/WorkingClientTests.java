/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import dev.jstech.agents.act.Mode;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.fake.FakeProvider;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Goal;
import dev.jstech.testkit.client.ClientTest;
import dev.jstech.testkit.client.ClientTestHelper;
import org.lwjgl.glfw.GLFW;

/** The agents at work as a player watches them: writing, in each of their ways, at a goal, and worse for wear. */
public final class WorkingClientTests {

    private static final String PAGE = "<h1>Sales today</h1>\n@foreach (StockInfo row in Network.Stock())\n{\n"
            + "    <p>@row.Item: @row.Amount</p>\n}\n";
    private static final String STOCK = "using System.IO.*;\nnamespace Shop;\nclass Stock {\n"
            + "    static int sold = 412;\n}\n";
    /* After each few letters, so that there is time to look at them come. */
    private static final long SLOWLY = 220L;
    /* A page that is still being written when the player has said two more things. */
    private static final long VERY_SLOWLY = 700L;
    private static final String NOTES = ("We keep the storeroom of a network in 6 servers.\nRedstone went from files-02 to"
            + " iql-01.\nSomebody asked about a million of something.\n").repeat(6);

    private WorkingClientTests() {
    }

    /** What it writes is seen as it writes it, more can be said meanwhile, and what that took is told at the end. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brentCode_isWatchedWhileItWorks(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode");
        test.thenServer(0, level -> desk.computer(level).files().write("C:/Stock.sgs", STOCK));
        desk.provider().asks("I'll read what the shop has, then write the page.",
                        new FakeProvider.Act("read_file", "{\"path\":\"Stock.sgs\"}"),
                        new FakeProvider.Act("search_files", "{\"text\":\"sold\"}"))
                .asksSlowly("", VERY_SLOWLY, new FakeProvider.Act("write_file", "{\"path\":\"sales.blz\",\"content\":"
                        + WindowClientTests.quoted(PAGE) + "}"))
                .saysSlowly("The page is ready. It lists what we sold today, thing by thing.", SLOWLY)
                .says("It shows the price of each thing now.");
        desk.types("brent")
                .until(WorkingClientTests::opened, "Brent Code to open", WorkingClientTests::told)
                .then(() -> test.key(GLFW.GLFW_KEY_TAB, GLFW.GLFW_MOD_SHIFT))
                .then(() -> test.assertTrue(session().mode() == Mode.EDITS, "shift and tab go to the next way"))
                .shot("brent-mode-edits")
                .then(() -> enter(test, "make a page of what we sold today"))
                .until(() -> run().making().filter(making -> making.lines() >= 3).isPresent(), "the page to grow",
                        WorkingClientTests::told)
                .shot("brent-writes")
                .then(() -> enter(test, "also show the price of each thing"))
                .then(() -> enter(test, "and use the green of the shop sign"))
                .then(() -> test.assertTrue(run().waiting().size() == 2, "what is said meanwhile waits its turn"))
                .then(() -> test.type("does the page know the"))
                .shot("brent-queue")
                .then(() -> test.key(GLFW.GLFW_KEY_U, GLFW.GLFW_MOD_CONTROL))
                .then(() -> test.key(GLFW.GLFW_KEY_UP))
                .then(() -> test.assertTrue(run().waiting().size() == 1, "up brings the last one back"))
                .then(() -> test.key(GLFW.GLFW_KEY_U, GLFW.GLFW_MOD_CONTROL))
                .until(() -> !run().busy(), "it to be over", WorkingClientTests::told)
                .then(() -> test.assertTrue(run().waiting().isEmpty() && desk.provider().last().body().toString()
                        .contains("also show the price"), "and the other was read between two steps"))
                .shot("brent-wrote")
                .then(() -> test.key(GLFW.GLFW_KEY_TAB, GLFW.GLFW_MOD_SHIFT))
                .shot("brent-mode-plan")
                .then(() -> test.key(GLFW.GLFW_KEY_TAB, GLFW.GLFW_MOD_SHIFT))
                .shot("brent-mode-auto")
                .then(() -> test.key(GLFW.GLFW_KEY_TAB, GLFW.GLFW_MOD_SHIFT))
                .then(() -> test.assertTrue(session().mode() == Mode.ASK, "and round to the first"));
    }

    /** A goal stands over everything with its checks, and is worked at in rounds until they all hold. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brentCode_worksAtAGoal(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode");
        desk.provider().says("- the page is there\n- it lists every sale\n- it answers in under 200 ms")
                .asks("", new FakeProvider.Act("write_file", "{\"path\":\"sales.blz\",\"content\":"
                        + WindowClientTests.quoted(PAGE) + "}"))
                .says("Wrote sales.blz. It lists our own sales.")
                .says("1. YES - there\n2. NO - 200 of 412\n3. NO - 340 ms")
                .asks("The page asks for the sales one by one. I will ask once.", new FakeProvider.Act("run_command",
                        "{\"command\":\"dir\"}"))
                .saysSlowly("Read the sales of the other two servers too, and asked for them once.", SLOWLY)
                .says("1. YES - there\n2. YES - 412 of 412\n3. YES - 84 ms");
        desk.types("brent")
                .until(WorkingClientTests::opened, "Brent Code to open", WorkingClientTests::told)
                .then(() -> enter(test, "/goal a page that lists every sale of the day, and opens at once"))
                .until(() -> run().state() == AgentRun.State.WRITING && goal().round() == 2, "its second round",
                        WorkingClientTests::told)
                .shot("brent-goal")
                .until(() -> !run().busy(), "it to be over", WorkingClientTests::told)
                .then(() -> test.assertTrue(goal().state() == Goal.State.REACHED && session().mode() == Mode.ASK,
                        "every check holds, and it asks first again"))
                .shot("brent-goal-reached")
                .then(() -> enter(test, "/goal clear"))
                .then(() -> test.assertTrue(run().goal().isEmpty(), "and it is let go of"));
    }

    /** Pressed into its memory, it tells what it kept and what that cost it, and looks the part from then on. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brentCode_isTheWorseForBeingCompacted(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode");
        desk.provider().says("The storeroom keeps 412 kinds of thing in 6 servers.")
                .says("Moved 4,096 redstone to iql-01, in two passes.")
                .saysSlowly(NOTES, SLOWLY / 5)
                .says("It went to iql-01.").says("We keep a storeroom.").says("Hm.").says("There was a storeroom.");
        desk.types("brent")
                .until(WorkingClientTests::opened, "Brent Code to open", WorkingClientTests::told)
                .then(() -> enter(test, "what is in the storeroom?"))
                .until(() -> !run().busy() && !run().entries().isEmpty(), "an answer", WorkingClientTests::told)
                .then(() -> enter(test, "move the redstone out of it"))
                .until(() -> !run().busy(), "another", WorkingClientTests::told)
                .then(() -> enter(test, "/compact"))
                .until(() -> run().state() == AgentRun.State.COMPACTING && run().entries().getLast()
                        instanceof Entry.Compacted half && half.done() > 0.4, "it to be pressed",
                        WorkingClientTests::told)
                .shot("brent-compacting")
                .until(() -> !run().busy(), "it to be over", WorkingClientTests::told)
                .shot("brent-compacted")
                .then(() -> enter(test, "where did the redstone go?"))
                .until(() -> !run().busy(), "an answer from its notes", WorkingClientTests::told)
                .then(() -> test.assertTrue(desk.provider().last().body().toString().contains("move the redstone")
                        && !desk.provider().last().body().toString().contains("412 kinds"),
                        "the player's words are kept, and what it said is not"))
                .then(() -> enter(test, "/compact"))
                .until(() -> !run().busy() && run().pressed() == 2, "it to be pressed again", WorkingClientTests::told)
                .then(() -> enter(test, "and now?"))
                .until(() -> !run().busy(), "an answer", WorkingClientTests::told)
                .then(() -> enter(test, "/compact"))
                .until(() -> !run().busy() && run().pressed() == 3, "and once more", WorkingClientTests::told)
                .shot("brent-compacted-thrice")
                .then(() -> enter(test, "/exit"))
                .then(Opened::forget)
                .then(() -> enter(test, "brent -c"))
                .until(() -> opened() && session().resumed() && !run().entries().isEmpty(),
                        "the conversation to be gone on with", WorkingClientTests::told)
                .then(() -> test.assertTrue(run().pressed() == 3, "as worn as it was"))
                .shot("brent-worn")
                .then(() -> enter(test, "/clear"))
                .then(() -> test.assertTrue(run().pressed() == 0 && run().entries().isEmpty(),
                        "and clear again when the player says so"));
    }

    /** tome goes on by itself when it is told to, a line for each thing it does. */
    @ClientTest(timeoutTicks = 9_000)
    public static void tome_goesOnByItself(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("gft_tiny");
        final String source = "using System.IO.*;\nnamespace Shop;\nclass Program {\n    static void Main() {\n"
                + "        Console.PrintLine(\"The shop is open.\");\n    }\n}\n";
        desk.provider().asks("", new FakeProvider.Act("list_files", "{}"))
                .asksSlowly("", SLOWLY, new FakeProvider.Act("write_file", "{\"path\":\"Shop.sgs\",\"content\":"
                        + WindowClientTests.quoted(source) + "}"))
                .asks("", new FakeProvider.Act("run_command", "{\"command\":\"echo The shop is open.\"}"))
                .says("Shop.sgs says the shop is open.");
        desk.types("tome --auto \"make a program that says the shop is open\"")
                .until(() -> Opened.tome() != null && Opened.tome().session() != null && Opened.tome().session().run()
                                .making().filter(making -> making.lines() >= 5).isPresent(),
                        "tome to write", () -> String.valueOf(Opened.tome()))
                .shot("tome-writes")
                .until(() -> !Opened.tome().session().run().busy() && desk.provider().asked().size() == 4,
                        "it to be over", () -> Opened.tome().session().entries().toString())
                .shot("tome-done");
    }

    /** What no agent knows of is said to be so at the prompt, before anything opens. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brentCode_saysWhichOptionItDoesNotKnow(final ClientTestHelper test) {
        new Desk(test).sits("ode").types("brent --fast do it").shot("brent-unknown-option")
                .then(() -> test.assertTrue(Opened.code() == null, "nothing opens"));
    }

    /** In Brent's window the way it works is on a chip, and what waits its turn stands over the box. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brent_worksInItsWindow(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode").opens(Brand.BRENT);
        desk.provider().asks("I'll write them, count them, and read them back.",
                        new FakeProvider.Act("list_files", "{}"))
                .asksSlowly("", SLOWLY, new FakeProvider.Act("write_file", "{\"path\":\"Pages.sgs\",\"content\":"
                        + WindowClientTests.quoted(PAGE + PAGE) + "}"))
                .says("Done.").says("- it is there").says("It is there.").says("1. YES - there");
        desk.until(() -> Desk.serves(window().model()), "the model to be served", WorkingClientTests::seen)
                .then(() -> window().mode(Mode.AUTO))
                .then(() -> Opened.window().say("Does it hold a million rows?"))
                .until(() -> window().run().making().filter(making -> making.lines() >= 3).isPresent(),
                        "the file to grow", WorkingClientTests::seen)
                .then(() -> Opened.window().say("and make it say how long it took"))
                .then(() -> Opened.window().say("then write it in the notes"))
                .then(() -> window().run().recall())
                .then(() -> Opened.window().say("then write it in the notes"))
                .shot("brent-window-works")
                .then(() -> window().run().recall())
                .until(() -> !window().run().busy(), "it to be over", WorkingClientTests::seen)
                .clicks("Auto")
                .shot("brent-window-ways")
                .then(() -> test.key(GLFW.GLFW_KEY_ESCAPE))
                .then(() -> Opened.window().say("/goal the page is there"))
                .until(() -> !window().run().busy() && window().run().goal().filter(goal -> !goal.open()).isPresent(),
                        "the goal to be reached", WorkingClientTests::seen)
                .shot("brent-window-goal");
    }

    /** GFT and Orion tell in their own ways how often their memory was pressed. */
    @ClientTest(timeoutTicks = 9_000)
    public static void gft_tellsItsMemoryWasUpdated(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("gft_tiny").opens(Brand.GFT);
        desk.provider().says("What a wonderful cat!").says("They have a dog.")
                .saysSlowly("What a wonderful dog! And what a wonderful question!", 2L * SLOWLY).says("Pixel!");
        pressed(desk, "A name for my cat, please").then(() -> Opened.window().say("a grey one"))
                .until(() -> window().run().state() == AgentRun.State.WRITING, "it to write", WorkingClientTests::seen)
                .then(() -> Opened.window().say("it is a cat"))
                .shot("gft-window-memory")
                .until(() -> !window().run().busy(), "it to be over", WorkingClientTests::seen);
    }

    @ClientTest(timeoutTicks = 9_000)
    public static void orion_tellsItsSkyWasFolded(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("orion_nano").opens(Brand.ORION);
        desk.provider().says("On the ridge, over the hall.").says("A dish goes on a ridge.")
                .saysSlowly("From there it sees the workshop and the train yard at once.", 2L * SLOWLY)
                .says("Forty blocks.");
        pressed(desk, "Where would the dish go?").then(() -> Opened.window().say("and what does it see?"))
                .until(() -> window().run().state() == AgentRun.State.WRITING, "it to write", WorkingClientTests::seen)
                .then(() -> Opened.window().say("and how long is the cable?"))
                .shot("orion-window-sky")
                .until(() -> !window().run().busy(), "it to be over", WorkingClientTests::seen);
    }

    /* Asks that in the window that is open, and has the conversation pressed once it is answered. */
    private static Desk pressed(final Desk desk, final String words) {
        return desk.until(() -> Desk.serves(window().model()), "the model to be served", WorkingClientTests::seen)
                .then(() -> Opened.window().say(words))
                .until(() -> !window().run().busy() && !window().entries().isEmpty(), "an answer",
                        WorkingClientTests::seen)
                .then(() -> window().run().compact())
                .until(() -> !window().run().busy() && window().run().pressed() == 1, "it to be pressed",
                        WorkingClientTests::seen);
    }

    private static void enter(final ClientTestHelper test, final String line) {
        test.type(line);
        test.key(GLFW.GLFW_KEY_ENTER);
    }

    private static boolean opened() {
        return Opened.code() != null && Opened.code().session() != null
                && session().link().standing().isPresent();
    }

    private static AgentSession session() {
        return Opened.code().session();
    }

    private static AgentRun run() {
        return session().run();
    }

    private static Goal goal() {
        return run().goal().orElseThrow();
    }

    private static AgentSession window() {
        return Opened.window().session();
    }

    private static String seen() {
        return window().run().state() + " " + window().run().entries();
    }

    private static String told() {
        return Opened.code() == null || session() == null ? "nothing opened" : run().state() + " " + run().entries();
    }
}
