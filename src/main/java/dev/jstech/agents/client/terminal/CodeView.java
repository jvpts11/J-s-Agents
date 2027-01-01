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
import dev.jstech.agents.act.Mode;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.client.ActWords;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.Wear;
import dev.jstech.agents.client.WorkTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.ChatShelf;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Goal;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.run.Waiting;
import dev.jstech.agents.run.Wanted;
import dev.jstech.agents.talk.Tokens;
import dev.jstech.agents.text.LineEditor;
import dev.jstech.agents.text.Wrap;
import dev.jstech.core.gui.TextScreen;
import dev.jstech.core.text.TextKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.FastColor;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a code terminal: the page it opens on, what was told, what it asks, and at the foot how the agent is getting on,
 * what waits its turn, and the line the player writes on. The goal it works at stands over everything.
 */
final class CodeView {

    private final Brand brand;
    private final AgentSession session;
    /* How many lines up from the last the player has turned. */
    private int up;
    /* How many lines of what was told the terminal had room for as it was last drawn. */
    private int room = 1;
    /* Whether a question just came up, whose beginning is to be seen first. */
    private boolean asks;
    private boolean unfolded;
    private final KeptPictures pictures;
    private final Told.Memo memo = new Told.Memo();

    private static final int BLINK = 500;
    private static final int MOST_TYPED = 5;
    private static final int METER = 9;
    private static final int LEFT_METER = 12;
    /** What the pages the two open on take, side by side. */
    private static final int WIDE_PAGE = 70;
    private static final int TALL_PAGE = 18;
    private static final int LEFT = 30;
    private static final int RECENT = 3;
    private static final int TIP = 9;
    private static final long DAY = 86_400_000L;
    /* The rows how it is getting on takes, and the letters its words leave free for small Blot. */
    private static final int STATUS = 2;
    private static final int BESIDE = TerminalArt.LITTLE_WIDE + 6;
    private static final int LIGHT = 6;
    private static final int LIGHT_BEAT = 70;
    private static final int LAMP = 5;
    private static final int LAMP_BEAT = 45;
    private static final int SPIN_BEAT = 220;
    private static final int LITTLE_BEAT = 240;
    private static final int MOST_WAITING = 3;
    private static final List<String> SPIN = List.of("+", "x", "*", "x");
    private static final String RULE = "\u2500";
    private static final String DOWN = "\u2502 ";
    private static final String BLOCK = "\u2588";
    private static final String DOT = "\u25A0";
    private static final String TICK = "\u221A";

    /**
     * What stands at the foot now.
     *
     * @param line    what is being written
     * @param menu    what is picked from in its place, or null
     * @param instead whether what is written is what to do instead of something said no to
     * @param aside   what the program itself says, under what was told
     */
    record Foot(LineEditor line, @Nullable Menu menu, boolean instead, List<String> aside) {
    }

    /** A way it is set to work, as the line under the prompt names it: its tag, what it says, and its colours. */
    private record Tag(String name, String says, int ink, int rule) {
    }

    CodeView(final AgentSession session) {
        this.session = session;
        this.brand = session.brand();
        this.pictures = new KeptPictures(session);
    }

    void turn(final int by) {
        up += by;
    }

    /** Turns a page up or down: all but one line of what is seen, so that no line is ever skipped. */
    void page(final int way) {
        up += way * Math.max(1, room - 1);
    }

    void toEnd() {
        up = 0;
    }

    /** A question came up: it is shown from its first line, however long it is. */
    void toQuestion() {
        asks = true;
    }

    /** Writes out every step and every round, or only what each came to. */
    void unfold() {
        unfolded = !unfolded;
    }

