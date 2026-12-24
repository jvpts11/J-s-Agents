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
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import org.jetbrains.annotations.Nullable;

/**
 * Something the player is asked about before an agent does it. A yes is only one once the whole of the question has
 * stood before them for a moment with no key pressed: what they were typing when it came up, or a second click on the
 * question before it, says nothing of it.
 */
public final class Wanted {

    private final Act act;
    @Nullable
    private final Diff diff;
    private final String helper;
    private final List<String> after;
    private final BiConsumer<Reply, String> then;
    private boolean answered;
    /* When the whole of it was first seen, and when a key or a click last came too soon; NEVER for not yet. */
    private long seenAt = NEVER;
    private long stirredAt = NEVER;

    private static final long NEVER = Long.MIN_VALUE;
    /** How long it stands before a yes counts, in nanoseconds. */
    public static final long MOMENT = TimeUnit.MILLISECONDS.toNanos(500L);

    /** What the player says to it. For a plan, {@link #FOR_GOOD} lets the agent edit the files without asking. */
    public enum Reply {
        YES, FOR_GOOD, NO
    }

    Wanted(final Act act, @Nullable final Diff diff, final String helper, final List<String> after,
           final BiConsumer<Reply, String> then) {
        this.act = act;
        this.diff = diff;
        this.helper = helper;
        this.after = List.copyOf(after);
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

    /** What the agent read that others wrote since the player last spoke, the newest first. */
    public List<String> after() {
        return after;
    }

    /** The whole of it is on the screen now; said each time it is drawn so. */
    public void seen(final long now) {
        if (seenAt == NEVER) {
            seenAt = now;
        }
    }

    /** A key was pressed, or a button, that was not yet for this: the wait begins again. */
    public void stirred(final long now) {
        if (!ready(now)) {
            stirredAt = now;
        }
    }

    /** Whether a yes to it counts by now. */
    public boolean ready(final long now) {
        return seenAt != NEVER && now - Math.max(seenAt, stirredAt) >= MOMENT;
    }

    /**
     * The player's answer, heard once. A no counts at any time; a yes, once it is {@link #ready}.
     *
     * @param words what they say to do instead, when they say no
     */
    public void answer(final Reply reply, final String words, final long now) {
        if (answered) {
            return;
        }
        if (reply != Reply.NO && !ready(now)) {
            stirred(now);
            return;
        }
        answered = true;
        then.accept(reply, words);
    }
}
