/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/** Breaks words into lines of a width, at the spaces between them where there are any. */
public final class Wrap {

    private static final int STRETCH = 32;

    private Wrap() {
    }

    /**
     * A line of a longer text.
     *
     * @param from where it begins in it
     * @param to   where it ends, the space it was broken at left out
     */
    public record Span(int from, int to) {

        public String of(final String text) {
            return text.substring(from, to);
        }
    }

    /** The lines of {@code text}, none wider than {@code width} by {@code measure} unless one letter is. */
    public static List<Span> spans(final String text, final int width, final ToIntFunction<String> measure) {
        final List<Span> out = new ArrayList<>();
        int from = 0;
        while (from <= text.length()) {
            final int end = text.indexOf('\n', from);
            line(text, from, end < 0 ? text.length() : end, width, measure, out);
            if (end < 0) {
                break;
            }
            from = end + 1;
        }
        return out;
    }

    /** The same, each line as its own text. */
    public static List<String> lines(final String text, final int width, final ToIntFunction<String> measure) {
        return spans(text, width, measure).stream().map(span -> span.of(text)).toList();
    }

    /* One line of the text itself, broken as often as it has to be. */
    private static void line(final String text, final int from, final int to, final int width,
                             final ToIntFunction<String> measure, final List<Span> out) {
        int start = from;
        while (to - start > 1) {
            /*
             * Looked for no further than twice as far as fits: measuring all that is left for each line of a long text
             * would take the square of its length, again every time it is drawn.
             */
            int fits = start + 1;
            int past = Math.min(to, start + STRETCH);
            while (past < to && measure.applyAsInt(text.substring(start, past)) <= width) {
                fits = past;
                past = (int) Math.min(to, start + 2L * (past - start));
            }
            if (past == to && measure.applyAsInt(text.substring(start, to)) <= width) {
                break;
            }
            // The width grows with the letters, so how many fit is found by halving.
            while (past - fits > 1) {
                final int middle = (fits + past) >>> 1;
                if (measure.applyAsInt(text.substring(start, middle)) <= width) {
                    fits = middle;
                } else {
                    past = middle;
                }
            }
            final int space = text.lastIndexOf(' ', fits);
            final int end = space > start ? space : fits;
            out.add(new Span(start, end));
            start = space > start ? space + 1 : fits;
        }
        out.add(new Span(start, to));
    }
}
