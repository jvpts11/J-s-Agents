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
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Effort;
import java.util.List;

/** What is picked from under the model's name: which model answers, and how hard it tries. */
final class ModelMenu {

    private final AgentSession session;

    private static final int ROW = 14;
    private static final int EFFORT = 34;
    private static final int PAD = 8;
    private static final int BAR = 3;

    ModelMenu(final AgentSession session) {
        this.session = session;
    }

    /** How wide it is, room for no more than that. */
    int wide(final Pen pen, final int most) {
        int wide = 2 * PAD + efforts(pen);
        for (final AgentModel each : session.brand().models()) {
            wide = Math.max(wide, pen.width(each.shown()) + pen.smallWidth(where(each)) + 42);
        }
        return Math.min(wide, most);
    }

    /** Draws it there; {@code then} puts it away once a model is picked. */
    void draw(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w, final Runnable then) {
        final List<AgentModel> all = session.brand().models();
        final int tall = all.size() * ROW + 6 + EFFORT;
        pen.shadow(x, y, w, tall, c);
        pen.box(x, y, w, tall, c.field(), c.fieldEdge());
        pen.spot(x, y, w, tall, () -> {
            // What the menu covers is not to be pressed through it.
        });
        for (int i = 0; i < all.size(); i++) {
            model(all.get(i), pen, c, x, y + 3 + i * ROW, w, then);
        }
        final int top = y + 3 + all.size() * ROW;
        pen.fill(x + PAD, top + 2, w - 2 * PAD, 1, c.edge());
        effort(pen, c, x + PAD, top + 7);
    }

    private void model(final AgentModel each, final Pen pen, final WindowLook.Colours c, final int x, final int y,
                       final int w, final Runnable then) {
        final boolean picked = each == session.model();
        if (picked || pen.over(x + 1, y, w - 2, ROW)) {
            pen.fill(x + 1, y, w - 2, ROW, c.sel());
        }
        if (picked) {
            Icon.CHECK.draw(pen, x + 6, y + 4, c.accent(), c.accent());
        }
        final boolean served = session.link().serving(each).isPresent();
        pen.words(each.shown(), x + 18, y + 3, served ? c.ink() : c.dim());
        pen.smallTo(pen.cutSmall(where(each), w - pen.width(each.shown()) - 34), x + w - 7, y + 4, c.dim());
        pen.spot(x + 1, y, w - 2, ROW, () -> {
            session.model(each);
            then.run();
        });
    }

    /* Every effort, the ones past what the model can dimmed, and a bar under those up to the one it tries with. */
    private void effort(final Pen pen, final WindowLook.Colours c, final int x, final int y) {
        pen.small(AgentTexts.say(DutyTexts.EFFORT), x, y, c.dim());
        final Effort most = session.model().grade().most();
        final Effort now = session.effort();
        int at = x;
        for (final Effort each : Effort.values()) {
            final String words = DutyTexts.effort(each);
            final int wide = pen.width(words) + PAD;
            final boolean can = each.compareTo(most) <= 0;
            final boolean on = can && pen.over(at, y + 8, wide, 16);
            if (each == now || on) {
                pen.fill(at, y + 9, wide - 2, 12, c.sel());
            }
            pen.words(words, at + 3, y + 11, each == now ? c.accent() : can ? c.ink() : c.hint());
            pen.fill(at, y + 22, wide - 2, BAR, c.edge());
            if (each.compareTo(now) <= 0) {
                pen.glowDeep(at, y + 22, wide - 2, BAR, c);
            }
            if (can) {
                pen.spot(at, y + 8, wide, 18, () -> session.effort(each));
            }
            at += wide;
        }
    }

    private static int efforts(final Pen pen) {
        int wide = 0;
        for (final Effort each : Effort.values()) {
            wide += pen.width(DutyTexts.effort(each)) + PAD;
        }
        return wide;
    }

    private String where(final AgentModel model) {
        return session.link().serving(model).map(served -> AgentTexts.say(AgentTexts.SERVED_BY,
                        AgentTexts.host(served)))
                .orElseGet(() -> AgentTexts.say(AgentTexts.NOT_LOADED));
    }
}
