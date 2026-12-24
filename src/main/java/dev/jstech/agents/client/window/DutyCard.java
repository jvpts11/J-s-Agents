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
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.Recipient;
import dev.jstech.agents.duty.Duty;
import dev.jstech.core.text.TextKey;
import java.util.ArrayList;
import java.util.List;

/**
 * What the player is shown before an agent is left at work: all it may do from then on without asking, whom it
 * answers, who answers for it, and what it is told to do. A yes to it is the last one there is, so nothing of it is
 * left unsaid: what a row has no room for is in the text under the rows, whose pages turn with a click.
 */
final class DutyCard {

    private final Fold fold = new Fold();

    private static final int ROW = 10;
    private static final int LABEL = 68;
    private static final int LINES = 4;
    private static final int LEAVE = 2;
    private static final int ALL = Integer.MAX_VALUE;

    /** One thing about it, by its name, and what is said of it. */
    private record Said(TextKey what, String says, boolean marked) {
    }

    int tall(final Duty duty, final AgentSession session, final Pen pen, final int w) {
        final List<Said> all = all(duty, session);
        return 16 + all.stream().mapToInt(each -> rows(each.says(), pen, w).size() * Pen.SMALL_LINE + 1).sum() + 4
                + fold.tall(told(duty, all, pen, w), pen, w - 12, LINES);
    }

    void draw(final Duty duty, final AgentSession session, final Pen pen, final WindowLook.Colours c, final int x,
              final int y, final int w) {
        final String runs = session.model().shown() + ", " + DutyTexts.effort(session.effort());
        pen.bold(pen.cutBold(duty.name(), w - 30 - pen.smallWidth(runs)), x + 9, y + 3, c.ink());
        pen.smallTo(runs, x + w - 8, y + 5, c.dim());
        final List<Said> all = all(duty, session);
        int at = y + 16;
        for (final Said each : all) {
            pen.small(pen.cutSmall(AgentTexts.say(each.what()), LABEL - 13), x + 9, at, c.dim());
            for (final String line : rows(each.says(), pen, w)) {
                pen.small(line, x + LABEL, at, each.marked() ? c.accent() : c.ink());
                at += Pen.SMALL_LINE;
            }
            at++;
        }
        fold.draw(told(duty, all, pen, w), pen, c, x + 6, at, w - 12, LINES);
    }

    /** Whether all it says of itself stood there by now, the pages of its instructions turned. */
    boolean read(final Duty duty, final AgentSession session, final Pen pen, final int w) {
        return fold.read(told(duty, all(duty, session), pen, w), pen, w - 12, LINES);
    }

    private static List<Said> all(final Duty duty, final AgentSession session) {
        final List<Said> out = new ArrayList<>();
        out.add(new Said(DutyTexts.WAKES, DutyTexts.wakes(duty.every(), duty.hears()) + ", " + where(duty), false));
        out.add(new Said(DutyTexts.HEARS, DutyTexts.hears(duty.hears()), false));
        out.add(new Said(DutyTexts.MAY, DutyTexts.may(duty), true));
        out.add(new Said(DutyTexts.WRITES, DutyTexts.writes(duty), false));
        out.add(new Said(DutyTexts.AWAY, DutyTexts.away(Recipient.away(session.link(), session.model())), false));
        return out;
    }

    private static List<String> rows(final String text, final Pen pen, final int w) {
        return pen.wrapSmall(text, w - LABEL - 14, LEAVE);
    }

    private static String where(final Duty duty) {
        return duty.computer().isEmpty() ? AgentTexts.say(DutyTexts.HERE)
                : AgentTexts.say(DutyTexts.ON, duty.computer());
    }

    /* Its instructions, and before them whatever of the rest the rows had no room for. */
    private static String told(final Duty duty, final List<Said> all, final Pen pen, final int w) {
        final StringBuilder out = new StringBuilder();
        for (final Said each : all) {
            if (pen.wrapSmall(each.says(), w - LABEL - 14, ALL).size() > LEAVE) {
                out.append(AgentTexts.say(each.what())).append(": ").append(each.says()).append('\n');
            }
        }
        return out.append(duty.instructions().strip()).toString();
    }
}
