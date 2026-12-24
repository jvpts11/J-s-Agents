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
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.run.Wanted;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

/**
 * The card an agent asks on before it does something: what it is about at its head, the lines it would change or the
 * command it would run, what there is to know besides, and the answers. All of it can be read there: a path in full,
 * a line over as many rows as it takes, the rest of a long change a click away. A yes is taken once the card stood for
 * a moment, since the question before it had its yes in the same place.
 */
final class Asking {

    private final AgentSession session;
    private final DutyCard duty = new DutyCard();
    private final Fold letter = new Fold();
    private final Fold line = new Fold();
    /* The change that is asked about, laid out at a width, and the row of it that is seen first. */
    @Nullable
    private Wanted about;
    private int wide;
    private List<Row> rows = List.of();
    private int from;
    /* The first row of the change that did not stand there yet. */
    private int unread;

    private static final int HEAD = 17;
    private static final int FOOT = 20;
    private static final int MOST_DIFF = 7;
    private static final int LEAST_DIFF = 2;
    private static final int MOST_COMMAND = 3;
    private static final int MOST_BESIDES = 2;
    private static final int GUTTER = 17;
    /* A line begins no further in than this: what stands after more blanks than a card is wide is not out of sight. */
    private static final int MOST_INDENT = 48;

    /** A row of a change: a line of it, or the next part of one that takes several. */
    private record Row(Diff.Line line, String text, boolean first) {
    }

    Asking(final AgentSession session) {
        this.session = session;
    }

    /** How tall the card is, in {@code room} at the most where it can do with less. */
    int tall(final Wanted wanted, final Pen pen, final int w, final int room) {
        return HEAD + path(wanted, pen, w).size() * Pen.SMALL_LINE + body(wanted, pen, w, room)
                + besides(wanted, pen, w).size() * Pen.SMALL_LINE + good(wanted, pen, w).size() * Pen.SMALL_LINE + FOOT;
    }

    void draw(final Wanted wanted, final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w,
              final int room) {
        final int h = tall(wanted, pen, w, room);
        pen.shadow(x, y, w, h, c);
        pen.box(x, y, w, h, c.field(), c.accent());
        head(wanted, pen, c, x, y, w);
        int top = y + HEAD;
        for (final String part : path(wanted, pen, w)) {
            pen.small(part, x + 9, top + 1, c.ink());
            top += Pen.SMALL_LINE;
        }
        final int body = body(wanted, pen, w, room);
        body(wanted, pen, c, x, top, w, body);
        top += body;
        for (final String part : besides(wanted, pen, w)) {
            pen.small(part, x + 9, top + 1, c.accentLow());
            top += Pen.SMALL_LINE;
        }
        answers(wanted, pen, c, x, y + h - FOOT, w, top);
        if (whole(wanted, pen, w)) {
            wanted.seen(Util.getNanos());
        }
    }

    /* Whether all of what it asks stood on the card by now, folded text and the rest of a long change with it. */
    private boolean whole(final Wanted wanted, final Pen pen, final int w) {
        if (wanted.diff().isPresent()) {
            return unread >= rows.size();
        }
        return switch (wanted.act()) {
            case Act.RunCommand run -> command(run, pen, w).size() <= MOST_COMMAND
                    || line.read("> " + run.command(), pen, w - 10, MOST_COMMAND);
            case Act.Deploy deploy -> duty.read(deploy.duty(), session, pen, w);
            case Act.AskAgent ask -> letter.read(ask.words(), pen, w - 12, MOST_COMMAND);
            case Act.MakePicture picture -> letter.read(picture.name() + ": " + picture.words(), pen, w - 12,
                    MOST_COMMAND);
            default -> true;
        };
    }

    private void body(final Wanted wanted, final Pen pen, final WindowLook.Colours c, final int x, final int top,
                      final int w, final int body) {
        if (wanted.diff().isPresent()) {
            diff(pen, c, x + 1, top, w - 2, (body - 2) / Pen.SMALL_LINE);
            return;
        }
        switch (wanted.act()) {
            case Act.RunCommand run -> {
                pen.fill(x + 1, top, w - 2, body, c.code());
                final List<String> lines = command(run, pen, w);
                if (lines.size() > MOST_COMMAND) {
                    line.draw("> " + run.command(), pen, c, x + 5, top + 1, w - 10, MOST_COMMAND, c.code(),
                            c.codeInk());
                }
                for (int i = 0; lines.size() <= MOST_COMMAND && i < lines.size(); i++) {
                    pen.words(lines.get(i), x + 9, top + 4 + i * Pen.LINE, c.codeInk());
                }
            }
            case Act.Deploy deploy -> duty.draw(deploy.duty(), session, pen, c, x, top, w);
            case Act.AskAgent ask -> {
                pen.bold(pen.cutBold(ask.to(), w - 18), x + 9, top + 3, c.ink());
                letter.draw(ask.words(), pen, c, x + 6, top + 14, w - 12, MOST_COMMAND);
            }
            case Act.MakePicture picture -> letter.draw(picture.name() + ": " + picture.words(), pen, c, x + 6, top + 2,
                    w - 12, MOST_COMMAND);
            default -> {
                // What it is about stands whole over this, or is all said at the head.
            }
        }
    }