    TextScreen draw(final Foot foot, final int columns, final int rows) {
        final TerminalLook.Inks inks = TerminalLook.of(brand);
        final TextScreen screen = new TextScreen(columns, rows, inks.words(), inks.ground());
        final int wide = columns - 2 * TerminalLook.MARGIN;
        final Scroll goal = goal(wide, inks);
        final int top = goal.lines().size();
        final Scroll scroll = new Scroll(wide);
        pictures.keep();
        final Told told = new Told(session, inks, scroll, pictures, memo, unfolded);
        final boolean begun = !session.entries().isEmpty() || session.run().busy();
        final boolean opening = !begun && foot.aside().isEmpty() && foot.menu() == null || session.resumed();
        final boolean page = opening && wide >= WIDE_PAGE && rows >= TALL_PAGE;
        if (page && brand == Brand.BRENT) {
            brentPage(scroll, inks);
        } else if (page) {
            orionPage(scroll, inks);
        } else if (!begun || rows < TALL_PAGE) {
            head(scroll, inks);
        }
        told.write(session.entries());
        aside(scroll, inks, foot.aside());
        final int question = scroll.lines().size();
        final Scroll options = foot.menu() == null ? new Scroll(wide) : menu(scroll, inks, told, foot.menu(),
                rows - top - 3);
        if (foot.menu() == null && foot.instead()) {
            scroll.gap().line(Told.run(AgentTexts.say(TerminalTexts.INSTEAD), inks.dim()));
        }
        final int typed = foot.menu() != null ? 0 : Math.min(MOST_TYPED, spans(foot.line(), wide).size());
        final int line = typed == 0 ? options.lines().size() + 3 : typed + (brand == Brand.BRENT ? 3 : 5);
        final int status = begun && foot.menu() == null ? STATUS : 0;
        final Scroll queue = foot.menu() == null ? queue(wide, inks) : new Scroll(wide);
        final int block = line + status + queue.lines().size();
        room = Math.max(1, rows - top - block - (typed == 0 || begun ? 0 : 1));
        final int all = scroll.lines().size();
        if (asks && foot.menu() != null) {
            up = Math.max(0, all - room - question);
            asks = false;
        }
        up = Math.clamp(up, 0, Math.max(0, all - room));
        final int from = Math.max(0, all - room - up);
        goal.on(screen, 0, top, 0);
        scroll.on(screen, from, room, top);
        final TerminalArt.Room seen = new TerminalArt.Room(top, top + room);
        if (page) {
            pictures(screen, inks, top - from, seen);
        }
        told.drawn().forEach(each -> each.drawing().draw(screen, TerminalLook.MARGIN + each.column(),
                top + each.line() - from, seen));
        if (foot.menu() != null) {
            options.on(screen, 0, options.lines().size(), rows - line);
            if (foot.menu().about() instanceof Wanted wanted) {
                asked(screen, inks, wanted, from - question - 1, columns);
                below(screen, inks, all - from - room, columns, top + room - 1);
            }
        }
        // Once there is a conversation the line stays at the foot; before, it follows the page it opens on.
        final int at = begun ? rows - line : Math.min(Math.min(all, room) + 1 + top, rows - line);
        if (status > 0) {
            status(screen, inks, columns, at - status - queue.lines().size(), scroll, from + room - 1);
        }
        queue.on(screen, 0, queue.lines().size(), at - queue.lines().size());
        if (brand == Brand.ORION) {
            if (typed > 0) {
                box(screen, inks, foot, columns, rows - line, typed);
            }
            orionFoot(screen, inks, columns, rows - 2);
        } else if (typed > 0) {
            rules(screen, inks, foot, columns, at, typed);
            brentFoot(screen, inks, columns, at + typed + 2);
        } else {
            brentFoot(screen, inks, columns, rows - 2);
        }
        return screen;
    }

    /* A question whose beginning is out of sight says so over what is seen of it, and counts as read
     * once it stood there. */
    static void asked(final TextScreen screen, final TerminalLook.Inks inks, final Wanted wanted,
                              final int hidden, final int columns) {
        if (hidden > 0) {
            final String says = " " + AgentTexts.say(AgentTexts.MORE_ABOVE, hidden) + " ";
            screen.put(Math.max(0, columns - says.length() - TerminalLook.MARGIN - 1), 0, says, inks.ground(),
                    inks.accent());
        } else {
            wanted.seen(Util.getNanos());
        }
    }

    private static void below(final TextScreen screen, final TerminalLook.Inks inks, final int hidden,
                              final int columns, final int row) {
        if (hidden > 0) {
            final String says = " " + AgentTexts.say(AgentTexts.MORE_BELOW, hidden) + " ";
            screen.put(Math.max(0, columns - says.length() - TerminalLook.MARGIN - 1), row, says, inks.ground(),
                    inks.accent());
        }
    }

    // the pages they open on

