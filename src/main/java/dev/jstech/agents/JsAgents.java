/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents;

import dev.jstech.agents.content.AgentsContent;
import dev.jstech.computers.api.ComputersRegisterEvent;
import dev.jstech.core.datagen.ContentData;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.data.event.GatherDataEvent;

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
        modBus.addListener(GatherDataEvent.class, event -> ContentData.gather(event, AgentsContent.CONTENT));
    }

    /** A name in the mod's namespace. */
    public static ResourceLocation id(final String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
