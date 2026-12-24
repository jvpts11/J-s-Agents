/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.DutyShelf;
import dev.jstech.agents.fake.FakeProvider;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.testkit.client.ClientTest;
import dev.jstech.testkit.client.ClientTestHelper;
import java.util.List;
import org.lwjgl.glfw.GLFW;

/** How hard an agent tries, and the ones left at work, as a player picks them, allows them and looks after them. */
public final class DutyClientTests {

    private static final String KEEPER = "stock-keeper";
    private static final String ODE = AgentModels.of("ode").orElseThrow().shown();
    /* What only the deployed one is told, so that the provider knows which of the two it is speaking as. */
    private static final String KEEPER_TOLD = "called " + KEEPER;
    private static final String DEPLOY = """
            {"name":"stock-keeper","instructions":"Ask the network for iron_ingot with iql QUERY. When there are more \
            than 640, send what is over to the network 'North Works' with iql SEND, 64 at a time.\\n\
            Write what you sent in notes.md: the day, how many and what the network said. When the North Works \
            answers that its yard is full, send nothing for two days and say so there.\\n\
            Once a day ask stock-keeper@pc-1.north-works.com how much iron they hold, and keep the answer too.\\n\
            Report only when a statement fails twice.","every_minutes":10,"letters_from":"network",\
            "commands":["iql query","iql send 'North Works'"]}""";

    private DutyClientTests() {
    }

    /** A larger model tries harder than a small one can, and what is picked goes with the question. */
    @ClientTest(timeoutTicks = 9_000)
    public static void effort_isPickedAndGoesWithTheQuestion(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode").opens(Brand.BRENT);
        desk.provider().says("Hello.");
        desk.until(() -> Desk.serves(window().model()), "the model to be served",
                        () -> window().link().standing().toString())
                .then(() -> test.assertTrue(window().effort() == window().model().grade().usual(),
                        "it begins as hard as the model usually tries"))
                .clicks(ODE)
                .shot("effort-menu")
                .clicks(DutyTexts.effort(Effort.LOW))
                .then(() -> test.assertTrue(window().effort() == Effort.LOW, "Low is picked: " + window().effort()))
                .shot("effort-low")
                // What is picked puts the menu away.
                .clicks(ODE)
                .clicks(DutyTexts.effort(Effort.MAX))
                .then(() -> test.assertTrue(window().effort() == Effort.LOW, "a small model does no more than it can"))
                .then(() -> Opened.window().say("Hello"))
                .until(() -> !window().run().busy() && !window().run().entries().isEmpty(), "the answer to be over",
                        DutyClientTests::told)
                .then(() -> test.assertTrue(desk.provider().last().body().toString().contains("\"effort\":\"low\""),
                        "the provider is told how hard: " + desk.provider().last().body()));
    }

