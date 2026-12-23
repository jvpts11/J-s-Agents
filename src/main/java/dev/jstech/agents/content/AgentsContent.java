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
import dev.jstech.agents.server.duty.AgentSite;
import dev.jstech.agents.server.duty.DutyWork;
import dev.jstech.computers.api.ComputersRegisterEvent;
import dev.jstech.computers.api.ai.LanguageModelDef;
import dev.jstech.computers.os.HostScope;
import dev.jstech.computers.os.Platform;
import dev.jstech.computers.os.ProgramKind;
import dev.jstech.computers.os.ProgramSpec;
import dev.jstech.computers.os.SoftwareHouse;
import dev.jstech.core.content.ModContent;
import dev.jstech.core.jstechseries.tier.HardwareEra;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/** What the mod brings to the computers: the fourteen models, the agents' windows and their terminal programs. */
public final class AgentsContent {

    public static final ModContent CONTENT = new ModContent(JsAgents.MODID);

    /** The systems with a prompt modern enough for them: every Frames, Linux, BSD and quinceOS of their era. */
    private static final Set<Platform> SYSTEMS = Set.of(Platform.FRAMES, Platform.LINUX, Platform.FREEBSD,
            Platform.OPENBSD, Platform.NETBSD, Platform.QUINCE);
    private static final Map<Brand, SoftwareHouse> HOUSES = Map.of(
            Brand.BRENT, new SoftwareHouse("Neurotic", "Neurotic PBC"),
            Brand.GFT, new SoftwareHouse("ClosedAI", "ClosedAI, Inc."),
            Brand.ORION, new SoftwareHouse("Doodle", "Doodle LLC"));
    /* The colour of the tile each agent's models sit on in the network's list of models, and what stands on it. */
    private static final Map<Brand, String> TILES = Map.of(Brand.BRENT, "#e0d6c4", Brand.GFT, "#dadada", Brand.ORION,
            "#d3e3fd");
    private static final Map<Brand, String> MARKS = Map.of(Brand.BRENT, "item:minecraft:feather", Brand.GFT,
            "item:minecraft:ender_pearl", Brand.ORION, "item:minecraft:nether_star");
    private static final int WINDOW_MB = 180;
    private static final int TERMINAL_MB = 60;
    private static final int WINDOW_RAM = 220;
    private static final int TERMINAL_RAM = 80;

    private AgentsContent() {
    }

    /** The agent's window, among a computer's programs. */
    public static ResourceLocation window(final Brand brand) {
        return JsAgents.id(brand.id());
    }

    /** The agent's program for the terminal. */
    public static ResourceLocation terminal(final Brand brand) {
        return JsAgents.id(switch (brand) {
            case BRENT -> "brent_code";
            case GFT -> "tome";
            case ORION -> "orion_cli";
        });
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
        final AgentSite site = new AgentSite();
        for (final Brand brand : Brand.values()) {
            event.program(windowed(brand));
            event.program(typed(brand));
            event.shellCommand(new AgentCommand(brand));
            event.work(terminal(brand), new DutyWork(brand));
            event.site(terminal(brand), site);
        }
    }

    private static ProgramSpec windowed(final Brand brand) {
        return program(window(brand), brand.id() + "-desktop", brand, ProgramTexts.window(brand), WINDOW_MB,
                WINDOW_RAM);
    }

    private static ProgramSpec typed(final Brand brand) {
        return program(terminal(brand), brand.command(), brand, ProgramTexts.terminal(brand), TERMINAL_MB,
                TERMINAL_RAM);
    }

    private static ProgramSpec program(final ResourceLocation id, final String command, final Brand brand,
                                       final ProgramTexts.Says says, final int disk, final int memory) {
        return ProgramSpec.of(id, command, false, SYSTEMS, disk, ProgramKind.APP, 0, HostScope.ANY)
                .named(says.name().english()).described(says.does().english()).withMinEra(HardwareEra.STANDARD)
                .withEra(HardwareEra.ADVANCED).withHouse(HOUSES.get(brand)).withRam(memory);
    }
}
