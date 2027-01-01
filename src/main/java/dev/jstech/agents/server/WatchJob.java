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
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/** Looks at a command left running in the background, once it is over or as long as was asked went by. */
final class WatchJob extends Job {

    private final LeftRunning left;
    private final int run;
    private final String until;
    private final int longest;
    private final boolean stops;
    private int waited;

    private static final int TICKS = 20;
    /* How often what it printed is gone through for the words waited for. */
    private static final int EVERY = 5;

    /** @param asked the number of the command as its path, the words waited for, and {@link DoWork#STOP} or seconds */
    WatchJob(final UUID whose, final DoWork asked, final LeftRunning left, final Consumer<WorkDone> to) {
        super(whose, asked.id(), to);
        this.left = left;
        this.run = number(asked.path());
        this.until = asked.text();
        final String how = asked.before().orElse("");
        this.stops = how.equals(DoWork.STOP);
        this.longest = number(how) * TICKS;
    }

    @Override
    boolean step(final boolean running) {
        final Optional<LeftRunning.Left> found = left.find(whose(), run);
        if (found.isEmpty()) {
            done(false, "Nothing is running in the background under the number " + run + ". A program with a window is"
                    + " no run of yours: sigma ps lists those that go on, and sigma stop with its number ends one.");
            return true;
        }
        final LeftRunning.Left which = found.get();
        if (stops) {
            which.run().stop();
        }
        final boolean over = stops || which.isOver();
        waited += running ? 1 : 0;
        final boolean said = !until.isEmpty() && waited % EVERY == 1 && which.run().says(until);
        if (!over && !said && waited < longest) {
            return false;
        }
        final String printed = which.run().tell();
        final String went = CommandJob.lasted(which.ticks());
        final String note = which.run().note();
        done(true, (printed.isEmpty() ? "(it printed nothing new)\n" : printed) + (over ? "(run " + run + " is over"
                + " after " + went + (note.isEmpty() ? which.run().well() ? ": it finished" : ": something went wrong"
                : ": " + note.substring(1, note.length() - 1)) + ")" : "(run " + run + " is still going, for " + went
                + " now" + (said ? ", and printed what you waited for" : "") + ")"));
        if (over) {
            left.forget(which);
        }
        return true;
    }

    @Override
    void stop() {
        // The command goes on: only the wait for it is over.
    }

    private static int number(final String words) {
        try {
            return Math.max(0, Integer.parseInt(words));
        } catch (final NumberFormatException none) {
            return 0;
        }
    }
}
