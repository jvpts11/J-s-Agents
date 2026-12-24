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
import dev.jstech.agents.net.WorkGoesOn;
import dev.jstech.agents.run.IHands;
import dev.jstech.computers.api.machine.Computers;
import dev.jstech.computers.api.machine.FileAnswer;
import dev.jstech.computers.api.machine.FileEntry;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.machine.IComputerFiles;
import dev.jstech.computers.api.machine.IPrompt;
import dev.jstech.computers.api.machine.ITypedLine;
import dev.jstech.computers.api.machine.WalletSecrets;
import dev.jstech.computers.program.cli.CliLine;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Does on a computer what its player's agent asked for, through what the player's own hands go through: the same
 * files, the same refusals, the same prompt. A search and a command that take their time go on a little each tick.
 * What it hands back goes to a provider far from this world, so the keys of a wallet are never in it.
 */
public final class WorkDesk {

    private final List<Job> jobs = new ArrayList<>();
    private int ticks;

    private static final ResourceLocation WINDOW = JsAgents.id("agents");
    /* What a model is told of a refusal, which is never shown as the mod's own words in another language. */
    private static final String NO_FOLDER = "There is no such folder.";
    private static final String TOO_MANY = "Too much is under way already. Wait for some of it to end.";
    private static final String STOPPED = "It was stopped.";
    private static final String GONE = "The player left the computer before the prompt was free, so it was not typed.";
    /* How many searches and commands one player, or one agent at work, has under way at most. */
    private static final int MOST_EACH = 8;
    /* A minute of nothing printed, after which a command hangs; one that goes on printing has ten. */
    private static final int LONGEST_QUIET = 1_200;
    private static final int LONGEST_COMMAND = 12_000;
    private static final int LONGEST_WAIT = 1_200;
    private static final int MOST_PRINTED = 16_000;
    private static final int MOST_LISTED = 500;
    private static final int TELLS_EVERY = 100;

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
        abstract boolean step(boolean running);

        abstract void stop();

