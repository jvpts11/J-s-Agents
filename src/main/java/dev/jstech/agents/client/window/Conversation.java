/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.client.ActWords;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.Reveal;
import dev.jstech.agents.client.WorkTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Making;
import dev.jstech.agents.text.Marked;
import dev.jstech.agents.text.Plain;
import dev.jstech.agents.text.Wrap;
import dev.jstech.computers.api.client.Desktops;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.Util;

/** Draws a conversation, the newest at the bottom, each piece of it laid out once and drawn as it stands after. */
final class Conversation {

    private final AgentSession session;
    private final PictureShelf pictures;
    private final Runnable onProviders;
    private final Map<Entry, Laid> laid = new IdentityHashMap<>();
    private final Reveal reveal = new Reveal();
    /* How far up it is scrolled from its end, in pixels. */
    private int up;
    private int room;
    private int tall;
    private int across;

    private static final int GAP = 8;
    /* Between one step and the next, which a line joins. */
    private static final int STEP_GAP = 4;
    private static final int STEP = 13;
    private static final int INDENT = 18;
    private static final int LINE = Pen.LINE;
    private static final int MOST_PRINTED = 6;
    private static final int THUMB = 140;
    /* A picture is drawn as wide as this, its buttons in the room at its right. */
    private static final int PICTURE = 192;
    private static final int LARGE_PICTURE = 256;
    private static final int BUTTONS = 92;
    /* How long the line under what is being written is, and the light that goes along it. */
    private static final int MAKING = 150;
    private static final int LIGHT = 40;
    private static final int MAKING_BEAT = 12;

    Conversation(final AgentSession session, final PictureShelf pictures, final Runnable onProviders) {
        this.session = session;
        this.pictures = pictures;
        this.onProviders = onProviders;
    }

    /**
     * One piece as it is drawn: how tall it is, the room after it, and what draws it, by the state and the width it was
     * laid out for.
     */
    private record Laid(int width, int state, int height, int gap, IDraws draws) {

        private Laid(final int width, final int state, final int height, final IDraws draws) {
            this(width, state, height, GAP, draws);
        }
    }

    @FunctionalInterface
    private interface IDraws {
        void at(int x, int y);
    }

    /** Turns it by that much, up when it is more than nothing. */
    void scroll(final int by) {
        up = Math.clamp((long) up + by, 0, Math.max(0, tall - room));
    }

    /** To its end, where the newest is. */
    void toEnd() {
        up = 0;
    }

    /** Forgets how everything was laid out, as another conversation is opened. */
    void clear() {
        laid.clear();
        up = 0;
    }

    /** Draws it in that room; the height its last line ends at, when it does not fill it. */
    int draw(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w, final int h) {
        final List<Entry> entries = session.entries();
        final List<Laid> all = new ArrayList<>();
        int sum = 0;
        for (int i = 0; i < entries.size(); i++) {
            final Laid one = lay(entries.get(i), i + 1 < entries.size() && isStep(entries.get(i))
                    && isStep(entries.get(i + 1)), i == entries.size() - 1, pen, c, w);
            all.add(one);
            sum += one.height() == 0 ? 0 : one.height() + one.gap();
        }
        final Making making = session.run().making().orElse(null);
        if (making != null) {
            final Laid one = making(making, pen, c, w);
            all.add(one);
            sum += one.height() + one.gap();
        }
        // Who turned up to read stays where they read while more is written under it.
        up += up > 0 && w == across ? Math.max(0, sum - tall) : 0;
        across = w;
        tall = sum;
        room = h;
        up = Math.min(up, Math.max(0, tall - room));
        final int first = tall <= h ? y : y + h - tall + up;
        pen.between(x - 4, y, w + 10, y + h, () -> {
            int at = first;
            for (final Laid one : all) {
                if (one.height() > 0) {
                    if (at + one.height() >= y && at < y + h) {
                        one.draws().at(x, at);
                    }
                    at += one.height() + one.gap();
                }
            }
        });
        if (tall > h) {
            final int thumb = Math.max(12, h * h / tall);
            final int at = y + (int) ((long) (h - thumb) * (tall - h - up) / Math.max(1, tall - h));
            pen.fill(x + w + 6, at, 2, thumb, c.fieldEdge());
        }
        return Math.min(y + h, first + sum);
    }

