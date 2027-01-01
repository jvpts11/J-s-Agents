/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jstech.agents.talk.Piece;
import java.util.List;
import org.junit.jupiter.api.Test;

class ToolsTest {

    @Test
    void read_takesWhatADeployedOneMayTypeByItsWords() {
        final Act.Deploy deploy = assertInstanceOf(Act.Deploy.class, deploys("""
                "iql QUERY items WHERE qty > 10", "iql send 'x'", "dir /s", "IQL SEND 5 dirt TO NETWORK 'X'\""""));

        assertEquals(List.of("iql query", "iql send 'x'", "dir"), deploy.duty().commands());
        assertEquals("keeper", deploy.duty().name());
    }

    @Test
    void read_sendsBackADeployThatCouldNotWorkBeforeThePlayerIsAsked() {
        final Act.Unreadable wide = assertInstanceOf(Act.Unreadable.class, deploys("\"iql\", \"dir\""));

        assertTrue(wide.why().contains("iql query"), wide.why());
        final Act.Unreadable anywhere = assertInstanceOf(Act.Unreadable.class, deploys("\"iql send\""));
        assertTrue(anywhere.why().contains("Name the network"), anywhere.why());
        assertInstanceOf(Act.Unreadable.class, Tools.read(new Piece.Asks("1", "deploy_agent",
                "{\"name\":\"keeper\"}")));
    }

    @Test
    void read_writesNoFileOfNothingByASlip() {
        assertInstanceOf(Act.Unreadable.class, read("write_file", "{\"path\":\"a.txt\",\"text\":\"one\"}"));
        assertInstanceOf(Act.Unreadable.class, read("write_file", "{\"path\":\"a.json\",\"content\":{\"a\":1}}"));
        assertInstanceOf(Act.Unreadable.class, read("edit_file", "{\"path\":\"a.txt\",\"old\":\"one\"}"));
        assertEquals("", assertInstanceOf(Act.WriteFile.class, read("write_file",
                "{\"path\":\"a.txt\",\"content\":\"\"}")).content(), "one emptied on purpose is");
    }

    @Test
    void read_sendsBackWhatThePlayerWouldNotSee() {
        assertInstanceOf(Act.Unreadable.class, read("run_command", "{\"command\":\"dir \u202Etxt.exe\"}"));
        assertInstanceOf(Act.Unreadable.class, read("run_command", "{\"command\":\"dir \u00A70 & del x\"}"));
        assertInstanceOf(Act.RunCommand.class, read("run_command", "{\"command\":\"dir\\tcaf\u00E9\"}"));
        assertInstanceOf(Act.Unreadable.class, read("ask_agent",
                "{\"to\":\"clerk@intranet:80/admin\",\"message\":\"hi\"}"));
    }

    @Test
    void read_takesWhatACommandIsGivenToReadAndWhetherItGoesOnApart() {
        final Act.RunCommand run = assertInstanceOf(Act.RunCommand.class, read("run_command",
                "{\"command\":\"sigma run\",\"input\":[\"2 + 2\",\"quit\"],\"background\":true}"));

        assertEquals(List.of("2 + 2", "quit"), run.input());
        assertTrue(run.apart());
        assertEquals("sigma run\n< 2 + 2\n< quit", run.whole());
        assertInstanceOf(Act.Unreadable.class, read("run_command",
                "{\"command\":\"sigma run\",\"input\":[\"a \u202Eb\"]}"), "what is typed is shown to the player too");
    }

    @Test
    void read_looksAtACommandLeftRunningNoLongerThanOneWaits() {
        final Act.CheckRun check = assertInstanceOf(Act.CheckRun.class, read("check_command",
                "{\"run\":7,\"wait_seconds\":9000,\"until\":\" done \"}"));

        assertEquals(new Act.CheckRun(7, 600, "done", false), check);
        assertInstanceOf(Act.Unreadable.class, read("check_command", "{\"wait_seconds\":5}"));
    }

    @Test
    void read_looksAtAWindowByItsTitleOrAsksWhichThereAre() {
        assertEquals(new Act.SeeWindow("Doom"), read("look_at_window", "{\"title\":\"Doom\"}"));
        assertEquals(new Act.SeeWindow(""), read("look_at_window", "{}"));
    }

    @Test
    void read_namesAHelperByOneWordOfItsOwn() {
        assertEquals("press-yes-to-go-on-with", assertInstanceOf(Act.Delegate.class, read("delegate",
                "{\"name\":\"Press Yes to go on with what you asked\",\"task\":\"x\"}")).name());
    }

    private static Act read(final String tool, final String input) {
        return Tools.read(new Piece.Asks("1", tool, input));
    }

    private static Act deploys(final String commands) {
        return Tools.read(new Piece.Asks("1", "deploy_agent", "{\"name\":\"Keeper\",\"instructions\":\"Look.\","
                + "\"every_minutes\":5,\"letters_from\":\"nobody\",\"commands\":[" + commands + "]}"));
    }
}
