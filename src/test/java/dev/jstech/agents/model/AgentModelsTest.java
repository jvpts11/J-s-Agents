/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class AgentModelsTest {

    /*
     * The ids worlds and settings have kept since each came out. One is never renamed or dropped: the disks players
     * found name it, their computers have it loaded and their providers are set for it.
     */
    private static final List<String> KEPT = List.of("ode", "poem", "masterpiece", "epic", "legend", "gft_tiny",
            "gft_medium", "gft_large", "gft_big_chungus", "orion_nano", "orion_flash_lite", "orion_flash", "orion_pro",
            "orion_ultra");
    private static final List<String> BRANDS = List.of("brent", "gft", "orion");

    @Test
    void of_findsEveryModelAWorldMayHold() {
        for (final String id : KEPT) {
            assertTrue(AgentModels.of(id).isPresent(), id);
        }
    }

    @Test
    void all_areKeptFromTheirFirstRelease() {
        // A new one is added to the list above in the release it comes out with.
        assertEquals(KEPT, AgentModels.ALL.stream().map(AgentModel::id).toList());
    }

    @Test
    void brands_keepTheirIds() {
        assertEquals(BRANDS, List.of(Brand.values()).stream().map(Brand::id).toList());
    }
}
