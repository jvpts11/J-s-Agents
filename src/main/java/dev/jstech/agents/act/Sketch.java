/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A picture told in letters, for a model that sees none: how light it is from place to place, a letter to each, and
 * the colours there is most of. It is enough to tell a picture that came out whole from one in pieces.
 */
public final class Sketch {

    /* From dark to light. */
    private static final String LIGHT = " .:-=+*#%@";
    private static final int WIDE = 96;
    private static final int LEAST_TALL = 4;
    private static final int MOST_TALL = 60;
    /* A letter is about twice as tall as it is wide. */
    private static final int TALLER = 2;
    private static final int COLOURS = 6;
    /* Colours this near each other are counted as one. */
    private static final int NEAR = 32;

    private Sketch() {
    }

    /** That picture in lines of letters, and then its colours. */
    public static String of(final Drawing picture) {
        final int columns = Math.min(WIDE, picture.width());
        final int rows = Math.clamp((long) picture.height() * columns / picture.width() / TALLER, LEAST_TALL, MOST_TALL);
        final StringBuilder out = new StringBuilder();
        for (int row = 0; row < rows; row++) {
            final StringBuilder line = new StringBuilder();
            for (int column = 0; column < columns; column++) {
                line.append(letter(picture, column * picture.width() / columns, row * picture.height() / rows,
                        (column + 1) * picture.width() / columns, (row + 1) * picture.height() / rows));
            }
            out.append(line.toString().stripTrailing()).append('\n');
        }
        return out.append("Most of it is ").append(colours(picture)).append('.').toString();
    }

    private static char letter(final Drawing picture, final int fromX, final int fromY, final int toX,
                               final int toY) {
        long light = 0L;
        int count = 0;
        for (int y = Math.min(fromY, picture.height() - 1); y < Math.max(fromY + 1, toY) && y < picture.height(); y++) {
            for (int x = fromX; x < Math.max(fromX + 1, toX) && x < picture.width(); x++) {
                final int colour = picture.argb()[y * picture.width() + x];
                light += (299L * (colour >> 16 & 0xFF) + 587L * (colour >> 8 & 0xFF) + 114L * (colour & 0xFF)) / 1_000L;
                count++;
            }
        }
        return LIGHT.charAt((int) Math.min(LIGHT.length() - 1L, light * LIGHT.length() / Math.max(1L, count * 256L)));
    }

    private static String colours(final Drawing picture) {
        final Map<Integer, Integer> many = new HashMap<>();
        for (final int colour : picture.argb()) {
            many.merge(near(colour >> 16 & 0xFF) << 16 | near(colour >> 8 & 0xFF) << 8 | near(colour & 0xFF), 1,
                    Integer::sum);
        }
        final List<Map.Entry<Integer, Integer>> most = many.entrySet().stream()
                .sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
                .limit(COLOURS).toList();
        return most.stream().map(each -> String.format(Locale.ROOT, "#%06x (%d%%)", each.getKey(),
                each.getValue() * 100 / picture.argb().length)).collect(Collectors.joining(", "));
    }

    private static int near(final int part) {
        return Math.min(0xFF, (part + NEAR / 2) / NEAR * NEAR);
    }
}
