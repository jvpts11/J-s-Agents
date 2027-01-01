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
import dev.jstech.agents.client.Reveal;
import dev.jstech.agents.client.WorkTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.window.FirstRunScreen;
import dev.jstech.agents.content.AgentOptions;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Goal;
import dev.jstech.agents.run.Making;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.run.Wanted;
import dev.jstech.agents.talk.Tokens;
import dev.jstech.agents.text.Marked;
import dev.jstech.agents.text.Plain;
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
    private Opening.How how = Opening.How.USUAL;
    /* Whether the request is the player's own: typed by them, or agreed to with Enter when it was not. */
    private boolean agreed;
    private boolean asked;
    private boolean over;
    private boolean left;
    /* Where what came of the request begins, in a conversation it goes on with; and whether that one was opened. */
    private int from;
    private boolean opened;
    private String answered = "";
    private KeptPictures pictures;
    private final Reveal reveal = new Reveal();
    private int up;
    /* The line what is asked about begins on, the change over the question with it; NONE while nothing is asked. */
    private int asks = NONE;

    private static final int NONE = -1;
    private static final int MOST_PRINTED = 12;
    private static final int MOST_LINES = 16;
    private static final int INDENT = 3;
    private static final int BLINK = 500;
    private static final int SPIN_BEAT = 120;
    private static final String SPIN = "|/-\\";
    private static final String TICK = "\u221A";
    private static final String CROSS = "x";

    @Override
    public void opened(final ITerminal terminal) {
        final Opening told = Opening.of(terminal);
        folder = told.folder();
        request = told.request();
        agreed = told.typed();
        how = told.how();
        session = new AgentSession(terminal.computer(), Brand.GFT, true, folder);
        pictures = new KeptPictures(session);
        how.effort().ifPresent(session::effort);
        how.mode().ifPresent(session::mode);
        FirstRunScreen.before(Brand.GFT, session);
    }

    @Override
    public TextScreen draw(final ITerminal terminal, final int columns, final int rows) {
        session.tick();
        final TerminalLook.Inks inks = TerminalLook.of(Brand.GFT);
        final TextScreen screen = new TextScreen(columns, rows, inks.words(), inks.ground());
        final Scroll scroll = new Scroll(columns - 2 * TerminalLook.MARGIN);
        scroll.line(run(shown(folder) + (unix() ? "$ " : "> ") + typed(), inks.words()),
                run(request.isEmpty() ? "" : " \"" + request.replace("\n", " ") + "\"", inks.script()));
        asks = NONE;
        body(scroll, inks, false);
        question(scroll, inks);
        final int foot = session.run().busy() && session.run().wanted().isEmpty() ? 2 : 0;
        final int room = Math.max(1, rows - foot);
        final int all = scroll.lines().size();
        up = Math.clamp(up, 0, Math.max(0, all - room));
        final int first = Math.max(0, all - room - up);
        scroll.on(screen, first, room, 0);
        if (foot > 0) {
            foot(screen, inks, Math.min(all - first + 1, rows - 1));
        }
        session.run().wanted().ifPresent(wanted -> CodeView.asked(screen, inks, wanted, first - asks, columns));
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
        } else if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            up += key == GLFW.GLFW_KEY_UP ? 1 : -1;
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
            ask();
        }
        final boolean kept = pictures.keep();
        if (asked && !session.busy() && session.hears() && kept && session.entries().size() > from && !over) {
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

    /* With a conversation to go on with, that is read first. */
    private void ask() {
        if (how.goesOn() && !opened) {
            if (session.shelf().ready()) {
                opened = true;
                session.here().stream().findFirst().ifPresent(session::open);
            }
            return;
        }
        if (!session.hears()) {
            return;
        }
        asked = true;
        from = session.entries().size();
        if (how.goal()) {
            session.goal(request);
        } else {
            session.ask(request, List.of());
        }
    }

    /* Gives the terminal back once, however many times it is drawn before that is done. */
    private void leave(final ITerminal terminal, final List<CliLine> lines) {
        if (!left) {
            left = true;
            Minecraft.getInstance().execute(() -> terminal.close(lines));
        }
    }

    /* What stood before the request, as it was typed. */
    private String typed() {
        final StringBuilder out = new StringBuilder(Brand.GFT.command());
        how.effort().ifPresent(effort -> out.append(' ').append(AgentOptions.EFFORT).append(' ').append(effort.id()));
        how.mode().ifPresent(mode -> out.append(" --").append(mode.id()));
        out.append(how.goesOn() ? " " + AgentOptions.CONTINUE : "").append(how.goal() ? " " + AgentOptions.GOAL : "");
        return out.toString();
    }

    /* How long it has been at it and what it wrote, on a line of its own at the foot. */
    private void foot(final TextScreen screen, final TerminalLook.Inks inks, final int row) {
        final AgentRun run = session.run();
        final String says = run.state() == AgentRun.State.QUEUED ? AgentTexts.say(AgentTexts.QUEUED, run.before())
                : WorkTexts.lasted(run.progress().millis()) + "  " + AgentTexts.say(TerminalTexts.TOME_TOKENS,
                Tokens.written(run.progress().tokens())) + "   " + AgentTexts.say(WorkTexts.ESC_STOPS);
        screen.put(TerminalLook.MARGIN, row, says, inks.dim());
    }

    /* What it has done so far; what is left on the terminal behind it is only what it changed and what it said. */
    private void body(final Scroll scroll, final TerminalLook.Inks inks, final boolean leaving) {
        scroll.gap().line(new Scroll.Run(" " + Brand.GFT.terminal() + " ", inks.ground(), inks.words()),
                new Scroll.Run(" " + Brand.GFT.version() + " ", inks.words(), inks.bar()),
                run("  " + session.model().shown() + ", "
                        + DutyTexts.effort(session.effort()).toLowerCase(Locale.ROOT), inks.dim()));
        scroll.blank();
        final List<Entry> entries = session.entries();
        int picture = 0;
        for (int at = 0; at < entries.size(); at++) {
            final Entry entry = entries.get(at);
            if (at < from) {
                picture += entry instanceof Entry.Drew ? 1 : 0;
                continue;
            }
            switch (entry) {
                case Entry.Said ignored -> {
                    // It stands on the command's own line.
                }
                case Entry.Wrote wrote -> words(scroll, inks, leaving ? wrote.words()
                        : reveal.of(wrote, session.run().busy()));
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
                case Entry.Round round -> scroll.gap().ends(run(round.isOver() ? AgentTexts.say(WorkTexts.HOLDING,
                        round.holding(), round.checks()) : "", inks.good()), run(AgentTexts.say(WorkTexts.ROUND,
                        round.number()), inks.words()));
                case Entry.Compacted compacted -> scroll.words("", inks.dim(), compacted.isOver()
                        ? WorkTexts.pressed(compacted) : AgentTexts.say(WorkTexts.COMPACTING), inks.dim());
                case Entry.Helpers helpers -> helpers.all().forEach(each -> scroll.line(run(" " + (each.state()
                        == Entry.Did.State.RUNNING ? spin() : TICK) + " ", inks.words()), run(ActWords.name(each) + ": "
                        + ActWords.doing(each).replace('\n', ' '), inks.dim())));
                case Entry.Planned ignored -> {
                    // It has no plans.
                }
            }
        }
        session.run().making().ifPresent(making -> making(scroll, inks, making));
        session.run().goal().ifPresent(goal -> goal(scroll, inks, goal));
        if (!agreed) {
            scroll.gap().line(run(AgentTexts.say(TerminalTexts.TOME_AGREE), inks.dim()));
        } else if (leaving) {
            done(scroll, inks);
        }
    }

    /* The checks of the goal it works at, and what showed each the last time somebody looked. */
    private static void goal(final Scroll scroll, final TerminalLook.Inks inks, final Goal goal) {
        scroll.gap().line(run(WorkTexts.stands(goal), inks.dim()));
        goal.checks().forEach(check -> scroll.ends(run(check.figure(), check.holds() ? inks.good() : inks.going()),
                run(" " + (check.holds() ? TICK : CROSS) + " ", check.holds() ? inks.good() : inks.going()),
                run(check.words(), inks.words())));
        if (!goal.why().isEmpty()) {
            scroll.words("   ", inks.bad(), goal.why(), inks.bad());
        }
        scroll.blank();
    }

    /* What it came to: how long it took, what it wrote and what it changed. */
    private void done(final Scroll scroll, final TerminalLook.Inks inks) {
        if (session.entries().size() <= from || !(session.entries().getLast() instanceof Entry.Wrote)) {
            return;
        }
        final List<Diff> changed = session.entries().stream().skip(from).filter(Entry.Did.class::isInstance)
                .map(Entry.Did.class::cast).filter(did -> did.state() == Entry.Did.State.DONE)
                .flatMap(did -> did.diff().stream()).toList();
        final int added = changed.stream().mapToInt(Diff::added).sum();
        final int removed = changed.stream().mapToInt(Diff::removed).sum();
        final AgentRun.Progress took = session.run().progress();
        scroll.gap().line(new Scroll.Run(" " + AgentTexts.say(TerminalTexts.DONE) + " ", inks.ground(), inks.good()),
                run(" " + AgentTexts.say(TerminalTexts.TOME_TOOK, WorkTexts.lasted(took.millis()),
                        Tokens.written(took.tokens())), inks.dim()),
                run(changed.isEmpty() ? "" : ", " + (changed.size() == 1 ? AgentTexts.say(TerminalTexts.TOME_FILE)
                        : AgentTexts.say(TerminalTexts.TOME_FILES, changed.size())), inks.dim()),
                run(added == 0 ? "" : ", +" + added, inks.good()), run(removed == 0 ? "" : " -" + removed,
                        inks.bad()));
    }

    private static boolean looks(final Act act) {
        return act instanceof Act.ReadFile || act instanceof Act.ListFiles || act instanceof Act.SearchFiles
                || act instanceof Act.LookUp;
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

    /* One thing it did or does: a mark that turns while it goes on, and how long it took at the end of the line. */
    private void did(final Scroll scroll, final TerminalLook.Inks inks, final Entry.Did did) {
        final boolean waits = did.state() == Entry.Did.State.WAITING;
        if (waits && asks == NONE) {
            asks = scroll.lines().size();
        }
        if (did.act() instanceof Act.MakePicture) {
            // What it made is said once it is kept.
            return;
        }
        if (waits && did.diff().isPresent()) {
            asked(scroll, inks, did.diff().get(), shown(Telling.brief(did.act(), folder)));
            return;
        }
        final boolean done = did.state() == Entry.Did.State.DONE;
        final boolean bad = did.state() == Entry.Did.State.FAILED || did.state() == Entry.Did.State.DENIED;
        final List<String> printed = did.act() instanceof Act.RunCommand && !waits ? did.last(MOST_PRINTED)
                : bad ? did.last(1) : List.of();
        final String one = done && printed.size() == 1 && printed.getFirst().length() < scroll.columns() / 2
                ? printed.getFirst().strip() : "";
        final Scroll.Run ends = !one.isEmpty() ? run(one, inks.good()) : bad ? run(AgentTexts.say(did.state()
                == Entry.Did.State.DENIED ? AgentTexts.DENIED : AgentTexts.NOT_DONE), inks.bad())
                : run(did.took().stream().mapToObj(WorkTexts::precisely).findFirst().orElse(""), inks.dim());
        final String what = shown(Telling.brief(did.act(), folder));
        final String whole = says(did.act(), done || bad, what);
        final boolean told = !what.isEmpty() && whole.endsWith(what);
        scroll.ends(ends, run(" " + (done ? TICK : bad ? CROSS : waits ? " " : spin()) + " ", done ? inks.good() : bad
                        ? inks.bad() : inks.words()),
                run(told ? whole.substring(0, whole.length() - what.length()) : whole, inks.dim()),
                run(told ? what : "", inks.words()));
        if (one.isEmpty()) {
            printed.forEach(each -> scroll.words("   ", inks.dim(), each, bad ? inks.bad() : inks.accent()));
        }
        did.diff().ifPresent(diff -> {
            final Scroll in = new Scroll(scroll.columns() - INDENT);
            Changes.write(in, diff, inks, MOST_LINES);
            scroll.under(in, INDENT);
        });
    }

    /* What it does, or did, in the words of a log. */
    private static String says(final Act act, final boolean over, final String what) {
        final TextKey key = switch (act) {
            case Act.ReadFile ignored -> over ? TerminalTexts.TOME_READ : TerminalTexts.TOME_READING;
            case Act.ListFiles ignored -> over ? TerminalTexts.TOME_LISTED : TerminalTexts.TOME_LISTING;
            case Act.SearchFiles ignored -> over ? TerminalTexts.TOME_SEARCHED : TerminalTexts.TOME_SEARCHING;
            case Act.LookUp ignored -> over ? TerminalTexts.TOME_LOOKED_UP : TerminalTexts.TOME_LOOKING_UP;
            case Act.WriteFile ignored -> over ? TerminalTexts.TOME_WROTE : TerminalTexts.TOME_WRITING;
            case Act.EditFile ignored -> over ? TerminalTexts.TOME_CHANGED : TerminalTexts.TOME_CHANGING;
            case Act.DeleteFile ignored -> over ? TerminalTexts.TOME_DELETED : TerminalTexts.TOME_DELETING;
            case Act.RunCommand ignored -> over ? TerminalTexts.TOME_RAN : TerminalTexts.TOME_RUNNING;
            default -> null;
        };
        return key == null ? ActWords.did(act, "") : AgentTexts.say(key, what);
    }

    /* A change it asks about: every line of it, in a frame. */
    private static void asked(final Scroll scroll, final TerminalLook.Inks inks, final Diff diff, final String what) {
        final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
        Changes.write(in, diff, inks);
        scroll.gap().framed(in, column -> inks.edge(), run(what, inks.words()), run(Changes.told(diff), inks.good()));
    }

    /* What it is writing now, as it writes it. */
    private void making(final Scroll scroll, final TerminalLook.Inks inks, final Making making) {
        final String about = shown(Plain.visible(making.about()).replace('\n', ' '));
        final boolean file = making.tool().equals("write_file") || making.tool().equals("edit_file");
        if (about.isEmpty() || !file && !making.tool().equals("run_command")) {
            return;
        }
        scroll.line(run(" " + spin() + " ", inks.words()), run(AgentTexts.say(!file ? TerminalTexts.TOME_TYPING
                : making.tool().equals("write_file") ? TerminalTexts.TOME_WRITING : TerminalTexts.TOME_CHANGING, ""),
                inks.dim()), run(about, inks.words()));
        final List<String> last = making.last(MOST_LINES);
        final Scroll in = new Scroll(scroll.columns() - INDENT);
        for (int i = 0; i < last.size(); i++) {
            final String line = Plain.visible(last.get(i));
            final int room = in.columns() - 5;
            final List<Scroll.Run> runs = new ArrayList<>(List.of(new Scroll.Run(String.format(Locale.ROOT, "%3d ",
                    making.lines() - last.size() + i + 1), inks.number(), inks.addedGutter())));
            runs.addAll(Painted.of(line.substring(0, Math.min(room, line.length())), inks.added(), inks));
            in.band(inks.addedOn(), runs.toArray(Scroll.Run[]::new));
        }
        scroll.under(in, INDENT);
    }

    private static String spin() {
        return SPIN.charAt((int) (Util.getMillis() / SPIN_BEAT % SPIN.length())) + "";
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
            if (wanted.act() instanceof Act.RunCommand command) {
                // The line stands over this already; what is typed after it, nowhere else.
                command.input().forEach(each -> scroll.words(" < ", inks.dim(), each, inks.script()));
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
