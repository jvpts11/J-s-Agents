/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.client.terminal.CodeTerminal;
import dev.jstech.agents.client.terminal.TomeTerminal;
import dev.jstech.agents.client.window.AgentWindow;
import dev.jstech.agents.client.window.ProvidersScreen;
import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.model.Brand;
import dev.jstech.computers.api.client.AutopilotAnswerers;
import dev.jstech.computers.api.client.DesktopApps;
import dev.jstech.computers.api.client.DesktopProgram;
import dev.jstech.computers.api.client.IDesktopProgramFactory;
import dev.jstech.computers.api.client.TerminalPrograms;
import dev.jstech.computers.host.IHostAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** What the mod adds to a player's game: the agents' windows and terminals, and the screen of their providers. */
@Mod(value = JsAgents.MODID, dist = Dist.CLIENT)
public final class JsAgentsClient {

    public JsAgentsClient(final IEventBus modBus, final ModContainer container) {
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(JsAgentsClient::setUp));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> Links.tick());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> Links.leave());
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> ProvidersScreen.alone(parent));
    }

    private static void setUp() {
        Links.open();
        for (final Brand brand : Brand.values()) {
            DesktopApps.register(AgentsContent.window(brand), false, new Window(brand));
        }
        TerminalPrograms.register(AgentsContent.terminal(Brand.BRENT), () -> new CodeTerminal(Brand.BRENT));
        TerminalPrograms.register(AgentsContent.terminal(Brand.ORION), () -> new CodeTerminal(Brand.ORION));
        TerminalPrograms.register(AgentsContent.terminal(Brand.GFT), TomeTerminal::new);
        AutopilotAnswerers.register(new AutopilotHand());
    }

    /** Opens an agent's window, on a computer that stands somewhere and on one that is carried. */
    private record Window(Brand brand) implements IDesktopProgramFactory {

        @Override
        public DesktopProgram create(final BlockPos host, final BlockPos monitor, final ResourceLocation desktop) {
            return new AgentWindow(IHostAddress.of(host), brand);
        }

        @Override
        public DesktopProgram create(final IHostAddress host, final IHostAddress monitor,
                                     final ResourceLocation desktop) {
            return new AgentWindow(host, brand);
        }
    }
}
