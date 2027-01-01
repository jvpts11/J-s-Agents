/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.act.Paths;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.WorkTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.ChatShelf;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.run.AgentRun;
import java.util.ArrayList;
import java.util.List;

/** The box the player writes in: the words, the files that go with them, and the button that sends them. */
final class Composer {

    private final AgentWindow window;
    private final AgentSession session;
    private final Brand brand;
    private final InputBox input = new InputBox(8_000, false);
    private final List<AgentRun.Attached> attached = new ArrayList<>();
    /* The file shown first of those there is no room to show all of. */
    private int first;

    private static final int MOST_NAME = 80;
    private static final int SWITCH = 14;
    /* The room of what says how many files more there are. */
    private static final int MORE = 24;

    Composer(final AgentWindow window) {
        this.window = window;
        this.session = window.session();
        this.brand = session.brand();
    }

    InputBox input() {
        return input;
    }

    List<AgentRun.Attached> attached() {
        return attached;
    }

    /** Whether there is anything in it to send. */
    boolean ready() {
        return !input.text().isBlank() || !attached.isEmpty();
    }

    /** How tall it is over a box that wide, what is written taking no more than so many lines. */
    int tall(final Pen pen, final int w, final int most) {
        return WindowLayout.INPUT + (lines(pen, w, most) - 1) * Pen.LINE + (attached.isEmpty() ? 0
                : WindowLayout.CHIPS);
    }

    void draw(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w, final int most,
              final Page page) {
        final int h = tall(pen, w, most);
        pen.shadow(x, y, w, h, c);
        if (brand == Brand.ORION) {
            pen.glow(x, y, w, h, c);
            pen.fill(x + 1, y + 1, w - 2, h - 2, c.field());
        } else {
            pen.box(x, y, w, h, c.field(), c.fieldEdge());
        }
        int at = y + 7;
        if (!attached.isEmpty()) {
            chips(pen, c, x + 8, at, w - 16);
            at += WindowLayout.CHIPS;
        }
        input.draw(pen, x + 10, at, w - 20, lines(pen, w, most), hint(page), c.ink(), c.hint(),
                page != Page.LIBRARY);
        final int under = y + h - 18;
        switch (brand) {
            case BRENT -> place(pen, c, x, under, w);
            case GFT -> tools(pen, c, x, under, page);
            case ORION -> share(pen, c, x, under);
        }
        final String effort = DutyTexts.effort(session.effort());
        pen.smallTo(effort, x + w - 26, under + 5, c.dim());
        if (brand != Brand.ORION) {
            pen.wordsTo(session.model().brief(), x + w - 30 - pen.smallWidth(effort), under + 3, c.soft());
        }
        send(pen, c, x + w - 21, under - 1);
    }

    private int lines(final Pen pen, final int w, final int most) {
        return Math.max(1, input.tall(pen, w - 20, most));
    }

    private String hint(final Page page) {
        if (page == Page.IMAGES) {
            return AgentTexts.say(AgentTexts.DESCRIBE);
        }
        if (brand == Brand.BRENT && session.run().busy()) {
            return AgentTexts.say(WorkTexts.SAY_MORE);
        }
        return AgentTexts.say(switch (brand) {
            case BRENT -> session.entries().isEmpty() ? AgentTexts.HELP : AgentTexts.REPLY;
            case GFT -> AgentTexts.MESSAGE;
            case ORION -> AgentTexts.ASK;
        }, brand.shown());
    }

    private void plus(final Pen pen, final WindowLook.Colours c, final int x, final int y, final Runnable then) {
        final boolean on = pen.over(x - 4, y - 3, 15, 13);
        Icon.PLUS.draw(pen, x, y, on ? c.accent() : c.dim(), c.dim());
        pen.spot(x - 4, y - 3, 15, 13, then);
    }

    /* Brent says how much it does before it asks, which a click changes, and in which folder it works. */
    private void place(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w) {
        plus(pen, c, x + 9, y + 3, window::pick);
        final WorkMenu.Look look = WorkMenu.now(session);
        final int chip = pen.width(look.name()) + 22;
        pen.fill(x + 22, y, chip, 13, look.ground());
        pen.fill(x + 22, y, 2, 13, look.bar());
        pen.words(look.name(), x + 30, y + 3, look.ink());
        Icon.DOWN.draw(pen, x + 22 + chip - 9, y + 5, look.ink(), look.ink());
        pen.spot(x + 22, y, chip, 13, window::ways);
        final int left = x + 26 + chip;
        final String folder = session.folder();
        final String name = session.project().map(ChatShelf.Project::name).orElseGet(() -> folder.isEmpty() ? "/"
                : Paths.name(folder).isEmpty() ? folder : Paths.name(folder));
        final String shown = pen.cut(name, w / 4);
        pen.fill(left, y, pen.width(shown) + 18, 13, c.side());
        Icon.FOLDER.draw(pen, left + 3, y + 3, c.accentLow(), c.iconFill());
        pen.words(shown, left + 15, y + 3, c.soft());
    }

