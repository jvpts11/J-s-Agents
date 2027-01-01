/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import dev.jstech.agents.JsAgents;
import dev.jstech.testkit.client.ClientTests;
import java.util.List;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Hands the client tests to the kit that plays them, and has the agents' programs remembered as they open. */
@EventBusSubscriber(modid = JsAgents.MODID, value = Dist.CLIENT)
public final class AgentsClientTests {

    private AgentsClientTests() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            Opened.remember();
            ClientTests.register(JsAgents.MODID, "agents", List.of(WindowClientTests.class,
                    ProvidersClientTests.class, TerminalClientTests.class, AutopilotClientTests.class,
                    HandbookClientTests.class, DutyClientTests.class, WorkingClientTests.class));
            ClientTests.beforeEach(Opened::forget);
        });
    }
}
