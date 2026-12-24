/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jstech.agents.model.Effort;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LeavesTest {

    private static final String HERE = "server play.example.com";

    @TempDir
    private Path home;
    private Leaves leaves;
    private Leaves.Leave keeper;

    @BeforeEach
    void open() {
        leaves = new Leaves(home);
        keeper = leave("keeper");
        assertTrue(leaves.give(keeper));
    }

    @Test
    void of_isGoodWhereItWasGivenAndNowhereElse() {
        assertEquals(Optional.of(keeper), leaves.of(keeper.id(), HERE));
        assertEquals(Optional.empty(), leaves.of(keeper.id(), "server evil.example.com"),
                "whoever read the id elsewhere has nothing by it");
        assertEquals(Optional.empty(), leaves.of(UUID.randomUUID(), HERE));
    }

    @Test
    void give_isReadBackAsItWas() {
        final Leaves again = new Leaves(home);
        again.load();
        assertEquals(leaves.all(), again.all());
    }

    @Test
    void take_isForGood() {
        leaves.take(keeper.id());
        assertFalse(leaves.takes(keeper.id(), 0L));
        final Leaves again = new Leaves(home);
        again.load();
        assertTrue(again.all().isEmpty());
    }

    @Test
    void takes_isHeldForEachAndForAllOfThem() {
        for (int i = 0; i < Leaves.AN_HOUR; i++) {
            assertTrue(leaves.takes(keeper.id(), 0L));
        }
        assertFalse(leaves.takes(keeper.id(), 1L));
        int others = 0;
        for (int i = 0; i < 5; i++) {
            final Leaves.Leave other = leave("other-" + i);
            leaves.give(other);
            for (int j = 0; j < Leaves.AN_HOUR; j++) {
                others += leaves.takes(other.id(), 1L) ? 1 : 0;
            }
        }
        assertEquals(Leaves.ALL_AN_HOUR, Leaves.AN_HOUR + others);
        assertTrue(leaves.takes(keeper.id(), 3_600_001L), "an hour later it goes on");
    }

    private static Leaves.Leave leave(final String name) {
        return new Leaves.Leave(UUID.randomUUID(), name, HERE, "ode", Effort.MEDIUM, "https://api.example.com");
    }
}
