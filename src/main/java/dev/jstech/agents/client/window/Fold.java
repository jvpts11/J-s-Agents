/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.client.AgentTexts;
import java.util.ArrayList;
import java.util.List;

/**
 * A long text on a card that has room for little of it: its first lines, and with each click the next page of the
 * whole, so that nothing the player says yes to is out of their reach.
 */
final class Fold {

    private String of = "";
    /* None while only its first lines are shown, else which page of it is. */
    private int page;
    /* The last page of the whole that stood here; they come one after another, so every one before it did too. */
    private int read;

    private static final int PAGE = 11;
    private static final int PAD = 4;

    int tall(final String text, final Pen pen, final int w, final int few) {
        return seen(text, pen, w, few).size() * Pen.SMALL_LINE + PAD;
    }

    void draw(final String text, final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w,
              final int few) {
        draw(text, pen, c, x, y, w, few, c.tint(), c.soft());
    }

    void draw(final String text, final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w,
              final int few, final int ground, final int ink) {
        final List<String> seen = seen(text, pen, w, few);
        final int pages = pages(text, pen, w, few);
        read = Math.max(read, page);
        final int tall = seen.size() * Pen.SMALL_LINE + PAD;
        pen.fill(x, y, w, tall, ground);
        for (int i = 0; i < seen.size(); i++) {
            pen.small(seen.get(i), x + PAD, y + 3 + i * Pen.SMALL_LINE, ink);
        }
        if (pages > 0) {
            final String told = page == 0 ? AgentTexts.say(AgentTexts.MORE_LINES, hidden(text, pen, w, few))
                    : pages == 1 ? "" : page + "/" + pages;
            pen.smallTo(told, x + w - PAD, y + tall - Pen.SMALL_LINE + 1, c.accent());
            pen.spot(x, y, w, tall, () -> page = page >= pages ? 0 : page + 1);
        }
    }

    /** Whether all of it stood here by now: its first lines were the whole, or every page was turned. */
    boolean read(final String text, final Pen pen, final int w, final int few) {
        return text.equals(of) && read >= pages(text, pen, w, few);
    }

    private List<String> seen(final String text, final Pen pen, final int w, final int few) {
        if (!text.equals(of)) {
            of = text;
            page = 0;
            read = 0;
        }
        final int room = w - 2 * PAD;
        if (page == 0) {
            // The last line of a folded one is left to how many more there are.
            return pages(text, pen, w, few) > 0 ? withRoom(pen.wrapSmall(text, room, few - 1))
                    : pen.wrapSmall(text, room, few);
        }
        final List<String> all = pen.wrapSmall(text, room - 20, Integer.MAX_VALUE);
        final int from = Math.min((page - 1) * PAGE, all.size() - 1);
        return all.subList(from, Math.min(from + PAGE, all.size()));
    }

    private static List<String> withRoom(final List<String> lines) {
        final List<String> out = new ArrayList<>(lines);
        out.add("");
        return out;
    }

    private static int hidden(final String text, final Pen pen, final int w, final int few) {
        return pen.wrapSmall(text, w - 2 * PAD, Integer.MAX_VALUE).size() - few + 1;
    }

    /* How many pages the whole is, or none when its first lines are all of it. */
    private static int pages(final String text, final Pen pen, final int w, final int few) {
        if (pen.wrapSmall(text, w - 2 * PAD, few + 1).size() <= few) {
            return 0;
        }
        return (pen.wrapSmall(text, w - 2 * PAD - 20, Integer.MAX_VALUE).size() + PAGE - 1) / PAGE;
    }
}
