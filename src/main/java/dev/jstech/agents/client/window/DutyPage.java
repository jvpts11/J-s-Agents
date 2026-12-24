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
import dev.jstech.agents.client.link.DutyShelf;
import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.talk.Tokens;
import java.util.List;

/** The agents left at work: where each is, what wakes it, how it is getting on, and the way to stop it. */
final class DutyPage {

    private final AgentWindow window;
    private final DutyShelf shelf;
    private int from;
    /* The one the player pressed to take off once, which a second press does. */
    private String sure = "";

    private static final String ALL = "all";
    private static final int TALL = 58;
    private static final int GAP = 5;
    private static final int LINES = 2;
    /* What goes under the cards: a line for what went wrong, and the buttons under that. */
    private static final int FOOT = 25;
    private static final int BUTTONS = 15;

    DutyPage(final AgentWindow window) {
        this.window = window;
        this.shelf = window.session().duties();
    }

    void scroll(final int by) {
        from = Math.max(0, from + by);
    }

    void draw(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w, final int h) {
        shelf.watch();
        final List<DutyShelf.Seen> all = shelf.all();
        if (all.isEmpty()) {
            Icon.CLOCK.draw(pen, x + w / 2 - 4, y + h / 2 - 36, c.accentLow(), c.iconFill());
            pen.centred(pen.cut(AgentTexts.say(DutyTexts.NONE), w), x + w / 2, y + h / 2 - 22, c.ink());
            final List<String> how = pen.wrap(AgentTexts.say(DutyTexts.NONE_HOW), w - 20);
            for (int i = 0; i < how.size(); i++) {
                pen.centred(how.get(i), x + w / 2, y + h / 2 - 9 + i * Pen.LINE, c.dim());
            }
            begin(pen, c, x + w / 2, y + h / 2 + 18);
            return;
        }
        final int room = Math.max(1, (h - FOOT) / (TALL + GAP));
        from = Math.clamp(from, 0, Math.max(0, all.size() - room));
        for (int i = from; i < Math.min(all.size(), from + room); i++) {
            one(all.get(i), pen, c, x, y + (i - from) * (TALL + GAP), w);
        }
        if (!shelf.said().isEmpty()) {
            pen.small(pen.cutSmall(shelf.said(), w), x, y + h - FOOT, c.troubleInk());
        }
        final int foot = y + h - BUTTONS;
        begin(pen, c, x + pen.width(AgentTexts.say(DutyTexts.BEGIN)) / 2 + 6, foot);
        withdraw(pen, c, x + w, foot + 2);
    }

    /* Every leave the player gave, here and anywhere, taken back at a second press: what stands on their machine. */
    private void withdraw(final Pen pen, final WindowLook.Colours c, final int right, final int y) {
        final int given = Links.leaves().all().size();
        if (given == 0) {
            return;
        }
        final boolean asked = sure.equals(ALL);
        final String words = asked ? AgentTexts.say(DutyTexts.SURE) : AgentTexts.say(DutyTexts.WITHDRAW, given);
        final int wide = pen.smallWidth(words);
        pen.small(words, right - wide, y + 2, pen.over(right - wide, y, wide, 11) ? c.accent() : c.dim());
        pen.spot(right - wide - 2, y, wide + 4, 11, () -> {
            if (asked) {
                Links.leaves().takeAll();
            }
            sure = asked ? "" : ALL;
        });
    }

    private void begin(final Pen pen, final WindowLook.Colours c, final int middle, final int y) {
        final String words = AgentTexts.say(DutyTexts.BEGIN);
        pen.button(words, middle - pen.width(words) / 2 - 6, y, c, true,
                () -> window.writes(AgentTexts.say(DutyTexts.BEGIN_WORDS)));
    }

