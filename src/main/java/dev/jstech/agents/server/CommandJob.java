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
import dev.jstech.computers.api.machine.IPrompt;
import dev.jstech.computers.host.IHostAddress;
import dev.jstech.computers.program.cli.CliLine;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import org.jetbrains.annotations.Nullable;

/**
 * A line typed at the computer's prompt, waited for until what it started is over. One asked for in the background is
 * waited for a moment only, and one that takes longer than anybody waits goes there by itself: what it did so far is
 * not lost with it.
 */
final class CommandJob extends Job {

    private final BooleanSupplier up;
    private final IntFunction<IPrompt> prompts;
    private final LeftRunning left;
    private final IHostAddress on;
    private final String folder;
    private final String line;
    private final List<String> input;
    private final boolean apart;
    @Nullable
    private TypedRun run;
    private int waited;
    private int quiet;
    private int blocked;
    private List<CliLine> before = List.of();

    /*
     * A program with a window gives the prompt back as its window opens, and goes on under a number of its own, which an
     * agent took for that of its command.
     */
    private static final String OVER_ALREADY = "(this command is over, so there is no run to check; a program whose"
            + " window it opened goes on by itself: sigma ps lists it, and sigma stop with its number ends it)";
    private static final String GONE = "The player left the computer before the prompt was free, so it was not typed.";
    /* A minute of nothing printed, after which nobody waits for a command; one that goes on printing has ten. */
    private static final int LONGEST_QUIET = 1_200;
    private static final int LONGEST_COMMAND = 12_000;
    /* How long one asked for in the background is waited for first: most that go wrong do so at once. */
    private static final int A_MOMENT = 30;
    private static final int LONGEST_WAIT = 1_200;
    private static final int TICKS = 20;

    /**
     * @param prompts the computer's prompt in each of its windows, asked for as something is typed; null when it may
     *                not be typed at now
     * @param left    where one that goes on in the background goes
     * @param on      the computer
     */
    CommandJob(final UUID whose, final DoWork asked, final IHostAddress on, final BooleanSupplier up,
               final IntFunction<IPrompt> prompts, final LeftRunning left, final Consumer<WorkDone> to) {
        super(whose, asked.id(), to);
        this.on = on;
        this.up = up;
        this.prompts = prompts;
        this.left = left;
        this.folder = asked.path();
        this.line = asked.text().replace('\n', ' ').strip();
        this.input = asked.before().map(lines -> lines.lines().toList()).orElse(List.of());
        this.apart = asked.known() == DoWork.Kind.START;
    }

    @Override
    boolean step(final boolean running) {
        if (run == null && types(running)) {
            return true;
        }
        if (run == null) {
            return false;
        }
        if (!run.goesOn()) {
            done(run.well(), run.tell() + run.note() + (apart && run.well() ? OVER_ALREADY : ""));
            return true;
        }
        return running && (apart ? ++waited > A_MOMENT && leaves("") : late());
    }

    @Override
    void stop() {
        if (run != null) {
            run.stop();
        }
    }

    /* Types it once the prompt is free; true once it never will be, and that is said. */
    private boolean types(final boolean running) {
        if (!up.getAsBoolean()) {
            done(false, "This computer is off.");
            return true;
        }
        if (apart && !left.takes(whose())) {
            done(false, LeftRunning.MOST + " in the background at once is the most. Wait for one of them, or stop it.");
            return true;
        }
        // The first window is the one its lines are typed at one after the other, so those left running stand elsewhere.
        final int window = left.free(on, apart ? 1 : 0);
        final IPrompt at = prompts.apply(window);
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
            done(false, WorkDesk.NO_FOLDER);
            return true;
        }
        run = new TypedRun(prompts, window, at.run(line), input);
        return false;
    }

    /* Whether nobody waits for it any longer: it goes on in the background, or is stopped where there is no room. */
    private boolean late() {
        final List<CliLine> now = run.printed();
        quiet = now.equals(before) ? quiet + 1 : 0;
        before = now;
        if (++waited <= LONGEST_COMMAND && quiet <= LONGEST_QUIET) {
            return false;
        }
        final String why = quiet > LONGEST_QUIET ? "it printed nothing for a minute"
                : "it was still running after ten minutes";
        if (left.takes(whose())) {
            return leaves(why);
        }
        run.stop("(" + why + ", and " + LeftRunning.MOST + " others are in the background already, so it was stopped)");
        done(false, run.tell() + run.note());
        return true;
    }

    private boolean leaves(final String why) {
        left.leave(whose(), id(), on, run, waited);
        done(true, run.tell() + "(" + (why.isEmpty() ? "" : why + ", so ") + "it goes on in the background as run "
                + id() + ". check_command looks at it, waits for it or stops it.)");
        run = null;
        return true;
    }

    /** So many ticks as somebody would say them. */
    static String lasted(final int ticks) {
        final int seconds = ticks / TICKS;
        return seconds < 60 ? seconds + " s" : seconds / 60 + " min " + seconds % 60 + " s";
    }
}