    /* Two columns in a frame: who is there and where, and how one begins. */
    private void brentPage(final Scroll scroll, final TerminalLook.Inks inks) {
        final int pressed = session.run().pressed();
        final int right = scroll.columns() - Scroll.FRAME - LEFT - 3;
        final Scroll here = new Scroll(LEFT);
        here.blank().line(centred(AgentTexts.say(TerminalTexts.WELCOME, Minecraft.getInstance().getUser().getName()),
                inks.words()));
        for (int i = 0; i < TerminalArt.DROP_TALL + 1; i++) {
            here.blank();
        }
        final String model = session.model().shown();
        final String tries = AgentTexts.say(TerminalTexts.TRIES, DutyTexts.effort(session.run().pressed() == 0
                ? session.effort() : session.tries()));
        final String both = model + " " + tries;
        here.line(Told.run(" ".repeat(Math.max(0, (LEFT - both.length()) / 2)) + model + " ", inks.accent()),
                Told.run(tries, inks.dim()));
        here.line(centred(home(session.folder()), inks.dim()));
        final Scroll begin = new Scroll(right);
        begin.blank().line(Told.run(AgentTexts.say(TerminalTexts.STARTED), inks.accent()));
        final List<ChatShelf.Chat> chats = session.here();
        // A goal or a long piece of work the game was closed on waits where it was: it is what one came back for.
        final boolean halfway = !session.resumed() && !chats.isEmpty() && chats.getFirst().halfway();
        if (halfway) {
            tip(begin, inks, "/resume", TerminalTexts.TIP_HALF_DONE, inks.going());
        }
        if (pressed > 0) {
            tip(begin, inks, "/clear", WorkTexts.TIP_CLEAR, inks.words());
        }
        tip(begin, inks, "/plan", TerminalTexts.TIP_PLAN, inks.words());
        if (pressed == 0 && !halfway) {
            tip(begin, inks, "@file", TerminalTexts.TIP_FILE, inks.words());
        }
        tip(begin, inks, "/model", pressed == 0 ? TerminalTexts.TIP_MODEL : WorkTexts.TIP_LARGER, inks.words());
        begin.line(Told.run(RULE.repeat(right), inks.edge()));
        begin.line(Told.run(AgentTexts.say(TerminalTexts.RECENT), inks.accent()));
        chats.stream().limit(RECENT).forEach(chat -> begin.ends(Told.run(when(chat), chat.pressed() == 0 ? inks.dim()
                : TerminalLook.modes().goal()), Told.run(chat.title(), inks.words())));
        if (chats.isEmpty()) {
            begin.words("", inks.dim(), AgentTexts.say(TerminalTexts.NO_CHATS), inks.dim());
        }
        final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
        for (int i = 0; i < Math.max(here.lines().size(), begin.lines().size()); i++) {
            final List<Scroll.Run> runs = new ArrayList<>(i < here.lines().size() ? here.lines().get(i).runs()
                    : List.of());
            final int taken = runs.stream().mapToInt(run -> run.text().length()).sum();
            runs.add(Told.run(" ".repeat(LEFT - taken + 1) + DOWN, inks.edge()));
            if (i < begin.lines().size()) {
                runs.addAll(begin.lines().get(i).runs());
            }
            in.line(runs.toArray(Scroll.Run[]::new));
        }
        scroll.blank().framed(in, column -> inks.accent(), Told.run(brand.terminal() + " " + brand.version(),
                inks.accent()), pressed == 0 ? null : Told.run(pressed == 1 ? AgentTexts.say(WorkTexts.COMPACTED_ONCE)
                : AgentTexts.say(WorkTexts.COMPACTED, pressed), TerminalLook.modes().goal())).blank();
    }

    private static String when(final ChatShelf.Chat chat) {
        final String day = AgentTexts.say(chat.when() < System.currentTimeMillis() - DAY ? AgentTexts.EARLIER
                : AgentTexts.TODAY).toLowerCase(Locale.ROOT);
        if (chat.halfway()) {
            return AgentTexts.say(TerminalTexts.HALF_DONE, day);
        }
        return chat.pressed() == 0 ? day : chat.pressed() == 1 ? AgentTexts.say(WorkTexts.TIMES_ONCE, day)
                : AgentTexts.say(WorkTexts.TIMES, day, chat.pressed());
    }

    private void orionPage(final Scroll scroll, final TerminalLook.Inks inks) {
        final int beside = TerminalArt.STAR_WIDE + 4;
        for (int i = 0; i < 2 + TerminalArt.NAME_TALL; i++) {
            scroll.blank();
        }
        scroll.blank();
        final List<Scroll.Run> line = new ArrayList<>(List.of(Told.run(" ".repeat(beside), inks.dim())));
        line.addAll(glowing(AgentTexts.say(TerminalTexts.TAGLINE), inks));
        scroll.line(line.toArray(Scroll.Run[]::new));
        scroll.blank().blank();
        tip(scroll, inks, " 1  /share", TerminalTexts.TIP_SHARE, inks.glow1());
        tip(scroll, inks, " 2  @file", TerminalTexts.TIP_FILE, inks.glow2());
        tip(scroll, inks, " 3  /model", TerminalTexts.TIP_MODEL, inks.glow3());
        tip(scroll, inks, " 4  /help", TerminalTexts.TIP_HELP, inks.glow4());
        scroll.blank();
    }

    private void pictures(final TextScreen screen, final TerminalLook.Inks inks, final int top,
                          final TerminalArt.Room seen) {
        if (brand == Brand.BRENT) {
            TerminalArt.blot(screen, TerminalLook.MARGIN + 2 + (LEFT - TerminalArt.DROP_WIDE) / 2, top + 4, seen,
                    Wear.of(session.run().pressed()));
            return;
        }
        if (top < 0) {
            return;
        }
        final int beside = TerminalLook.MARGIN + TerminalArt.STAR_WIDE + 4;
        TerminalArt.star(screen, TerminalLook.MARGIN + 1, top + 1, seen, inks, 0.0);
        TerminalArt.name(screen, beside, top + 2, inks);
        final int after = beside + TerminalArt.NAME_WIDE + 2;
        screen.put(after, top + 3, "CLI", inks.words());
        screen.put(after, top + 4, brand.version(), inks.dim());
    }

