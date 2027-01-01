/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.text.Plain;
import dev.jstech.agents.text.Wrap;
import dev.jstech.core.gui.TextScreen;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * What a terminal program has written so far, line after line: words in their inks, on grounds of their own where they
 * have one, and frames round some of them. The screen shows the last of it.
 */
final class Scroll {

    private final int columns;
    private final List<Line> lines = new ArrayList<>();

    /** The columns a frame takes of a line: its two sides and a blank within each. */
    static final int FRAME = 4;
    /* How far what ends a line stands from what begins it, and what says that words were left out. */
    private static final int APART = 2;
    private static final String MORE = "..";
    private static final char ACROSS = '\u2500';
    private static final String DOWN = "\u2502";

    /** A stretch of one ink, on a ground of its own or, when that is nought, on whatever ground is there. */
    record Run(String text, int ink, int ground) {

        /* Nothing written on a terminal here hides: what a letter would do to the others is written out. */
        Run {
            text = Plain.visible(text);
        }

        Run(final String text, final int ink) {
            this(text, ink, 0);
        }

        /* The same on that ground, unless it has one. */
        private Run on(final int under) {
            return ground == 0 ? new Run(text, ink, under) : this;
        }
    }

    /** One line, no wider than the terminal. */
    record Line(List<Run> runs) {

        /** All its words. */
        String text() {
            final StringBuilder out = new StringBuilder();
            runs.forEach(run -> out.append(run.text()));
            return out.toString();
        }

        private int length() {
            return runs.stream().mapToInt(run -> run.text().length()).sum();
        }
    }

    Scroll(final int columns) {
        this.columns = Math.max(8, columns);
    }

    int columns() {
        return columns;
    }

    List<Line> lines() {
        return lines;
    }

    Scroll blank() {
        lines.add(new Line(List.of()));
        return this;
    }

    /** A blank line, unless the last one is already. */
    Scroll gap() {
        return lines.isEmpty() || lines.getLast().runs().isEmpty() ? this : blank();
    }

    /** One line of stretches; what does not fit is left out. */
    Scroll line(final Run... runs) {
        lines.add(cut(Arrays.asList(runs), columns));
        return this;
    }

    /** One line on that ground from one side to the other. */
    Scroll band(final int ground, final Run... runs) {
        final Line line = cut(Arrays.asList(runs), columns);
        final List<Run> out = new ArrayList<>(line.runs().stream().map(run -> run.on(ground)).toList());
        out.add(new Run(" ".repeat(columns - line.length()), 0xFF << 24, ground));
        lines.add(new Line(out));
        return this;
    }

    /** One line with something at its end, against the right side. */
    Scroll ends(final Run last, final Run... runs) {
        final Line line = shortened(Arrays.asList(runs), Math.max(0, columns - last.text().length()
                - (last.text().isEmpty() ? 0 : APART)));
        final List<Run> out = new ArrayList<>(line.runs());
        out.add(new Run(" ".repeat(Math.max(0, columns - line.length() - last.text().length())), last.ink()));
        out.add(last);
        lines.add(cut(out, columns));
        return this;
    }

    /** Words over as many lines as they take, the first after {@code mark} and the others under it. */
    Scroll words(final String mark, final int markInk, final String text, final int ink) {
        return words(mark, markInk, text, ink, 0);
    }

    /** The same on that ground from one side to the other, unless it is nought. */
    Scroll words(final String mark, final int markInk, final String text, final int ink, final int ground) {
        final String under = " ".repeat(mark.length());
        boolean first = true;
        for (final String some : Wrap.lines(Plain.visible(text), columns - mark.length(), String::length)) {
            final Run[] runs = {new Run(first ? mark : under, markInk), new Run(some, ink)};
            if (ground == 0) {
                line(runs);
            } else {
                band(ground, runs);
            }
            first = false;
        }
        return this;
    }

    /**
     * What another has written, in a frame: {@code inner} is no wider than this less {@link #FRAME}.
     *
     * @param ink   the colour of the frame at each of its columns
     * @param title what stands on its upper side at the left, or null
     * @param right what stands there at the right, or null
     */
    Scroll framed(final Scroll inner, final IntUnaryOperator ink, final Run title, final Run right) {
        final int wide = inner.columns + FRAME;
        final int left = ink.applyAsInt(0);
        final int last = ink.applyAsInt(wide - 1);
        lines.add(new Line(side(wide, '\u250C', '\u2510', ink, title, right)));
        for (final Line line : inner.lines) {
            final List<Run> out = new ArrayList<>(List.of(new Run(DOWN + " ", left)));
            out.addAll(line.runs());
            out.add(new Run(" ".repeat(inner.columns - line.length()) + " " + DOWN, last));
            lines.add(new Line(out));
        }
        lines.add(new Line(side(wide, '\u2514', '\u2518', ink, null, null)));
        return this;
    }

