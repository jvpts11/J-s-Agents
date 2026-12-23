/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.JsAgents;
import dev.jstech.core.palette.Palette;
import dev.jstech.core.palette.PaletteHolder;
import dev.jstech.core.palette.Palettes;

/** The colours of the mod's own screens: the dark glass of the series' own. */
@PaletteHolder
final class ScreenLook {

    /**
     * @param shade   what darkens the game behind them
     * @param screen  their ground
     * @param rail    the ground of the bar and of the list at the left
     * @param line    the lines between things
     * @param accent  what is picked, and the main button
     * @param words   the words
     * @param dim     words that matter less
     * @param picked  the ground of what is picked
     * @param field   the ground of what is written in
     * @param onAccent words on the main button
     * @param good    what went well
     * @param bad     what did not
     * @param warning what to be careful of
     */
    record Colours(int shade, int screen, int rail, int line, int accent, int words, int dim, int picked, int field,
                   int onAccent, int good, int bad, int warning) {
    }

    static final Palette<Colours> PALETTE = Palettes.declare(JsAgents.MODID, "screen/providers",
            new Colours(0xAA000000, 0xFF0B0E13, 0xFF0E131A, 0xFF1D2530, 0xFF39D6C4, 0xFFCDD6E2, 0xFF7D8A9C, 0xFF15212A,
                    0xFF0A0E14, 0xFF05070A, 0xFF5FE07A, 0xFFEF6A5A, 0xFFF0B23A));

    private ScreenLook() {
    }
}
