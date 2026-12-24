/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * A picture an agent draws itself, from shapes named one a line, for a provider with no model of pictures: what makes
 * it possible for every agent that can only write.
 *
 * @param width  how many pixels across
 * @param height how many down
 * @param argb   its pixels, row by row from the top left
 */
public record Drawing(int width, int height, int[] argb) {

    private static final int WIDE = 128;
    private static final int WIDE_TALL = 72;
    private static final int SQUARE = 96;
    private static final int MOST_SHAPES = 400;
    /* A model that loops may write a shape with tens of thousands of corners, each tried against every pixel. */
    private static final int MOST_NUMBERS = 256;
    private static final int MOST_SCRIPT = 64_000;
    private static final int MOST_LINE = 60;
    private static final int OPAQUE = 0xFF << 24;

    /** A picture of any size, brought down to the most a paint program of the game takes when it is larger. */
    public static Drawing scaled(final int width, final int height, final int[] argb) {
        final int longest = Math.max(width, height);
        if (longest <= WIDE) {
            return new Drawing(width, height, argb.clone());
        }
        final int across = Math.max(1, width * WIDE / longest);
        final int down = Math.max(1, height * WIDE / longest);
        final int[] out = new int[across * down];
        for (int at = 0; at < out.length; at++) {
            final int x = at % across;
            final int y = at / across;
            out[at] = mean(argb, width, (int) ((long) x * width / across), (int) ((long) (x + 1) * width / across),
                    (int) ((long) y * height / down), (int) ((long) (y + 1) * height / down));
        }
        return new Drawing(across, down, out);
    }

    /** The picture {@code script} draws, or empty when no line of it draws anything. */
    public static Optional<Drawing> of(final String script, final boolean wide) {
        final Drawing out = new Drawing(wide ? WIDE : SQUARE, wide ? WIDE_TALL : SQUARE,
                new int[wide ? WIDE * WIDE_TALL : SQUARE * SQUARE]);
        Arrays.fill(out.argb, OPAQUE | 0xFFFFFF);
        int drawn = 0;
        for (final String line : lines(script)) {
            if (drawn < MOST_SHAPES && out.shape(line.strip().toLowerCase(Locale.ROOT))) {
                drawn++;
            }
        }
        return drawn == 0 ? Optional.empty() : Optional.of(out);
    }

    /** Says which lines of {@code script} drew nothing, for whoever wrote it to put right; empty when all of them did. */
    public static String missed(final String script, final boolean wide) {
        final Drawing onto = new Drawing(wide ? WIDE : SQUARE, wide ? WIDE_TALL : SQUARE,
                new int[wide ? WIDE * WIDE_TALL : SQUARE * SQUARE]);
        int drawn = 0;
        int missed = 0;
        String first = "";
        for (final String line : lines(script)) {
            if (drawn < MOST_SHAPES && onto.shape(line.strip().toLowerCase(Locale.ROOT))) {
                drawn++;
            } else if (!line.isBlank()) {
                first = missed++ == 0 ? line.strip() : first;
            }
        }
        return missed == 0 ? "" : missed + " lines of the drawing drew nothing, the first: "
                + first.substring(0, Math.min(first.length(), MOST_LINE));
    }

    private static String[] lines(final String script) {
        return script.substring(0, Math.min(script.length(), MOST_SCRIPT)).split("[\\n|]");
    }

    /* Draws one line's shape; false for a line that names none, which is passed over as a model's slip. */
    private boolean shape(final String line) {
        final String[] words = line.split("[\\s,]+");
        if (words.length > MOST_NUMBERS) {
            return false;
        }
        final List<Integer> at = new ArrayList<>();
        final List<Integer> colours = new ArrayList<>();
        for (int i = 1; i < words.length; i++) {
            try {
                if (words[i].startsWith("#")) {
                    colours.add(OPAQUE | colour(words[i].substring(1)));
                } else {
                    at.add((int) Math.round(Double.parseDouble(words[i])));
                }
            } catch (final NumberFormatException slip) {
                return false;
            }
        }
        if (colours.isEmpty()) {
            return false;
        }
        final int ink = colours.getFirst();
        return switch (words[0]) {
            case "sky" -> {
                sky(ink, colours.getLast());
                yield true;
            }
            case "rect" -> at.size() >= 4 && rect(at.get(0), at.get(1), at.get(2), at.get(3), ink);
            case "circle" -> at.size() >= 3 && circle(at.get(0), at.get(1), at.get(2), ink);
            case "line" -> at.size() >= 4 && line(at.get(0), at.get(1), at.get(2), at.get(3), ink);
            case "poly" -> at.size() >= 6 && poly(at, ink);
            case "dots" -> at.size() >= 2 && dots(at, ink);
            default -> false;
        };
    }

