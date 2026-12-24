/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Diff;
import dev.jstech.agents.client.ActWords;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.window.FirstRunScreen;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.run.Wanted;
import dev.jstech.agents.text.Marked;
import dev.jstech.agents.text.Wrap;
import dev.jstech.computers.api.client.ITerminal;
import dev.jstech.computers.api.client.TerminalProgram;
import dev.jstech.computers.program.cli.CliLine;
import dev.jstech.computers.program.cli.CliSpan;
import dev.jstech.computers.program.cli.CliStyle;
import dev.jstech.core.gui.TextScreen;
import dev.jstech.core.text.TextKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * tome, ClosedAI's agent for the terminal: it is told one thing on its own line, does it, and gives the prompt back
 * with what it did left over it, as a command does.
 */
public final class TomeTerminal extends TerminalProgram {

    private AgentSession session;
    private String folder = "";
    private String request = "";
    /* Whether the request is the player's own: typed by them, or agreed to with Enter when it was not. */
    private boolean agreed;
    private boolean asked;
    private boolean over;
    private boolean left;
    private String answered = "";
    private KeptPictures pictures;
    private int up;
    /* The line what is asked about begins on, the change over the question with it; NONE while nothing is asked. */
    private int asks = NONE;

    private static final int NONE = -1;
    private static final int MOST_PRINTED = 12;
    private static final int BLINK = 500;

    @Override
    public void opened(final ITerminal terminal) {
        final Opening told = Opening.of(terminal);
        folder = told.folder();
        request = told.request();
        agreed = told.typed();
        session = new AgentSession(terminal.computer(), Brand.GFT, true, folder);
        pictures = new KeptPictures(session);
        told.effort().ifPresent(session::effort);
        FirstRunScreen.before(Brand.GFT, session);
    }

    @Override
    public TextScreen draw(final ITerminal terminal, final int columns, final int rows) {
        session.tick();
        final TerminalLook.Inks inks = TerminalLook.of(Brand.GFT);
        final TextScreen screen = new TextScreen(columns, rows, inks.words(), inks.ground());
        final Scroll scroll = new Scroll(columns - 2 * TerminalLook.MARGIN);
        scroll.line(run(shown(folder) + (unix() ? "$ " : "> ") + Brand.GFT.command(), inks.words()),
                run(request.isEmpty() ? "" : " \"" + request.replace("\n", " ") + "\"", inks.script()));
        asks = NONE;
        body(scroll, inks, false);
        question(scroll, inks);
        final int all = scroll.lines().size();
        up = Math.clamp(up, 0, Math.max(0, all - rows));
        final int from = Math.max(0, all - rows - up);
        scroll.on(screen, from, rows, 0);
        session.run().wanted().ifPresent(wanted -> CodeView.asked(screen, inks, wanted, from - asks, columns));
        go(terminal, columns, inks);
        return screen;
    }

