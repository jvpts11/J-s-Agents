/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.client.ActWords;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.text.Marked;
import dev.jstech.agents.text.Wrap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.minecraft.Util;

/** Writes what an agent and the player told each other as lines of a terminal, each house in its own way. */
final class Told {

    private final Brand brand;
    private final AgentSession session;
    private final TerminalLook.Inks inks;
    private final Scroll scroll;
    private final KeptPictures pictures;
    /* What each answer comes to in lines, kept from one frame to the next for as long as it stays what it is. */
    private final Map<Entry, Laid> laid;
    private int picture;
    /* The lines beside which Orion's small star is drawn. */
    private final List<Integer> sparks = new ArrayList<>();

    private static final int MOST_PRINTED = 4;
    private static final int BESIDE = 76;
    private static final int SPARK_ROOM = TerminalArt.SPARK_WIDE + 2;
    private static final int SWEEP = 8;
    private static final int SWEEP_BEAT = 90;
    private static final String TICK = "\u221A ";
    private static final String BULLET = "\u25A0 ";
    private static final String CORNER = "  \u2514 ";
    private static final String RULE = "\u2500";

    /** An answer laid out: how long it was then, how wide the terminal, and the lines it came to. */
    record Laid(int length, int columns, Scroll lines) {
    }

    Told(final AgentSession session, final TerminalLook.Inks inks, final Scroll scroll, final KeptPictures pictures,
         final Map<Entry, Laid> laid) {
        this.pictures = pictures;
        this.laid = laid;
        this.brand = session.brand();
        this.session = session;
        this.inks = inks;
        this.scroll = scroll;
    }

    List<Integer> sparks() {
        return sparks;
    }

    void write(final List<Entry> entries) {
        for (int i = 0; i < entries.size(); i++) {
            final Entry entry = entries.get(i);
            if (entry instanceof Entry.Did) {
                int to = i;
                while (to + 1 < entries.size() && entries.get(to + 1) instanceof Entry.Did) {
                    to++;
                }
                did(entries.subList(i, to + 1).stream().map(Entry.Did.class::cast).toList());
                i = to;
            } else if (i + 1 < entries.size() && scroll.columns() >= BESIDE
                    && entry instanceof Entry.Helpers helpers && entries.get(i + 1) instanceof Entry.Planned planned) {
                final int half = (scroll.columns() - 2) / 2;
                scroll.gap().beside(helpers(helpers, half), planned(planned, half), 2).blank();
                i++;
            } else {
                one(entry);
            }
        }
    }

    /** The frame round what matters most: the agent's own colour, and Orion's whole fade. */
    IntUnaryOperator frame(final int wide) {
        return brand == Brand.ORION ? column -> TerminalLook.glow(inks, column / (double) (wide - 1))
                : column -> inks.accent();
    }

    private void one(final Entry entry) {
        switch (entry) {
            case Entry.Said said -> {
                scroll.gap().words("> ", inks.accent(), said.words(), inks.words(), inks.row());
                said.attached().forEach(name -> scroll.band(inks.row(), run("  + " + name, inks.dim())));
                scroll.blank();
            }
            case Entry.Wrote wrote -> wrote(wrote);
            case Entry.Did did -> did(List.of(did));
            case Entry.Planned planned -> scroll.gap().under(planned(planned, scroll.columns()), 0).blank();
            case Entry.Helpers helpers -> scroll.gap().under(helpers(helpers, scroll.columns()), 0).blank();
            case Entry.Drew drew -> {
                final int at = picture++;
                final String why = pictures.why(at);
                scroll.gap().words(BULLET, why.isEmpty() ? inks.good() : inks.bad(), why.isEmpty()
                        ? AgentTexts.say(TerminalTexts.MADE, pictures.path(at), drew.drawing().width(),
                        drew.drawing().height()) : AgentTexts.say(AgentTexts.NOT_SAVED) + ": " + why, inks.words());
            }
            case Entry.Failed failed -> {
                final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
                in.words("", inks.words(), AgentTexts.why(failed.failure().kind(), session.model()), inks.words());
                if (!failed.failure().detail().isEmpty()) {
                    in.words("", inks.dim(), "\"" + failed.failure().detail() + "\"", inks.dim());
                }
                scroll.gap().framed(in, column -> inks.bad(), run(AgentTexts.title(failed.failure().kind(),
                        session.model()), inks.bad()), null).blank();
            }
            case Entry.Noted noted -> scroll.gap().words("", inks.dim(), AgentTexts.say(noted.note(),
                    session.model()), inks.dim());
        }
    }

