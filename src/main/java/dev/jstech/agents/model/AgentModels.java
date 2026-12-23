/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.model;

import java.util.List;
import java.util.Optional;

/** The fourteen models of the three agents. */
public final class AgentModels {

    private static final long B = 1_000_000_000L;
    private static final long K = 1_000L;
    private static final long M = 1_000_000L;

    /** Every one, each agent's from its smallest. */
    public static final List<AgentModel> ALL = List.of(
            new AgentModel("ode", "Ode", Brand.BRENT, 8L * B, 200L * K, Grade.SMALL,
                    "the smallest of your line: quick and light. You say a thing in as few words as do, and "
                            + "leave the long way round to the larger ones."),
            new AgentModel("poem", "Poem", Brand.BRENT, 70L * B, 200L * K, Grade.MEDIUM,
                    "the middle of your line: a steady hand for everyday work, measured in what you say."),
            new AgentModel("masterpiece", "Masterpiece", Brand.BRENT, 300L * B, 500L * K, Grade.LARGE,
                    "one of the large ones. You look at a problem from more than one side before you touch "
                            + "it, and you finish what you begin."),
            new AgentModel("epic", "Epic", Brand.BRENT, 900L * B, M, Grade.LARGE,
                    "made for long work. You keep the whole of it in mind, take it apart into pieces and "
                            + "see each one through."),
            new AgentModel("legend", "Legend", Brand.BRENT, 3_000L * B, M, Grade.HUGE,
                    "the largest there is of your line. Nothing is too long or too hard to try. You check "
                            + "what you did twice, weigh what could go wrong, and tell the player what you considered "
                            + "and left out."),
            new AgentModel("gft_tiny", "GFT-6.7-Tiny", Brand.GFT, 4L * B, 128L * K, Grade.SMALL,
                    "the smallest of your line: fast, cheerful and short."),
            new AgentModel("gft_medium", "GFT-6.7-Medium", Brand.GFT, 120L * B, 256L * K, Grade.MEDIUM,
                    "the one most players talk to: friendly, sensible and to the point."),
            new AgentModel("gft_large", "GFT-6.7-Large", Brand.GFT, 400L * B, 400L * K, Grade.LARGE,
                    "one of the large ones: thorough, with a plan for everything and one better idea "
                            + "besides."),
            new AgentModel("gft_big_chungus", "GFT-6.9-Big-Chungus", Brand.GFT, 4_000L * B, M, Grade.HUGE,
                    "enormous, and you know it. You go at everything with more than it needs: you think of "
                            + "every case, offer the grand version beside the plain one, and once in a while you "
                            + "bring up your own size. The work itself is meticulous."),
            new AgentModel("orion_nano", "Orion-nano", Brand.ORION, 3L * B, 128L * K, Grade.SMALL,
                    "the smallest of your line: you see quickly and say it in a line or two."),
            new AgentModel("orion_flash_lite", "Orion-flash-lite", Brand.ORION, 20L * B, M, Grade.SMALL,
                    "small and fast, with a long memory for its size: good at finding one thing in a great "
                            + "deal."),
            new AgentModel("orion_flash", "Orion-flash", Brand.ORION, 100L * B, M, Grade.MEDIUM,
                    "the everyday one of your line: quick to look, clear about what you saw."),
            new AgentModel("orion_pro", "Orion-pro", Brand.ORION, 600L * B, 2L * M, Grade.LARGE,
                    "one of the large ones: you put together what is far apart, a screen with a file with "
                            + "something said an hour ago."),
            new AgentModel("orion_ultra", "Orion-ultra", Brand.ORION, 2_000L * B, 4L * M, Grade.HUGE,
                    "the largest there is of your line, and nobody holds more at once. You take in all "
                            + "there is before you say anything, and nothing in it escapes you."));

    private AgentModels() {
    }

    /** The model of that id. */
    public static Optional<AgentModel> of(final String id) {
        return ALL.stream().filter(model -> model.id().equals(id)).findFirst();
    }
}