    @Override
    public boolean keyPressed(final ITerminal terminal, final int key, final int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE || Keys.control(key, modifiers, GLFW.GLFW_KEY_C)) {
            session.stop();
            over = true;
            asked = true;
        } else if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            up += (key == GLFW.GLFW_KEY_PAGE_UP ? 1 : -1) * Math.max(1, terminal.rows() - 1);
        } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            agreed = true;
        }
        return true;
    }

    @Override
    public boolean charTyped(final ITerminal terminal, final char typed) {
        session.run().wanted().ifPresent(wanted -> {
            // What is typed as a question comes up was meant for something else, whatever letters are in it.
            if (!wanted.ready(Util.getNanos())) {
                wanted.stirred(Util.getNanos());
                return;
            }
            switch (Character.toLowerCase(typed)) {
                case 'y' -> answer(wanted, Wanted.Reply.YES);
                case 'n' -> answer(wanted, Wanted.Reply.NO);
                case 'a' -> {
                    if (ActWords.forGood(wanted).isPresent()) {
                        answer(wanted, Wanted.Reply.FOR_GOOD);
                    }
                }
                default -> {
                    // It waits for one of the three.
                }
            }
        });
        return true;
    }

    @Override
    public boolean scrolled(final ITerminal terminal, final double delta) {
        up += delta > 0 ? 3 : -3;
        return true;
    }

    @Override
    public void closed() {
        session.close();
    }

    /** What it is open on, for a test. */
    public AgentSession session() {
        return session;
    }

    private void answer(final Wanted wanted, final Wanted.Reply reply) {
        answered = reply == Wanted.Reply.YES ? "y" : reply == Wanted.Reply.NO ? "n" : "a";
        wanted.answer(reply, "", Util.getNanos());
    }

    /* Asks once the computer has said how it stands, and gives the prompt back once the answer is over. */
    private void go(final ITerminal terminal, final int columns, final TerminalLook.Inks inks) {
        if (request.isEmpty()) {
            leave(terminal, List.of(new CliLine(AgentTexts.say(TerminalTexts.TOME_USAGE), CliStyle.PLAIN)));
            return;
        }
        if (!asked && agreed && session.link().standing().isPresent() && !FirstRunScreen.stands()) {
            asked = true;
            session.ask(request, List.of());
        }
        final boolean kept = pictures.keep();
        if (asked && !session.busy() && kept && !session.entries().isEmpty() && !over) {
            over = true;
            return;
        }
        if (over) {
            // The terminal keeps no margin of its own, and folds a line as wide as itself.
            final Scroll said = new Scroll(columns - 2 * TerminalLook.MARGIN);
            body(said, inks, true);
            leave(terminal, said.lines().stream().map(line -> line(line, inks)).toList());
        }
    }

    /* Gives the terminal back once, however many times it is drawn before that is done. */
    private void leave(final ITerminal terminal, final List<CliLine> lines) {
        if (!left) {
            left = true;
            Minecraft.getInstance().execute(() -> terminal.close(lines));
        }
    }

    /* What it has done so far; what is left on the terminal behind it is only what it changed and what it said. */
    private void body(final Scroll scroll, final TerminalLook.Inks inks, final boolean leaving) {
        scroll.gap().line(new Scroll.Run(" " + Brand.GFT.terminal() + " ", inks.ground(), inks.words()),
                new Scroll.Run(" " + Brand.GFT.version() + " ", inks.words(), inks.bar()),
                run("  " + session.model().shown() + ", "
                        + DutyTexts.effort(session.effort()).toLowerCase(Locale.ROOT), inks.dim()));
        scroll.blank();
        int picture = 0;
        for (final Entry entry : session.entries()) {
            switch (entry) {
                case Entry.Said ignored -> {
                    // It stands on the command's own line.
                }
                case Entry.Wrote wrote -> words(scroll, inks, wrote.words());
                case Entry.Did did -> {
                    if (!leaving || !looks(did.act())) {
                        did(scroll, inks, did);
                    }
                }
                case Entry.Drew drew -> {
                    final String why = pictures.why(picture);
                    final String path = pictures.path(picture++);
                    scroll.words("", inks.accent(), why.isEmpty() ? AgentTexts.say(TerminalTexts.MADE, shown(path),
                            drew.drawing().width(), drew.drawing().height()) : AgentTexts.say(AgentTexts.NOT_SAVED)
                            + ": " + why, why.isEmpty() ? inks.accent() : inks.bad());
                }
                case Entry.Failed failed -> {
                    final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
                    in.words("", inks.words(), AgentTexts.why(failed.failure().kind(), session.model()),
                            inks.words());
                    scroll.gap().framed(in, column -> inks.bad(), run(AgentTexts.title(failed.failure().kind(),
                            session.model()), inks.bad()), null);
                }
                case Entry.Noted noted -> scroll.words("", inks.dim(), AgentTexts.say(noted.note(), session.model()),
                        inks.dim());
                case Entry.Planned ignored -> {
                    // It has no plans,
                }
                case Entry.Helpers ignored -> {
                    // nor helpers.
                }
            }
        }
        final AgentRun run = session.run();
        if (!over && run.wanted().isEmpty() && run.state() != AgentRun.State.WRITING) {
            scroll.line(run(!agreed ? AgentTexts.say(TerminalTexts.TOME_AGREE) : run.state() == AgentRun.State.QUEUED
                    ? AgentTexts.say(AgentTexts.QUEUED, run.before())
                    : AgentTexts.say(TerminalTexts.TOME_THINKING), inks.dim()));
        }
    }

    private static boolean looks(final Act act) {
        return act instanceof Act.ReadFile || act instanceof Act.ListFiles || act instanceof Act.SearchFiles;
    }

    private static void words(final Scroll scroll, final TerminalLook.Inks inks, final String words) {
        scroll.gap();
        for (final Marked part : Marked.of(words)) {
            switch (part) {
                case Marked.Paragraph paragraph -> scroll.words("", inks.words(), paragraph.text(), inks.words());
                case Marked.Code code -> code.lines().stream().flatMap(each -> Wrap.lines(each, scroll.columns() - 2,
                        String::length).stream()).forEach(each -> {
                            final List<Scroll.Run> runs = new ArrayList<>(List.of(run("  ", inks.dim())));
                            runs.addAll(Painted.of(each, inks.words(), inks));
                            scroll.line(runs.toArray(Scroll.Run[]::new));
                        });
            }
        }
        scroll.blank();
    }

    private void did(final Scroll scroll, final TerminalLook.Inks inks, final Entry.Did did) {
        if (did.state() == Entry.Did.State.WAITING && asks == NONE) {
            asks = scroll.lines().size();
        }
        final String what = shown(Telling.brief(did.act(), folder));
        switch (did.act()) {
            case Act.ReadFile ignored -> look(scroll, inks, did, TerminalTexts.TOME_READ, what);
            case Act.ListFiles ignored -> look(scroll, inks, did, TerminalTexts.TOME_LISTED, what);
            case Act.SearchFiles ignored -> look(scroll, inks, did, TerminalTexts.TOME_SEARCHED, what);
            case Act.MakePicture ignored -> {
                // What it made is said once it is kept.
            }
            case Act.RunCommand command -> {
                scroll.gap().words(" > ", inks.accent(), command.command(), inks.words(), inks.row());
                if (did.state() != Entry.Did.State.WAITING) {
                    did.last(MOST_PRINTED).forEach(each -> scroll.words("   ", inks.dim(), each, inks.accent()));
                }
            }
            default -> changed(scroll, inks, did, what);
        }
    }

    /* Something it looked at: a tick, and at the end of the line how much it found. */
    private static void look(final Scroll scroll, final TerminalLook.Inks inks, final Entry.Did did,
                             final TextKey says, final String what) {
        final boolean done = did.state() == Entry.Did.State.DONE;
        final String whole = AgentTexts.say(says, what);
        final boolean told = whole.endsWith(what);
        scroll.ends(run(done ? ActWords.found(did) : did.state() == Entry.Did.State.DENIED
                        ? AgentTexts.say(AgentTexts.DENIED) : did.state() == Entry.Did.State.FAILED
                        ? AgentTexts.say(AgentTexts.NOT_DONE) : "", done ? inks.dim() : inks.bad()),
                run(done ? " \u221A " : " \u25A0 ", done ? inks.good() : inks.going()),
                run(told ? whole.substring(0, whole.length() - what.length()) : whole, inks.dim()),
                run(told ? what : "", inks.words()));
    }

    /* A file it changes: the lines in a frame, and, once it is settled, what came of it. */
    private static void changed(final Scroll scroll, final TerminalLook.Inks inks, final Entry.Did did,
                                final String what) {
        final Optional<Diff> diff = did.diff();
        if (diff.isPresent()) {
            final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
            in.words("", inks.dim(), what, inks.words());
            Changes.write(in, diff.get(), inks);
            scroll.gap().framed(in, column -> inks.edge(), run(what, inks.words()), run(Changes.told(diff.get()),
                    inks.good()));
        } else {
            scroll.gap().words(" ", inks.words(), what, inks.words());
        }
        if (did.state() == Entry.Did.State.DONE) {
            scroll.gap().line(new Scroll.Run(" \u221A " + AgentTexts.say(TerminalTexts.TOME_APPLIED) + " ",
                            inks.ground(), inks.good()), run("  " + AgentTexts.say(TerminalTexts.TOME_FILE),
                            inks.words()), run(diff.map(each -> "  +" + each.added()).orElse(""), inks.good()),
                    run(diff.map(each -> "  -" + each.removed()).orElse(""), inks.bad())).blank();
        } else if (did.state() != Entry.Did.State.WAITING && did.state() != Entry.Did.State.RUNNING) {
            scroll.gap().line(run(AgentTexts.say(TerminalTexts.TOME_NOT_APPLIED), inks.bad())).blank();
        }
    }

    /* The question the player answers with a letter, the letters drawn as keys, under what it is about. */
    private void question(final Scroll scroll, final TerminalLook.Inks inks) {
        session.run().wanted().ifPresent(wanted -> {
            scroll.gap();
            asks = asks == NONE ? scroll.lines().size() : asks;
            final boolean changes = wanted.act() instanceof Act.WriteFile || wanted.act() instanceof Act.EditFile;
            final String about = shown(Telling.brief(wanted.act(), folder));
            final String words = switch (wanted.act()) {
                case Act.RunCommand ignored -> AgentTexts.say(TerminalTexts.TOME_RUN);
                case Act.DeleteFile ignored -> AgentTexts.say(TerminalTexts.TOME_DELETE, about);
                default -> changes ? AgentTexts.say(TerminalTexts.TOME_APPLY) : AgentTexts.say(
                        TerminalTexts.TOME_ALLOW);
            };
            if (!changes && !(wanted.act() instanceof Act.RunCommand) && !(wanted.act() instanceof Act.DeleteFile)) {
                scroll.words(" ", inks.dim(), ActWords.asks(wanted.act(), Brand.GFT.terminal()) + " " + about,
                        inks.words());
                if (wanted.act() instanceof Act.Deploy deploy) {
                    Duties.write(scroll, deploy.duty(), session, inks);
                } else if (wanted.act() instanceof Act.AskAgent ask) {
                    scroll.words(" ", inks.dim(), ask.words(), inks.script());
                }
            }
            ActWords.besides(wanted, session).forEach(each -> scroll.words(" ", inks.dim(), each, inks.accent()));
            scroll.words(" ", inks.words(), words, inks.words());
            final List<Scroll.Run> runs = new ArrayList<>(List.of(run(" ", inks.words())));
            key(runs, inks, "y", AgentTexts.say(TerminalTexts.TOME_YES));
            key(runs, inks, "n", AgentTexts.say(TerminalTexts.TOME_NO));
            scroll.line(runs.toArray(Scroll.Run[]::new));
            // What it would let from then on is written out, in lines of its own where there is much of it.
            ActWords.forGood(wanted).ifPresent(good -> scroll.words(" a ", inks.accent(), good, inks.dim()));
            scroll.blank();
            scroll.line(run(" > ", inks.accent()), run(Util.getMillis() / BLINK % 2 == 0 ? "\u2588" : " ",
                    inks.words()));
        });
    }

    private static void key(final List<Scroll.Run> runs, final TerminalLook.Inks inks, final String letter,
                            final String says) {
        runs.add(new Scroll.Run(" " + letter + " ", inks.ground(), inks.words()));
        runs.add(run(" " + says + "   ", inks.dim()));
    }

    /** The letter answered last, for a test. */
    public String answered() {
        return answered;
    }

    private boolean unix() {
        return folder.startsWith("/");
    }

    /* A path as this system writes it. */
    private String shown(final String path) {
        return unix() ? path : path.replace('/', '\\');
    }

    /* A line as the terminal keeps it, in the styles it has: its own words for what is added, taken out or labelled. */
    private static CliLine line(final Scroll.Line line, final TerminalLook.Inks inks) {
        return CliLine.of(line.runs().stream().map(run -> new CliSpan(run.text(), style(run, inks)))
                .toArray(CliSpan[]::new));
    }

    private static CliStyle style(final Scroll.Run run, final TerminalLook.Inks inks) {
        final int ground = run.ground();
        if (ground != 0) {
            return ground == inks.addedOn() || ground == inks.addedGutter() ? CliStyle.ADDED
                    : ground == inks.removedOn() || ground == inks.removedGutter() ? CliStyle.REMOVED
                    : ground == inks.good() ? CliStyle.TAG_OK : ground == inks.words() ? CliStyle.TAG : CliStyle.PLAIN;
        }
        final int ink = run.ink();
        return ink == inks.good() ? CliStyle.OK : ink == inks.bad() ? CliStyle.ERROR : ink == inks.script()
                ? CliStyle.YELLOW : ink == inks.markup() ? CliStyle.CYAN : ink == inks.dim() || ink == inks.edge()
                ? CliStyle.DIM : CliStyle.PLAIN;
    }

    private static Scroll.Run run(final String text, final int ink) {
        return new Scroll.Run(text, ink);
    }
}