    private static void tip(final Scroll scroll, final TerminalLook.Inks inks, final String what, final TextKey says,
                            final int ink) {
        scroll.line(Told.run(what + " ".repeat(Math.max(1, what.startsWith(" ") ? TIP + 5 - what.length()
                : TIP - what.length())), ink), Told.run(AgentTexts.say(says), inks.dim()));
    }

    private static Scroll.Run centred(final String text, final int ink) {
        final String some = text.length() <= LEFT ? text : text.substring(0, LEFT);
        return Told.run(" ".repeat((LEFT - some.length()) / 2) + some, ink);
    }

    private static List<Scroll.Run> glowing(final String text, final TerminalLook.Inks inks) {
        final List<Scroll.Run> out = new ArrayList<>();
        for (int i = 0; i < text.length(); i++) {
            out.add(Told.run(text.substring(i, i + 1), TerminalLook.glow(inks, i / (double) Math.max(1,
                    text.length() - 1))));
        }
        return out;
    }

    // what is told

    private void head(final Scroll scroll, final TerminalLook.Inks inks) {
        final AgentModel model = session.model();
        scroll.line(Told.run(brand.terminal() + " " + brand.version(), inks.accent()), Told.run("   " + model.shown()
                + ", " + DutyTexts.effort(session.effort()).toLowerCase(Locale.ROOT) + "   " + home(session.folder()),
                inks.dim()));
        scroll.blank();
    }

    private void aside(final Scroll scroll, final TerminalLook.Inks inks, final List<String> aside) {
        final List<String> all = new ArrayList<>(aside);
        // Said for as long as nothing was asked: the model picked the last time is not there, and another answers.
        if (session.entries().isEmpty()) {
            session.missing().ifPresent(gone -> all.addFirst(AgentTexts.say(TerminalTexts.INSTEAD_OF, gone.shown(),
                    session.model().shown())));
        }
        if (all.isEmpty()) {
            return;
        }
        scroll.gap();
        for (final String each : all) {
            final int split = each.indexOf("  ");
            if (split > 0) {
                tip(scroll, inks, each.substring(0, split), each.substring(split).strip());
            } else {
                scroll.words("", inks.dim(), each, inks.dim());
            }
        }
    }

    private static void tip(final Scroll scroll, final TerminalLook.Inks inks, final String what, final String says) {
        scroll.words(what + " ".repeat(Math.max(1, TIP + 5 - what.length())), inks.accent(), says, inks.dim());
    }

    // the goal, over everything

    /* What was asked for, and how one knows that it is done. */
    private Scroll goal(final int wide, final TerminalLook.Inks inks) {
        final Scroll out = new Scroll(wide);
        final Goal goal = session.run().goal().orElse(null);
        if (goal == null) {
            return out;
        }
        final TerminalLook.Modes modes = TerminalLook.modes();
        final Scroll in = new Scroll(wide - Scroll.FRAME);
        in.line(Told.run(cut(goal.words().replace('\n', ' '), in.columns()), inks.words()));
        for (final Goal.Check check : goal.checks()) {
            final int ink = check.holds() ? inks.words() : inks.going();
            in.ends(Told.run(check.figure(), check.holds() ? inks.dim() : inks.going()),
                    Told.run((check.holds() ? TICK : DOT) + " ", check.holds() ? inks.good() : inks.going()),
                    Told.run(check.words(), ink));
        }
        if (goal.checks().isEmpty()) {
            in.line(Told.run(AgentTexts.say(WorkTexts.GOAL_SETTING), inks.dim()));
        }
        if (goal.state() == Goal.State.GIVEN_UP) {
            in.words("", inks.bad(), goal.why().isEmpty() ? AgentTexts.say(WorkTexts.GOAL_STUCK) : goal.why(),
                    inks.bad());
        } else if (goal.state() == Goal.State.PAUSED) {
            in.words("", inks.dim(), AgentTexts.say(WorkTexts.GOAL_GO_ON), inks.dim());
        }
        return out.framed(in, column -> modes.goalRule(), Told.run(AgentTexts.say(WorkTexts.GOAL), modes.goal()),
                Told.run(WorkTexts.stands(goal), inks.dim())).blank();
    }

    // what is asked

