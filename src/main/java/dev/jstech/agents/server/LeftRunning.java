/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.computers.host.IHostAddress;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The commands the agents left running in the background, each at a window of the prompt of its own. One goes on until
 * it is over, it is stopped, or whoever left it is gone, and is known by the number the command was asked for under.
 */
final class LeftRunning {

    private final List<Left> all = new ArrayList<>();

    /** How many one player, or one agent at work, has going at once. */
    static final int MOST = 4;
    /* How many that are over are kept for whoever left them to look at. */
    private static final int MOST_OVER = 8;

    /** One of them: whose, on which computer, and since when, in ticks of its own. */
    static final class Left {

        private final UUID whose;
        private final int id;
        private final IHostAddress on;
        private final TypedRun run;
        private int ticks;
        private boolean over;

        private Left(final UUID whose, final int id, final IHostAddress on, final TypedRun run, final int ticks) {
            this.whose = whose;
            this.id = id;
            this.on = on;
            this.run = run;
            this.ticks = ticks;
        }

        int id() {
            return id;
        }

        TypedRun run() {
            return run;
        }

        /** Whether what it started is over. */
        boolean isOver() {
            return over;
        }

        /** For how long it has been going, or went. */
        int ticks() {
            return ticks;
        }
    }

    /** Whether there is room for one more of theirs. */
    boolean takes(final UUID whose) {
        return all.stream().filter(each -> each.whose.equals(whose) && !each.over).count() < MOST;
    }

    /** Leaves that running, {@code ticks} after it began. */
    void leave(final UUID whose, final int id, final IHostAddress on, final TypedRun run, final int ticks) {
        all.add(new Left(whose, id, on, run, ticks));
    }

    /** The one they left under that number. */
    Optional<Left> find(final UUID whose, final int id) {
        return all.stream().filter(each -> each.whose.equals(whose) && each.id == id).findFirst();
    }

    /** The first window of that computer's prompt from {@code first} on where nothing was left running. */
    int free(final IHostAddress on, final int first) {
        int window = first;
        while (isTaken(on, window)) {
            window++;
        }
        return window;
    }

    /** One that is over and was looked at since is let go. */
    void forget(final Left which) {
        all.remove(which);
    }

    void tick() {
        for (final Left each : List.copyOf(all)) {
            if (!each.over) {
                each.ticks++;
                each.over = !each.run.goesOn();
            }
        }
        for (final Left each : List.copyOf(all)) {
            // Those nobody looks at any more make room for the ones that ended since.
            if (each.over && all.stream().filter(other -> other.over && other.whose.equals(each.whose)).count()
                    > MOST_OVER) {
                all.remove(each);
            }
        }
    }

    /** Stops all of theirs: they left. */
    void stop(final UUID whose) {
        stop(each -> each.whose.equals(whose));
    }

    /** Stops those of theirs, by their numbers. */
    void stop(final UUID whose, final Collection<Integer> ids) {
        stop(each -> each.whose.equals(whose) && ids.contains(each.id));
    }

    private void stop(final Predicate<Left> which) {
        all.stream().filter(which).forEach(each -> each.run.stop());
        all.removeIf(which);
    }

    private boolean isTaken(final IHostAddress on, final int window) {
        return all.stream().anyMatch(each -> !each.over && each.on.equals(on) && each.run.window() == window);
    }
}
