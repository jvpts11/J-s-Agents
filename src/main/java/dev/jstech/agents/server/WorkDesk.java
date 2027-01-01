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
import dev.jstech.computers.api.machine.WalletSecrets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Does on a computer what its player's agent asked for, through what the player's own hands go through: the same
 * files, the same refusals, the same prompt. A search and a command that take their time go on a little each tick, and
 * a command may be left running in the background.
 * What it hands back goes to a provider far from this world, so the keys of a wallet are never in it.
 */
public final class WorkDesk {

    private final List<Job> jobs = new ArrayList<>();
    private final LeftRunning left = new LeftRunning();
    private int ticks;

    private static final String WINDOW = "agents";
    /** What a model is told of a refusal, which is never shown as the mod's own words in another language. */
    static final String NO_FOLDER = "There is no such folder.";
    private static final String TOO_MANY = "Too much is under way already. Wait for some of it to end.";
    private static final String STOPPED = "It was stopped.";
    /* How many searches and commands one player, or one agent at work, has under way at most. */
    private static final int MOST_EACH = 8;
    private static final int MOST_LISTED = 500;
    private static final int TELLS_EVERY = 100;

    /** What the windows of the prompt an agent types at are called: the first alone, those beside it numbered. */
    public static ResourceLocation window(final String called, final int window) {
        return JsAgents.id(window == 0 ? called : called + "/" + window);
    }

    /** Does that for that player, now or over the next ticks, and tells them what came of it. */
    public void does(final ServerPlayer player, final IComputer computer, final DoWork asked) {
        final MinecraftServer server = player.server;
        final UUID who = player.getUUID();
        /*
         * A command that waited is typed in the player's name, with what they carry in reach: only while they are there,
         * and by whom they are by then, since somebody who died or changed worlds is another player to the game.
         */
        final IntFunction<IPrompt> prompts = window -> {
            final ServerPlayer now = server.getPlayerList().getPlayer(who);
            return now != null && now.isAlive() && Computers.isAt(now, computer.address())
                    ? computer.prompt(window(WINDOW, window), now) : null;
        };
        does(who, computer, asked, prompts, done -> PacketDistributor.sendToPlayer(player, done));
    }

    /**
     * Does that for whoever {@code whose} is, a player or an agent that works on its own, now or over the next ticks,
     * and tells {@code to} what came of it.
     *
     * @param prompts the prompt its commands are typed at, in each of its windows, asked for as something is typed; null
     *                when it may not be typed at now
     */
    public void does(final UUID whose, final IComputer computer, final DoWork asked,
                     final IntFunction<IPrompt> prompts, final Consumer<WorkDone> to) {
        final DoWork.Kind kind = asked.known();
        if (kind == null) {
            to.accept(new WorkDone(asked.id(), false, "This server is older than the player's game and cannot do that."));
            return;
        }
        if (kind.lasts() && jobs.stream().filter(job -> job.whose().equals(whose)).count() >= MOST_EACH) {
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
            case SEARCH -> begun(new SearchJob(whose, asked, files, to));
            case RUN, START -> begun(new CommandJob(whose, asked, computer.address(), computer::ready, prompts, left,
                    to));
            case CHECK -> begun(new WatchJob(whose, asked, left, to));
            default -> new WorkDone(asked.id(), false, "That cannot be done here.");
        };
        if (done != null) {
            to.accept(done);
        }
    }

    /** Stops whatever goes on for that player, or that agent, in the background too: they left, or it is over. */
    public void stop(final UUID whose) {
        stop(job -> job.whose().equals(whose), false);
        left.stop(whose);
    }

    /**
     * Stops those of that player's, by the numbers they were given, and says of each that it was; of one that went on
     * in the background nobody waits to hear.
     */
    public void stop(final UUID whose, final Collection<Integer> ids) {
        stop(job -> job.whose().equals(whose) && ids.contains(job.id()), true);
        left.stop(whose, ids);
    }

    /** @param running whether the world's own time goes by, which an operator can stop; a command then waits with it */
    void tick(final MinecraftServer server, final boolean running) {
        left.tick();
        // One that is over may begin another at once, as an agent goes on to its next act.
        for (final Job each : List.copyOf(jobs)) {
            if (jobs.contains(each) && each.step(running)) {
                jobs.remove(each);
            }
        }
        if (++ticks % TELLS_EVERY == 0) {
            jobs.stream().collect(Collectors.groupingBy(Job::whose)).forEach((whose, theirs) -> {
                final ServerPlayer player = server.getPlayerList().getPlayer(whose);
                if (player != null) {
                    PacketDistributor.sendToPlayer(player, new WorkGoesOn(theirs.stream().map(Job::id).toList()));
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
        final boolean there = files.exists(asked.path()) || files.folderExists(asked.path())
                || listed(files, asked.path());
        return new WorkDone(asked.id(), answer.ok(), answer.ok() ? WalletSecrets.hidden(answer.content())
                : there ? answer.message().english() : IHands.NO_FILE);
    }

    /* Whether its folder shows it: a file of the system's own is there, though it holds no words anybody can read. */
    private static boolean listed(final IComputerFiles files, final String path) {
        final int slash = path.lastIndexOf('/');
        return slash >= 0 && files.list(path.substring(0, Math.max(slash, path.indexOf(':') + 2))).stream()
                .anyMatch(entry -> !entry.folder() && entry.name().equalsIgnoreCase(path.substring(slash + 1)));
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
}