    /** Two of them side by side, that many columns between them, the shorter one's room left empty. */
    Scroll beside(final Scroll left, final Scroll right, final int between) {
        for (int i = 0; i < Math.max(left.lines.size(), right.lines.size()); i++) {
            final Line one = i < left.lines.size() ? left.lines.get(i) : new Line(List.of());
            final List<Run> out = new ArrayList<>(one.runs());
            out.add(new Run(" ".repeat(left.columns - one.length() + between), 0xFF << 24));
            if (i < right.lines.size()) {
                out.addAll(right.lines.get(i).runs());
            }
            lines.add(cut(out, columns));
        }
        return this;
    }

    /** Another's lines, each after {@code indent} blanks. */
    Scroll under(final Scroll other, final int indent) {
        final Run blanks = new Run(" ".repeat(indent), 0xFF << 24);
        for (final Line line : other.lines) {
            final List<Run> out = new ArrayList<>(List.of(blanks));
            out.addAll(line.runs());
            lines.add(cut(out, columns));
        }
        return this;
    }

    /**
     * Puts {@code count} of the lines from the one at {@code from} on a screen, from its row {@code row} down, clear of
     * its edge.
     */
    void on(final TextScreen screen, final int from, final int count, final int row) {
        for (int i = 0; i < count && from + i < lines.size(); i++) {
            int x = TerminalLook.MARGIN;
            for (final Run run : lines.get(from + i).runs()) {
                if (run.ground() == 0) {
                    screen.put(x, row + i, run.text(), run.ink());
                } else {
                    screen.put(x, row + i, run.text(), run.ink(), run.ground());
                }
                x += run.text().length();
            }
        }
    }

    /* Those runs as far as there is room, the last of them ending with a whole word and saying that there was more. */
    private static Line shortened(final List<Run> runs, final int most) {
        if (runs.stream().mapToInt(run -> run.text().length()).sum() <= most) {
            return new Line(runs.stream().filter(run -> !run.text().isEmpty()).toList());
        }
        final List<Run> out = new ArrayList<>(cut(runs, Math.max(0, most - MORE.length())).runs());
        if (!out.isEmpty()) {
            final Run last = out.removeLast();
            final int space = last.text().lastIndexOf(' ');
            out.add(new Run((space > last.text().length() / 2 ? last.text().substring(0, space) : last.text()) + MORE,
                    last.ink(), last.ground()));
        }
        return new Line(out);
    }

    private static Line cut(final List<Run> runs, final int most) {
        final List<Run> out = new ArrayList<>();
        int left = most;
        for (final Run run : runs) {
            final String some = run.text().substring(0, Math.min(left, run.text().length()));
            if (!some.isEmpty()) {
                out.add(new Run(some, run.ink(), run.ground()));
            }
            left -= some.length();
        }
        return new Line(out);
    }

    /* The upper or the lower side of a frame, each stretch of one colour a run. */
    private static List<Run> side(final int wide, final char first, final char last, final IntUnaryOperator ink,
                                  final Run title, final Run right) {
        final char[] glyphs = new char[wide];
        final int[] inks = new int[wide];
        for (int i = 0; i < wide; i++) {
            glyphs[i] = i == 0 ? first : i == wide - 1 ? last : ACROSS;
            inks[i] = ink.applyAsInt(i);
        }
        final int room = wide - 2 * FRAME;
        final int taken = right == null ? 0 : lay(glyphs, inks, right, wide - 4 - right.text().length(), room);
        if (title != null) {
            lay(glyphs, inks, title, 2, room - taken);
        }
        final List<Run> out = new ArrayList<>();
        int from = 0;
        for (int i = 1; i <= wide; i++) {
            if (i == wide || inks[i] != inks[from]) {
                out.add(new Run(new String(glyphs, from, i - from), inks[from]));
                from = i;
            }
        }
        return out;
    }

    /* Writes words over a side, a blank before and after them; how many columns they took. */
    private static int lay(final char[] glyphs, final int[] inks, final Run words, final int at, final int room) {
        final String text = " " + words.text().substring(0, Math.clamp(room, 0, words.text().length())) + " ";
        if (at < 1 || text.length() <= 2) {
            return 0;
        }
        for (int i = 0; i < text.length() && at + i < glyphs.length - 1; i++) {
            glyphs[at + i] = text.charAt(i);
            inks[at + i] = words.ink();
        }
        return text.length() + 1;
    }
}
