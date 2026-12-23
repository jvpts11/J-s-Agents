/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

/**
 * Makes a picture ready for a paint program's few colours: where one colour fades into another, the pixels are set
 * apart in a small pattern, so the fade is still one with six steps of each colour in place of 256. What is of one
 * flat colour is left flat.
 */
public final class Dither {

    /*
     * How far apart two pixels are pushed: half of what the palette's steps of red, green and blue are apart. A whole
     * step would weave the two colours together all along the fade, which a wallpaper shows as a chequered sheet.
     */
    private static final int PUSH = 26;
    /* The order the pixels of a square of four by four take the next step in. */
    private static final int[] ORDER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    private static final int SIDE = 4;
    /* How far round a pixel a fade is looked for, and how much two colours differ at most in one. */
    private static final int REACH = 4;
    private static final int FADE = 24;

    private Dither() {
    }

    public static Drawing of(final Drawing from) {
        final int[] in = from.argb();
        final int[] out = in.clone();
        for (int at = 0; at < in.length; at++) {
            final int x = at % from.width();
            final int y = at / from.width();
            if (fades(from, x, y)) {
                final int push = (ORDER[y % SIDE * SIDE + x % SIDE] * 2 + 1 - ORDER.length) * PUSH
                        / (ORDER.length * 2);
                out[at] = in[at] & 0xFF << 24 | pushed(in[at] >> 16, push) << 16 | pushed(in[at] >> 8, push) << 8
                        | pushed(in[at], push);
            }
        }
        return new Drawing(from.width(), from.height(), out);
    }

    private static int pushed(final int channel, final int by) {
        return Math.clamp((channel & 0xFF) + by, 0, 0xFF);
    }

    /* Whether a colour near that one is almost the same and not quite. */
    private static boolean fades(final Drawing in, final int x, final int y) {
        for (int step = 1; step <= REACH; step++) {
            if (fades(in, x, y, x, y - step) || fades(in, x, y, x, y + step) || fades(in, x, y, x - step, y)
                    || fades(in, x, y, x + step, y)) {
                return true;
            }
        }
        return false;
    }

    private static boolean fades(final Drawing in, final int x, final int y, final int nearX, final int nearY) {
        if (nearX < 0 || nearY < 0 || nearX >= in.width() || nearY >= in.height()) {
            return false;
        }
        final int one = in.argb()[y * in.width() + x];
        final int other = in.argb()[nearY * in.width() + nearX];
        int most = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            most = Math.max(most, Math.abs((one >> shift & 0xFF) - (other >> shift & 0xFF)));
        }
        return most > 0 && most <= FADE;
    }
}