    /*
     * Writes what is asked over the lines so far. One that fits the screen stands in a frame with its answers; of one
     * that does not, the answers come back to stand at the foot, where they stay while the rest is read.
     */
    private Scroll menu(final Scroll scroll, final TerminalLook.Inks inks, final Told told, final Menu menu,
                        final int most) {
        scroll.gap();
        final Scroll foot = new Scroll(scroll.columns());
        if (!(menu.about() instanceof Wanted wanted) || wanted.act() instanceof Act.PresentPlan) {
            // A menu of the program's own is about the very words that ask for the pick.
            final TextKey asks = menu.about() instanceof TextKey words ? words : TerminalTexts.ACCEPT;
            scroll.line(Told.run(AgentTexts.say(asks), inks.words()));
            options(scroll, menu, inks);
            return foot;
        }
        final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
        wanted(in, wanted, inks);
        final Scroll below = new Scroll(in.columns());
        ActWords.besides(wanted, session).forEach(each -> below.words(" ", inks.dim(), each, inks.accent()));
        below.line(Told.run(RULE.repeat(in.columns()), inks.edge()));
        options(below, menu, inks);
        below.line(Told.run("esc ", inks.accent()), Told.run(AgentTexts.say(TerminalTexts.ESC_STOPS), inks.dim()));
        final Scroll.Run title = Told.run(ActWords.asks(wanted.act(), wanted.helper().isEmpty() ? brand.shown()
                : wanted.helper()), inks.accent());
        final Scroll.Run count = wanted.diff().map(diff -> Told.run(Changes.told(diff), inks.good())).orElse(null);
        if (in.lines().size() + below.lines().size() + 2 <= most) {
            in.under(below, 0);
            scroll.framed(in, told.frame(scroll.columns()), title, count);
            return foot;
        }
        scroll.framed(in, told.frame(scroll.columns()), title, count);
        // What it is about stays in sight with the answers, wherever the player has turned to.
        return foot.framed(below, told.frame(scroll.columns()), Told.run(Telling.brief(wanted.act(),
                session.folder()), inks.accent()), count);
    }

    private static void options(final Scroll scroll, final Menu menu, final TerminalLook.Inks inks) {
        final boolean plan = menu.about() instanceof Wanted wanted && wanted.act() instanceof Act.PresentPlan;
        for (int i = 0; i < menu.options().size(); i++) {
            final String words = i + 1 + ". " + menu.options().get(i);
            if (i == menu.at()) {
                scroll.words(" > ", plan ? inks.plan() : inks.accent(), words, plan ? inks.plan() : inks.accent(),
                        plan ? inks.planRow() : inks.pick());
            } else {
                scroll.words("   ", inks.words(), words, inks.words());
            }
        }
    }

    private void wanted(final Scroll in, final Wanted wanted, final TerminalLook.Inks inks) {
        final Optional<Diff> diff = wanted.diff();
        if (diff.isPresent()) {
            in.words(" ", inks.dim(), Telling.brief(wanted.act(), session.folder()), inks.words());
            Changes.write(in, diff.get(), inks);
        } else if (wanted.act() instanceof Act.RunCommand command) {
            in.words(" > ", inks.accent(), command.whole(), inks.words(), inks.row());
        } else if (wanted.act() instanceof Act.Deploy deploy) {
            Duties.write(in, deploy.duty(), session, inks);
        } else if (wanted.act() instanceof Act.AskAgent ask) {
            in.words(" ", inks.dim(), ask.to(), inks.accent()).words(" ", inks.dim(), ask.words(), inks.words());
        } else if (!Telling.brief(wanted.act(), session.folder()).isEmpty()) {
            in.words(" ", inks.dim(), Telling.brief(wanted.act(), session.folder()),
                    wanted.act() instanceof Act.DeleteFile ? inks.bad() : inks.words());
        }
    }

    // how it is getting on

    /*
     * What it is at, for how long and with how much written, small Blot writing beside it; once it is over, what it
     * took. Blot keeps out of the way of words that come as far as it stands.
     */
    private void status(final TextScreen screen, final TerminalLook.Inks inks, final int columns, final int row,
                        final Scroll told, final int above) {
        final AgentRun run = session.run();
        final Entry.Compacted presses = session.entries().isEmpty() || !(session.entries().getLast()
                instanceof Entry.Compacted last) || last.isOver() ? null : last;
        if (presses != null) {
            pressing(screen, inks, columns, row, presses);
            return;
        }
        final boolean busy = run.busy();
        int end;
        if (!busy) {
            final AgentRun.Progress took = run.progress();
            end = took.tokens() == 0L ? 2 : put(screen, 2, row, WorkTexts.took(brand, took.millis(), took.tokens()),
                    inks.dim(), columns);
        } else if (run.state() == AgentRun.State.QUEUED) {
            screen.put(2, row, spin(), inks.going());
            end = put(screen, 4, row, run.before() == 0 ? AgentTexts.say(AgentTexts.QUEUED_NEXT)
                    : AgentTexts.say(AgentTexts.QUEUED, run.before()), inks.words(), columns);
        } else {
            screen.put(2, row, spin(), inks.going());
            final boolean checks = run.goal().filter(goal -> goal.state() == Goal.State.CHECKING).isPresent();
            end = lit(screen, inks, 4, row, checks ? AgentTexts.say(WorkTexts.GOAL_CHECKING)
                    : Wear.of(run.pressed()).verb(brand)) + 2;
            final String so = WorkTexts.lasted(run.progress().millis());
            end = put(screen, end, row, run.goal().filter(goal -> goal.state() == Goal.State.WORKING).isPresent()
                    ? AgentTexts.say(WorkTexts.STATUS_ROUND, so) : AgentTexts.say(WorkTexts.STATUS, so,
                    Tokens.written(run.progress().tokens())), inks.dim(), columns);
            end = put(screen, end, row, ", " + AgentTexts.say(WorkTexts.ESC_STOPS), inks.dim(), columns);
        }
        // Under the one that was just pressed there is no second one: the large one is Blot as it is now.
        final boolean pressed = !busy && !session.entries().isEmpty()
                && session.entries().getLast() instanceof Entry.Compacted;
        final int at = columns - BESIDE + 3;
        if (brand == Brand.BRENT && !pressed && end < at && clear(told, above, at) && clear(told, above - 1, at)) {
            TerminalArt.little(screen, at, row - 2, busy, Util.getMillis() / LITTLE_BEAT);
        }
    }

