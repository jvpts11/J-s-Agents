/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.duty.Duty;
import dev.jstech.core.text.TextKey;
import java.util.List;

/**
 * What the player is shown before an agent is left at work: all it may do from then on without asking, and what it is
 * told to do. A yes to it is the last one there is, so nothing of it is left unsaid: what a row has no room for is in
 * the text under the rows, whose pages turn with a click.
 */
final class DutyCard {

    private final Fold fold = new Fold();

    private static final int ROW = 10;
    private static final int LABEL = 62;
    private static final int LINES = 4;
    private static final int LEAVE = 2;
    private static final int ALL = Integer.MAX_VALUE;

    int tall(final Duty duty, final Pen pen, final int w) {
        return 16 + ROW + (rows(DutyTexts.may(duty), pen, w).size() + rows(DutyTexts.writes(duty), pen, w).size())
                * Pen.SMALL_LINE + 6 + fold.tall(told(duty, pen, w), pen, w - 12, LINES);
    }

    /** @param runs the model it would run on and how hard it would try, in words */
    void draw(final Duty duty, final String runs, final Pen pen, final WindowLook.Colours c, final int x, final int y,
              final int w) {
        pen.bold(pen.cutBold(duty.name(), w - 30 - pen.smallWidth(runs)), x + 9, y + 3, c.ink());
        pen.smallTo(runs, x + w - 8, y + 5, c.dim());
        int at = row(DutyTexts.WAKES, DutyTexts.wakes(duty.every(), duty.letters()) + ", " + where(duty), c.ink(), pen,
                c, x, y + 16, w) + 1;
        at = row(DutyTexts.MAY, DutyTexts.may(duty), c.accent(), pen, c, x, at, w) + 1;
        at = row(DutyTexts.WRITES, DutyTexts.writes(duty), c.ink(), pen, c, x, at, w) + 1;
        fold.draw(told(duty, pen, w), pen, c, x + 6, at, w - 12, LINES);
    }

    private static int row(final TextKey what, final String says, final int ink, final Pen pen,
                           final WindowLook.Colours c, final int x, final int y, final int w) {
        pen.small(pen.cutSmall(AgentTexts.say(what), LABEL - 12), x + 9, y, c.dim());
        int at = y;
        for (final String line : rows(says, pen, w)) {
            pen.small(line, x + LABEL, at, ink);
            at += Pen.SMALL_LINE;
        }
        return at;
    }

    private static List<String> rows(final String text, final Pen pen, final int w) {
        return pen.wrapSmall(text, w - LABEL - 14, LEAVE);
    }

    private static String where(final Duty duty) {
        return duty.computer().isEmpty() ? AgentTexts.say(DutyTexts.HERE)
                : AgentTexts.say(DutyTexts.ON, duty.computer());
    }

    /* Its instructions, and before them whatever of its leave the rows had no room for. */
    private static String told(final Duty duty, final Pen pen, final int w) {
        return whole(DutyTexts.MAY, DutyTexts.may(duty), pen, w) + whole(DutyTexts.WRITES, DutyTexts.writes(duty), pen,
                w) + duty.instructions().strip();
    }

    private static String whole(final TextKey what, final String says, final Pen pen, final int w) {
        return pen.wrapSmall(says, w - LABEL - 14, ALL).size() <= LEAVE ? ""
                : AgentTexts.say(what) + ": " + says + "\n";
    }
}
