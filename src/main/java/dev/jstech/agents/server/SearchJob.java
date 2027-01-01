/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.computers.api.machine.FileAnswer;
import dev.jstech.computers.api.machine.FileEntry;
import dev.jstech.computers.api.machine.IComputerFiles;
import dev.jstech.computers.api.machine.WalletSecrets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

/** Looks for a text in the files under a folder, a few files a tick. */
final class SearchJob extends Job {

    private final IComputerFiles files;
    private final String looked;
    private final String root;
    private final Deque<String> folders = new ArrayDeque<>();
    private final Deque<String> left = new ArrayDeque<>();
    private final StringBuilder found = new StringBuilder();
    private int read;
    private int hits;
    private boolean cut;

    private static final int A_TICK = 6;
    private static final int MOST_FILES = 400;
    private static final int MOST_HITS = 80;
    private static final int MOST_LINE = 200;
    /* What the agents keep of their talks is read by whoever looks in there, not by a search that passes by. */
    private static final List<String> KEPT = List.of(".brent", ".gft", ".orion");

    SearchJob(final UUID whose, final DoWork asked, final IComputerFiles files, final Consumer<WorkDone> to) {
        super(whose, asked.id(), to);
        this.files = files;
        this.looked = asked.text().toLowerCase(Locale.ROOT);
        this.root = asked.path();
        this.folders.add(asked.path());
    }

    @Override
    boolean step(final boolean running) {
        if (read == 0 && left.isEmpty() && !files.folderExists(root)) {
            done(false, WorkDesk.NO_FOLDER);
            return true;
        }
        // A folder opened is as much work as a file read, so a tree of empty ones takes its ticks too.
        for (int i = 0; i < A_TICK; i++) {
            if (hits >= MOST_HITS || read >= MOST_FILES) {
                cut |= !left.isEmpty() || !folders.isEmpty();
                left.clear();
                folders.clear();
            }
            if (!left.isEmpty()) {
                look(left.poll());
            } else if (!folders.isEmpty()) {
                open(folders.poll());
            } else {
                done(true, (found.isEmpty() ? "Nothing found in the " + read + " files looked in." : found.toString())
                        + (cut ? "\n(This is not all: a search reads " + MOST_FILES + " files and gives "
                        + MOST_HITS + " lines at most. Search a smaller folder for the rest.)" : ""));
                return true;
            }
        }
        return false;
    }

    @Override
    void stop() {
        // What it read is let go with it.
    }

    private void open(final String folder) {
        final String base = folder.endsWith("/") ? folder : folder + "/";
        for (final FileEntry each : files.list(folder)) {
            if (!each.folder()) {
                left.add(base + each.name());
            } else if (!KEPT.contains(each.name().toLowerCase(Locale.ROOT))) {
                folders.add(base + each.name());
            }
        }
    }

    private void look(final String path) {
        read++;
        final FileAnswer answer = files.read(path);
        if (!answer.ok()) {
            return;
        }
        final String[] lines = WalletSecrets.hidden(answer.content()).split("\n", -1);
        for (int at = 0; at < lines.length; at++) {
            if (!lines[at].toLowerCase(Locale.ROOT).contains(looked)) {
                continue;
            }
            if (hits == MOST_HITS) {
                cut = true;
                return;
            }
            hits++;
            final String line = lines[at].strip();
            found.append(path).append(':').append(at + 1).append(": ")
                    .append(line.length() > MOST_LINE ? line.substring(0, MOST_LINE) + "..." : line).append('\n');
        }
    }
}
