/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import dev.jstech.agents.client.JsAgentsClient;
import dev.jstech.agents.client.terminal.CodeTerminal;
import dev.jstech.agents.client.terminal.TomeTerminal;
import dev.jstech.agents.client.window.AgentWindow;

/** The agents' programs opened last, for a test to look into; each is the very one the player's click opens. */
final class Opened {

    private static AgentWindow window;
    private static CodeTerminal code;
    private static TomeTerminal tome;

    private Opened() {
    }

    static void remember() {
        JsAgentsClient.onOpened(program -> {
            switch (program) {
                case AgentWindow opened -> window = opened;
                case CodeTerminal opened -> code = opened;
                case TomeTerminal opened -> tome = opened;
                default -> {
                    // Nothing a test looks for.
                }
            }
        });
    }

    static void forget() {
        window = null;
        code = null;
        tome = null;
    }

    static AgentWindow window() {
        return window;
    }

    static CodeTerminal code() {
        return code;
    }

    static TomeTerminal tome() {
        return tome;
    }
}
