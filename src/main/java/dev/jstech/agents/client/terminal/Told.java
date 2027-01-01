/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import com.mojang.blaze3d.platform.NativeImage;
import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Mode;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.client.ActWords;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.Reveal;
import dev.jstech.agents.client.Wear;
import dev.jstech.agents.client.WorkTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Making;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Tokens;
import dev.jstech.agents.text.Marked;
import dev.jstech.agents.text.Plain;
import dev.jstech.agents.text.Wrap;
import dev.jstech.core.gui.TextScreen;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.IntUnaryOperator;
import net.minecraft.Util;
import net.minecraft.util.FastColor;

/** Writes what an agent and the player told each other as lines of a terminal, each house in its own way. */
final class Told {

    private final Brand brand;
    private final AgentSession session;
    private final TerminalLook.Inks inks;
    private final Scroll scroll;
    private final KeptPictures pictures;
    private final Memo memo;
    /* Whether every round and every step is written out, rather than what each came to. */
    private final boolean unfolded;
    private int picture;
    /* What is drawn among the lines, each beside the line it begins at. */
    private final List<Drawn> drawn = new ArrayList<>();

    private static final int MOST_PRINTED = 4;
    private static final int SPARK_ROOM = TerminalArt.SPARK_WIDE + 2;
    private static final int SWEEP = 8;
    private static final int SWEEP_BEAT = 90;
    private static final int BLINK = 420;
    /* The most lines of a change shown once it is made, and of a file while it is written. */
    private static final int MOST_CHANGED = 10;
    private static final int MOST_WRITTEN = 8;
    private static final int NUMBER = 4;
    /* The columns what is pressed takes, with Blot beside it. */
    private static final int PAGE = 54;
    private static final int PAGE_TALL = 13;
    private static final int MOST_NOTES = 6;
    private static final long DIZZY = 4_500L;
    private static final int STARS_BEAT = 260;
    /* The picture of the screen, a dot of it for as many of the real one as it takes. */
    private static final int SEEN_WIDE = 54;
    private static final int SEEN_TALL = 22;
    private static final int SEEN_BEAT = 130;
    private static final String TICK = "\u221A ";
    private static final String BULLET = "\u25A0 ";
    private static final String CORNER = "  \u2514 ";
    private static final String RULE = "\u2500";
    private static final String CARET = "\u258C";

    /** What stays known from one frame to the next, for as long as what it is about does. */
    static final class Memo {

        private final Map<Entry, Laid> laid = new WeakHashMap<>();
        private final Map<Entry, Long> over = new WeakHashMap<>();
        private final Map<Piece.Picture, int[]> seen = new WeakHashMap<>();
        private final Reveal reveal = new Reveal();
    }

    /** An answer laid out: how long it was then, how wide the terminal, and the lines it came to. */
    private record Laid(int length, int columns, Scroll lines) {
    }

    /** A picture that begins beside a line. */
    record Drawn(int line, int column, IDrawing drawing) {
    }

    /** Draws one, within the rows of the screen there is room for it on. */
    @FunctionalInterface
    interface IDrawing {
        void draw(TextScreen screen, int x, int y, TerminalArt.Room room);
    }

    Told(final AgentSession session, final TerminalLook.Inks inks, final Scroll scroll, final KeptPictures pictures,
         final Memo memo, final boolean unfolded) {
        this.pictures = pictures;
        this.memo = memo;
        this.brand = session.brand();
        this.session = session;
        this.inks = inks;
        this.scroll = scroll;
        this.unfolded = unfolded;
    }

    List<Drawn> drawn() {
        return drawn;
    }

    void write(final List<Entry> entries) {
        int from = 0;
        while (from < entries.size()) {
            from = entries.get(from) instanceof Entry.Round round ? round(entries, from, round) : steps(entries, from);
        }
        session.run().making().ifPresent(this::making);
    }

    /** The frame round what matters most: the agent's own colour, and Orion's whole fade. */
    IntUnaryOperator frame(final int wide) {
        return brand == Brand.ORION ? column -> TerminalLook.glow(inks, column / (double) (wide - 1))
                : column -> inks.accent();
    }

    static Scroll.Run run(final String text, final int ink) {
        return new Scroll.Run(text, ink);
    }

