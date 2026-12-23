/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Diff;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.client.ActWords;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.run.Wanted;
import java.util.List;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * The card an agent asks on before it does something: what it is about at its head, the lines it would change or the
 * command it would run, and the answers.
 */
final class Asking {

    private final AgentSession session;
    private final DutyCard duty = new DutyCard();
    private final Fold letter = new Fold();
    private final Fold line = new Fold();
    /* The change that is asked about, and the line of it that is seen first: a click on it goes on. */
    @Nullable
    private Wanted about;
    private int from;

    private static final int HEAD = 17;
    private static final int FOOT = 20;
    private static final int MOST_DIFF = 7;
    private static final int MOST_COMMAND = 3;
    private static final int GUTTER = 17;

    Asking(final AgentSession session) {
        this.session = session;
    }

    int tall(final Wanted wanted, final Pen pen, final int w) {
        return HEAD + body(wanted, pen, w) + FOOT;
    }

    void draw(final Wanted wanted, final Pen pen, final WindowLook.Colours c, final int x, final int y,
              final int w) {
        final int h = tall(wanted, pen, w);
        pen.shadow(x, y, w, h, c);
        pen.box(x, y, w, h, c.field(), c.accent());
        head(wanted, pen, c, x, y, w);
        final int top = y + HEAD;
        final int body = body(wanted, pen, w);
        if (wanted.diff().isPresent()) {
            if (about != wanted) {
                about = wanted;
                from = 0;
            }
            final Diff diff = wanted.diff().get();
            diff(diff, from, pen, c, x + 1, top, w - 2);
            if (diff.lines().size() > shown(diff)) {
                pen.spot(x + 1, top, w - 2, body, () -> from = from + MOST_DIFF >= diff.lines().size() ? 0
                        : from + MOST_DIFF);
            }
        } else if (wanted.act() instanceof Act.RunCommand run) {
            pen.fill(x + 1, top, w - 2, body, c.code());
            final List<String> lines = command(run, pen, w);
            if (lines.size() > MOST_COMMAND) {
                line.draw("> " + run.command(), pen, c, x + 5, top + 1, w - 10, MOST_COMMAND, c.code(), c.codeInk());
            }
            for (int i = 0; lines.size() <= MOST_COMMAND && i < lines.size(); i++) {
                pen.words(lines.get(i), x + 9, top + 4 + i * Pen.LINE, c.codeInk());
            }
        } else if (wanted.act() instanceof Act.Deploy deploy) {
            duty.draw(deploy.duty(), session.model().shown() + ", " + DutyTexts.effort(session.effort()), pen, c, x,
                    top, w);
        } else if (wanted.act() instanceof Act.AskAgent ask) {
            pen.bold(pen.cutBold(ask.to(), w - 18), x + 9, top + 3, c.ink());
            letter.draw(ask.words(), pen, c, x + 6, top + 14, w - 12, MOST_COMMAND);
        } else if (body > 0) {
            pen.words(pen.cutStart(Telling.brief(wanted.act(), session.folder()), w - 18), x + 9, top + 4,
                    wanted.act() instanceof Act.DeleteFile ? c.troubleInk() : c.ink());
        }
        answers(wanted, pen, c, x, y + h - FOOT, w);
    }

    private int body(final Wanted wanted, final Pen pen, final int w) {
        if (wanted.diff().isPresent()) {
            return shown(wanted.diff().get()) * Pen.SMALL_LINE + 2;
        }
        return switch (wanted.act()) {
            case Act.RunCommand run -> command(run, pen, w).size() <= MOST_COMMAND
                    ? command(run, pen, w).size() * Pen.LINE + 6
                    : line.tall("> " + run.command(), pen, w - 10, MOST_COMMAND) + 2;
            case Act.SeeScreen ignored -> 0;
            case Act.Deploy deploy -> duty.tall(deploy.duty(), pen, w);
            case Act.AskAgent ask -> 16 + letter.tall(ask.words(), pen, w - 12, MOST_COMMAND);
            default -> Pen.LINE + 5;
        };
    }

    private static List<String> command(final Act.RunCommand run, final Pen pen, final int w) {
        return pen.wrap("> " + run.command(), w - 18);
    }

    /* How many lines of a change there are to draw, the one that says how many more there are among them. */
    private static int shown(final Diff diff) {
        return Math.min(MOST_DIFF + 1, diff.lines().size());
    }