    private int body(final Wanted wanted, final Pen pen, final int w, final int room) {
        if (wanted.diff().isPresent()) {
            lay(wanted, wanted.diff().get(), pen, w);
            final int others = HEAD + FOOT + 2 + (path(wanted, pen, w).size() + besides(wanted, pen, w).size()
                    + good(wanted, pen, w).size()) * Pen.SMALL_LINE;
            final int fits = Math.clamp((room - others) / Pen.SMALL_LINE, LEAST_DIFF, MOST_DIFF + 1);
            return Math.min(fits, rows.size()) * Pen.SMALL_LINE + 2;
        }
        return switch (wanted.act()) {
            case Act.RunCommand run -> command(run, pen, w).size() <= MOST_COMMAND
                    ? command(run, pen, w).size() * Pen.LINE + 6
                    : line.tall("> " + run.command(), pen, w - 10, MOST_COMMAND) + 2;
            case Act.Deploy deploy -> duty.tall(deploy.duty(), session, pen, w);
            case Act.AskAgent ask -> 16 + letter.tall(ask.words(), pen, w - 12, MOST_COMMAND);
            case Act.MakePicture picture -> 4 + letter.tall(picture.name() + ": " + picture.words(), pen, w - 12,
                    MOST_COMMAND);
            default -> 3;
        };
    }

    private static List<String> command(final Act.RunCommand run, final Pen pen, final int w) {
        return pen.wrap("> " + run.command(), w - 18);
    }

    /* The whole path, or whatever else it is about, where the head has not room to say it. */
    private List<String> path(final Wanted wanted, final Pen pen, final int w) {
        final String brief = Telling.brief(wanted.act(), session.folder());
        return switch (wanted.act()) {
            case Act.RunCommand ignored -> List.of();
            case Act.Deploy ignored -> List.of();
            case Act.AskAgent ignored -> List.of();
            case Act.MakePicture ignored -> List.of();
            default -> brief.isEmpty() ? List.of() : pen.wrapSmall(brief, w - 18, Integer.MAX_VALUE);
        };
    }

    private List<String> besides(final Wanted wanted, final Pen pen, final int w) {
        final List<String> out = new ArrayList<>();
        ActWords.besides(wanted, session).forEach(each -> out.addAll(pen.wrapSmall(each, w - 18, MOST_BESIDES)));
        return out;
    }

    /* What a yes for good would let, in lines of its own where its button has not room to say it. */
    private static List<String> good(final Wanted wanted, final Pen pen, final int w) {
        return ActWords.forGood(wanted).filter(good -> pen.width(good) > goodRoom(pen, w))
                .map(good -> pen.wrapSmall(good, w - 18, Integer.MAX_VALUE)).orElse(List.of());
    }

    /* The words that fit between the yes and the no. */
    private static int goodRoom(final Pen pen, final int w) {
        return w - 12 - pen.width(AgentTexts.say(AgentTexts.YES)) - pen.width(AgentTexts.say(AgentTexts.NO)) - 46;
    }

    private void head(final Wanted wanted, final Pen pen, final WindowLook.Colours c, final int x, final int y,
                      final int w) {
        pen.fill(x + 1, y + 1, w - 2, HEAD - 1, c.tint());
        final Icon icon = Conversation.icon(wanted.act());
        icon.draw(pen, x + 7, y + 1 + (HEAD - icon.height()) / 2, c.accentLow(), c.field());
        int right = x + w - 7;
        final Optional<Diff> diff = wanted.diff();
        if (diff.isPresent()) {
            final String gone = diff.get().removed() == 0 ? "" : " -" + diff.get().removed();
            final String counts = "+" + diff.get().added();
            pen.wordsTo(gone, right, y + 5, c.removed());
            right -= pen.width(gone);
            pen.wordsTo(counts, right, y + 5, c.added());
            right -= pen.width(counts) + 4;
            if (fresh(diff.get())) {
                final String tag = AgentTexts.say(AgentTexts.NEW);
                final int wideTag = pen.smallWidth(tag) + 6;
                pen.fill(right - wideTag, y + 4, wideTag, 10, c.accent());
                pen.small(tag, right - wideTag + 3, y + 6, c.onAccent());
                right -= wideTag + 4;
            }
        }
        pen.words(pen.cut(ActWords.asks(wanted.act(), wanted.helper().isEmpty() ? session.brand().shown()
                : wanted.helper()), right - x - 22), x + 20, y + 5, c.ink());
    }

    /** Whether a change makes its file rather than altering one. */
    static boolean fresh(final Diff diff) {
        return diff.removed() == 0 && diff.lines().stream().noneMatch(line -> line.kind() != Diff.Kind.ADDED);
    }

