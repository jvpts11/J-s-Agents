/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

/** The buttons of the mod's own screens. */
final class ScreenButtons {

    private ScreenButtons() {
    }

    /** Draws one, as wide as its words want; how wide it came out. */
    static int draw(final Pen pen, final ScreenLook.Colours c, final int x, final int y, final String words,
                    final boolean main, final Runnable then) {
        final int w = pen.width(words) + 16;
        final boolean on = pen.over(x, y, w, 14);
        pen.box(x, y, w, 14, main ? c.accent() : on ? c.line() : c.picked(), main ? c.accent() : c.line());
        pen.words(words, x + 8, y + 3, main ? c.onAccent() : c.words());
        pen.spot(x, y, w, 14, then);
        return w;
    }
}
