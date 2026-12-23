/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jstech.core.gui.layout.GuiLayout;
import org.junit.jupiter.api.Test;

class WindowLayoutTest {

    /* A desktop's whole room, a window as it opens, and two a player made small. */
    private static final int[][] SIZES = {{506, 240}, {458, 238}, {400, 230}, {260, 170}, {200, 130}};
    private static final int LINE = 10;

    @Test
    void layout_holdsEverythingApartAtEverySize() {
        for (final int[] size : SIZES) {
            for (final boolean project : new boolean[] {false, true}) {
                final WindowLayout window = new WindowLayout(size[0], size[1], project);
                // The box written in with one line, and with as many as it grows to, a file named under them.
                for (final int input : new int[] {WindowLayout.INPUT, WindowLayout.INPUT + WindowLayout.CHIPS
                        + (window.lines() - 1) * LINE}) {
                    final GuiLayout layout = window.layout(input);

                    assertTrue(layout.isClean(), size[0] + "x" + size[1] + " with " + input + ": "
                            + layout.overlaps() + layout.outOfBounds());
                }
            }
        }
    }

    @Test
    void middle_keepsToAColumnInAWideWindow() {
        final WindowLayout wide = new WindowLayout(900, 400, false);

        assertEquals(WindowLayout.COLUMN, wide.middleWidth());
        assertEquals(wide.middleX() - WindowLayout.SIDE, 900 - wide.middleX() - wide.middleWidth(), 1,
                "as much room at one side of it as at the other");
    }

    @Test
    void middle_isNeverSqueezedByWhatStandsBesideIt() {
        for (int width = 200; width <= 512; width++) {
            final WindowLayout layout = new WindowLayout(width, 200, true);

            assertTrue(layout.middleWidth() >= 120, "at " + width + " the conversation has " + layout.middleWidth());
        }
    }
}