    /* Something it did that is told in one line, which a line joins to the next. */
    private static boolean isStep(final Entry entry) {
        return entry instanceof Entry.Did did && !(did.act() instanceof Act.MakePicture)
                && !(did.state() == Entry.Did.State.DONE && (did.act() instanceof Act.RunCommand
                || did.act() instanceof Act.WriteFile || did.act() instanceof Act.EditFile));
    }

    private Laid lay(final Entry entry, final boolean joined, final boolean last, final Pen pen,
                     final WindowLook.Colours c, final int w) {
        final boolean goes = last && session.run().busy();
        final int state = state(entry, goes) * 2 + (joined ? 1 : 0);
        final Laid had = laid.get(entry);
        if (had != null && had.width() == w && had.state() == state) {
            return had;
        }
        final Laid fresh = switch (entry) {
            case Entry.Said said -> said(said, pen, c, w, state);
            case Entry.Wrote wrote -> wrote(reveal.of(wrote, goes), pen, c, w, state);
            case Entry.Did did -> did(did, joined, pen, c, w, state);
            case Entry.Planned planned -> lines(planned.steps(), pen, c, w, state);
            case Entry.Helpers helpers -> lines(helpers.all().stream().map(each -> ActWords.name(each) + ": "
                    + ActWords.doing(each)).toList(), pen, c, w, state);
            case Entry.Drew drew -> drew(drew, pen, c, w, state);
            case Entry.Failed failed -> failed(failed, pen, c, w, state);
            case Entry.Compacted compacted -> compacted(compacted, pen, c, w, state);
            case Entry.Round round -> round(round, pen, c, w, state);
            case Entry.Noted noted -> {
                final List<String> words = pen.wrap(AgentTexts.say(noted.note(), session.model()), w - INDENT);
                yield new Laid(w, state, words.size() * LINE, (x, y) -> {
                    for (int i = 0; i < words.size(); i++) {
                        pen.words(words.get(i), x + INDENT, y + i * LINE, c.dim());
                    }
                });
            }
        };
        laid.put(entry, fresh);
        return fresh;
    }

    /* What of a piece changes how it is drawn, as one number. */
    private int state(final Entry entry, final boolean goes) {
        return switch (entry) {
            case Entry.Wrote wrote -> reveal.of(wrote, goes).length();
            case Entry.Compacted compacted -> compacted.isOver() ? -1 : (int) (compacted.done() * 1_000);
            case Entry.Round round -> round.isOver() ? 1 : 0;
            case Entry.Did did -> did.state().hashCode() * 31 + did.outcome().length() * 7
                    + (did.diff().isPresent() ? 1 : 0);
            case Entry.Helpers helpers -> helpers.all().stream().mapToInt(each -> each.doing().hashCode()
                    + each.state().hashCode()).sum();
            case Entry.Failed ignored -> session.model().hashCode();
            default -> 0;
        };
    }

    /* The player's own words, in a box at the right, the screen they showed over them. */
    private Laid said(final Entry.Said said, final Pen pen, final WindowLook.Colours c, final int w,
                      final int state) {
        final int most = w * 4 / 5 - 16;
        final List<String> words = new ArrayList<>(said.words().isEmpty() ? List.of() : pen.wrap(said.words(), most));
        final int spoken = words.size();
        said.attached().forEach(name -> words.add(pen.cut(name, most - 12)));
        final Optional<PictureShelf.Shown> screen = said.screen().flatMap(pictures::screen);
        final int thumb = screen.map(shown -> Math.max(1, THUMB * shown.height() / shown.width())).orElse(0);
        int wide = 0;
        for (int i = 0; i < words.size(); i++) {
            wide = Math.max(wide, pen.width(words.get(i)) + (i < spoken ? 0 : 12));
        }
        final int box = (screen.isPresent() ? Math.max(wide, THUMB) : wide) + 16;
        final int over = screen.isPresent() ? thumb + 7 : 0;
        final int height = over + words.size() * LINE + 7;
        return new Laid(w, state, height, (x, y) -> {
            final int left = x + w - box;
            pen.box(left, y, box, height, c.user(), c.userEdge());
            screen.ifPresent(shown -> {
                pen.fill(left + 7, y + 6, THUMB + 2, thumb + 2, c.fieldEdge());
                shown.draw(pen.graphics(), left + 8, y + 7, THUMB, thumb);
            });
            for (int i = 0; i < words.size(); i++) {
                final int at = y + over + 5 + i * LINE;
                if (i >= spoken) {
                    Icon.FILE.draw(pen, left + 8, at - 1, c.accentLow(), c.field());
                }
                pen.words(words.get(i), left + 8 + (i < spoken ? 0 : 12), at, c.ink());
            }
        });
    }

