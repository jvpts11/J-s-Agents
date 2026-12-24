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
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.client.ActWords;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.ChatShelf;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.run.Wanted;
import dev.jstech.agents.talk.Tokens;
import dev.jstech.agents.text.LineEditor;
import dev.jstech.agents.text.Wrap;
import dev.jstech.core.gui.TextScreen;
import dev.jstech.core.text.TextKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a code terminal: the page it opens on, what was told, what it asks, and at the foot the line the player writes
 * on with how the agent stands under it.
 */
final class CodeView {

    private final Brand brand;
    private final AgentSession session;
    /* How many lines up from the last the player has turned. */
    private int up;
    /* How many lines of what was told the terminal had room for as it was last drawn. */
    private int room = 1;
    private final KeptPictures pictures;
    private final Map<Entry, Told.Laid> laid = new WeakHashMap<>();

    private static final int BLINK = 500;
    private static final int VERB = 2_400;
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
    private static final String RULE = "\u2500";
    private static final String DOWN = "\u2502 ";
    private static final String BLOCK = "\u2588";
    private static final String DOT = "\u25A0";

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

    TextScreen draw(final Foot foot, final int columns, final int rows) {
        final TerminalLook.Inks inks = TerminalLook.of(brand);
        final TextScreen screen = new TextScreen(columns, rows, inks.words(), inks.ground());
        final int wide = columns - 2 * TerminalLook.MARGIN;
        final Scroll scroll = new Scroll(wide);
        pictures.keep();
        final Told told = new Told(session, inks, scroll, pictures, laid);
        final boolean opening = session.entries().isEmpty() && !session.run().busy() && foot.aside().isEmpty()
                && foot.menu() == null;
        final boolean page = opening && wide >= WIDE_PAGE && rows >= TALL_PAGE;
        if (page && brand == Brand.BRENT) {
            brentPage(scroll, inks);
        } else if (page) {
            orionPage(scroll, inks);
        } else {
            head(scroll, inks);
        }
        told.write(session.entries());
        aside(scroll, inks, foot.aside());
        final int question = scroll.lines().size();
        if (foot.menu() != null) {
            menu(scroll, inks, told, foot.menu());
        } else if (foot.instead()) {
            scroll.gap().line(Told.run(AgentTexts.say(TerminalTexts.INSTEAD), inks.dim()));
        }
        final int typed = foot.menu() != null ? 0 : Math.min(MOST_TYPED, spans(foot.line(), wide).size());
        final int block = typed == 0 ? 3 : typed + (brand == Brand.BRENT ? 3 : 5);
        room = Math.max(1, rows - block - (typed == 0 ? 0 : 1));
        final int all = scroll.lines().size();
        up = Math.clamp(up, 0, Math.max(0, all - room));
        final int from = Math.max(0, all - room - up);
        scroll.on(screen, from, room, 0);
        if (page && from == 0) {
            pictures(screen, inks);
        }
        if (foot.menu() != null && foot.menu().about() instanceof Wanted wanted) {
            asked(screen, inks, wanted, from - question - 1, columns);
        }
        for (final int at : told.sparks()) {
            if (at >= from && at + TerminalArt.SPARK_TALL <= from + room) {
                TerminalArt.spark(screen, TerminalLook.MARGIN, at - from, inks);
            }
        }
        if (brand == Brand.ORION) {
            if (typed > 0) {
                box(screen, inks, foot, columns, rows - block, typed);
            }
            orionFoot(screen, inks, columns, rows - 2);
        } else if (typed > 0) {
            // Brent Code's line follows what was told, and stops at the foot of the screen.
            final int at = Math.min(Math.min(all, room) + 1, rows - block);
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

    // the pages they open on

    /* Two columns in a frame: who is there and where, and how one begins. */
    private void brentPage(final Scroll scroll, final TerminalLook.Inks inks) {
        final int right = scroll.columns() - Scroll.FRAME - LEFT - 3;
        final Scroll here = new Scroll(LEFT);
        here.blank().line(centred(AgentTexts.say(TerminalTexts.WELCOME, Minecraft.getInstance().getUser().getName()),
                inks.words()));
        for (int i = 0; i < TerminalArt.DROP_TALL + 1; i++) {
            here.blank();
        }
        final long window = session.run().window();
        here.line(centred(session.model().shown() + (window <= 0L ? "" : "  " + Tokens.shown(window) + " "
                + AgentTexts.say(TerminalTexts.CONTEXT)), inks.accent()));
        here.line(centred(home(session.folder()), inks.dim()));
        final Scroll begin = new Scroll(right);
        begin.blank().line(Told.run(AgentTexts.say(TerminalTexts.STARTED), inks.accent()));
        tip(begin, inks, "/plan", TerminalTexts.TIP_PLAN, inks.words());
        tip(begin, inks, "@file", TerminalTexts.TIP_FILE, inks.words());
        tip(begin, inks, "/model", TerminalTexts.TIP_MODEL, inks.words());
        begin.line(Told.run(RULE.repeat(right), inks.edge()));
        begin.line(Told.run(AgentTexts.say(TerminalTexts.RECENT), inks.accent()));
        final List<ChatShelf.Chat> chats = session.shelf().chats();
        final long day = System.currentTimeMillis() - DAY;
        chats.stream().limit(RECENT).forEach(chat -> begin.ends(Told.run(AgentTexts.say(chat.when() < day
                ? AgentTexts.EARLIER : AgentTexts.TODAY).toLowerCase(Locale.ROOT), inks.dim()),
                Told.run(chat.title(), inks.words())));
        if (chats.isEmpty()) {
            begin.words("", inks.dim(), AgentTexts.say(TerminalTexts.NO_CHATS), inks.dim());
        }
        final Scroll both = new Scroll(scroll.columns() - Scroll.FRAME);
        for (int i = 0; i < Math.max(here.lines().size(), begin.lines().size()); i++) {
            final List<Scroll.Run> runs = new ArrayList<>(i < here.lines().size() ? here.lines().get(i).runs()
                    : List.of());
            final int taken = runs.stream().mapToInt(run -> run.text().length()).sum();
            runs.add(Told.run(" ".repeat(LEFT - taken + 1) + DOWN, inks.edge()));
            if (i < begin.lines().size()) {
                runs.addAll(begin.lines().get(i).runs());
            }
            both.line(runs.toArray(Scroll.Run[]::new));
        }
        scroll.blank().framed(both, column -> inks.accent(), Told.run(brand.terminal() + " " + brand.version(),
                inks.accent()), null);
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
    }

    private void pictures(final TextScreen screen, final TerminalLook.Inks inks) {
        if (brand == Brand.BRENT) {
            TerminalArt.drop(screen, TerminalLook.MARGIN + 2 + (LEFT - TerminalArt.DROP_WIDE) / 2, 4);
            return;
        }
        final int beside = TerminalLook.MARGIN + TerminalArt.STAR_WIDE + 4;
        TerminalArt.star(screen, TerminalLook.MARGIN + 1, 1, inks);
        TerminalArt.name(screen, beside, 2, inks);
        final int after = beside + TerminalArt.NAME_WIDE + 2;
        screen.put(after, 3, "CLI", inks.words());
        screen.put(after, 4, brand.version(), inks.dim());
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
        if (!aside.isEmpty()) {
            scroll.gap();
            for (final String each : aside) {
                final int split = each.indexOf("  ");
                if (split > 0) {
                    tip(scroll, inks, each.substring(0, split), each.substring(split).strip());
                } else {
                    scroll.words("", inks.dim(), each, inks.dim());
                }
            }
        }
        final AgentRun run = session.run();
        if (run.busy() && run.wanted().isEmpty() && run.state() != AgentRun.State.WRITING) {
            final List<Scroll.Run> runs = new ArrayList<>(List.of(Told.run("* ", inks.going())));
            if (run.state() == AgentRun.State.QUEUED) {
                runs.add(Told.run(run.before() == 0 ? AgentTexts.say(AgentTexts.QUEUED_NEXT)
                        : AgentTexts.say(AgentTexts.QUEUED, run.before()), inks.words()));
            } else {
                runs.addAll(glowing(verb(), inks));
            }
            runs.add(Told.run("   esc ", inks.accent()));
            runs.add(Told.run(AgentTexts.say(TerminalTexts.ESC_STOPS), inks.dim()));
            scroll.gap().line(runs.toArray(Scroll.Run[]::new));
        }
    }

    private static void tip(final Scroll scroll, final TerminalLook.Inks inks, final String what, final String says) {
        scroll.words(what + " ".repeat(Math.max(1, TIP + 3 - what.length())), inks.accent(), says, inks.dim());
    }

    /* What it does while it thinks, in its house's words, another every few seconds. */
    private String verb() {
        final String[] all = AgentTexts.say(brand == Brand.BRENT ? TerminalTexts.BRENT_BUSY
                : TerminalTexts.ORION_BUSY).split("\n");
        return all[(int) (Util.getMillis() / VERB % all.length)];
    }

    // what is asked

    private void menu(final Scroll scroll, final TerminalLook.Inks inks, final Told told, final Menu menu) {
        scroll.gap();
        if (menu.about() instanceof Wanted wanted && !(wanted.act() instanceof Act.PresentPlan)) {
            final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
            wanted(in, wanted, inks);
            ActWords.besides(wanted, session).forEach(each -> in.words(" ", inks.dim(), each, inks.accent()));
            in.line(Told.run(RULE.repeat(in.columns()), inks.edge()));
            options(in, menu, inks);
            in.line(Told.run("esc ", inks.accent()), Told.run(AgentTexts.say(TerminalTexts.ESC_STOPS), inks.dim()));
            final boolean files = wanted.diff().isPresent();
            final String title = ActWords.asks(wanted.act(), wanted.helper().isEmpty() ? brand.shown()
                    : wanted.helper());
            scroll.framed(in, told.frame(scroll.columns()), Told.run(title, inks.accent()), files
                    ? Told.run(Changes.told(wanted.diff().get()), inks.good()) : null);
            return;
        }
        // A menu of the program's own is about the very words that ask for the pick.
        final TextKey asks = menu.about() instanceof TextKey words ? words : TerminalTexts.ACCEPT;
        scroll.line(Told.run(AgentTexts.say(asks), inks.words()));
        options(scroll, menu, inks);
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
            in.words(" > ", inks.accent(), command.command(), inks.words(), inks.row());
        } else if (wanted.act() instanceof Act.Deploy deploy) {
            Duties.write(in, deploy.duty(), session, inks);
        } else if (wanted.act() instanceof Act.AskAgent ask) {
            in.words(" ", inks.dim(), ask.to(), inks.accent()).words(" ", inks.dim(), ask.words(), inks.words());
        } else if (!(wanted.act() instanceof Act.SeeScreen)) {
            in.words(" ", inks.dim(), Telling.brief(wanted.act(), session.folder()),
                    wanted.act() instanceof Act.DeleteFile ? inks.bad() : inks.words());
        }
    }

    // the line the player writes on

    private static List<Wrap.Span> spans(final LineEditor line, final int wide) {
        return Wrap.spans(line.text(), wide - 6, String::length);
    }

    /* Brent Code's line, between two rules, blue while it only plans. */
    private void rules(final TextScreen screen, final TerminalLook.Inks inks, final Foot foot, final int columns,
                       final int y, final int typed) {
        final int ink = session.run().planning() ? inks.plan() : inks.edge();
        final String rule = RULE.repeat(columns - 2 * TerminalLook.MARGIN);
        screen.put(TerminalLook.MARGIN, y, rule, ink);
        screen.put(TerminalLook.MARGIN, y + typed + 1, rule, ink);
        written(screen, inks, foot.line(), columns, TerminalLook.MARGIN + 1, y + 1, typed,
                session.run().planning() ? inks.plan() : inks.accent(), AgentTexts.say(TerminalTexts.TRY));
    }

    /* Orion's, in a box of its whole fade. */
    private void box(final TextScreen screen, final TerminalLook.Inks inks, final Foot foot, final int columns,
                     final int y, final int typed) {
        final int wide = columns - 2 * TerminalLook.MARGIN;
        final Scroll in = new Scroll(wide - Scroll.FRAME);
        for (int i = 0; i < typed; i++) {
            in.blank();
        }
        new Scroll(wide).framed(in, column -> TerminalLook.glow(inks, column / (double) (wide - 1)), null, null)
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
        if (line.isEmpty() && session.entries().isEmpty()) {
            screen.put(x + 4, y, hint, inks.hint());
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
        if (run.wanted().isPresent()) {
            screen.put(x, row, "*", inks.going());
            final List<Scroll.Run> verb = glowing(verb(), inks);
            x += 2;
            for (final Scroll.Run each : verb) {
                screen.put(x++, row, each.text(), each.ink());
            }
            put(screen, x + 2, row, AgentTexts.say(TerminalTexts.WAITING), inks.dim(), words - 1);
        } else if (run.planning()) {
            final String tag = " " + AgentTexts.say(TerminalTexts.PLAN_TAG) + " ";
            screen.put(x, row, tag, inks.ground(), inks.plan());
            put(screen, x + tag.length() + 1, row, AgentTexts.say(TerminalTexts.PLAN_SAYS), inks.dim(), words - 1);
        } else {
            x = put(screen, x, row, "shift+tab ", inks.accent(), words - 1);
            x = put(screen, x, row, AgentTexts.say(TerminalTexts.PLAN_KEY) + "   ", inks.dim(), words - 1);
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

    /* A path with the person's own folder written as such prompts write it. */
    private String home(final String path) {
        final String home = session.link().standing().map(Standing::home).orElse("");
        final boolean unix = path.startsWith("/");
        final String inside = Paths.from(home, path);
        return unix && path.equals(home) ? "~" : unix && !inside.equals(path) && !home.isEmpty() ? "~/" + inside
                : unix ? path : path.replace('/', '\\');
    }
}
