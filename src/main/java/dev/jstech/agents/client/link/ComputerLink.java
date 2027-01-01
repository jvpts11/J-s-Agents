/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.net.AskStanding;
import dev.jstech.agents.net.At;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.StopWork;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.computers.api.client.Desktops;
import dev.jstech.computers.host.IHostAddress;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

/** One computer an agent is open on, from the player's side: how it stands, and the work done on it. */
public final class ComputerLink {

    private final IHostAddress host;
    private final Map<Integer, Waiting> waiting = new HashMap<>();
    /* What waits for it to answer the first time, each with when it waits no more. */
    private final Map<Runnable, Integer> toKnow = new LinkedHashMap<>();
    @Nullable
    private Standing standing;
    private int askedAt = -ASK_EVERY;

    /* One count for every computer, so that an answer finds the one that asked. */
    private static int ids;

    private static final String NO_ANSWER = "The computer did not answer.";
    private static final String NOT_KNOWN = "The computer did not answer, so nobody knows whether that was done. Look"
            + " before you do it again.";
    private static final int ASK_EVERY = 40;
    /*
     * A message about a computer whose screen the player closed is never answered. The server says every few seconds
     * what is still under way, and what it says goes on, waits on.
     */
    private static final int LONGEST = 200;
    /* A server that says nothing at all stands still, and may do it yet; past this the player is told all the same. */
    private static final int LONGEST_SILENCE = 2_400;
    private static final int LONGEST_COMMAND = 2_600;
    /* A little over what the server waits for another agent's answer. */
    private static final int LONGEST_LETTER = 7_600;

    /** Something asked for, how long it may go without a word of it, and for how long it has. */
    private static final class Waiting {

        private final Consumer<WorkDone> then;
        private final boolean changes;
        private final int longest;
        private int waited;
        private int silent;

        Waiting(final Consumer<WorkDone> then, final boolean changes, final int longest) {
            this.then = then;
            this.changes = changes;
            this.longest = longest;
        }

        boolean late(final boolean hears) {
            if (hears) {
                waited++;
            } else {
                silent++;
            }
            return waited >= longest || silent >= LONGEST_SILENCE;
        }
    }

    ComputerLink(final IHostAddress host) {
        this.host = host;
    }

    public IHostAddress host() {
        return host;
    }

    /** Which computer it is: the one it said it was, whichever one its rack's screen is turned to since. */
    At at() {
        return standing == null ? new At(host, Optional.empty()) : standing.at();
    }

    /**
     * Asks how it stands, now and again, for as long as something calls this. A window seen on a monitor in the world
     * asks nothing: the computer answers only whoever is at its screen.
     */
    public void watch() {
        if (Links.now() - askedAt >= ASK_EVERY && !Desktops.seenFromAfar()) {
            askedAt = Links.now();
            Links.send(new AskStanding(host));
        }
    }

    /** How it stood when it was last asked; empty until it has answered once. */
    public Optional<Standing> standing() {
        return Optional.ofNullable(standing);
    }

    /** Runs {@code then} once it is known how it stands: at once when it is, or when it is given up on. */
    public void known(final Runnable then) {
        if (standing != null) {
            then.run();
        } else {
            watch();
            toKnow.put(then, Links.now() + LONGEST);
        }
    }

    /** Where that model is loaded with the most room, or empty when no machine of the network has it. */
    public Optional<Standing.Served> serving(final AgentModel model) {
        Standing.Served best = null;
        for (final Standing.Served each : standing == null ? List.<Standing.Served>of() : standing.served()) {
            if (each.model().equals(model.id()) && (best == null || each.room() > best.room())) {
                best = each;
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * Has something done there, and {@code then} told what came of it, once.
     *
     * @return the number it goes by, for {@link #stopWork} to stop it
     */
    public int work(final DoWork.Kind kind, final String path, final String text, @Nullable final String before,
                    final Consumer<WorkDone> then) {
        final int id = ++ids;
        final DoWork work = new DoWork(at(), id, DoWork.number(kind), path, text, Optional.ofNullable(before));
        if (!work.fits()) {
            then.accept(new WorkDone(id, false, "That is more than a file of this computer holds."));
            return id;
        }
        waiting.put(id, new Waiting(then, kind.changes(), switch (kind) {
            case RUN, SEARCH, START, CHECK -> LONGEST_COMMAND;
            case LETTER -> LONGEST_LETTER;
            default -> LONGEST;
        }));
        if (!Links.send(work)) {
            done(new WorkDone(id, false, NO_ANSWER));
        }
        return id;
    }

    /** Whether that is no answer of the computer's: it never came, and nothing is known of what was asked. */
    public static boolean unanswered(final WorkDone done) {
        return !done.ok() && (done.text().equals(NO_ANSWER) || done.text().equals(NOT_KNOWN));
    }

    /** Stops those of what is under way there. */
    public void stopWork(final Collection<Integer> which) {
        final List<Integer> under = which.stream().filter(waiting::containsKey).limit(StopWork.MOST).toList();
        if (!under.isEmpty()) {
            Links.send(new StopWork(under));
        }
    }

    /** Stops those of the commands run there that go on in the background, by their numbers; one that is over is none. */
    public void stopRuns(final Collection<Integer> which) {
        final List<Integer> all = List.copyOf(which);
        for (int from = 0; from < all.size(); from += StopWork.MOST) {
            Links.send(new StopWork(all.subList(from, Math.min(all.size(), from + StopWork.MOST))));
        }
    }

    void stands(final Standing fresh) {
        standing = fresh;
        tellKnown(Integer.MAX_VALUE);
    }

    void done(final WorkDone done) {
        final Waiting asked = waiting.remove(done.id());
        if (asked != null) {
            asked.then.accept(done);
        }
    }

    /* The server has those under way still. */
    void goesOn(final Collection<Integer> which) {
        which.forEach(id -> {
            final Waiting asked = waiting.get(id);
            if (asked != null) {
                asked.waited = 0;
                asked.silent = 0;
            }
        });
    }

    void tick(final int now) {
        tellKnown(now);
        if (waiting.isEmpty()) {
            return;
        }
        final boolean hears = Links.hears();
        final Map<Integer, Waiting> late = new LinkedHashMap<>();
        waiting.forEach((id, asked) -> {
            if (asked.late(hears)) {
                late.put(id, asked);
            }
        });
        late.forEach((id, asked) -> done(new WorkDone(id, false, asked.changes ? NOT_KNOWN : NO_ANSWER)));
    }

    private void tellKnown(final int now) {
        final List<Runnable> due = toKnow.entrySet().stream().filter(each -> now >= each.getValue())
                .map(Map.Entry::getKey).toList();
        due.forEach(toKnow::remove);
        due.forEach(Runnable::run);
    }
}