    /* The agent's words, its mark at their left, and its code on a dark ground. */
    private Laid wrote(final String said, final Pen pen, final WindowLook.Colours c, final int w,
                       final int state) {
        final int inner = w - INDENT;
        final List<Laid> parts = new ArrayList<>();
        for (final Marked part : Marked.of(said)) {
            parts.add(switch (part) {
                case Marked.Paragraph paragraph -> {
                    final List<String> words = pen.wrap(paragraph.text(), inner);
                    yield new Laid(inner, 0, words.size() * LINE, (x, y) -> {
                        for (int i = 0; i < words.size(); i++) {
                            pen.words(words.get(i), x, y + i * LINE, c.ink());
                        }
                    });
                }
                case Marked.Code code -> code(code.title(), code.lines(), pen, c, inner);
            });
        }
        final int height = parts.stream().mapToInt(part -> part.height() + 4).sum() - (parts.isEmpty() ? 0 : 4);
        return new Laid(w, state, Math.max(0, height), (x, y) -> {
            Marks.picture(pen.graphics(), session.brand(), false, x - 2, y - 3);
            int at = y;
            for (final Laid part : parts) {
                part.draws().at(x + INDENT, at);
                at += part.height() + 4;
            }
        });
    }

    private static Laid code(final String title, final List<String> lines, final Pen pen, final WindowLook.Colours c,
                             final int w) {
        final List<String> shown = new ArrayList<>();
        final List<Integer> inks = new ArrayList<>();
        for (final String line : lines) {
            for (final Wrap.Span span : Wrap.spans(line, w - 16, pen::width)) {
                shown.add(span.of(line));
                inks.add(ink(line.strip(), c));
            }
        }
        final int head = title.isEmpty() ? 0 : LINE + 2;
        final int height = head + shown.size() * LINE + 8;
        return new Laid(w, 0, height, (x, y) -> {
            pen.fill(x, y, w, height, c.code());
            pen.fade(x, y, 2, height, c.glow1(), c.glow3());
            if (head > 0) {
                pen.small(pen.cutSmall(title, w - 14), x + 8, y + 5, c.codeDim());
            }
            for (int i = 0; i < shown.size(); i++) {
                pen.words(shown.get(i), x + 8, y + 5 + head + i * LINE, inks.get(i));
            }
        });
    }

    /* A line of code by what it begins with, which tells a page's markup from its program and a comment from both. */
    private static int ink(final String line, final WindowLook.Colours c) {
        return line.startsWith("@") ? c.mark() : line.startsWith("<") || line.startsWith("{ <") ? c.tag()
                : line.startsWith("//") || line.startsWith("#") ? c.codeDim() : c.codeInk();
    }

