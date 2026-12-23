/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.yard;

import dev.jstech.agents.JsAgents;
import dev.jstech.computers.config.ComputersServerConfig;
import dev.jstech.testkit.gametest.Arenas;
import net.minecraft.gametest.framework.GameTestServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/** What the tests in the game stand on: their arena, and computers that draw no energy for want of a line. */
public final class YardSetup {

    /** The arena of every test, wide enough for a yard. */
    public static final String ARENA = "yard";

    /** The arena of the tests that need two networks and the line between them. */
    public static final String CAMPUS = "campus";

    private static final String CLIENT_TESTS = "jstestkit.clienttests";

    private YardSetup() {
    }

    /** What is set as the mod is made. */
    @EventBusSubscriber(modid = JsAgents.MODID)
    public static final class OnMod {

        private OnMod() {
        }

        @SubscribeEvent
        public static void onConstruct(final FMLConstructModEvent event) {
            Arenas.declare(JsAgents.MODID, ARENA, 10, 6, 6);
            Arenas.declare(JsAgents.MODID, CAMPUS, 15, 6, 12);
        }
    }

    /** What is set as a server of the tests starts. */
    @EventBusSubscriber(modid = JsAgents.MODID)
    public static final class OnGame {

        private OnGame() {
        }

        @SubscribeEvent
        public static void onStarting(final ServerStartingEvent event) {
            if (event.getServer() instanceof GameTestServer || Boolean.getBoolean(CLIENT_TESTS)) {
                ComputersServerConfig.FILE.set(ComputersServerConfig.DRAW_ENERGY, false);
            }
        }
    }
}
