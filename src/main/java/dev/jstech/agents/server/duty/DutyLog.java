/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Role;
import dev.jstech.agents.text.Plain;
import dev.jstech.computers.api.machine.FileAnswer;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.machine.IComputerFiles;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

/** What a deployed agent is told as it wakes, and the log of what it did, a file in its folder like any other. */
final class DutyLog {

    private static final String LOG = "/log.txt";
    private static final String NOTES = "/notes.md";
    private static final String OLD_NOTES = "/notes.old";
    private static final int MOST_OLD = 99;
    /* The log keeps to what a file holds with room to spare, its oldest lines going first. */
    private static final int MOST_LOG = 24_000;
    private static final int MOST_NOTES = 4_000;
    private static final int MOST_LINE = 160;
    private static final long DAY = 24_000L;
    private static final long HOUR = 1_000L;
    /* The world's day begins at six in the morning. */
    private static final long DAWN = 6L;
    private static final long MINUTES = 60L;
    private static final long HOURS = 24L;

    private DutyLog() {
    }

    /**
     * What it is told as it wakes: why, what time it is, the notes it left itself, and the letter. What others wrote
     * is told apart from the rest, and the notes too: anybody at the computer may write in them.
     *
     * @param strange whether the letter is of somebody it does not work with, who is told nothing of its notes
     */
    static Message waking(final IComputer computer, final DutyState duty, @Nullable final Letter letter,
                          final boolean strange) {
        final String time = " In the world it is " + time(computer.level().getServer()) + ".";
        final List<Piece> out = new ArrayList<>();
        out.add(new Piece.Words(letter == null ? "It is time for your work." + time
                : "A letter came, which stands below. Your last words go back to whoever wrote it, as the answer." + time));
        final String notes = strange ? "" : notes(computer, duty);
        if (!notes.isBlank()) {
            final boolean same = duty.notes().equals(mark(notes));
            out.add(new Piece.Words(notes.substring(0, Math.min(notes.length(), MOST_NOTES)), "notes.md in your folder"
                    + (same ? ", as you left it" : ", changed by somebody since you left it")));
            if (notes.length() > MOST_NOTES) {
                out.add(new Piece.Words("That is not all of notes.md: " + (notes.length() - MOST_NOTES) + " more"
                        + " letters stand in it, which you are not shown. Read the file, and make it shorter."));
            }
        }
        if (letter != null) {
            out.add(new Piece.Words(letter.words(), "letter from " + letter.told(duty.owner())));
        }
        return new Message(Role.PLAYER, out);
    }

    /** What its notes are now, in a few letters: enough to tell whether they are the ones it left. */
    static String marked(final IComputer computer, final DutyState duty) {
        return mark(notes(computer, duty));
    }

    /** Puts the notes of one that had this name before away, so that a new one begins with none; whether there were. */
    static boolean putAway(final IComputer computer, final String folder) {
        final IComputerFiles files = computer.files();
        if (!files.exists(folder + NOTES)) {
            return false;
        }
        for (int at = 1; at <= MOST_OLD; at++) {
            final String to = folder + OLD_NOTES + (at == 1 ? "" : "." + at) + ".md";
            if (!files.exists(to)) {
                return files.move(folder + NOTES, to).ok();
            }
        }
        return files.write(folder + NOTES, "").ok();
    }

    /** Writes down what it did this time, and its last words. */
    static void ended(final IComputer computer, final DutyState duty, final DutyRun run) {
        final String folder = DutyDesk.folder(computer, duty.duty().name());
        final StringBuilder out = new StringBuilder(run.woken() == null ? "woke for its work"
                : "woke for a letter from " + run.woken().from());
        for (final Entry each : run.entries()) {
            if (each instanceof Entry.Did did) {
                final String brief = did.act().getClass().getSimpleName() + ' ' + Telling.brief(did.act(), folder);
                out.append("\n    ").append(line(brief)).append(": ")
                        .append(did.state().name().toLowerCase(Locale.ROOT));
            }
        }
        final String trouble = run.trouble();
        out.append("\n    ").append(trouble.isEmpty() ? Plain.visible(run.words()).replace("\n", "\n    ")
                : "could not answer: " + trouble.toLowerCase(Locale.ROOT).replace('_', ' '));
        add(computer, duty, out.toString());
    }

    /** Adds a line to its log. */
    static void add(final IComputer computer, final DutyState duty, final String line) {
        final IComputerFiles files = computer.files();
        final String folder = DutyDesk.folder(computer, duty.duty().name());
        make(files, folder);
        final FileAnswer before = files.read(folder + LOG);
        final String whole = (before.ok() ? before.content() : "") + "[" + time(computer.level().getServer()) + "] "
                + line + "\n";
        final int from = whole.length() <= MOST_LOG ? 0 : whole.indexOf('\n', whole.length() - MOST_LOG) + 1;
        files.write(folder + LOG, whole.substring(from));
    }

    /** Makes its folder, and the one all of them are in. */
    static void make(final IComputerFiles files, final String folder) {
        if (!files.folderExists(folder)) {
            files.makeFolder(folder.substring(0, folder.lastIndexOf('/')));
            files.makeFolder(folder);
        }
    }

    /* One line of the log, whatever breaks what it names holds: a line begun by hand would pass for the log's own. */
    private static String line(final String text) {
        final String one = Plain.visible(text).replace('\n', ' ');
        return one.length() <= MOST_LINE ? one : one.substring(0, MOST_LINE) + "...";
    }

    private static String notes(final IComputer computer, final DutyState duty) {
        final FileAnswer notes = computer.files().read(DutyDesk.folder(computer, duty.duty().name()) + NOTES);
        return notes.ok() ? notes.content().strip() : "";
    }

    private static String mark(final String notes) {
        return notes.isEmpty() ? "" : UUID.nameUUIDFromBytes(notes.getBytes(StandardCharsets.UTF_8))
                .toString();
    }

    /* The day and the hour of the world, as its clocks have them: a new world is on day 0. */
    private static String time(final MinecraftServer server) {
        final long ticks = server.overworld().getDayTime();
        final long of = Math.floorMod(ticks, DAY);
        return String.format(Locale.ROOT, "day %d, %02d:%02d", Math.floorDiv(ticks, DAY), (of / HOUR + DAWN) % HOURS,
                of % HOUR * MINUTES / HOUR);
    }
}