    private Laid did(final Entry.Did did, final boolean joined, final Pen pen, final WindowLook.Colours c, final int w,
                     final int state) {
        final boolean over = did.state() == Entry.Did.State.DONE;
        final int inner = w - INDENT;
        final String folder = session.folder();
        if (did.act() instanceof Act.MakePicture && over) {
            // The picture itself comes after it.
            return new Laid(w, state, 0, (x, y) -> { });
        }
        if (over && did.act() instanceof Act.RunCommand run) {
            final List<String> printed = did.outcome().lines().toList();
            final List<String> lines = new ArrayList<>(List.of("> " + run.command()));
            lines.addAll(printed.subList(0, Math.min(MOST_PRINTED, printed.size())));
            if (printed.size() > MOST_PRINTED) {
                lines.add(AgentTexts.say(AgentTexts.MORE_LINES, printed.size() - MOST_PRINTED));
            }
            final Laid code = code("", lines, pen, c, inner);
            return new Laid(w, state, code.height(), (x, y) -> code.draws().at(x + INDENT, y));
        }
        final Optional<String> file = switch (did.act()) {
            case Act.WriteFile write -> Optional.of(write.path());
            case Act.EditFile edit -> Optional.of(edit.path());
            default -> Optional.empty();
        };
        if (over && file.isPresent()) {
            return card(did, file.get(), folder, pen, c, w, state);
        }
        final boolean wrong = did.state() == Entry.Did.State.FAILED || did.state() == Entry.Did.State.DENIED;
        final String told = switch (did.state()) {
            case FAILED -> AgentTexts.say(AgentTexts.NOT_DONE);
            case DENIED -> AgentTexts.say(AgentTexts.DENIED);
            case NOT_NOW -> AgentTexts.say(AgentTexts.NOT_NOW);
            default -> ActWords.found(did);
        };
        final String words = pen.cut(ActWords.did(did.act(), folder), inner - STEP - 11 - pen.smallWidth(told));
        return new Laid(w, state, STEP, joined ? STEP_GAP : GAP, (x, y) -> {
            final int left = x + INDENT;
            pen.fill(left, y, STEP, STEP, c.tint());
            final Icon icon = icon(did.act());
            icon.draw(pen, left + (STEP - icon.width()) / 2, y + (STEP - icon.height()) / 2, c.accentLow(), c.field());
            if (joined) {
                pen.fill(left + STEP / 2, y + STEP, 1, STEP_GAP, c.fieldEdge());
            }
            pen.words(words, left + STEP + 5, y + 3, wrong ? c.troubleInk() : c.soft());
            pen.small(told, left + STEP + 10 + pen.width(words), y + 4, wrong ? c.troubleInk() : c.dim());
        });
    }

    /* What it is writing now: which file and as far as which line, with a light going along under it. */
    private static Laid making(final Making making, final Pen pen, final WindowLook.Colours c, final int w) {
        final boolean file = making.tool().equals("write_file") || making.tool().equals("edit_file");
        final String about = Plain.visible(making.about()).replace('\n', ' ');
        if (about.isEmpty() || !file && !making.tool().equals("run_command")) {
            return new Laid(w, 0, 0, 0, (x, y) -> { });
        }
        final int inner = w - INDENT - STEP - 5;
        final String line = file ? AgentTexts.say(WorkTexts.WRITING_LINE, making.lines()) : "";
        final String words = pen.cut(file ? AgentTexts.say(WorkTexts.WRITING, Paths.name(about))
                : AgentTexts.say(AgentTexts.RAN, about), inner - 8 - pen.smallWidth(line));
        final int wide = Math.min(MAKING, inner);
        return new Laid(w, 0, STEP + 4, (x, y) -> {
            final int left = x + INDENT;
            pen.fill(left, y, STEP, STEP, c.tint());
            final Icon icon = file ? Icon.FILE : Icon.TERMINAL;
            icon.draw(pen, left + (STEP - icon.width()) / 2, y + (STEP - icon.height()) / 2, c.accentLow(), c.field());
            pen.words(words, left + STEP + 5, y + 3, c.ink());
            pen.small(line, left + STEP + 10 + pen.width(words), y + 4, c.dim());
            final int at = (int) (Util.getMillis() / MAKING_BEAT % (wide + LIGHT)) - LIGHT;
            final int from = Math.clamp(at, 0, wide);
            pen.fill(left + STEP + 5, y + STEP + 1, wide, 2, c.sel());
            pen.fill(left + STEP + 5 + from, y + STEP + 1, Math.clamp(at + LIGHT, 0, wide) - from, 2, c.accent());
        });
    }

    /* A round of a goal: what was done in it, and how many of the checks held after it. */
    private static Laid round(final Entry.Round round, final Pen pen, final WindowLook.Colours c, final int w,
                              final int state) {
        final String nth = AgentTexts.say(WorkTexts.ROUND, round.number());
        final String holding = round.isOver() ? AgentTexts.say(WorkTexts.HOLDING, round.holding(), round.checks()) : "";
        final int left = INDENT + pen.boldWidth(nth) + 6;
        final String did = pen.cutSmall(round.did(), w - left - pen.smallWidth(holding) - 8);
        return new Laid(w, state, LINE, STEP_GAP, (x, y) -> {
            pen.bold(nth, x + INDENT, y, c.accentLow());
            pen.small(did, x + left, y + 1, c.dim());
            pen.smallTo(holding, x + w, y + 1, round.holding() == 0 ? c.dim() : c.added());
        });
    }

