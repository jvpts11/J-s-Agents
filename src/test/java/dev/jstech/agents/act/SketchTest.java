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

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class SketchTest {

    @Test
    void of_tellsLightFromDarkAPlaceAtATime() {
        final List<String> lines = Sketch.of(halves(96, 96)).lines().toList();

        final String line = lines.getFirst();
        assertEquals("@".repeat(48), line.stripLeading(), "light at the right half");
        assertEquals(48, line.length() - line.stripLeading().length(), "and nothing at the dark one");
        assertEquals(48 + 1, lines.size(), "half as many lines as it is tall, and one for its colours");
    }

    @Test
    void of_saysWhichColoursThereIsMostOf() {
        final String colours = Sketch.of(halves(64, 64)).lines().toList().getLast();

        assertTrue(colours.contains("#000000 (50%)") && colours.contains("#ffffff (50%)"), colours);
    }

    @Test
    void of_drawsAPictureOfFewPixelsToo() {
        final int[] one = {0xFFFFFFFF};

        assertEquals("@", Sketch.of(new Drawing(1, 1, one)).lines().toList().getFirst());
    }

    private static Drawing halves(final int width, final int height) {
        final int[] argb = new int[width * height];
        Arrays.setAll(argb, at -> at % width < width / 2 ? 0xFF000000 : 0xFFFFFFFF);
        return new Drawing(width, height, argb);
    }
}