    private void wrote(final Entry.Wrote wrote) {
        scroll.gap();
        final boolean orion = brand == Brand.ORION;
        final int wide = scroll.columns() - (orion ? SPARK_ROOM : 0);
        final String words = wrote.words();
        Laid out = laid.get(wrote);
        if (out == null || out.length() != words.length() || out.columns() != wide) {
            final Scroll in = new Scroll(wide);
            marked(in, words);
            while (orion && in.lines().size() < TerminalArt.SPARK_TALL) {
                in.blank();
            }
            out = new Laid(words.length(), wide, in);
            laid.put(wrote, out);
        }
        if (orion) {
            sparks.add(scroll.lines().size());
        }
        scroll.under(out.lines(), orion ? SPARK_ROOM : 0).blank();
    }

    private void marked(final Scroll out, final String words) {
        boolean first = true;
        for (final Marked part : Marked.of(words)) {
            if (!first && !(part instanceof Marked.Paragraph paragraph && paragraph.text().startsWith("- "))) {
                out.blank();
            }
            first = false;
            switch (part) {
                case Marked.Paragraph paragraph -> out.words("", inks.words(), paragraph.text(), inks.words());
                case Marked.Code code -> {
                    if (!code.title().isEmpty()) {
                        out.band(inks.row(), run(" " + code.title(), inks.dim()));
                    }
                    for (final String line : code.lines()) {
                        for (final String some : Wrap.lines(line, out.columns() - 3, String::length)) {
                            final List<Scroll.Run> runs = new ArrayList<>(List.of(run(" ", inks.dim())));
                            runs.addAll(Painted.of(some, inks.words(), inks));
                            out.band(inks.row(), runs.toArray(Scroll.Run[]::new));
                        }
                    }
                }
            }
        }
    }

    /* What it did, one after the other: Orion frames them together, Brent Code lists them. */
    private void did(final List<Entry.Did> all) {
        if (brand == Brand.ORION) {
            final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
            all.forEach(each -> framedStep(in, each));
            scroll.gap().framed(in, column -> inks.edge(), null, null).blank();
        } else {
            all.forEach(this::step);
        }
    }

    private void framedStep(final Scroll in, final Entry.Did did) {
        final Entry.Did.State state = did.state();
        final boolean done = state == Entry.Did.State.DONE;
        in.ends(run(ending(did), state == Entry.Did.State.DENIED || state == Entry.Did.State.FAILED ? inks.bad()
                : done ? inks.dim() : inks.going()), run(done ? TICK : BULLET, ink(state)),
                run(ActWords.did(did.act(), session.folder()), inks.words()));
        printed(in, did, "  ");
    }

    private void step(final Entry.Did did) {
        final String whole = ActWords.did(did.act(), session.folder());
        final String about = Telling.brief(did.act(), session.folder());
        final boolean told = !about.isEmpty() && whole.endsWith(about);
        final List<Scroll.Run> runs = new ArrayList<>(List.of(run(BULLET, ink(did.state())),
                run(told ? whole.substring(0, whole.length() - about.length()) : whole, inks.words()),
                run(told ? about : "", inks.dim())));
        did.diff().ifPresent(diff -> {
            runs.add(run("  +" + diff.added(), inks.good()));
            runs.add(run(diff.removed() == 0 ? "" : " -" + diff.removed(), inks.bad()));
        });
        scroll.line(runs.toArray(Scroll.Run[]::new));
        final String ending = ending(did);
        if (!ending.isEmpty()) {
            scroll.line(run(CORNER, inks.edge()), run(ending, did.state() == Entry.Did.State.DONE ? inks.dim()
                    : did.state() == Entry.Did.State.RUNNING ? inks.going() : inks.bad()));
        }
        printed(scroll, did, "    ");
    }