    /* The conversation on its way to a page, and, from then on, that it was pressed there. */
    private Laid compacted(final Entry.Compacted compacted, final Pen pen, final WindowLook.Colours c, final int w,
                           final int state) {
        final WindowLook.Ways ways = WindowLook.ways(session.brand());
        if (compacted.isOver()) {
            final String words = pen.cutSmall(WorkTexts.forgets(session.brand(), compacted.times()), w - 20);
            final int wide = pen.smallWidth(words);
            final int side = Math.max(0, (w - wide) / 2 - 8);
            return new Laid(w, state, LINE, (x, y) -> {
                pen.fill(x, y + 3, side, 1, c.edge());
                pen.fill(x + w - side, y + 3, side, 1, c.edge());
                pen.small(words, x + (w - wide) / 2, y, ways.wornInk());
            });
        }
        final String words = AgentTexts.say(WorkTexts.COMPACTING_OF, (int) (compacted.done() * compacted.messages()),
                compacted.messages());
        final int wide = w - INDENT;
        return new Laid(w, state, LINE + 5, (x, y) -> {
            pen.small(words, x + INDENT, y, ways.wornInk());
            pen.fill(x + INDENT, y + LINE, wide, 2, c.edge());
            pen.fill(x + INDENT, y + LINE, (int) (wide * compacted.done()), 2, ways.goalBar());
        });
    }

    /** The picture that stands for something an agent does. */
    static Icon icon(final Act act) {
        return switch (act) {
            case Act.ListFiles ignored -> Icon.FOLDER;
            case Act.MakeFolder ignored -> Icon.FOLDER;
            case Act.SearchFiles ignored -> Icon.LENS;
            case Act.DeleteFile ignored -> Icon.BIN;
            case Act.RunCommand ignored -> Icon.TERMINAL;
            case Act.CheckRun ignored -> Icon.TERMINAL;
            case Act.SeeScreen ignored -> Icon.SCREEN;
            case Act.SeeWindow ignored -> Icon.SCREEN;
            case Act.MakePicture ignored -> Icon.IMAGE;
            case Act.Delegate ignored -> Icon.CHAT;
            case Act.PresentPlan ignored -> Icon.PEN;
            case Act.AskAgent ignored -> Icon.CHAT;
            case Act.LookUp ignored -> Icon.LENS;
            case Act.ListAgents ignored -> Icon.CLOCK;
            case Act.Deploy ignored -> Icon.CLOCK;
            case Act.Retire ignored -> Icon.CLOCK;
            default -> Icon.FILE;
        };
    }

    /* A file written, with a way to open it. */
    private Laid card(final Entry.Did did, final String path, final String folder, final Pen pen,
                      final WindowLook.Colours c, final int w, final int state) {
        final int inner = w - INDENT;
        final String open = AgentTexts.say(AgentTexts.OPEN);
        final String counts = did.diff().map(diff -> "+" + diff.added() + (diff.removed() == 0 ? ""
                : " -" + diff.removed())).orElse("");
        final boolean fresh = did.diff().filter(Asking::fresh).isPresent();
        final String tag = fresh ? AgentTexts.say(AgentTexts.NEW) : "";
        final int right = pen.width(open) + pen.width(counts) + 32;
        final String name = pen.cutStart(Paths.from(folder, path), inner - right - pen.smallWidth(tag) - 34);
        return new Laid(w, state, 18, (x, y) -> {
            final int left = x + INDENT;
            final boolean on = pen.over(left, y, inner, 18);
            pen.box(left, y, inner, 18, on ? c.sel() : c.field(), on ? c.accent() : c.fieldEdge());
            Icon.FILE.draw(pen, left + 6, y + 4, c.accentLow(), c.tint());
            pen.bold(name, left + 18, y + 5, c.ink());
            if (fresh) {
                final int at = left + 23 + pen.boldWidth(name);
                pen.fill(at, y + 4, pen.smallWidth(tag) + 6, 10, c.accent());
                pen.small(tag, at + 3, y + 6, c.onAccent());
            }
            pen.wordsTo(counts, x + w - 15 - pen.width(open), y + 5, c.added());
            pen.wordsTo(open, x + w - 7, y + 5, c.ink());
            pen.spot(left, y, inner, 18, () -> Desktops.openFile(session.link().host(), path));
        });
    }

