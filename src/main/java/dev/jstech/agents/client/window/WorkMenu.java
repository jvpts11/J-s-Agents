/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.act.Mode;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.WorkTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.run.Goal;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * What is picked from the button beside the box one writes in: how much the agent does before it asks, a goal to work at,
 * and what is done with a conversation that grew long. Under GFT's and Orion's plus a file is attached from it too.
 */
final class WorkMenu {

    private final AgentWindow window;
    private final AgentSession session;
    private final Brand brand;

    private static final int ROW = 13;
    private static final int TALL_ROW = 21;
    private static final int PAD = 8;
    private static final int RULE = 5;

    /** One row: a mode, or something else to do; null in both for a line between two groups. */
    private record Row(@Nullable Mode mode, @Nullable Icon icon, String words, Runnable then) {

        private int tall() {
            return mode != null ? TALL_ROW : icon == null ? RULE : ROW;
        }
    }

    /** How a way of working looks on a button or in this menu. */
    record Look(String name, int ground, int bar, int ink) {
    }

    WorkMenu(final AgentWindow window) {
        this.window = window;
        this.session = window.session();
        this.brand = session.brand();
    }

    /** The way the agent works in now, a goal over any other. */
    static Look now(final AgentSession session) {
        final WindowLook.Ways ways = WindowLook.ways(session.brand());
        if (session.run().goal().filter(goal -> goal.open() && goal.state() != Goal.State.PAUSED).isPresent()) {
            return new Look(AgentTexts.say(WorkTexts.GOAL), ways.goal(), ways.goalBar(), ways.goalInk());
        }
        return of(session.mode(), ways);
    }

    /** Draws it, its foot at {@code bottom}; {@code close} puts it away once something is picked. */
    void draw(final Pen pen, final WindowLook.Colours c, final int x, final int bottom, final int most,
              final Runnable close) {
        final List<Row> rows = rows();
        int wide = 0;
        for (final Row row : rows) {
            wide = Math.max(wide, pen.width(row.words()) + 30);
            wide = row.mode() == null ? wide : Math.max(wide, pen.smallWidth(WorkTexts.says(row.mode())) + 30);
        }
        final int w = Math.min(most, wide);
        final int h = rows.stream().mapToInt(Row::tall).sum() + 6;
        final int y = bottom - h;
        pen.shadow(x, y, w, h, c);
        pen.box(x, y, w, h, c.field(), c.fieldEdge());
        pen.spot(x, y, w, h, () -> {
            // What the menu covers is not to be pressed through it.
        });
        int at = y + 3;
        for (final Row row : rows) {
            row(row, pen, c, x, at, w, close);
            at += row.tall();
        }
    }

    private void row(final Row row, final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w,
                     final Runnable close) {
        if (row.mode() == null && row.icon() == null) {
            pen.fill(x + PAD, y + 2, w - 2 * PAD, 1, c.edge());
            return;
        }
        if (pen.over(x + 1, y, w - 2, row.tall())) {
            pen.fill(x + 1, y, w - 2, row.tall(), c.sel());
        }
        if (row.mode() == null) {
            row.icon().draw(pen, x + 6, y + (ROW - row.icon().height()) / 2, c.accentLow(), c.iconFill());
            pen.words(pen.cut(row.words(), w - 26), x + 19, y + 3, c.ink());
        } else {
            final Look look = of(row.mode(), WindowLook.ways(brand));
            pen.fill(x + 1, y + 1, 2, TALL_ROW - 2, look.bar());
            if (row.mode() == session.mode()) {
                Icon.CHECK.draw(pen, x + 7, y + 6, c.accent(), c.accent());
            }
            pen.words(look.name(), x + 19, y + 3, c.ink());
            pen.small(pen.cutSmall(WorkTexts.says(row.mode()), w - 26), x + 19, y + 12, c.dim());
        }
        pen.spot(x + 1, y, w - 2, row.tall(), () -> {
            close.run();
            row.then().run();
        });
    }

    private List<Row> rows() {
        final List<Row> out = new ArrayList<>();
        if (brand != Brand.BRENT) {
            out.add(new Row(null, Icon.FILE, AgentTexts.say(AgentTexts.PICK_FILE), window::pick));
            out.add(line());
        }
        session.modes().forEach(mode -> out.add(new Row(mode, null, WorkTexts.name(mode), () -> session.mode(mode))));
        out.add(line());
        final Goal goal = session.run().goal().orElse(null);
        if (goal == null) {
            out.add(new Row(null, Icon.FLAG, AgentTexts.say(WorkTexts.SET_GOAL), () -> window.starts("/goal ")));
        } else {
            if (goal.state() == Goal.State.PAUSED) {
                out.add(new Row(null, Icon.FLAG, AgentTexts.say(WorkTexts.GOAL_RESUME), () -> session.run().goOn()));
            }
            out.add(new Row(null, Icon.CROSS, AgentTexts.say(WorkTexts.GOAL_LET_GO),
                    () -> session.run().forgetGoal()));
        }
        if (!session.busy() && !session.entries().isEmpty()) {
            out.add(new Row(null, Icon.PRESS, AgentTexts.say(WorkTexts.COMPACT), () -> session.run().compact()));
            out.add(new Row(null, Icon.SPARK, AgentTexts.say(WorkTexts.CLEAR_HEAD), window::clear));
        }
        return out;
    }

    private static Row line() {
        return new Row(null, null, "", () -> { });
    }

    private static Look of(final Mode mode, final WindowLook.Ways ways) {
        final String name = WorkTexts.name(mode);
        return switch (mode) {
            // Nothing is changed while it plans, no more than while it asks first.
            case ASK, PLAN -> new Look(name, ways.ask(), ways.askBar(), ways.askInk());
            case EDITS -> new Look(name, ways.edits(), ways.editsBar(), ways.editsInk());
            case AUTO -> new Look(name, ways.auto(), ways.autoBar(), ways.autoInk());
        };
    }
}