    /* A round of a goal: what it came to in two lines once it is over, and its steps while it goes on. */
    private int round(final List<Entry> entries, final int at, final Entry.Round round) {
        final TerminalLook.Modes modes = TerminalLook.modes();
        final String nth = AgentTexts.say(WorkTexts.ROUND, round.number());
        if (!round.isOver()) {
            scroll.gap().line(run(nth, modes.goal()));
            return at + 1;
        }
        final String indent = " ".repeat(nth.length() + 2);
        scroll.gap().ends(run(AgentTexts.say(WorkTexts.HOLDING, round.holding(), round.checks()),
                round.holding() == 0 ? inks.dim() : inks.good()), run(nth + "  ", modes.goal()),
                run(round.did(), inks.words()));
        scroll.line(run(indent + round.moved(), inks.dim())).blank();
        int next = at + 1;
        int said = -1;
        while (next < entries.size() && !(entries.get(next) instanceof Entry.Round)
                && !(entries.get(next) instanceof Entry.Said) && !(entries.get(next) instanceof Entry.Noted)) {
            if (unfolded) {
                next = steps(entries, next);
                continue;
            }
            said = entries.get(next) instanceof Entry.Wrote ? next : said;
            next++;
        }
        // The words of the last round are what the player is told in the end.
        if (!unfolded && said >= 0 && (next >= entries.size() || entries.get(next) instanceof Entry.Noted)) {
            one(entries.get(said), false);
        }
        return next;
    }

    /* One entry, or all the steps that stand one after another; the place after them. */
    private int steps(final List<Entry> entries, final int from) {
        if (!(entries.get(from) instanceof Entry.Did)) {
            one(entries.get(from), from == entries.size() - 1);
            return from + 1;
        }
        int to = from;
        while (to < entries.size() && entries.get(to) instanceof Entry.Did) {
            to++;
        }
        final Entry lastChange = entries.reversed().stream().filter(each -> each instanceof Entry.Did did
                && did.diff().isPresent()).findFirst().orElse(null);
        did(entries.subList(from, to).stream().map(Entry.Did.class::cast).toList(), lastChange);
        return to;
    }

    private void one(final Entry entry, final boolean last) {
        switch (entry) {
            case Entry.Said said -> {
                scroll.gap().words("> ", inks.accent(), said.words(), inks.words(), inks.row());
                // A picture that stands among the words by its name is not named again under them.
                said.attached().stream().filter(name -> !said.words().contains("[" + name + "]")).forEach(name ->
                        scroll.band(inks.row(), run("  + " + name, inks.dim())));
                scroll.blank();
                if (last) {
                    said.screen().ifPresent(this::sees);
                }
            }
            case Entry.Wrote wrote -> wrote(wrote, last && session.run().busy());
            case Entry.Did did -> did(List.of(did), did);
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
            case Entry.Compacted compacted -> {
                if (compacted.isOver()) {
                    compacted(compacted);
                } else {
                    pressing(compacted);
                }
            }
            case Entry.Round ignored -> {
                // Written with all that is in it.
            }
            case Entry.Noted noted -> scroll.gap().words("", inks.dim(), AgentTexts.say(noted.note(),
                    session.model()), noted.note() == Entry.Noted.Note.GOAL_REACHED ? inks.good() : inks.dim());
        }
    }

    // what it says

