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
                "iql QUERY items WHERE qty > 10", "iql send", "dir /s", "IQL SEND 5 dirt TO NETWORK 'x'\""""));

        assertEquals(List.of("iql query", "iql send", "dir"), deploy.duty().commands());
        assertEquals("keeper", deploy.duty().name());
    }

    @Test
    void read_sendsBackADeployThatCouldNotWorkBeforeThePlayerIsAsked() {
        final Act.Unreadable wide = assertInstanceOf(Act.Unreadable.class, deploys("\"iql\", \"dir\""));

        assertTrue(wide.why().contains("iql query"), wide.why());
        assertInstanceOf(Act.Unreadable.class, Tools.read(new Piece.Asks("1", "deploy_agent",
                "{\"name\":\"keeper\"}")));
    }

    private static Act deploys(final String commands) {
        return Tools.read(new Piece.Asks("1", "deploy_agent", "{\"name\":\"Keeper\",\"instructions\":\"Look.\","
                + "\"every_minutes\":5,\"takes_letters\":false,\"commands\":[" + commands + "]}"));
    }
}
