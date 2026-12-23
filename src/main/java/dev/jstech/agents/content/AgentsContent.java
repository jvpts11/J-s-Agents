/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.content;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.computers.api.ComputersRegisterEvent;
import dev.jstech.computers.api.ai.LanguageModelDef;
import dev.jstech.core.content.ModContent;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/** What the mod brings to the computers: the agents' fourteen models. */
public final class AgentsContent {

    public static final ModContent CONTENT = new ModContent(JsAgents.MODID);

    /* The colour of the tile each agent's models sit on in the network's list of models, and what stands on it. */
    private static final Map<Brand, String> TILES = Map.of(Brand.BRENT, "#e0d6c4", Brand.GFT, "#dadada", Brand.ORION,
            "#d3e3fd");
    private static final Map<Brand, String> MARKS = Map.of(Brand.BRENT, "item:minecraft:feather", Brand.GFT,
            "item:minecraft:ender_pearl", Brand.ORION, "item:minecraft:nether_star");

    private AgentsContent() {
    }

    /** The agents' model of that id, or empty for any other mod's. */
    public static Optional<AgentModel> model(final ResourceLocation id) {
        return JsAgents.MODID.equals(id.getNamespace()) ? AgentModels.of(id.getPath()) : Optional.empty();
    }

    /** Hands it all to J's Computers. */
    public static void computers(final ComputersRegisterEvent event) {
        for (final AgentModel model : AgentModels.ALL) {
            event.languageModel(new LanguageModelDef(JsAgents.id(model.id()), model.shown(),
                    MARKS.get(model.brand()), TILES.get(model.brand()), model.parameters(), model.window(),
                    model.tokens()));
        }
    }
}
