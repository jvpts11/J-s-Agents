/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import dev.jstech.agents.client.terminal.CodeTerminal;
import dev.jstech.agents.client.terminal.TomeTerminal;
import dev.jstech.agents.client.window.AgentWindow;
import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.model.Brand;
import dev.jstech.computers.api.client.DesktopApps;
import dev.jstech.computers.api.client.TerminalPrograms;
import dev.jstech.computers.host.IHostAddress;

/** The agents' programs opened last, for a test to look into; each is the very one the player's click opens. */
final class Opened {

    private static AgentWindow window;
    private static CodeTerminal code;
    private static TomeTerminal tome;

    private Opened() {
    }

    static void remember() {
        for (final Brand brand : Brand.values()) {
            DesktopApps.register(AgentsContent.window(brand), false, (host, monitor, desktop) -> {
                window = new AgentWindow(IHostAddress.of(host), brand);
                return window;
            });
        }
        for (final Brand brand : new Brand[] {Brand.BRENT, Brand.ORION}) {
            TerminalPrograms.register(AgentsContent.terminal(brand), () -> {
                code = new CodeTerminal(brand);
                return code;
            });
        }
        TerminalPrograms.register(AgentsContent.terminal(Brand.GFT), () -> {
            tome = new TomeTerminal();
            return tome;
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
