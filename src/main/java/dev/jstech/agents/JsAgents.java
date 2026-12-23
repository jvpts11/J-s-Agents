/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents;

import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.net.AgentsNet;
import dev.jstech.agents.server.AgentsCommand;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.computers.api.ComputersRegisterEvent;
import dev.jstech.core.datagen.ContentData;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * J's Agents: Brent, GFT and Orion on the computers of J's Computers. Their models are found in the world and run on
 * the network's machines; what they say comes from a real provider the player, or the server's owner, sets up.
 */
@Mod(JsAgents.MODID)
public final class JsAgents {

    public static final String MODID = "jsagents";

    public JsAgents(final IEventBus modBus) {
        AgentsContent.CONTENT.register(modBus);
        modBus.addListener(ComputersRegisterEvent.class, AgentsContent::computers);
        modBus.addListener(RegisterPayloadHandlersEvent.class, AgentsNet::register);
        modBus.addListener(GatherDataEvent.class, event -> ContentData.gather(event, AgentsContent.CONTENT));
        NeoForge.EVENT_BUS.addListener(ServerStartingEvent.class, event -> AgentsServer.start(event.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> AgentsServer.stop());
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> AgentsServer.tick());
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class,
                event -> AgentsServer.left(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class,
                event -> AgentsCommand.register(event.getDispatcher()));
    }

    /** A name in the mod's namespace. */
    public static ResourceLocation id(final String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
