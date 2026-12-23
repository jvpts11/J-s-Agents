/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.DutyShelf;
import dev.jstech.agents.duty.Duty;
import dev.jstech.core.text.TextKey;
import java.util.List;
import java.util.function.Consumer;

/** The agents left at work, in a terminal: the menus they are looked after with, and what one may do, laid out. */
final class Duties {

    private static final int MOST_MENU = 8;
    private static final int LABEL = 15;

    private Duties() {
    }

    /** The menu of all of them; {@code show} puts up the next menu, or none. */
    static Menu all(final AgentSession session, final Consumer<Menu> show) {
        final List<DutyShelf.Seen> all = session.duties().all().stream().limit(MOST_MENU).toList();
        return new Menu(DutyTexts.AT_WORK, all.stream().map(Duties::row).toList(),
                at -> show.accept(one(session, all.get(at), show)));
    }

    private static Menu one(final AgentSession session, final DutyShelf.Seen duty, final Consumer<Menu> show) {
        final DutyShelf shelf = session.duties();
        return new Menu(DutyTexts.AT_WORK, List.of(AgentTexts.say(duty.on() ? DutyTexts.PAUSE : DutyTexts.RESUME)
                + "  " + duty.name(), AgentTexts.say(DutyTexts.WAKE), AgentTexts.say(DutyTexts.RETIRE),
                AgentTexts.say(DutyTexts.BACK)), at -> {
                    switch (at) {
                        case 0 -> shelf.order(duty, duty.on() ? "pause" : "resume");
                        case 1 -> shelf.order(duty, "wake");
                        case 2 -> shelf.retire(duty);
                        default -> {
                            // Nothing is asked of it.
                        }
                    }
                    show.accept(null);
                });
    }

    private static String row(final DutyShelf.Seen duty) {
        final String stands = !duty.up() ? AgentTexts.say(DutyTexts.OFF) : duty.awake()
                ? AgentTexts.say(DutyTexts.AWAKE) : !duty.on() ? AgentTexts.say(DutyTexts.PAUSED)
                : DutyTexts.wakes(duty.every(), duty.letters());
        return duty.name() + "  " + AgentTexts.say(DutyTexts.ON, duty.computer()) + ", " + stands;
    }

    /** Lays out what the player would let an agent do, the whole of what it is told among it. */
    static void write(final Scroll in, final Duty duty, final String runs, final TerminalLook.Inks inks) {
        in.ends(Told.run(runs, inks.dim()), Told.run(" " + duty.name(), inks.accent()));
        line(in, DutyTexts.WAKES, DutyTexts.wakes(duty.every(), duty.letters()) + ", " + (duty.computer().isEmpty()
                ? AgentTexts.say(DutyTexts.HERE) : AgentTexts.say(DutyTexts.ON, duty.computer())), inks);
        line(in, DutyTexts.MAY, DutyTexts.may(duty), inks);
        line(in, DutyTexts.WRITES, DutyTexts.writes(duty), inks);
        for (final String told : duty.instructions().strip().split("\n")) {
            in.words(" ", inks.dim(), told, inks.words(), inks.row());
        }
    }

    private static void line(final Scroll in, final TextKey what, final String says, final TerminalLook.Inks inks) {
        final String label = " " + AgentTexts.say(what);
        in.words(label + " ".repeat(Math.max(1, LABEL - label.length())), inks.dim(), says, inks.words());
    }
}
