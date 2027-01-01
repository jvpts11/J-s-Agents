/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.agents.net.WorkDone;
import java.util.UUID;
import java.util.function.Consumer;

/** Something asked of a computer that goes on for more than a tick. */
abstract sealed class Job permits SearchJob, CommandJob, WatchJob {

    private final UUID whose;
    private final int id;
    private final Consumer<WorkDone> to;

    /**
     * @param whose the player, or the agent at work on its own, that asked for it
     * @param id    the number they gave it
     * @param to    told what came of it, once
     */
    Job(final UUID whose, final int id, final Consumer<WorkDone> to) {
        this.whose = whose;
        this.id = id;
        this.to = to;
    }

    /**
     * Goes on; true once it is over and has said what came of it.
     *
     * @param running whether the world's own time goes by, which an operator can stop; a command then waits with it
     */
    abstract boolean step(boolean running);

    /** Lets go of what it is at, whoever asked for it told nothing by it. */
    abstract void stop();

    final UUID whose() {
        return whose;
    }

    final int id() {
        return id;
    }

    final void done(final boolean ok, final String text) {
        to.accept(new WorkDone(id, ok, text));
    }
}