    /* Whether that line of what was told leaves the columns from there on empty. */
    private static boolean clear(final Scroll told, final int line, final int column) {
        return line < 0 || line >= told.lines().size() || told.lines().get(line).text().stripTrailing().length()
                < column - TerminalLook.MARGIN;
    }

    private void pressing(final TextScreen screen, final TerminalLook.Inks inks, final int columns, final int row,
                          final Entry.Compacted entry) {
        final TerminalLook.Modes modes = TerminalLook.modes();
        screen.put(2, row, spin(), inks.going());
        final String verb = AgentTexts.say(WorkTexts.COMPACTING);
        final int at = lamp(verb.length() + 2 * LIGHT, LIGHT_BEAT) - LIGHT;
        for (int i = 0; i < verb.length(); i++) {
            screen.put(4 + i, row, verb.substring(i, i + 1), lighter(modes.goal(), inks.words(), i - at, LIGHT));
        }
        put(screen, 6 + verb.length(), row, AgentTexts.say(WorkTexts.COMPACTING_OF, (int) (entry.done()
                * entry.messages()), entry.messages()), inks.dim(), columns);
        final int wide = columns - 2 * TerminalLook.MARGIN - 2;
        for (int i = 0; i < wide; i++) {
            screen.put(2 + i, row + 1, RULE, i < wide * entry.done() ? modes.pressing() : modes.pressed());
        }
    }

    private static String spin() {
        return SPIN.get((int) (Util.getMillis() / SPIN_BEAT % SPIN.size()));
    }

    /* What it says it is doing, a light passing over its letters; the column after it. */
    private int lit(final TextScreen screen, final TerminalLook.Inks inks, final int x, final int y,
                    final String words) {
        final double turned = Util.getMillis() / 2_400.0;
        final int at = lamp(words.length() + 2 * LIGHT, LIGHT_BEAT) - LIGHT;
        for (int i = 0; i < words.length(); i++) {
            final double along = i / (double) Math.max(1, words.length() - 1);
            // Orion's fade goes round; Brent Code's stands still, and a light goes over it.
            screen.put(x + i, y, words.substring(i, i + 1), brand == Brand.ORION
                    ? TerminalLook.round(inks, i / 18.0 + turned)
                    : lighter(TerminalLook.glow(inks, along), inks.words(), i - at, LIGHT));
        }
        return x + words.length();
    }

    private static int lamp(final int far, final int beat) {
        return (int) (Util.getMillis() / beat % Math.max(1, far));
    }

    private static int lighter(final int ink, final int light, final int away, final int reach) {
        return FastColor.ARGB32.lerp(0.85F * Math.max(0.0F, 1.0F - Math.abs(away) / (float) reach), ink, light);
    }

    // what waits its turn

    private Scroll queue(final int wide, final TerminalLook.Inks inks) {
        final Scroll out = new Scroll(wide);
        final List<Waiting> all = session.run().waiting();
        if (all.isEmpty()) {
            return out;
        }
        final boolean busy = session.run().busy();
        final Scroll in = new Scroll(wide - Scroll.FRAME);
        for (int i = 0; i < Math.min(MOST_WAITING, all.size()); i++) {
            final Waiting each = all.get(i);
            final String when = AgentTexts.say(each.goal() ? WorkTexts.WAITING_END : i == 0 ? WorkTexts.WAITING_NEXT
                    : WorkTexts.WAITING_AFTER);
            final String words = (each.goal() ? "/goal " : "") + each.words().replace('\n', ' ');
            in.ends(Told.run(busy ? when : "", inks.dim()), Told.run(i + 1 + "  ", inks.accent()),
                    Told.run(cut(words, in.columns() - when.length() - 5), inks.words()));
        }
        if (all.size() > MOST_WAITING) {
            in.line(Told.run("   " + AgentTexts.say(WorkTexts.WAITING_MORE, all.size() - MOST_WAITING), inks.dim()));
        }
        in.words("", inks.dim(), AgentTexts.say(busy ? WorkTexts.WAITING_SAYS : WorkTexts.WAITING_IDLE), inks.dim());
        return out.framed(in, column -> TerminalLook.modes().pressed(), Told.run(AgentTexts.say(WorkTexts.WAITING,
                all.size()), inks.going()), Told.run(AgentTexts.say(WorkTexts.WAITING_UP), inks.dim())).blank();
    }