    /**
     * Brent offers to leave an agent at work, the player sees all it may do and says yes, it wakes and says how it
     * went, and it is paused and taken off from the page of those at work.
     */
    @ClientTest(timeoutTicks = 12_000)
    public static void deployed_isAllowedWatchedAndTakenOff(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode").opens(Brand.BRENT);
        desk.provider().to(KEEPER_TOLD).says("Iron was at 512, under 640: nothing to send.")
                .says("Iron is still at 512.");
        desk.provider().asks("Here is the agent I would leave here.", new FakeProvider.Act("deploy_agent", DEPLOY))
                .says("It is at work: it looks every ten minutes.");
        desk.until(() -> Desk.serves(window().model()), "the model to be served",
                        () -> window().link().standing().toString())
                .clicks(AgentTexts.say(DutyTexts.AT_WORK))
                .shot("work-none")
                .clicks(AgentTexts.say(DutyTexts.BEGIN))
                .then(() -> test.type("shares our iron with the North Works"))
                .shot("work-asked")
                .then(() -> test.key(GLFW.GLFW_KEY_ENTER))
                .until(() -> window().run().wanted().isPresent(), "Brent to ask", DutyClientTests::told)
                .shot("work-allow")
                .clicks("Ask the network for iron_ingot")
                .shot("work-allow-whole")
                .server(computer -> !computer.files().exists("C:/Users/Public/Agents/" + KEEPER),
                        "nothing to be left there before a yes")
                .clicks(AgentTexts.say(AgentTexts.YES))
                .until(() -> !window().run().busy(), "it to be over", DutyClientTests::told)
                .shot("work-deployed")
                .clicks(AgentTexts.say(DutyTexts.AT_WORK))
                .until(() -> seen().size() == 1 && !seen().getFirst().awake() && !seen().getFirst().last().isEmpty(),
                        "it to wake and say how it went", () -> seen().toString())
                .shot("work-page")
                .clicks(AgentTexts.say(DutyTexts.PAUSE))
                .until(() -> !seen().getFirst().on(), "it to be paused", () -> seen().toString())
                .shot("work-paused")
                .clicks(AgentTexts.say(DutyTexts.RESUME))
                .until(() -> seen().getFirst().on(), "it to go on", () -> seen().toString())
                .clicks(AgentTexts.say(DutyTexts.RETIRE))
                .then(() -> test.assertTrue(seen().size() == 1, "one press only asks whether it is meant"))
                .clicks(AgentTexts.say(DutyTexts.SURE))
                .until(() -> seen().isEmpty(), "it to be gone", () -> seen().toString());
    }

    /** The same in Brent Code: how hard it tries by a word, all it may do on the terminal, and the menu of agents. */
    @ClientTest(timeoutTicks = 12_000)
    public static void terminal_picksEffortAndLooksAfterAgents(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode");
        desk.provider().to(KEEPER_TOLD).says("Iron was at 512, under 640: nothing to send.");
        desk.provider().asks("Here is the agent I would leave here.", new FakeProvider.Act("deploy_agent", DEPLOY))
                .says("It is at work.");
        desk.types("brent --effort low")
                .until(() -> Opened.code() != null && Opened.code().session() != null
                                && Opened.code().session().link().standing().isPresent(), "Brent Code to open",
                        () -> String.valueOf(Opened.code()))
                .then(() -> test.assertTrue(code().effort() == Effort.LOW, "it opens trying as hard as it was told"))
                .then(() -> enter(test, "/effort"))
                .shot("terminal-effort")
                .then(() -> test.type("2"))
                .then(() -> test.assertTrue(code().effort() == Effort.MEDIUM, "the second is medium: "
                        + code().effort()))
                .then(() -> enter(test, "/effort max"))
                .then(() -> test.assertTrue(code().effort() == Effort.MEDIUM, "no harder than the model can"))
                .shot("terminal-no-harder")
                .then(() -> enter(test, "/agents"))
                .shot("terminal-no-agents")
                .then(() -> enter(test, "leave one here that shares our iron with the North Works"))
                .until(() -> code().run().wanted().isPresent(), "it to ask", () -> code().run().entries().toString())
                .shot("terminal-deploy")
                .then(() -> test.type("1"))
                .until(() -> !code().run().busy() && code().duties().all().size() == 1, "it to be at work",
                        () -> code().run().entries() + " " + code().duties().all())
                .then(() -> enter(test, "/agents"))
                .shot("terminal-agents")
                .then(() -> test.type("1"))
                .shot("terminal-agent")
                .then(() -> test.type("3"))
                .then(() -> test.assertTrue(code().duties().all().size() == 1, "one digit only asks whether it is meant"))
                .shot("terminal-sure")
                .then(() -> test.type("2"))
                .until(() -> code().duties().all().isEmpty(), "it to be taken off",
                        () -> code().duties().all().toString());
    }

    private static void enter(final ClientTestHelper test, final String line) {
        test.type(line);
        test.key(GLFW.GLFW_KEY_ENTER);
    }

    private static AgentSession window() {
        return Opened.window().session();
    }

    private static AgentSession code() {
        return Opened.code().session();
    }

    private static List<DutyShelf.Seen> seen() {
        return window().duties().all();
    }

    private static String told() {
        final AgentRun run = window().run();
        return run.state() + " " + run.entries();
    }
}
