/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class DitherTest {

    @Test
    void of_leavesFlatColoursAndTheirEdgesAlone() {
        final Drawing flat = Drawing.of("rect 0 0 128 72 #204060\nrect 20 20 30 30 #ff8800", true).orElseThrow();

        assertArrayEquals(flat.argb(), Dither.of(flat).argb());
    }

    @Test
    void of_setsAFadeApartAroundItsOwnColours() {
        final Drawing sky = Drawing.of("sky #0b1030 #6b4a7a\ndots #0b1030 0 0", true).orElseThrow();
        final Drawing apart = Dither.of(sky);

        assertTrue(IntStream.range(0, sky.argb().length).anyMatch(at -> sky.argb()[at] != apart.argb()[at]));
        // Taken together the pixels are as bright as they were: each square of the pattern pushes up as much as down.
        assertEquals(red(sky, 40), red(apart, 40), 2.0);
    }

    @Test
    void scaled_bringsALargePictureDownWithItsProportions() {
        final int[] argb = IntStream.range(0, 1_024 * 512).map(at -> at % 2 == 0 ? 0xFF000000 : 0xFF646464).toArray();
        final Drawing small = Drawing.scaled(1_024, 512, argb);

        assertEquals(128, small.width());
        assertEquals(64, small.height());
        assertEquals(0xFF323232, small.argb()[0], "each pixel is the mean of those it stands for");
        assertEquals(100, Drawing.scaled(100, 50, new int[5_000]).width(), "a small one is left as it is");
    }

    /* The mean red of four rows of the pattern, from that row on. */
    private static double red(final Drawing in, final int row) {
        return IntStream.range(row * in.width(), (row + 4) * in.width()).map(at -> in.argb()[at] >> 16 & 0xFF)
                .average().orElseThrow();
    }
}
