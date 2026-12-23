/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.computers.api.machine.CommandAnswer;
import dev.jstech.computers.api.machine.FileAnswer;
import dev.jstech.computers.api.machine.FileEntry;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.machine.IComputerFiles;
import dev.jstech.computers.api.machine.IPrompt;
import dev.jstech.computers.program.cli.CliLine;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Does on a computer what its player's agent asked for, through what the player's own hands go through: the same
 * files, the same refusals, the same prompt. A search and a command that take their time go on a little each tick.
 */
public final class WorkDesk {

    private final List<Job> jobs = new ArrayList<>();

    private static final ResourceLocation WINDOW = JsAgents.id("agents");
    /* What a model is told of a refusal, which is never shown as the mod's own words in another language. */
    private static final String NO_FOLDER = "There is no such folder.";
    private static final String CHANGED = "The file changed since it was read. Read it again.";
    /* A minute, which is a long build. */
    private static final int LONGEST_COMMAND = 1_200;
    private static final int MOST_PRINTED = 16_000;
    private static final int MOST_LISTED = 500;

    /** Something that goes on for more than a tick. */
    private abstract static sealed class Job {

        private final UUID whose;
        private final int id;
        private final Consumer<WorkDone> to;

        private Job(final UUID whose, final int id, final Consumer<WorkDone> to) {
            this.whose = whose;
            this.id = id;
            this.to = to;
        }

        /** Goes on; true once it is over and has said what came of it. */
        abstract boolean step();

        abstract void stop();

        void done(final boolean ok, final String text) {
            to.accept(new WorkDone(id, ok, text));
        }
    }

    /** Does that for that player, now or over the next ticks, and tells them what came of it. */
    public void does(final ServerPlayer player, final IComputer computer, final DoWork asked) {
        does(player.getUUID(), computer, asked, () -> computer.prompt(WINDOW, player),
                done -> PacketDistributor.sendToPlayer(player, done));
    }

    /**
     * Does that for whoever {@code whose} is, a player or an agent that works on its own, now or over the next ticks,
     * and tells {@code to} what came of it.
     */
    public void does(final UUID whose, final IComputer computer, final DoWork asked, final Supplier<IPrompt> prompt,
                     final Consumer<WorkDone> to) {
        final DoWork.Kind kind = asked.known();
        if (kind == null) {
            return;
        }
        final IComputerFiles files = computer.files();
        final WorkDone done = switch (kind) {
            case LIST -> listed(files, asked);
            case READ -> answer(asked, files.read(asked.path()), "");
            case WRITE -> written(files, asked);
            case KEEP -> kept(files, asked);
            case DELETE -> answer(asked, files.delete(asked.path()), "Deleted.");
            case FOLDER -> folder(files, asked);
            case WALLPAPER -> computer.hangWallpaper(asked.path()) ? new WorkDone(asked.id(), true, "")
                    : new WorkDone(asked.id(), false, "There is no such picture.");
            case SEARCH -> begun(new Search(whose, asked, files, to));
            case RUN -> begun(new Command(whose, asked, prompt.get(), to));
            default -> new WorkDone(asked.id(), false, "That cannot be done here.");
        };
        if (done != null) {
            to.accept(done);
        }
    }

    /** Stops whatever goes on for that player, or that agent. */
    public void stop(final UUID whose) {
        jobs.removeIf(job -> {
            final boolean theirs = job.whose.equals(whose);
            if (theirs) {
                job.stop();
            }
            return theirs;
        });
    }

    void tick() {
        // One that is over may begin another at once, as an agent goes on to its next act.
        for (final Job each : List.copyOf(jobs)) {
            if (jobs.contains(each) && each.step()) {
                jobs.remove(each);
            }
        }
    }

    @Nullable
    private WorkDone begun(final Job job) {
        if (!job.step()) {
            jobs.add(job);
        }
        return null;
    }

    private static WorkDone listed(final IComputerFiles files, final DoWork asked) {
        if (!files.folderExists(asked.path())) {
            return new WorkDone(asked.id(), false, NO_FOLDER);
        }
        final List<FileEntry> all = files.list(asked.path());
        final String names = all.stream().sorted(Comparator.comparing(FileEntry::folder).reversed()
                        .thenComparing(each -> each.name().toLowerCase(Locale.ROOT))).limit(MOST_LISTED)
                .map(each -> each.folder() ? each.name() + "/" : each.name()).collect(Collectors.joining("\n"));
        return new WorkDone(asked.id(), true, all.isEmpty() ? "" : all.size() > MOST_LISTED
                ? names + "\n(" + (all.size() - MOST_LISTED) + " more)" : names);
    }

    private static WorkDone written(final IComputerFiles files, final DoWork asked) {
        final boolean there = files.exists(asked.path());
        final boolean same = asked.before().isPresent()
                ? there && files.read(asked.path()).content().equals(asked.before().get()) : !there;
        return same ? kept(files, asked) : new WorkDone(asked.id(), false, CHANGED);
    }

    private static WorkDone kept(final IComputerFiles files, final DoWork asked) {
        final int slash = asked.path().lastIndexOf('/');
        if (slash > 0) {
            makeFolders(files, asked.path().substring(0, slash));
        }
        return answer(asked, files.write(asked.path(), asked.text()), "Written.");
    }

    private static WorkDone folder(final IComputerFiles files, final DoWork asked) {
        if (files.folderExists(asked.path())) {
            return new WorkDone(asked.id(), true, "It is there already.");
        }
        final int slash = asked.path().lastIndexOf('/');
        if (slash > 0) {
            makeFolders(files, asked.path().substring(0, slash));
        }
        return answer(asked, files.makeFolder(asked.path()), "Made.");
    }

