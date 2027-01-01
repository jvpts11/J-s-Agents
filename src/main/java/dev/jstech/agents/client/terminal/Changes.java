/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.act.Diff;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.text.Plain;
import dev.jstech.agents.text.Wrap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The lines a change adds and takes away, each on a ground that says which, its number before it. All of each: a line
 * that ends out of sight may end in anything.
 */
final class Changes {

    /* What the number and the mark take before the text. */
    private static final int BEFORE = 7;
    private static final String NO_NUMBER = "    ";

    private Changes() {
    }

    /** What a change comes to, for the side of its frame: new, and how many lines it adds and takes away. */
    static String told(final Diff diff) {
        final boolean fresh = diff.removed() == 0 && diff.lines().stream()
                .allMatch(line -> line.kind() == Diff.Kind.ADDED);
        return (fresh ? AgentTexts.say(AgentTexts.NEW).toLowerCase(Locale.ROOT) + "  " : "") + "+" + diff.added()
                + (diff.removed() == 0 ? "" : " -" + diff.removed());
    }

    /** The same in the fewest letters: {@code +12 -3}. */
    static String count(final Diff diff) {
        return (diff.added() == 0 ? "" : "+" + diff.added()) + (diff.removed() == 0 ? ""
                : (diff.added() == 0 ? "-" : " -") + diff.removed());
    }

    /** Writes the first {@code most} of them, and how many more there are. */
    static void write(final Scroll scroll, final Diff diff, final TerminalLook.Inks inks, final int most) {
        diff.lines().stream().limit(most).forEach(line -> line(scroll, line, inks));
        if (diff.lines().size() > most) {
            scroll.line(new Scroll.Run("  " + AgentTexts.say(AgentTexts.MORE_LINES, diff.lines().size() - most),
                    inks.dim()));
        }
    }

    /** Writes every one of them. */
    static void write(final Scroll scroll, final Diff diff, final TerminalLook.Inks inks) {
        diff.lines().forEach(line -> line(scroll, line, inks));
    }

    private static void line(final Scroll scroll, final Diff.Line line, final TerminalLook.Inks inks) {
        if (line.kind() == Diff.Kind.GAP) {
            scroll.line(new Scroll.Run("  ...", inks.dim()));
            return;
        }
        String number = String.format(Locale.ROOT, "%3d ", line.number());
        for (final String some : Wrap.lines(Plain.visible(line.text()), Math.max(1, scroll.columns() - BEFORE),
                String::length)) {
            switch (line.kind()) {
                case ADDED -> marked(scroll, number, "+", some, inks.added(), inks.good(), inks.addedGutter(),
                        inks.addedOn(), inks);
                case REMOVED -> marked(scroll, number, "-", some, inks.removed(), inks.bad(), inks.removedGutter(),
                        inks.removedOn(), inks);
                default -> {
                    final List<Scroll.Run> runs = new ArrayList<>(List.of(new Scroll.Run(number + "   ", inks.dim())));
                    runs.addAll(Painted.of(some, inks.words(), inks));
                    scroll.line(runs.toArray(Scroll.Run[]::new));
                }
            }
            number = NO_NUMBER;
        }
    }

    private static void marked(final Scroll scroll, final String number, final String mark, final String text,
                               final int ink, final int markInk, final int gutter, final int ground,
                               final TerminalLook.Inks inks) {
        final List<Scroll.Run> runs = new ArrayList<>(List.of(new Scroll.Run(number, inks.number(), gutter),
                new Scroll.Run(" " + mark + " ", markInk)));
        runs.addAll(Painted.of(text, ink, inks));
        scroll.band(ground, runs.toArray(Scroll.Run[]::new));
    }
}
