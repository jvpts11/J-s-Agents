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
import dev.jstech.agents.client.link.Recipient;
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
        final String order = AgentTexts.say(duty.on() ? DutyTexts.PAUSE : DutyTexts.RESUME) + "  " + duty.name();
        if (!duty.mine()) {
            // Another player's is held off by whoever sits at its computer, and nothing more.
            return new Menu(DutyTexts.AT_WORK, List.of(order, AgentTexts.say(DutyTexts.BACK)), at -> {
                if (at == 0) {
                    shelf.order(duty, duty.on() ? "pause" : "resume");
                }
                show.accept(null);
            });
        }
        return new Menu(DutyTexts.AT_WORK, List.of(order, AgentTexts.say(DutyTexts.WAKE),
                AgentTexts.say(DutyTexts.RETIRE), AgentTexts.say(DutyTexts.BACK)), at -> {
                    switch (at) {
                        case 0 -> shelf.order(duty, duty.on() ? "pause" : "resume");
                        case 1 -> shelf.order(duty, "wake");
                        case 2 -> {
                            show.accept(sure(shelf, duty, show));
                            return;
                        }
                        default -> {
                            // Nothing is asked of it.
                        }
                    }
                    show.accept(null);
                });
    }

    /* Taken off, one is gone with all it was told: a digit too many is no yes to that. */
    private static Menu sure(final DutyShelf shelf, final DutyShelf.Seen duty, final Consumer<Menu> show) {
        return new Menu(DutyTexts.SURE, List.of(AgentTexts.say(DutyTexts.BACK),
                AgentTexts.say(DutyTexts.RETIRE) + "  " + duty.name()), at -> {
                    if (at == 1) {
                        shelf.retire(duty);
                    }
                    show.accept(null);
                });
    }

    private static String row(final DutyShelf.Seen duty) {
        return duty.name() + "  " + AgentTexts.say(DutyTexts.ON, duty.computer()) + ", " + DutyTexts.stands(duty)
                + (duty.mine() ? "" : ", " + duty.owner());
    }

    /**
     * Lays out what the player would let an agent do: the whole of what it is told, and after it, right over the
     * answers, all it may do from then on.
     */
    static void write(final Scroll in, final Duty duty, final AgentSession session, final TerminalLook.Inks inks) {
        in.ends(Told.run(session.model().shown() + ", " + DutyTexts.effort(session.effort()), inks.dim()),
                Told.run(" " + duty.name(), inks.accent()));
        for (final String told : duty.instructions().strip().split("\n")) {
            in.words(" ", inks.dim(), told, inks.words(), inks.row());
        }
        line(in, DutyTexts.WAKES, DutyTexts.wakes(duty.every(), duty.hears()) + ", " + (duty.computer().isEmpty()
                ? AgentTexts.say(DutyTexts.HERE) : AgentTexts.say(DutyTexts.ON, duty.computer())), inks);
        line(in, DutyTexts.HEARS, DutyTexts.hears(duty.hears()), inks);
        line(in, DutyTexts.MAY, DutyTexts.may(duty), inks);
        line(in, DutyTexts.WRITES, DutyTexts.writes(duty), inks);
        line(in, DutyTexts.AWAY, DutyTexts.away(Recipient.away(session.link(), session.model())), inks);
    }

    private static void line(final Scroll in, final TextKey what, final String says, final TerminalLook.Inks inks) {
        final String label = " " + AgentTexts.say(what);
        in.words(label + " ".repeat(Math.max(1, LABEL - label.length())), inks.dim(), says, inks.words());
    }
}