    private void one(final DutyShelf.Seen duty, final Pen pen, final WindowLook.Colours c, final int x, final int y,
                     final int w) {
        pen.box(x, y, w, TALL, c.field(), c.fieldEdge());
        final boolean well = duty.trouble().isEmpty();
        pen.fill(x + 7, y + 7, 5, 5, !well ? c.troubleInk() : duty.on() && duty.up() ? c.online() : c.icon());
        final String stands = stands(duty);
        final int right = x + w - 7;
        pen.smallTo(stands, right, y + 6, duty.awake() ? c.accent() : c.dim());
        pen.bold(pen.cutBold(duty.name(), w - 30 - pen.smallWidth(stands)), x + 17, y + 5, c.ink());
        pen.small(pen.cutSmall(duty.model().shown() + ", " + DutyTexts.effort(duty.effort()) + "  \u00b7  "
                + AgentTexts.say(DutyTexts.ON, duty.computer()) + "  \u00b7  " + DutyTexts.wakes(duty.every(),
                duty.hears()) + (duty.mine() ? "" : "  \u00b7  " + duty.owner()), w - 24), x + 17, y + 16, c.dim());
        final String said = !well ? trouble(duty) : duty.last().isEmpty() ? duty.does() : duty.last();
        final List<String> lines = pen.wrapSmall(said.replace('\n', ' '), w - 24, LINES);
        for (int i = 0; i < lines.size(); i++) {
            pen.small(lines.get(i), x + 17, y + 26 + i * Pen.SMALL_LINE, well ? c.soft() : c.troubleInk());
        }
        buttons(duty, pen, c, x + 17, y + TALL - 15);
        if (duty.questions() > 0L) {
            pen.smallTo(AgentTexts.say(DutyTexts.ASKED, duty.questions(), Tokens.shown(duty.tokens())), right,
                    y + TALL - 11, c.dim());
        }
    }

    private void buttons(final DutyShelf.Seen duty, final Pen pen, final WindowLook.Colours c, final int x,
                         final int y) {
        int at = x;
        // Somebody else's is held off by whoever sits at its computer, and nothing more is asked of it.
        if (duty.mine() ? duty.on() || !duty.held() || duty.here() : duty.on()) {
            at = press(pen, c, at, y, AgentTexts.say(duty.on() ? DutyTexts.PAUSE : DutyTexts.RESUME),
                    () -> shelf.order(duty, duty.on() ? "pause" : "resume"));
        }
        if (!duty.mine()) {
            return;
        }
        if (duty.on() && duty.up() && !duty.awake()) {
            at = press(pen, c, at, y, AgentTexts.say(DutyTexts.WAKE), () -> shelf.order(duty, "wake"));
        }
        final boolean asked = sure.equals(duty.id());
        press(pen, c, at, y, AgentTexts.say(asked ? DutyTexts.SURE : DutyTexts.RETIRE), () -> {
            if (asked) {
                shelf.retire(duty);
            }
            sure = asked ? "" : duty.id();
        });
    }

    private static int press(final Pen pen, final WindowLook.Colours c, final int x, final int y, final String words,
                             final Runnable then) {
        final int wide = pen.smallWidth(words) + 10;
        final boolean on = pen.over(x, y, wide, 11);
        pen.box(x, y, wide, 11, on ? c.sel() : c.tint(), c.fieldEdge());
        pen.small(words, x + 5, y + 3, on ? c.accent() : c.ink());
        pen.spot(x, y, wide, 11, then);
        return x + wide + 4;
    }

    private static String stands(final DutyShelf.Seen duty) {
        if (!duty.up()) {
            return AgentTexts.say(DutyTexts.OFF);
        }
        if (duty.awake()) {
            return AgentTexts.say(DutyTexts.AWAKE);
        }
        if (!duty.on()) {
            return AgentTexts.say(duty.held() ? DutyTexts.HELD : DutyTexts.PAUSED);
        }
        return duty.ago() < 0L ? AgentTexts.say(DutyTexts.NOT_YET) : duty.ago() == 0L
                ? AgentTexts.say(DutyTexts.JUST_NOW) : AgentTexts.say(DutyTexts.AGO, duty.ago());
    }

    private static String trouble(final DutyShelf.Seen duty) {
        return AgentTexts.trouble(duty.trouble(), duty.model());
    }
}