    // the line the player writes on

    private static List<Wrap.Span> spans(final LineEditor line, final int wide) {
        return Wrap.spans(line.text(), wide - 6, String::length);
    }

    /* How it is set to work, as its tag and its rules tell it; empty for the way it begins in. */
    private Optional<Tag> tag(final TerminalLook.Inks inks) {
        final TerminalLook.Modes modes = TerminalLook.modes();
        if (session.run().goal().filter(goal -> goal.open() && goal.state() != Goal.State.PAUSED).isPresent()) {
            return Optional.of(new Tag(AgentTexts.say(WorkTexts.GOAL), AgentTexts.say(WorkTexts.GOAL_SAYS),
                    modes.goal(), modes.goalRule()));
        }
        final Mode mode = session.mode();
        return switch (mode) {
            case ASK -> Optional.empty();
            case EDITS -> Optional.of(new Tag(WorkTexts.name(mode), WorkTexts.says(mode), modes.edits(),
                    modes.editsRule()));
            case PLAN -> Optional.of(new Tag(WorkTexts.name(mode), WorkTexts.says(mode), inks.plan(), inks.plan()));
            case AUTO -> Optional.of(new Tag(WorkTexts.name(mode), WorkTexts.says(mode), modes.auto(),
                    modes.autoRule()));
        };
    }

    /* Brent Code's line, between two rules in the colour of how it works, a light running along them while it does. */
    private void rules(final TextScreen screen, final TerminalLook.Inks inks, final Foot foot, final int columns,
                       final int y, final int typed) {
        final Optional<Tag> tag = tag(inks);
        final int ink = tag.map(Tag::rule).orElse(inks.edge());
        final int wide = columns - 2 * TerminalLook.MARGIN;
        screen.put(TerminalLook.MARGIN, y, RULE.repeat(wide), ink);
        screen.put(TerminalLook.MARGIN, y + typed + 1, RULE.repeat(wide), ink);
        if (session.run().busy() && session.run().wanted().isEmpty()) {
            final int lamp = lamp(wide + LAMP, LAMP_BEAT) - LAMP;
            for (int i = 0; i < LAMP; i++) {
                if (lamp + i >= 0 && lamp + i < wide) {
                    screen.put(TerminalLook.MARGIN + lamp + i, y, RULE, FastColor.ARGB32.lerp((i + 1.0F) / LAMP, ink,
                            inks.going()));
                }
            }
        }
        final TextKey hint = session.run().goal().filter(goal -> !goal.open()).isPresent() ? WorkTexts.GOAL_TRY
                : session.run().pressed() > 0 ? TerminalTexts.TRY_WORN : TerminalTexts.TRY;
        written(screen, inks, foot.line(), columns, TerminalLook.MARGIN + 1, y + 1, typed,
                tag.map(Tag::ink).orElse(inks.accent()), AgentTexts.say(hint));
    }

    /* Orion's, in a box of its whole fade, which says so when it does not ask first. */
    private void box(final TextScreen screen, final TerminalLook.Inks inks, final Foot foot, final int columns,
                     final int y, final int typed) {
        final int wide = columns - 2 * TerminalLook.MARGIN;
        final Scroll in = new Scroll(wide - Scroll.FRAME);
        for (int i = 0; i < typed; i++) {
            in.blank();
        }
        final Scroll.Run tag = tag(inks).map(each -> Told.run(each.name() + ", " + each.says(), each.ink()))
                .orElse(null);
        new Scroll(wide).framed(in, column -> TerminalLook.glow(inks, column / (double) (wide - 1)), tag, null)
                .on(screen, 0, typed + 2, y);
        written(screen, inks, foot.line(), columns, TerminalLook.MARGIN + 2, y + 1, typed, inks.accent(),
                AgentTexts.say(TerminalTexts.ORION_HINT));
    }

    private void written(final TextScreen screen, final TerminalLook.Inks inks, final LineEditor line,
                         final int columns, final int x, final int y, final int most, final int mark,
                         final String hint) {
        final List<Wrap.Span> spans = spans(line, columns - 2 * TerminalLook.MARGIN);
        int at = 0;
        while (at + 1 < spans.size() && line.caret() >= spans.get(at + 1).from()) {
            at++;
        }
        final int first = Math.clamp(at - most + 1L, 0, Math.max(0, spans.size() - most));
        for (int i = first; i < Math.min(spans.size(), first + most); i++) {
            screen.put(x, y + i - first, i == 0 ? "> " : "  ", mark);
            screen.put(x + 2, y + i - first, spans.get(i).of(line.text()), inks.words());
        }
        if (line.isEmpty() && (session.entries().isEmpty() || session.resumed() || session.run().goal()
                .filter(goal -> !goal.open()).isPresent())) {
            screen.put(x + 4, y, hint, inks.hint());
        }
        if (session.run().state() == AgentRun.State.COMPACTING && line.isEmpty()) {
            return;
        }
        if (Util.getMillis() / BLINK % 2 == 0) {
            final int caret = line.caret();
            final int column = x + 2 + Math.min(caret - spans.get(at).from(), columns - 8);
            // Over a letter the block takes its place, the letter showing in it.
            if (caret < line.text().length()) {
                screen.put(column, y + at - first, line.text().substring(caret, caret + 1), inks.ground(),
                        inks.words());
            } else {
                screen.put(column, y + at - first, BLOCK, inks.words());
            }
        }
    }