    private static Laid lines(final List<String> steps, final Pen pen, final WindowLook.Colours c, final int w,
                              final int state) {
        final List<String> all = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            all.addAll(pen.wrap(i + 1 + ". " + steps.get(i), w - INDENT));
        }
        return new Laid(w, state, all.size() * LINE, (x, y) -> {
            for (int i = 0; i < all.size(); i++) {
                pen.words(all.get(i), x + INDENT, y + i * LINE, c.ink());
            }
        });
    }

    /* A picture made, its name over its foot, and what is done with it at its right, or under it in a narrow window. */
    private Laid drew(final Entry.Drew drew, final Pen pen, final WindowLook.Colours c, final int w,
                      final int state) {
        final PictureShelf.Shown shown = pictures.made(drew.drawing());
        final int inner = w - INDENT;
        final boolean beside = inner >= PICTURE + BUTTONS;
        final int most = !beside ? Math.min(inner - 2, PICTURE) : inner >= LARGE_PICTURE + BUTTONS + 10 ? LARGE_PICTURE
                : PICTURE;
        final int wide = shown.width() >= shown.height() ? most : most * shown.width() / shown.height();
        final int high = wide * shown.height() / shown.width();
        final List<PictureShelf.Doing> doings = pictures.doings(drew);
        final int under = beside ? 0 : doings.size() * (Pen.BUTTON + 4);
        return new Laid(w, state, high + 2 + under, (x, y) -> {
            final int left = x + INDENT;
            pen.fill(left, y, wide + 2, high + 2, c.fieldEdge());
            shown.draw(pen.graphics(), left + 1, y + 1, wide, high);
            final int foot = y + 1 + high - 12;
            pen.fill(left + 1, foot, wide, 12, c.side());
            final String size = shown.width() + " x " + shown.height();
            pen.smallTo(size, left + wide - 4, foot + 3, c.dim());
            pen.small(pen.cutSmall(drew.name() + ".pix", wide - pen.smallWidth(size) - 14), left + 6, foot + 3,
                    c.ink());
            final int buttons = beside ? left + wide + 10 : left;
            final int room = beside ? Math.min(BUTTONS + 20, x + w - buttons) : Math.min(PICTURE, inner);
            int at = beside ? y + 1 : y + high + 6;
            for (int i = 0; i < doings.size(); i++) {
                final PictureShelf.Doing doing = doings.get(i);
                pen.button(doing.icon(), AgentTexts.say(doing.says()), buttons, at, room, c, i == 0, doing.then());
                at += Pen.BUTTON + 4;
            }
        });
    }

    private Laid failed(final Entry.Failed failed, final Pen pen, final WindowLook.Colours c, final int w,
                        final int state) {
        final AgentModel model = session.model();
        final String title = AgentTexts.title(failed.failure().kind(), model);
        final List<String> why = new ArrayList<>(pen.wrap(AgentTexts.why(failed.failure().kind(), model), w - 16));
        if (!failed.failure().detail().isEmpty()) {
            why.addAll(pen.wrap("\"" + failed.failure().detail() + "\"", w - 16));
        }
        final boolean settled = AgentTexts.settled(failed.failure().kind());
        final int height = 9 + LINE + why.size() * LINE + (settled ? 20 : 0);
        return new Laid(w, state, height, (x, y) -> {
            pen.box(x, y, w, height, c.trouble(), c.troubleEdge());
            pen.fill(x, y, 2, height, c.troubleInk());
            pen.words(pen.cut(title, w - 16), x + 8, y + 5, c.troubleInk());
            for (int i = 0; i < why.size(); i++) {
                pen.words(why.get(i), x + 8, y + 5 + (i + 1) * LINE, c.ink());
            }
            if (settled) {
                pen.button(AgentTexts.say(AgentTexts.PROVIDERS), x + 8, y + height - 20, c, false, onProviders);
            }
        });
    }
}
