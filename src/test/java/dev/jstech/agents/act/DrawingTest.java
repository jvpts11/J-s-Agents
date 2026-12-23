/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DrawingTest {

    @Test
    void of_drawsEachShapeOverTheOnesBeforeIt() {
        final Drawing drawing = Drawing.of("sky #000000 #0000ff\nrect 10 10 20 5 #ff0000\ncircle 64 36 4 #fff\n"
                + "dots #00ff00 0 0 1 0", true).orElseThrow();

        assertEquals(128, drawing.width());
        assertEquals(72, drawing.height());
        assertEquals(0xFF00FF00, at(drawing, 0, 0));
        assertEquals(0xFF000000, at(drawing, 5, 0));
        assertEquals(0xFF0000FF, at(drawing, 5, 71));
        assertEquals(0xFFFF0000, at(drawing, 29, 14));
        assertEquals(0xFFFFFFFF, at(drawing, 64, 36));
    }

    @Test
    void of_passesOverLinesThatDrawNothing() {
        assertTrue(Drawing.of("a sunset please\nrect 1 2 #ff0000\ncircle x y z #fff", false).isEmpty());
        assertTrue(Drawing.of("", true).isEmpty());
        assertEquals(96, Drawing.of("hello\nrect 0 0 1 1 #ff0000", false).orElseThrow().height());
    }

    @Test
    void of_staysOnItsCanvas() {
        final Drawing drawing = Drawing.of("rect -5 -5 2147483647 2147483647 #123456\nline -10 0 500 71 #ffffff\n"
                + "poly #ff0000 -20 -20 200 -20 64 200\ncircle 0 0 2147483647 #0000ff\nline 0 0 2147483647 5 #ffffff",
                true).orElseThrow();

        assertEquals(0xFF0000FF, at(drawing, 100, 70));
    }

    private static int at(final Drawing drawing, final int x, final int y) {
        return drawing.argb()[y * drawing.width() + x];
    }
}