    /* How something it did ended, in a word or two. */
    private static String ending(final Entry.Did did) {
        return switch (did.state()) {
            case WAITING -> "";
            case RUNNING -> AgentTexts.say(TerminalTexts.RUNNING);
            case DONE -> ActWords.found(did);
            case FAILED -> AgentTexts.say(AgentTexts.NOT_DONE);
            case DENIED -> AgentTexts.say(AgentTexts.DENIED);
        };
    }

    /* The last lines of what a command printed are the ones that say how it went. */
    private void printed(final Scroll out, final Entry.Did did, final String indent) {
        final boolean failed = did.state() == Entry.Did.State.FAILED;
        if (failed || did.act() instanceof Act.RunCommand && did.state() == Entry.Did.State.DONE) {
            did.last(MOST_PRINTED).forEach(each -> out.words(indent, inks.dim(), each, failed ? inks.bad() : inks.dim()));
        }
    }

    private int ink(final Entry.Did.State state) {
        return switch (state) {
            case WAITING, RUNNING -> inks.going();
            case DONE -> inks.good();
            case FAILED, DENIED -> inks.bad();
        };
    }

    private Scroll planned(final Entry.Planned planned, final int wide) {
        final Scroll in = new Scroll(wide - Scroll.FRAME);
        final List<String> steps = planned.steps();
        for (int i = 0; i < steps.size(); i++) {
            in.words(i + 1 + " ", inks.plan(), steps.get(i), inks.words());
        }
        return new Scroll(wide).framed(in, column -> inks.plan(), run(AgentTexts.say(TerminalTexts.PLAN),
                inks.plan()), run(AgentTexts.say(TerminalTexts.STEPS, steps.size()), inks.dim()));
    }

    private Scroll helpers(final Entry.Helpers helpers, final int wide) {
        final Scroll in = new Scroll(wide - Scroll.FRAME);
        for (final Entry.Helper each : helpers.all()) {
            final boolean going = each.state() == Entry.Did.State.RUNNING || each.state() == Entry.Did.State.WAITING;
            final int ink = ink(each.state());
            in.ends(run(AgentTexts.say(going ? TerminalTexts.RUNNING : each.state() == Entry.Did.State.DONE
                    ? TerminalTexts.DONE : TerminalTexts.FAILED), ink), run(BULLET, ink),
                    run(ActWords.name(each), inks.words()));
            final String doing = ActWords.doing(each).replace('\n', ' ');
            final int room = in.columns() - 2;
            in.line(run("  " + (doing.length() <= room ? doing : doing.substring(0, room - 2) + ".."), inks.dim()));
            in.line(bar(room, going, ink));
        }
        return new Scroll(wide).framed(in, column -> inks.edge(), run(AgentTexts.say(TerminalTexts.HELPERS,
                helpers.all().size()), inks.going()), null);
    }

    /* A line under a helper: whole once it is over, and a light that goes along it while it works. */
    private Scroll.Run[] bar(final int wide, final boolean going, final int ink) {
        if (!going) {
            return new Scroll.Run[] {run("  ", ink), run(RULE.repeat(wide), ink)};
        }
        final int at = (int) (Util.getMillis() / SWEEP_BEAT % (wide + SWEEP)) - SWEEP;
        final int from = Math.clamp(at, 0, wide);
        final int to = Math.clamp(at + SWEEP, 0, wide);
        return new Scroll.Run[] {run("  ", ink), run(RULE.repeat(from), inks.off()), run(RULE.repeat(to - from), ink),
                run(RULE.repeat(wide - to), inks.off())};
    }

    static Scroll.Run run(final String text, final int ink) {
        return new Scroll.Run(text, ink);
    }
}