    private void sky(final int top, final int bottom) {
        for (int y = 0; y < height; y++) {
            final int row = mixed(top, bottom, y, Math.max(1, height - 1));
            Arrays.fill(argb, y * width, (y + 1) * width, row);
        }
    }

    private boolean rect(final int x, final int y, final int w, final int h, final int ink) {
        for (int row = Math.max(0, y); row < Math.min(height, (long) y + h); row++) {
            for (int column = Math.max(0, x); column < Math.min(width, (long) x + w); column++) {
                argb[row * width + column] = ink;
            }
        }
        return true;
    }

    private boolean circle(final int cx, final int cy, final int r, final int ink) {
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                final long dx = (long) column - cx;
                final long dy = (long) row - cy;
                if (dx * dx + dy * dy <= (long) r * r) {
                    argb[row * width + column] = ink;
                }
            }
        }
        return true;
    }

    private boolean line(final int x0, final int y0, final int x1, final int y1, final int ink) {
        final long steps = Math.max(Math.abs((long) x1 - x0), Math.abs((long) y1 - y0));
        // A line that runs far off the canvas is a slip, and would take as long to walk as it is long.
        if (steps > 4L * (width + height)) {
            return false;
        }
        for (long i = 0; i <= steps; i++) {
            dot((int) (x0 + (steps == 0 ? 0 : (x1 - x0) * i / steps)),
                    (int) (y0 + (steps == 0 ? 0 : (y1 - y0) * i / steps)), ink);
        }
        return true;
    }

    private boolean poly(final List<Integer> at, final int ink) {
        final int corners = at.size() / 2;
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                boolean inside = false;
                for (int i = 0, j = corners - 1; i < corners; j = i++) {
                    final double yi = at.get(2 * i + 1);
                    final double yj = at.get(2 * j + 1);
                    if (yi > row != yj > row && column < (at.get(2 * j) - at.get(2 * i)) * (row - yi) / (yj - yi)
                            + at.get(2 * i)) {
                        inside = !inside;
                    }
                }
                if (inside) {
                    argb[row * width + column] = ink;
                }
            }
        }
        return true;
    }

    private boolean dots(final List<Integer> at, final int ink) {
        for (int i = 0; i + 1 < at.size(); i += 2) {
            dot(at.get(i), at.get(i + 1), ink);
        }
        return true;
    }

    private void dot(final int x, final int y, final int ink) {
        if (x >= 0 && x < width && y >= 0 && y < height) {
            argb[y * width + x] = ink;
        }
    }

    private static int colour(final String hex) {
        if (hex.length() == 3) {
            final int short3 = Integer.parseInt(hex, 16);
            return (short3 >> 8 & 0xF) * 0x110000 | (short3 >> 4 & 0xF) * 0x1100 | (short3 & 0xF) * 0x11;
        }
        if (hex.length() != 6) {
            throw new NumberFormatException(hex);
        }
        return Integer.parseInt(hex, 16);
    }

    private static int mixed(final int from, final int to, final int part, final int whole) {
        int out = OPAQUE;
        for (int shift = 0; shift <= 16; shift += 8) {
            final int a = from >> shift & 0xFF;
            final int b = to >> shift & 0xFF;
            out |= a + (b - a) * part / whole << shift;
        }
        return out;
    }

    /* The colour of a block of pixels taken together. */
    private static int mean(final int[] argb, final int width, final int x0, final int x1, final int y0,
                            final int y1) {
        final long[] sums = new long[4];
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                for (int channel = 0; channel < sums.length; channel++) {
                    sums[channel] += argb[y * width + x] >>> channel * 8 & 0xFF;
                }
            }
        }
        int out = 0;
        for (int channel = 0; channel < sums.length; channel++) {
            out |= Math.toIntExact(sums[channel] / Math.max(1L, (long) (x1 - x0) * (y1 - y0))) << channel * 8;
        }
        return out;
    }
}
