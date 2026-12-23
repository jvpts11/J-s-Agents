/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Diff;
import java.util.Optional;
import java.util.function.BiConsumer;
import org.jetbrains.annotations.Nullable;

/** Something the player is asked about before an agent does it. */
public final class Wanted {

    private final Act act;
    @Nullable
    private final Diff diff;
    private final String helper;
    private final BiConsumer<Reply, String> then;
    private boolean answered;

    /** What the player says to it. For a plan, {@link #FOR_GOOD} lets the agent edit the files without asking. */
    public enum Reply {
        YES, FOR_GOOD, NO
    }

    Wanted(final Act act, @Nullable final Diff diff, final String helper, final BiConsumer<Reply, String> then) {
        this.act = act;
        this.diff = diff;
        this.helper = helper;
        this.then = then;
    }

    public Act act() {
        return act;
    }

    /** What it would change in its file. */
    public Optional<Diff> diff() {
        return Optional.ofNullable(diff);
    }

    /** The helper that wants it, or empty when it is the agent itself. */
    public String helper() {
        return helper;
    }

    /** The player's answer, heard once; {@code words} say what to do instead, when they said no. */
    public void answer(final Reply reply, final String words) {
        if (!answered) {
            answered = true;
            then.accept(reply, words);
        }
    }
}
