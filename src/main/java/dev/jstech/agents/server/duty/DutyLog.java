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
import dev.jstech.computers.api.machine.FileAnswer;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.machine.IComputerFiles;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

/** What a deployed agent is told as it wakes, and the log of what it did, a file in its folder like any other. */
final class DutyLog {

    private static final String LOG = "/log.txt";
    private static final String NOTES = "/notes.md";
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

    /** What it is told as it wakes: why, what time it is, and the notes it left itself. */
    static String waking(final IComputer computer, final DutyState duty, @Nullable final Letter letter) {
        final StringBuilder out = new StringBuilder(letter == null ? "It is time for your work." : "A letter came from "
                + letter.from() + ":\n" + letter.words() + "\n\nYour last words go back to them as the answer.");
        out.append("\n\nIn the world it is ").append(time(computer.level().getServer())).append('.');
        final FileAnswer notes = computer.files().read(DutyDesk.folder(computer, duty.duty().name()) + NOTES);
        if (notes.ok() && !notes.content().isBlank()) {
            final String kept = notes.content().strip();
            out.append("\n\nYour notes.md says:\n").append(kept, 0, Math.min(kept.length(), MOST_NOTES));
        }
        return out.toString();
    }

    /** Writes down what it did this time, and its last words. */
    static void ended(final IComputer computer, final DutyState duty, final DutyRun run,
                      final MinecraftServer server) {
        final String folder = DutyDesk.folder(computer, duty.duty().name());
        final StringBuilder out = new StringBuilder(run.woken() == null ? "woke for its work"
                : "woke for a letter from " + run.woken().from());
        for (final Entry each : run.entries()) {
            if (each instanceof Entry.Did did) {
                final String brief = did.act().getClass().getSimpleName() + ' ' + Telling.brief(did.act(), folder);
                out.append("\n    ").append(brief.replace('\n', ' '), 0, Math.min(brief.length(), MOST_LINE))
                        .append(": ").append(did.state().name().toLowerCase(Locale.ROOT));
            }
        }
        final String trouble = run.trouble();
        out.append("\n    ").append(trouble.isEmpty() ? run.words().replace("\n", "\n    ")
                : "could not answer: " + trouble.toLowerCase(Locale.ROOT).replace('_', ' '));
        add(computer, duty, out.toString(), server);
    }

    /** Adds a line to its log. */
    static void add(final IComputer computer, final DutyState duty, final String line, final MinecraftServer server) {
        final IComputerFiles files = computer.files();
        final String folder = DutyDesk.folder(computer, duty.duty().name());
        make(files, folder);
        final FileAnswer before = files.read(folder + LOG);
        final String whole = (before.ok() ? before.content() : "") + "[" + time(server) + "] " + line + "\n";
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

    /* The day and the hour of the world, as its clocks have them. */
    private static String time(final MinecraftServer server) {
        final long ticks = server.overworld().getDayTime();
        final long of = ticks % DAY;
        return String.format(Locale.ROOT, "day %d, %02d:%02d", ticks / DAY + 1L, (of / HOUR + DAWN) % HOURS,
                of % HOUR * MINUTES / HOUR);
    }
}