    private void wrote(final Entry.Wrote wrote, final boolean goes) {
        scroll.gap();
        final boolean orion = brand == Brand.ORION;
        final int wide = scroll.columns() - (orion ? SPARK_ROOM : 0);
        final String words = memo.reveal.of(wrote, goes);
        Laid out = memo.laid.get(wrote);
        if (out == null || out.length() != words.length() || out.columns() != wide) {
            final Scroll in = new Scroll(wide);
            marked(in, words);
            while (orion && in.lines().size() < TerminalArt.SPARK_TALL) {
                in.blank();
            }
            out = new Laid(words.length(), wide, in);
            memo.laid.put(wrote, out);
        }
        if (orion) {
            drawn.add(new Drawn(scroll.lines().size(), 0, (screen, x, y, room) ->
                    TerminalArt.spark(screen, x, y, room, inks)));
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

    // what it does

    /*
     * What it did, one after the other: Orion frames them together, Brent Code lists them. The last change of the
     * conversation is shown whole, and those before it by how many lines they were.
     */
    private void did(final List<Entry.Did> all, final Entry whole) {
        if (brand == Brand.ORION) {
            final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
            all.forEach(each -> framedStep(in, each));
            scroll.gap().framed(in, column -> inks.edge(), null, null).blank();
            return;
        }
        final boolean brief = session.mode() == Mode.AUTO && !unfolded;
        for (final Entry.Did each : all) {
            if (brief) {
                brief(each);
            } else if (each == whole && each.state() != Entry.Did.State.WAITING) {
                changed(each);
            } else {
                step(each);
            }
        }
    }

    private void framedStep(final Scroll in, final Entry.Did did) {
        final Entry.Did.State state = did.state();
        final boolean done = state == Entry.Did.State.DONE;
        in.ends(run(ending(did), done || state == Entry.Did.State.NOT_NOW ? inks.dim() : ink(state)),
                run(done ? TICK : BULLET, ink(state)), run(ActWords.did(did.act(), session.folder()), inks.words()));
        printed(in, did, "  ");
    }

    /* The step on one line, what came of it at its end: many of them stand one under another. */
    private void brief(final Entry.Did did) {
        // The last thing a command said is what came of it, and of anything that failed it is why.
        final boolean says = did.state() == Entry.Did.State.FAILED && !did.last(1).isEmpty()
                || did.act() instanceof Act.RunCommand && did.state() == Entry.Did.State.DONE;
        final Scroll.Run ends = did.state() == Entry.Did.State.DONE && did.diff().isPresent()
                ? run(Changes.count(did.diff().get()), did.diff().get().added() == 0 ? inks.bad() : inks.good())
                : run(says ? cut(did.last(1).stream().findFirst().orElse("").strip(), scroll.columns() / 2)
                : ending(did),
                did.state() == Entry.Did.State.DONE || did.state() == Entry.Did.State.NOT_NOW ? inks.dim()
                        : ink(did.state()));
        final List<Scroll.Run> runs = says(did, did.act() instanceof Act.DeleteFile
                && did.state() == Entry.Did.State.DONE ? inks.bad() : ink(did.state()));
        scroll.ends(ends, runs.toArray(Scroll.Run[]::new));
    }

    private void step(final Entry.Did did) {
        final List<Scroll.Run> runs = says(did, ink(did.state()));
        did.diff().ifPresent(diff -> {
            runs.add(run("  +" + diff.added(), inks.good()));
            runs.add(run(diff.removed() == 0 ? "" : " -" + diff.removed(), inks.bad()));
        });
        scroll.line(runs.toArray(Scroll.Run[]::new));
        final String ending = ending(did);
        if (!ending.isEmpty()) {
            scroll.line(run(CORNER, inks.edge()), run(ending, did.state() == Entry.Did.State.DONE
                    || did.state() == Entry.Did.State.NOT_NOW ? inks.dim() : ink(did.state())));
        }
        printed(scroll, did, "    ");
    }

    /* The mark of a step, what it does and what to. */
    private List<Scroll.Run> says(final Entry.Did did, final int mark) {
        final String whole = ActWords.did(did.act(), session.folder());
        final String about = Telling.brief(did.act(), session.folder());
        final boolean told = !about.isEmpty() && whole.endsWith(about);
        return new ArrayList<>(List.of(run(BULLET, mark),
                run(told ? whole.substring(0, whole.length() - about.length()) : whole, inks.words()),
                run(told ? about : "", inks.dim())));
    }

    /* A file it changed, in a frame with the lines it put there. */
    private void changed(final Entry.Did did) {
        final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
        did.diff().ifPresent(diff -> Changes.write(in, diff, inks, MOST_CHANGED));
        final boolean bad = did.state() == Entry.Did.State.FAILED || did.state() == Entry.Did.State.DENIED;
        if (did.state() != Entry.Did.State.DONE && !ending(did).isEmpty()) {
            in.words("", inks.dim(), ending(did), bad ? inks.bad() : inks.going());
        }
        scroll.gap().framed(in, column -> bad ? inks.bad() : inks.accent(), run(ActWords.did(did.act(),
                session.folder()), inks.accent()), did.diff().map(diff -> run(Changes.told(diff), inks.good()))
                .orElse(null)).blank();
    }

    /* What it is writing now, as it writes it: a file line by line, and anything else by its name. */
    private void making(final Making making) {
        final boolean file = making.tool().equals("write_file") || making.tool().equals("edit_file");
        final String about = Plain.visible(making.about()).replace('\n', ' ');
        if (!file) {
            if (!about.isEmpty()) {
                scroll.gap().line(run(BULLET, blinking()), run(making.tool().equals("run_command")
                        ? AgentTexts.say(AgentTexts.RAN, about) : about, inks.words()), run(CARET, inks.going()));
            }
            return;
        }
        final Scroll in = new Scroll(scroll.columns() - Scroll.FRAME);
        final List<String> last = making.last(MOST_WRITTEN);
        for (int i = 0; i < last.size(); i++) {
            final int number = making.lines() - last.size() + i + 1;
            final int room = in.columns() - NUMBER - 4;
            final String line = Plain.visible(last.get(i));
            final List<Scroll.Run> runs = new ArrayList<>(List.of(
                    new Scroll.Run(String.format(Locale.ROOT, "%3d ", number), inks.number(), inks.addedGutter()),
                    run(" + ", inks.good())));
            runs.addAll(Painted.of(line.length() <= room ? line : i == last.size() - 1
                    ? line.substring(line.length() - room) : line.substring(0, room), inks.added(), inks));
            if (i == last.size() - 1) {
                runs.add(run(CARET, inks.going()));
            }
            in.band(inks.addedOn(), runs.toArray(Scroll.Run[]::new));
        }
        if (last.isEmpty()) {
            in.line(run(CARET, inks.going()));
        }
        scroll.gap().framed(in, frame(scroll.columns()), run(AgentTexts.say(making.tool().equals("write_file")
                ? AgentTexts.WROTE : AgentTexts.EDITED, about), inks.accent()), run("+" + making.lines(),
                inks.good()));
    }

    /* How something it did ended, in a word or two. */
    private static String ending(final Entry.Did did) {
        return switch (did.state()) {
            case WAITING -> "";
            case RUNNING -> AgentTexts.say(TerminalTexts.RUNNING);
            case DONE -> ActWords.found(did);
            case FAILED -> AgentTexts.say(AgentTexts.NOT_DONE);
            case DENIED -> AgentTexts.say(AgentTexts.DENIED);
            case NOT_NOW -> AgentTexts.say(AgentTexts.NOT_NOW);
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
            case WAITING -> inks.going();
            case RUNNING -> blinking();
            case DONE -> inks.good();
            case FAILED, DENIED -> inks.bad();
            case NOT_NOW -> inks.plan();
        };
    }

    private int blinking() {
        return Util.getMillis() / BLINK % 2L == 0L ? inks.going() : FastColor.ARGB32.lerp(0.6F, inks.going(),
                inks.ground());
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
            in.line(run("  " + cut(doing, room), inks.dim()));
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

    // what it sees

    /* The screen it was shown, in the dots a terminal has: the light that goes down it is where it reads. */
    private void sees(final Piece.Picture picture) {
        final int[] dots = memo.seen.computeIfAbsent(picture, Told::shrunk);
        if (dots.length == 0 || scroll.columns() < SEEN_WIDE + Scroll.FRAME + TerminalArt.STAR_WIDE + 3
                || !session.run().busy()) {
            return;
        }
        final int left = scroll.columns() - SEEN_WIDE - Scroll.FRAME;
        final int rows = SEEN_TALL / 2;
        final Scroll in = new Scroll(SEEN_WIDE);
        for (int i = 0; i < rows; i++) {
            in.blank();
        }
        final Scroll framed = new Scroll(SEEN_WIDE + Scroll.FRAME).framed(in, frame(SEEN_WIDE + Scroll.FRAME),
                run(AgentTexts.say(TerminalTexts.SEES), inks.glow2()), run(picture.name().equals(Piece.Picture.SCREEN)
                ? AgentTexts.say(TerminalTexts.THIS_SCREEN) : Paths.name(picture.name()), inks.dim()));
        final int top = scroll.lines().size();
        scroll.under(framed, left).blank();
        final int reads = (int) (Util.getMillis() / SEEN_BEAT % (rows + 4)) * 2;
        final int[] lit = new int[dots.length];
        for (int i = 0; i < dots.length; i++) {
            final int row = i / SEEN_WIDE;
            lit[i] = row / 2 * 2 == reads ? FastColor.ARGB32.lerp(0.45F, dots[i], inks.words()) : row < reads
                    ? dots[i] : FastColor.ARGB32.lerp(0.45F, dots[i], inks.ground());
        }
        drawn.add(new Drawn(top + 1, left + 2, (screen, x, y, room) ->
                TerminalArt.picture(screen, x, y, room, SEEN_WIDE, lit)));
        final double turned = Util.getMillis() / 2_400.0 % 1.0;
        if (brand == Brand.ORION) {
            drawn.add(new Drawn(top + 2, 1, (screen, x, y, room) -> TerminalArt.star(screen, x, y, room, inks,
                    turned)));
        }
    }

    private static int[] shrunk(final Piece.Picture picture) {
        try (NativeImage image = NativeImage.read(picture.png())) {
            final int[] out = new int[SEEN_WIDE * SEEN_TALL];
            for (int y = 0; y < SEEN_TALL; y++) {
                for (int x = 0; x < SEEN_WIDE; x++) {
                    out[y * SEEN_WIDE + x] = mean(image, x * image.getWidth() / SEEN_WIDE,
                            y * image.getHeight() / SEEN_TALL, (x + 1) * image.getWidth() / SEEN_WIDE,
                            (y + 1) * image.getHeight() / SEEN_TALL);
                }
            }
            return out;
        } catch (final IOException noPicture) {
            return new int[0];
        }
    }

    private static int mean(final NativeImage image, final int fromX, final int fromY, final int toX, final int toY) {
        long red = 0L;
        long green = 0L;
        long blue = 0L;
        int count = 0;
        for (int y = fromY; y < Math.max(fromY + 1, toY) && y < image.getHeight(); y++) {
            for (int x = fromX; x < Math.max(fromX + 1, toX) && x < image.getWidth(); x++) {
                // The picture keeps its colours the other way round than the game writes them.
                final int colour = image.getPixelRGBA(x, y);
                red += FastColor.ABGR32.red(colour);
                green += FastColor.ABGR32.green(colour);
                blue += FastColor.ABGR32.blue(colour);
                count++;
            }
        }
        return count == 0 ? 0xFF << 24 : FastColor.ARGB32.color((int) (red / count), (int) (green / count),
                (int) (blue / count));
    }

    // what it forgets

    /* The conversation on its way to a page: its lines come closer and get shorter, and Blot is pressed with them. */
    private void pressing(final Entry.Compacted compacted) {
        final TerminalLook.Modes modes = TerminalLook.modes();
        final double far = compacted.done();
        final List<String> talk = talk();
        final int kept = (int) Math.round(talk.size() * (1.0 - far));
        final int top = scroll.gap().lines().size();
        final int inset = (int) (5 * far);
        final int wide = Math.min(PAGE, scroll.columns());
        final int first = (PAGE_TALL - kept) / 2;
        for (int row = 0; row < PAGE_TALL; row++) {
            if (row == inset || row == PAGE_TALL - 1 - inset) {
                scroll.line(run(" " + RULE.repeat(wide - 1), modes.goalRule()));
            } else if (row >= first && row < first + kept && row > inset && row < PAGE_TALL - 1 - inset) {
                final String line = talk.get((row - first) * talk.size() / Math.max(1, kept));
                scroll.line(run("   " + line.substring(0, (int) (line.length() * (1.0 - far * 0.7))),
                        FastColor.ARGB32.lerp((float) far, line.startsWith(">") ? inks.accent() : inks.words(),
                                inks.hint())));
            } else {
                scroll.blank();
            }
        }
        if (brand == Brand.BRENT && scroll.columns() >= PAGE + TerminalArt.BLOT_WIDE) {
            final TerminalArt.Face face = far < 0.3 ? TerminalArt.Face.FRESH : far < 0.75 ? TerminalArt.Face.SLEEPY
                    : TerminalArt.Face.FLAT;
            final TerminalArt.Quill quill = far < 0.3 ? TerminalArt.Quill.UP : far < 0.75 ? TerminalArt.Quill.BENT
                    : TerminalArt.Quill.FALLEN;
            drawn.add(new Drawn(top + 4, PAGE + 2, (screen, x, y, room) ->
                    TerminalArt.blot(screen, x, y, room, face, quill, -1)));
        }
    }

    /* The last that was said, a line for each. */
    private List<String> talk() {
        final List<String> out = new ArrayList<>();
        for (final Entry entry : session.entries().reversed()) {
            final String words = switch (entry) {
                case Entry.Said said -> "> " + said.words();
                case Entry.Wrote wrote -> wrote.words();
                default -> "";
            };
            words.lines().map(String::strip).filter(line -> !line.isEmpty()).findFirst()
                    .ifPresent(line -> out.addFirst(cut(line, PAGE - 6)));
            if (out.size() >= PAGE_TALL - 3) {
                break;
            }
        }
        return out;
    }

    /* What it kept, and what that cost it; of one that is not the last, only that it was. */
    private void compacted(final Entry.Compacted compacted) {
        final TerminalLook.Modes modes = TerminalLook.modes();
        final boolean last = session.run().pressed() == compacted.times();
        final int top = scroll.gap().lines().size();
        final boolean beside = brand == Brand.BRENT && scroll.columns() >= PAGE + TerminalArt.BLOT_WIDE;
        if (last && !compacted.notes().isBlank()) {
            final Scroll in = new Scroll((beside ? PAGE : scroll.columns()) - Scroll.FRAME);
            final List<String> notes = compacted.notes().lines().filter(line -> !line.isBlank()).flatMap(line ->
                    Wrap.lines(Plain.visible(line), in.columns(), String::length).stream()).toList();
            for (int i = 0; i < Math.min(notes.size(), unfolded ? notes.size() : MOST_NOTES); i++) {
                in.line(run(notes.get(i), i < MOST_NOTES / 2 ? inks.words() : FastColor.ARGB32.lerp(0.6F, inks.words(),
                        inks.dim())));
            }
            if (compacted.before() > 0L) {
                in.blank().line(run(AgentTexts.say(WorkTexts.KEPT_TOKENS, Tokens.written(compacted.after()),
                        Tokens.written(compacted.before())), inks.dim()));
            }
            scroll.framed(in, column -> modes.goalRule(), run(AgentTexts.say(WorkTexts.KEPT), modes.goal()),
                    compacted.messages() == 0 ? null : run(AgentTexts.say(WorkTexts.KEPT_FROM,
                            compacted.messages()), inks.dim()));
            if (beside) {
                blot(compacted, top);
            }
            scroll.blank();
        }
        scroll.words("", modes.goal(), WorkTexts.pressed(compacted), modes.goal());
        if (last) {
            scroll.words("", inks.words(), AgentTexts.say(WorkTexts.DULLER), inks.words());
            compacted.was().ifPresent(was -> compacted.now().ifPresent(now -> duller(was, now)));
            scroll.blank().line(run("/clear ", inks.accent()), run(AgentTexts.say(WorkTexts.CLEAR), inks.dim()));
        }
        scroll.blank();
    }

    /* Blot sees stars for a moment, and then looks as it does from now on. */
    private void blot(final Entry.Compacted compacted, final int top) {
        final long since = Util.getMillis() - memo.over.computeIfAbsent(compacted, any -> Util.getMillis());
        final int stars = (int) (Util.getMillis() / STARS_BEAT * 4L % 17L);
        final Wear wear = Wear.of(compacted.times());
        drawn.add(new Drawn(top + 2, PAGE + 2, (screen, x, y, room) -> {
            if (since < DIZZY) {
                TerminalArt.blot(screen, x, y, room, TerminalArt.Face.DIZZY, TerminalArt.Quill.DROOPS, stars);
            } else {
                TerminalArt.blot(screen, x, y, room, wear);
            }
        }));
    }

    private void duller(final Budget was, final Budget now) {
        final List<Scroll.Run> runs = new ArrayList<>();
        if (was.effort() != now.effort()) {
            runs.add(run(AgentTexts.say(WorkTexts.TRIES_NOW) + "  ", inks.dim()));
            runs.add(run(DutyTexts.effort(now.effort()), inks.going()));
            runs.add(run("  " + AgentTexts.say(WorkTexts.WAS, DutyTexts.effort(was.effort())) + "      ", inks.dim()));
        }
        if (was.helpers() != now.helpers()) {
            runs.add(run(AgentTexts.say(WorkTexts.HELPERS_NOW) + "  ", inks.dim()));
            runs.add(run(Integer.toString(now.helpers()), inks.going()));
            runs.add(run("  " + AgentTexts.say(WorkTexts.WAS, was.helpers()), inks.dim()));
        }
        if (!runs.isEmpty()) {
            scroll.blank().line(runs.toArray(Scroll.Run[]::new));
        }
    }

    private static String cut(final String words, final int most) {
        return words.length() <= most ? words : words.substring(0, Math.max(0, most - 2)) + "..";
    }
}
