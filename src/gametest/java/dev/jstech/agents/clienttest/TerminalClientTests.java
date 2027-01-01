/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import dev.jstech.agents.fake.FakeProvider;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.testkit.client.ClientTest;
import dev.jstech.testkit.client.ClientTestHelper;
import org.lwjgl.glfw.GLFW;

/** The agents of the terminal, begun from the prompt as a player begins them. */
public final class TerminalClientTests {

    private static final String SOURCE = "using System.IO.*;\nnamespace Shop;\nclass Program {\n"
            + "    static void Main() {\n        Console.PrintLine(\"The shop is open.\");\n    }\n}\n";

    private TerminalClientTests() {
    }

    /** Brent Code plans first, has its plan accepted, sends helpers, and asks before each command. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brentCode_plansThenDoes(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode");
        desk.provider().asks("Let me see what is here first.", new FakeProvider.Act("list_files", "{}"))
                .asks("Here is what I would do.", new FakeProvider.Act("present_plan", "{\"steps\":[\"Write Shop.sgs,"
                        + " a program that says the shop is open\",\"Build it and look for errors\",\"Run it\"]}"))
                .asks("", new FakeProvider.Act("write_file", "{\"path\":\"Shop.sgs\",\"content\":"
                        + WindowClientTests.quoted(SOURCE) + "}"))
                .asks("Now I build it.", new FakeProvider.Act("run_command", "{\"command\":\"dir\"}"))
                .says("Built. **Shop.sgs** says the shop is open.");
        desk.types("brent")
                .until(() -> Opened.code() != null && Opened.code().session() != null
                                && Opened.code().session().link().standing().isPresent(),
                        "Brent Code to open", () -> String.valueOf(Opened.code()))
                .shot("brent-code-open")
                .then(() -> test.key(GLFW.GLFW_KEY_TAB, GLFW.GLFW_MOD_SHIFT))
                .then(() -> test.key(GLFW.GLFW_KEY_TAB, GLFW.GLFW_MOD_SHIFT))
                .then(() -> test.assertTrue(run().planning(), "shift and tab turn plan mode on"))
                .then(() -> test.type("make a program that says the shop is open"))
                .shot("brent-code-typed")
                .then(() -> test.key(GLFW.GLFW_KEY_ENTER))
                .until(() -> run().wanted().isPresent(), "the plan to be shown", TerminalClientTests::told)
                .shot("brent-code-plan")
                .then(() -> test.key(GLFW.GLFW_KEY_ENTER))
                .until(() -> run().wanted().isPresent() && desk.provider().asked().size() == 4,
                        "it to ask before the command", TerminalClientTests::told)
                .then(() -> test.assertTrue(!run().planning(), "a plan accepted ends plan mode"))
                .server(computer -> computer.files().exists("C:/Users/Public/Shop.sgs")
                        || computer.files().exists("C:/Shop.sgs"), "the file, let by the plan, to be written")
                .shot("brent-code-allow")
                .then(() -> test.type("1"))
                .until(() -> !run().busy(), "it to be over", TerminalClientTests::told)
                .shot("brent-code-done")
                .then(() -> test.type("/help"))
                .then(() -> test.key(GLFW.GLFW_KEY_ENTER))
                .shot("brent-code-help")
                .then(() -> enter(test, "/exit"))
                .then(() -> enter(test, "mkdir back"))
                .server(computer -> computer.files().folderExists("C:/back"), "the prompt to be back")
                .shot("brent-code-left");
    }

    /** Helpers work side by side, each with its part, while the player watches them. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brentCode_sendsHelpers(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode");
        desk.provider().asks("I'll look at both at once.", new FakeProvider.Act("delegate",
                        "{\"name\":\"explore\",\"task\":\"Find how the shop's stock is counted\"}"),
                new FakeProvider.Act("delegate", "{\"name\":\"check\",\"task\":\"See that the programs build\"}"))
                .saysSlowly("The stock is counted in Stock.sgs, on line 12, once a minute.", 40L)
                .saysSlowly("All of them build, with no errors at all to speak of.", 60L)
                .says("Both are back: the count is right, and everything builds.");
        desk.types("brent \"check the shop\"")
                .until(() -> desk.provider().asked().size() >= 3, "the helpers to begin", TerminalClientTests::told)
                .shot("brent-code-helpers")
                .until(() -> !run().busy() && desk.provider().asked().size() == 4, "it to be over",
                        TerminalClientTests::told)
                .shot("brent-code-helpers-done");
    }

    /** tome does the one thing it was told on its line, asking y, n or a, and gives the prompt back with it. */
    @ClientTest(timeoutTicks = 9_000)
    public static void tome_doesOneThingAndGoes(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("gft_tiny");
        desk.provider().asks("", new FakeProvider.Act("write_file", "{\"path\":\"Shop.sgs\",\"content\":"
                + WindowClientTests.quoted(SOURCE) + "}")).says("Shop.sgs says the shop is open.");
        desk.types("tome \"make a program that says the shop is open\"")
                .until(() -> Opened.tome() != null && Opened.tome().session() != null
                                && Opened.tome().session().run().wanted().isPresent(),
                        "tome to ask", () -> String.valueOf(Opened.tome()))
                .shot("tome-asks")
                .then(() -> test.type("y"))
                .until(() -> !Opened.tome().session().run().busy() && desk.provider().asked().size() == 2,
                        "it to be over", () -> Opened.tome().session().entries().toString())
                .shot("tome-left")
                .server(computer -> computer.files().read("C:/Shop.sgs").content().equals(SOURCE),
                        "what it was let write to be there")
                .then(() -> enter(test, "mkdir back"))
                .server(computer -> computer.files().folderExists("C:/back"), "the prompt to be back");
    }

    /** Orion-CLI sees the screen from the moment the player shares it, and not before. */
    @ClientTest(timeoutTicks = 9_000)
    public static void orionCli_seesTheScreen(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("orion_nano");
        desk.provider().says("I see no screen yet: /share shows it to me.")
                .says("That is a terminal, and I am in it. The build before it went through with no errors.");
        desk.types("orion")
                .until(() -> Opened.code() != null && Opened.code().session() != null
                                && Opened.code().session().link().standing().isPresent(),
                        "Orion-CLI to open", () -> String.valueOf(Opened.code()))
                .shot("orion-cli-open")
                .then(() -> enter(test, "what is on this screen?"))
                .until(() -> desk.provider().asked().size() == 1 && !run().busy(), "it to be over",
                        TerminalClientTests::told)
                .then(() -> test.assertTrue(!desk.provider().last().body().toString().contains("data:image"),
                        "nothing of the screen leaves before the player shares it"))
                .then(() -> enter(test, "/share"))
                .then(() -> enter(test, "what is on this screen?"))
                .until(() -> desk.provider().asked().size() == 2 && !run().busy(), "it to be over once more",
                        TerminalClientTests::told)
                .then(() -> test.assertTrue(desk.provider().last().body().toString()
                        .contains("data:image/png;base64,"), "the picture goes with the question"))
                .shot("orion-cli-answers");
    }

    private static void enter(final ClientTestHelper test, final String line) {
        test.type(line);
        test.key(GLFW.GLFW_KEY_ENTER);
    }

    private static AgentRun run() {
        return Opened.code().session().run();
    }

    private static String told() {
        return Opened.code() == null || Opened.code().session() == null ? "nothing opened"
                : run().state() + " " + run().entries();
    }
}