    private void tools(final Pen pen, final WindowLook.Colours c, final int x, final int y, final Page page) {
        pen.box(x + 6, y - 1, 15, 14, pen.over(x + 6, y - 1, 15, 14) ? c.sel() : c.tint(), c.fieldEdge());
        Icon.PLUS.draw(pen, x + 10, y + 3, c.ink(), c.ink());
        pen.spot(x + 6, y - 1, 15, 14, window::ways);
        final boolean pictures = page == Page.IMAGES;
        pen.box(x + 24, y - 1, 15, 14, pictures ? c.accent() : pen.over(x + 24, y - 1, 15, 14) ? c.sel() : c.tint(),
                c.fieldEdge());
        Icon.IMAGE.draw(pen, x + 27, y + 3, pictures ? c.onAccent() : c.ink(), pictures ? c.accentLow()
                : c.iconFill());
        pen.spot(x + 24, y - 1, 15, 14, () -> window.show(pictures ? Page.CHAT : Page.IMAGES));
    }

    /* Orion sees the screen while the switch is on. */
    private void share(final Pen pen, final WindowLook.Colours c, final int x, final int y) {
        plus(pen, c, x + 9, y + 3, window::ways);
        final boolean on = session.sharing();
        final String words = AgentTexts.say(AgentTexts.SHARE);
        final int wide = pen.width(words) + 42;
        pen.fill(x + 22, y - 1, wide, 14, on ? c.sel() : c.side());
        Icon.SCREEN.draw(pen, x + 26, y + 2, on ? c.accent() : c.dim(), c.field());
        pen.words(words, x + 40, y + 2, on ? c.accent() : c.dim());
        final int at = x + 22 + wide - SWITCH - 4;
        if (on) {
            pen.glowDeep(at, y + 2, SWITCH, 8, c);
        } else {
            pen.fill(at, y + 2, SWITCH, 8, c.icon());
        }
        pen.fill(on ? at + SWITCH - 7 : at + 1, y + 3, 6, 6, c.field());
        pen.spot(x + 22, y - 1, wide, 14, () -> session.sharing(!session.sharing()));
    }

    private void send(final Pen pen, final WindowLook.Colours c, final int x, final int y) {
        final boolean busy = session.busy();
        final boolean lit = busy || ready();
        if (!lit) {
            pen.fill(x, y, 15, 14, c.fieldEdge());
        } else if (brand == Brand.ORION) {
            pen.glowDeep(x, y, 15, 14, c);
        } else {
            pen.fill(x, y, 15, 14, pen.over(x, y, 15, 14) ? c.accentLow() : c.accent());
            pen.fill(x, y + 13, 15, 1, c.accentLow());
        }
        // With something written, what it sends waits its turn; with nothing, it stops what goes on.
        final Icon icon = busy && !ready() ? Icon.STOP : Icon.UP;
        final int ink = lit ? c.onAccent() : c.field();
        icon.draw(pen, x + 7 - icon.width() / 2, y + 7 - icon.height() / 2, ink, ink);
        pen.spot(x, y, 15, 14, () -> {
            if (session.busy() && !ready()) {
                session.stop();
            } else {
                window.send();
            }
        });
    }

    private void chips(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w) {
        int at = x;
        final List<AgentRun.Attached> all = List.copyOf(attached);
        for (int i = 0; i < all.size(); i++) {
            final int next = (first + i) % all.size();
            final AgentRun.Attached file = all.get(next);
            final String words = pen.cut(Paths.name(file.path()), MOST_NAME);
            final int wide = pen.width(words) + 25;
            final int left = all.size() - i;
            if (at + wide + (left > 1 ? MORE : 0) > x + w) {
                // The ones there is no room for go too: how many there are is said, and a click shows them.
                pen.words(AgentTexts.say(AgentTexts.MORE_FILES, left), at + 2, y, c.accent());
                pen.spot(at, y - 2, MORE, 12, () -> first = next);
                return;
            }
            pen.fill(at, y - 2, wide, 12, c.sel());
            Icon.FILE.draw(pen, at + 3, y - 1, c.accentLow(), c.field());
            pen.words(words, at + 13, y, c.ink());
            Icon.CROSS.draw(pen, at + wide - 8, y + 2, c.dim(), c.dim());
            pen.spot(at, y - 2, wide, 12, () -> attached.remove(file));
            at += wide + 4;
        }
    }
}