        void done(final boolean ok, final String text) {
            to.accept(new WorkDone(id, ok, text));
        }
    }

    /** Does that for that player, now or over the next ticks, and tells them what came of it. */
    public void does(final ServerPlayer player, final IComputer computer, final DoWork asked) {
        final MinecraftServer server = player.server;
        final UUID who = player.getUUID();
        /*
         * A command that waited is typed in the player's name, with what they carry in reach: only while they are there,
         * and by whom they are by then, since somebody who died or changed worlds is another player to the game.
         */
        final Supplier<IPrompt> prompt = () -> {
            final ServerPlayer now = server.getPlayerList().getPlayer(who);
            return now != null && now.isAlive() && Computers.isAt(now, computer.address())
                    ? computer.prompt(WINDOW, now) : null;
        };
        does(who, computer, asked, prompt, done -> PacketDistributor.sendToPlayer(player, done));
    }

    /**
     * Does that for whoever {@code whose} is, a player or an agent that works on its own, now or over the next ticks,
     * and tells {@code to} what came of it.
     *
     * @param prompt the prompt its commands are typed at, asked for as each is typed; null when it may not type now
     */
    public void does(final UUID whose, final IComputer computer, final DoWork asked, final Supplier<IPrompt> prompt,
                     final Consumer<WorkDone> to) {
        final DoWork.Kind kind = asked.known();
        if (kind == null) {
            to.accept(new WorkDone(asked.id(), false, "This server is older than the player's game and cannot do that."));
            return;
        }
        final boolean lasts = kind == DoWork.Kind.SEARCH || kind == DoWork.Kind.RUN;
        if (lasts && jobs.stream().filter(job -> job.whose.equals(whose)).count() >= MOST_EACH) {
            to.accept(new WorkDone(asked.id(), false, TOO_MANY));
            return;
        }
        final IComputerFiles files = computer.files();
        final WorkDone done = switch (kind) {
            case LIST -> listed(files, asked);
            case READ -> read(files, asked);
            case WRITE -> written(files, asked);
            case KEEP -> kept(files, asked);
            case DELETE -> answer(asked, files.delete(asked.path()), "Deleted.");
            case FOLDER -> folder(files, asked);
            case WALLPAPER -> computer.hangWallpaper(asked.path()) ? new WorkDone(asked.id(), true, "")
                    : new WorkDone(asked.id(), false, "There is no such picture.");
            case SEARCH -> begun(new Search(whose, asked, files, to));
            case RUN -> begun(new Command(whose, asked, computer::ready, prompt, to));
            default -> new WorkDone(asked.id(), false, "That cannot be done here.");
        };
        if (done != null) {
            to.accept(done);
        }
    }

    /** Stops whatever goes on for that player, or that agent: they left, or it is over. */
    public void stop(final UUID whose) {
        stop(job -> job.whose.equals(whose), false);
    }

    /** Stops those of that player's, by the numbers they were given, and says of each that it was. */
    public void stop(final UUID whose, final Collection<Integer> ids) {
        stop(job -> job.whose.equals(whose) && ids.contains(job.id), true);
    }

    /** @param running whether the world's own time goes by, which an operator can stop; a command then waits with it */
    void tick(final MinecraftServer server, final boolean running) {
        // One that is over may begin another at once, as an agent goes on to its next act.
        for (final Job each : List.copyOf(jobs)) {
            if (jobs.contains(each) && each.step(running)) {
                jobs.remove(each);
            }
        }
        if (++ticks % TELLS_EVERY == 0) {
            jobs.stream().collect(Collectors.groupingBy(job -> job.whose)).forEach((whose, theirs) -> {
                final ServerPlayer player = server.getPlayerList().getPlayer(whose);
                if (player != null) {
                    PacketDistributor.sendToPlayer(player, new WorkGoesOn(theirs.stream().map(job -> job.id).toList()));
                }
            });
        }
    }

    private void stop(final Predicate<Job> which, final boolean told) {
        final List<Job> stopped = jobs.stream().filter(which).toList();
        jobs.removeAll(stopped);
        stopped.forEach(job -> {
            job.stop();
            if (told) {
                job.done(false, STOPPED);
            }
        });
    }

    @Nullable
    private WorkDone begun(final Job job) {
        if (!job.step(true)) {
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

    private static WorkDone read(final IComputerFiles files, final DoWork asked) {
        final FileAnswer answer = files.read(asked.path());
        // One that is not there is told apart from one that cannot be read: only the first is made anew by a write.
        return new WorkDone(asked.id(), answer.ok(), answer.ok() ? WalletSecrets.hidden(answer.content())
                : files.exists(asked.path()) || files.folderExists(asked.path()) ? answer.message().english()
                : IHands.NO_FILE);
    }

    private static WorkDone written(final IComputerFiles files, final DoWork asked) {
        final boolean there = files.exists(asked.path());
        final boolean same = asked.before().isPresent()
                ? there && files.read(asked.path()).content().equals(asked.before().get()) : !there;
        return same ? kept(files, asked) : new WorkDone(asked.id(), false, DoWork.CHANGED);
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
        final Deque<String> missing = new ArrayDeque<>();
        String at = path;
        while (!at.isEmpty() && !files.folderExists(at)) {
            missing.push(at);
            final int slash = at.lastIndexOf('/');
            at = slash > 0 ? at.substring(0, slash) : "";
        }
        missing.forEach(files::makeFolder);
    }

    private static WorkDone answer(final DoWork asked, final FileAnswer answer, final String done) {
        return new WorkDone(asked.id(), answer.ok(), answer.ok() ? done : answer.message().english());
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
        private boolean cut;

        private static final int A_TICK = 6;
        private static final int MOST_FILES = 400;
        private static final int MOST_HITS = 80;
        private static final int MOST_LINE = 200;
        /* What the agents keep of their talks is read by whoever looks in there, not by a search that passes by. */
        private static final List<String> KEPT = List.of(".brent", ".gft", ".orion");

        Search(final UUID whose, final DoWork asked, final IComputerFiles files, final Consumer<WorkDone> to) {
            super(whose, asked.id(), to);
            this.files = files;
            this.looked = asked.text().toLowerCase(Locale.ROOT);
            this.root = asked.path();
            this.folders.add(asked.path());
        }

        @Override
        boolean step(final boolean running) {
            if (read == 0 && left.isEmpty() && !files.folderExists(root)) {
                done(false, NO_FOLDER);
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

    /** A line typed at the computer's prompt, waited for until what it started is over. */
    private static final class Command extends Job {

        private final BooleanSupplier up;
        private final Supplier<IPrompt> prompt;
        private final String folder;
        private final String line;
        @Nullable
        private ITypedLine typed;
        private int waited;
        private int quiet;
        private int blocked;
        private List<CliLine> before = List.of();

        Command(final UUID whose, final DoWork asked, final BooleanSupplier up, final Supplier<IPrompt> prompt,
                final Consumer<WorkDone> to) {
            super(whose, asked.id(), to);
            this.up = up;
            this.prompt = prompt;
            this.folder = asked.path();
            this.line = asked.text().replace('\n', ' ').strip();
        }

        @Override
        boolean step(final boolean running) {
            if (typed == null && !types(running)) {
                return false;
            }
            if (typed == null) {
                return true;
            }
            switch (typed.end()) {
                case GOING -> {
                    if (typed.asking()) {
                        typed.stop();
                        over(false, "(it asked something and waited for an answer, so it was stopped)");
                        return true;
                    }
                    return running && late();
                }
                case STOPPED -> over(false, "(it was stopped before it finished)");
                default -> over(typed.end() == ITypedLine.End.DONE, "");
            }
            return true;
        }

        @Override
        void stop() {
            if (typed != null) {
                typed.stop();
            }
        }

        /* Types it once the prompt is free; true once it is typed, or never will be and that is said. */
        private boolean types(final boolean running) {
            if (!up.getAsBoolean()) {
                done(false, "This computer is off.");
                return true;
            }
            final IPrompt at = prompt.get();
            if (at == null) {
                done(false, GONE);
                return true;
            }
            // Two helpers may each have a command: the second waits for the first one's prompt to be back.
            if (at.busy()) {
                blocked += running ? 1 : 0;
                if (blocked <= LONGEST_WAIT) {
                    return false;
                }
                done(false, "Something else is running at this computer's prompt.");
                return true;
            }
            // Stood in by its name alone: typed with cd, a folder's name could be read as commands.
            if (!at.standIn(folder)) {
                done(false, NO_FOLDER);
                return true;
            }
            typed = at.run(line);
            return true;
        }

        /* Whether it hangs, or goes on past all patience; it is then stopped, and said to be. */
        private boolean late() {
            final List<CliLine> now = typed.printed();
            quiet = now.equals(before) ? quiet + 1 : 0;
            before = now;
            if (++waited <= LONGEST_COMMAND && quiet <= LONGEST_QUIET) {
                return false;
            }
            typed.stop();
            over(false, quiet > LONGEST_QUIET ? "(it printed nothing for a minute, so it was stopped)"
                    : "(it was still running after ten minutes, so it was stopped)");
            return true;
        }

        private void over(final boolean ok, final String note) {
            final String printed = WalletSecrets.hidden(typed.printed().stream().map(CliLine::text)
                    .map(each -> each + "\n").collect(Collectors.joining()));
            done(ok, (printed.length() <= MOST_PRINTED ? printed
                    : "(the beginning is left out)\n" + printed.substring(printed.length() - MOST_PRINTED)) + note);
        }
    }
}