    // how the agent stands

    private void brentFoot(final TextScreen screen, final TerminalLook.Inks inks, final int columns, final int row) {
        final AgentRun run = session.run();
        final long window = run.window();
        final double full = window <= 0L ? 0.0 : run.used() / (double) window;
        final String context = AgentTexts.say(TerminalTexts.CONTEXT);
        final String percent = Math.round(full * 100.0) + "%";
        final int meter = columns - 2 - 5 - METER;
        final int words = meter - context.length() - 1;
        int x = 2;
        final Optional<Tag> tag = tag(inks);
        if (run.wanted().isPresent()) {
            screen.put(x, row, spin(), inks.going());
            x = lit(screen, inks, x + 2, row, Wear.of(run.pressed()).verb(brand));
            put(screen, x + 2, row, AgentTexts.say(TerminalTexts.WAITING), inks.dim(), words - 1);
        } else if (tag.isPresent()) {
            final String name = " " + tag.get().name().toUpperCase(Locale.ROOT) + " ";
            screen.put(x, row, name, inks.ground(), tag.get().ink());
            put(screen, x + name.length() + 1, row, tag.get().says(), inks.dim(), words - 1);
        } else {
            x = put(screen, x, row, "shift+tab ", inks.accent(), words - 1);
            x = put(screen, x, row, AgentTexts.say(WorkTexts.CHANGES_MODE) + "   ", inks.dim(), words - 1);
            x = put(screen, x, row, "/help ", inks.accent(), words - 1);
            put(screen, x, row, AgentTexts.say(TerminalTexts.HELP_KEY), inks.dim(), words - 1);
        }
        screen.put(words, row, context, inks.dim());
        TerminalLook.meter(screen, meter, row, METER, full, inks, false);
        screen.put(meter + METER + 1, row, percent, inks.dim());
    }

    private void orionFoot(final TextScreen screen, final TerminalLook.Inks inks, final int columns, final int row) {
        final AgentRun run = session.run();
        final long window = run.window();
        final double left = window <= 0L ? 1.0 : Math.clamp(1.0 - run.used() / (double) window, 0.0, 1.0);
        screen.fill(0, row, columns, 1, inks.words(), inks.bar());
        final String percent = AgentTexts.say(TerminalTexts.LEFT, Math.round(left * 100.0));
        final int says = columns - 2 - percent.length();
        final int meter = says - 1 - LEFT_METER;
        final String model = session.model().shown();
        final int named = meter - 2 - model.length();
        screen.put(says, row, percent, inks.dim());
        TerminalLook.meter(screen, meter, row, LEFT_METER, left, inks, true);
        screen.put(named, row, model, inks.words());
        final String shared = AgentTexts.say(session.sharing() ? TerminalTexts.SHARED : TerminalTexts.NOT_SHARED);
        final String folder = home(session.folder());
        final int most = named - shared.length() - 9;
        int x = 2;
        if (most > 3) {
            final String some = folder.length() <= most ? folder : ".." + folder.substring(folder.length() - most + 2);
            x = put(screen, x, row, some + "   ", inks.dim(), named);
        }
        x = put(screen, x, row, DOT + " ", session.sharing() ? inks.good() : inks.off(), named);
        put(screen, x, row, shared, session.sharing() ? inks.words() : inks.dim(), named - 1);
    }

    /* Writes words up to a column, and answers where they ended. */
    private static int put(final TextScreen screen, final int x, final int y, final String text, final int ink,
                           final int end) {
        screen.put(x, y, text.substring(0, Math.clamp(end - x, 0, text.length())), ink);
        return x + text.length();
    }

    private static String cut(final String words, final int most) {
        return words.length() <= most ? words : words.substring(0, Math.max(0, most - 2)) + "..";
    }

    /** A folder as this computer's prompt writes it. */
    String shown(final String path) {
        return home(path);
    }

    /* A path with the person's own folder written as such prompts write it. */
    private String home(final String path) {
        final String home = session.link().standing().map(Standing::home).orElse("");
        final boolean unix = path.startsWith("/");
        final String inside = Paths.from(home, path);
        return unix && path.equals(home) ? "~" : unix && !inside.equals(path) && !home.isEmpty() ? "~/" + inside
                : unix ? path : path.replace('/', '\\');
    }
}