    /* Makes the folders down to that one, those that are not there yet. */
    private static void makeFolders(final IComputerFiles files, final String path) {
        if (files.folderExists(path)) {
            return;
        }
        final int slash = path.lastIndexOf('/');
        if (slash > 0) {
            makeFolders(files, path.substring(0, slash));
        }
        files.makeFolder(path);
    }

    private static WorkDone answer(final DoWork asked, final FileAnswer answer, final String done) {
        return new WorkDone(asked.id(), answer.ok(), answer.ok() ? done.isEmpty() ? answer.content() : done
                : answer.message().english());
    }

    /** Looks for a text in the files under a folder, a few files a tick. */
    private static final class Search extends Job {

        private final IComputerFiles files;
        private final String looked;
        private final String root;
        private final Deque<String> folders = new ArrayDeque<>();
        private final Deque<String> left = new ArrayDeque<>();
        private final StringBuilder found = new StringBuilder();
        private int read;
        private int hits;

        private static final int A_TICK = 6;
        private static final int MOST_FILES = 400;
        private static final int MOST_HITS = 80;
        private static final int MOST_LINE = 200;

        Search(final UUID whose, final DoWork asked, final IComputerFiles files, final Consumer<WorkDone> to) {
            super(whose, asked.id(), to);
            this.files = files;
            this.looked = asked.text().toLowerCase(Locale.ROOT);
            this.root = asked.path();
            this.folders.add(asked.path());
        }

        @Override
        boolean step() {
            if (read == 0 && left.isEmpty() && !files.folderExists(root)) {
                done(false, NO_FOLDER);
                return true;
            }
            for (int i = 0; i < A_TICK; i++) {
                while (left.isEmpty() && !folders.isEmpty()) {
                    open(folders.poll());
                }
                if (left.isEmpty() || read >= MOST_FILES || hits >= MOST_HITS) {
                    done(true, found.isEmpty() ? "Nothing found in " + read + " files." : found
                            + (left.isEmpty() ? "" : "(there may be more)\n"));
                    return true;
                }
                look(left.poll());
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
                (each.folder() ? folders : left).add(base + each.name());
            }
        }

        private void look(final String path) {
            read++;
            final FileAnswer answer = files.read(path);
            if (!answer.ok()) {
                return;
            }
            final String[] lines = answer.content().split("\n", -1);
            for (int at = 0; at < lines.length && hits < MOST_HITS; at++) {
                if (lines[at].toLowerCase(Locale.ROOT).contains(looked)) {
                    hits++;
                    final String line = lines[at].strip();
                    found.append(path).append(':').append(at + 1).append(": ")
                            .append(line.length() > MOST_LINE ? line.substring(0, MOST_LINE) + "..." : line)
                            .append('\n');
                }
            }
        }
    }

    /** A line typed at the computer's prompt, waited for until the prompt is back. */
    private static final class Command extends Job {

        private final IPrompt prompt;
        private final String folder;
        private final String line;
        private final StringBuilder printed = new StringBuilder();
        private boolean typed;
        private boolean failed;
        private int before;
        private int waited;
        private int blocked;

        Command(final UUID whose, final DoWork asked, final IPrompt prompt, final Consumer<WorkDone> to) {
            super(whose, asked.id(), to);
            this.prompt = prompt;
            this.folder = asked.path();
            this.line = asked.text().replace('\n', ' ').strip();
        }

        @Override
        boolean step() {
            if (!typed) {
                // Two helpers may each have a command: the second waits for the first one's prompt to be back.
                if (prompt.busy()) {
                    if (++blocked > LONGEST_COMMAND) {
                        done(false, "Something else is running at this computer's prompt.");
                        return true;
                    }
                    return false;
                }
                typed = true;
                final CommandAnswer went = prompt.type("cd \"" + folder + "\"");
                if (went.failed()) {
                    done(false, words(went.lines()));
                    return true;
                }
                before = prompt.terminal().size();
                final CommandAnswer answer = prompt.type(line);
                printed.append(words(answer.lines()));
                failed = answer.failed();
                if (!answer.busy()) {
                    over("");
                    return true;
                }
                return false;
            }
            if (!prompt.busy()) {
                over("");
                return true;
            }
            if (prompt.asking()) {
                prompt.interrupt();
                failed = true;
                over("(it asked something and waited for an answer, so it was stopped)");
                return true;
            }
            if (++waited > LONGEST_COMMAND) {
                prompt.interrupt();
                failed = true;
                over("(it was still running after a minute, so it was stopped)");
                return true;
            }
            return false;
        }

        @Override
        void stop() {
            if (typed && prompt.busy()) {
                prompt.interrupt();
            }
        }

        private void over(final String note) {
            final List<CliLine> all = prompt.terminal();
            // What a tool left running printed went to the computer's own terminal, after what was there before it.
            if (waited > 0 || !note.isEmpty()) {
                printed.append(words(all.subList(Math.min(before, all.size()), all.size())));
            }
            final String text = printed.length() <= MOST_PRINTED ? printed.toString()
                    : "(the beginning is left out)\n" + printed.substring(printed.length() - MOST_PRINTED);
            done(!failed, text + note);
        }

        private static String words(final List<CliLine> lines) {
            return lines.stream().map(CliLine::text).map(each -> each + "\n").collect(Collectors.joining());
        }
    }
}
