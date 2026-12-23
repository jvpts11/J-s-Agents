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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The lines a change adds and takes away, each on a ground that says which, its number before it. */
final class Changes {

    private Changes() {
    }

    /** What a change comes to, for the side of its frame: new, and how many lines it adds and takes away. */
    static String told(final Diff diff) {
        final boolean fresh = diff.removed() == 0 && diff.lines().stream()
                .allMatch(line -> line.kind() == Diff.Kind.ADDED);
        return (fresh ? AgentTexts.say(AgentTexts.NEW).toLowerCase(Locale.ROOT) + "  " : "") + "+" + diff.added()
                + (diff.removed() == 0 ? "" : " -" + diff.removed());
    }

    /** Writes no more than so many of them. */
    static void write(final Scroll scroll, final Diff diff, final int most, final TerminalLook.Inks inks) {
        final List<Diff.Line> all = diff.lines();
        for (final Diff.Line line : all.subList(0, Math.min(most, all.size()))) {
            line(scroll, line, inks);
        }
        if (all.size() > most) {
            scroll.line(new Scroll.Run("     " + AgentTexts.say(AgentTexts.MORE_LINES, all.size() - most), inks.dim()));
        }
    }

    private static void line(final Scroll scroll, final Diff.Line line, final TerminalLook.Inks inks) {
        final String number = String.format(Locale.ROOT, "%3d ", line.number());
        switch (line.kind()) {
            case ADDED -> marked(scroll, number, "+", line.text(), inks.added(), inks.good(), inks.addedGutter(),
                    inks.addedOn(), inks);
            case REMOVED -> marked(scroll, number, "-", line.text(), inks.removed(), inks.bad(),
                    inks.removedGutter(), inks.removedOn(), inks);
            case SAME -> {
                final List<Scroll.Run> runs = new ArrayList<>(List.of(new Scroll.Run(number + "   ", inks.dim())));
                runs.addAll(Painted.of(line.text(), inks.words(), inks));
                scroll.line(runs.toArray(Scroll.Run[]::new));
            }
            case GAP -> scroll.line(new Scroll.Run("  ...", inks.dim()));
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