    /* Lays a change out once for a width: every line of it, over as many rows as it takes. */
    private void lay(final Wanted wanted, final Diff diff, final Pen pen, final int w) {
        if (about == wanted && wide == w) {
            return;
        }
        about = wanted;
        wide = w;
        from = 0;
        unread = 0;
        final List<Row> out = new ArrayList<>();
        for (final Diff.Line each : diff.lines()) {
            if (each.kind() == Diff.Kind.GAP) {
                out.add(new Row(each, "...", true));
                continue;
            }
            final List<String> parts = pen.wrapSmall(each.text().stripLeading(), w - 2 - GUTTER - 16 - indent(each),
                    Integer.MAX_VALUE);
            for (int i = 0; i < parts.size(); i++) {
                out.add(new Row(each, parts.get(i), i == 0));
            }
        }
        rows = List.copyOf(out);
    }

    /* The blanks a line begins with are four to a step, and a blank of the font is narrower than a letter. */
    private static int indent(final Diff.Line line) {
        return Math.min(MOST_INDENT, (line.text().length() - line.text().stripLeading().length()) * 3);
    }

    private void diff(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w,
                      final int seen) {
        final boolean all = rows.size() <= seen;
        final int shown = all ? rows.size() : seen - 1;
        final int first = Math.min(from, Math.max(0, rows.size() - 1));
        final int last = Math.min(rows.size(), first + shown);
        if (first <= unread) {
            unread = Math.max(unread, last);
        }
        for (int i = first; i < last; i++) {
            row(rows.get(i), pen, c, x, y + 1 + (i - first) * Pen.SMALL_LINE, w);
        }
        if (!all) {
            final int left = rows.size() - last;
            pen.small(left > 0 ? AgentTexts.say(AgentTexts.MORE_LINES, left) : AgentTexts.say(AgentTexts.FROM_THE_TOP),
                    x + GUTTER + 12, y + 2 + shown * Pen.SMALL_LINE, c.accent());
            pen.spot(x, y, w, seen * Pen.SMALL_LINE + 2, () -> from = last >= rows.size() ? 0 : last);
        }
    }

    private static void row(final Row row, final Pen pen, final WindowLook.Colours c, final int x, final int y,
                            final int w) {
        final Diff.Line line = row.line();
        final boolean added = line.kind() == Diff.Kind.ADDED;
        final boolean removed = line.kind() == Diff.Kind.REMOVED;
        if (added || removed) {
            pen.fill(x, y, w, Pen.SMALL_LINE, added ? c.addedOn() : c.removedOn());
            pen.fill(x, y, GUTTER, Pen.SMALL_LINE, added ? c.addedGutter() : c.removedGutter());
            if (row.first()) {
                pen.small(added ? "+" : "-", x + GUTTER + 4, y + 1, added ? c.added() : c.removed());
            }
        }
        if (line.kind() == Diff.Kind.GAP) {
            pen.small(row.text(), x + GUTTER + 12, y + 1, c.dim());
            return;
        }
        if (row.first()) {
            pen.smallTo(String.valueOf(line.number()), x + GUTTER - 2, y + 1, c.dim());
        }
        final String text = line.text().stripLeading();
        pen.small(row.text(), x + GUTTER + 12 + indent(line), y + 1, removed ? c.removed()
                : text.startsWith("@") ? c.lineMark() : text.startsWith("<") ? c.lineTag() : c.ink());
    }

    /* Until the card stood for a moment its yes is only drawn: a click that comes sooner was meant for something else. */
    private void answers(final Wanted wanted, final Pen pen, final WindowLook.Colours c, final int x, final int y,
                         final int w, final int above) {
        final boolean ready = wanted.ready(Util.getNanos());
        int at = x + 6;
        at += pen.answer(AgentTexts.say(AgentTexts.YES), at, y + 3, c, true, ready,
                () -> wanted.answer(Wanted.Reply.YES, "", Util.getNanos())) + 5;
        final String no = AgentTexts.say(AgentTexts.NO);
        final int left = x + w - 6 - pen.width(no) - 12;
        pen.answer(no, left, y + 3, c, false, true, () -> wanted.answer(Wanted.Reply.NO, "", Util.getNanos()));
        final Optional<String> good = ActWords.forGood(wanted);
        if (good.isEmpty()) {
            return;
        }
        final List<String> whole = good(wanted, pen, w);
        for (int i = 0; i < whole.size(); i++) {
            pen.small(whole.get(i), x + 9, above + 1 + i * Pen.SMALL_LINE, c.dim());
        }
        pen.answer(pen.cut(whole.isEmpty() ? good.get() : AgentTexts.say(AgentTexts.YES_SHORT), left - at - 18), at,
                y + 3, c, false, ready, () -> wanted.answer(Wanted.Reply.FOR_GOOD, "", Util.getNanos()));
    }

    /** The last part of a path, for what has room for no more. */
    static String name(final String path) {
        return Paths.name(path);
    }
}