    private void head(final Wanted wanted, final Pen pen, final WindowLook.Colours c, final int x, final int y,
                      final int w) {
        pen.fill(x + 1, y + 1, w - 2, HEAD - 1, c.tint());
        final Icon icon = Conversation.icon(wanted.act());
        icon.draw(pen, x + 7, y + 1 + (HEAD - icon.height()) / 2, c.accentLow(), c.field());
        final Optional<Diff> diff = wanted.diff();
        if (diff.isEmpty()) {
            pen.words(pen.cut(ActWords.asks(wanted.act(), wanted.helper().isEmpty() ? session.brand().shown()
                    : wanted.helper()), w - 30), x + 20, y + 5, c.ink());
            return;
        }
        final String counts = "+" + diff.get().added();
        final String gone = diff.get().removed() == 0 ? "" : " -" + diff.get().removed();
        int right = x + w - 7;
        pen.wordsTo(gone, right, y + 5, c.removed());
        right -= pen.width(gone);
        pen.wordsTo(counts, right, y + 5, c.added());
        final String name = pen.cutStart(Telling.brief(wanted.act(), session.folder()),
                right - x - pen.width(counts) - 70);
        pen.bold(name, x + 19, y + 5, c.ink());
        if (fresh(diff.get())) {
            final String tag = AgentTexts.say(AgentTexts.NEW);
            final int at = x + 24 + pen.boldWidth(name);
            pen.fill(at, y + 4, pen.smallWidth(tag) + 6, 10, c.accent());
            pen.small(tag, at + 3, y + 6, c.onAccent());
        }
    }

    /** Whether a change makes its file rather than altering one. */
    static boolean fresh(final Diff diff) {
        return diff.removed() == 0 && diff.lines().stream().noneMatch(line -> line.kind() != Diff.Kind.ADDED);
    }

    private static void diff(final Diff diff, final int from, final Pen pen, final WindowLook.Colours c, final int x,
                             final int y, final int w) {
        final List<Diff.Line> lines = diff.lines().subList(Math.min(from, diff.lines().size()), diff.lines().size());
        final int count = Math.min(MOST_DIFF + 1, lines.size());
        for (int i = 0; i < count; i++) {
            final int at = y + 1 + i * Pen.SMALL_LINE;
            if (i == MOST_DIFF) {
                pen.small(AgentTexts.say(AgentTexts.MORE_LINES, lines.size() - MOST_DIFF), x + GUTTER + 12, at + 1,
                        c.accent());
                return;
            }
            line(lines.get(i), pen, c, x, at, w);
        }
    }

    private static void line(final Diff.Line line, final Pen pen, final WindowLook.Colours c, final int x,
                             final int y, final int w) {
        final boolean added = line.kind() == Diff.Kind.ADDED;
        final boolean removed = line.kind() == Diff.Kind.REMOVED;
        if (added || removed) {
            pen.fill(x, y, w, Pen.SMALL_LINE, added ? c.addedOn() : c.removedOn());
            pen.fill(x, y, GUTTER, Pen.SMALL_LINE, added ? c.addedGutter() : c.removedGutter());
            pen.small(added ? "+" : "-", x + GUTTER + 4, y + 1, added ? c.added() : c.removed());
        }
        if (line.kind() == Diff.Kind.GAP) {
            pen.small("...", x + GUTTER + 12, y + 1, c.dim());
            return;
        }
        pen.smallTo(String.valueOf(line.number()), x + GUTTER - 2, y + 1, c.dim());
        final String text = line.text().stripLeading();
        // The blanks a line begins with are four to a step, and a blank of the font is narrower than a letter.
        final int in = (line.text().length() - text.length()) * 3;
        pen.small(pen.cutSmall(text, w - GUTTER - 16 - in), x + GUTTER + 12 + in, y + 1,
                removed ? c.removed() : text.startsWith("@") ? c.lineMark() : text.startsWith("<") ? c.lineTag()
                        : c.ink());
    }

    private void answers(final Wanted wanted, final Pen pen, final WindowLook.Colours c, final int x, final int y,
                         final int w) {
        int at = x + 6;
        at += pen.button(AgentTexts.say(AgentTexts.YES), at, y + 3, c, true,
                () -> wanted.answer(Wanted.Reply.YES, "")) + 5;
        final String no = AgentTexts.say(AgentTexts.NO);
        final int left = x + w - 6 - pen.width(no) - 12;
        pen.button(no, left, y + 3, c, false, () -> wanted.answer(Wanted.Reply.NO, ""));
        final Optional<String> good = ActWords.forGood(wanted);
        if (good.isPresent()) {
            pen.button(pen.cut(good.get(), left - at - 18), at, y + 3, c, false,
                    () -> wanted.answer(Wanted.Reply.FOR_GOOD, ""));
        }
    }

    /** The last part of a path, for what has room for no more. */
    static String name(final String path) {
        return Paths.name(path);
    }
}
