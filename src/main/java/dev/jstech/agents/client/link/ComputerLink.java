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
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.StopWork;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.computers.host.IHostAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.neoforged.neoforge.network.PacketDistributor;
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
    private static final int ASK_EVERY = 40;
    /* A message about a computer whose screen the player closed is never answered. */
    private static final int LONGEST = 200;
    private static final int LONGEST_COMMAND = 2_600;
    /* A little over what the server waits for another agent's answer. */
    private static final int LONGEST_LETTER = 7_600;

    private record Waiting(Consumer<WorkDone> then, int until) {
    }

    ComputerLink(final IHostAddress host) {
        this.host = host;
    }

    public IHostAddress host() {
        return host;
    }

    /** Asks how it stands, now and again, for as long as something calls this. */
    public void watch() {
        if (Links.now() - askedAt >= ASK_EVERY) {
            askedAt = Links.now();
            PacketDistributor.sendToServer(new AskStanding(host));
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

    /** Has something done there, and {@code then} told what came of it, once. */
    public void work(final DoWork.Kind kind, final String path, final String text, @Nullable final String before,
                     final Consumer<WorkDone> then) {
        final int id = ++ids;
        final DoWork work = new DoWork(host, id, DoWork.number(kind), path, text, Optional.ofNullable(before));
        if (!work.fits()) {
            then.accept(new WorkDone(id, false, "That is more than a file of this computer holds."));
            return;
        }
        waiting.put(id, new Waiting(then, Links.now() + switch (kind) {
            case RUN, SEARCH -> LONGEST_COMMAND;
            case LETTER -> LONGEST_LETTER;
            default -> LONGEST;
        }));
        PacketDistributor.sendToServer(work);
    }

    /** Whether that is no answer of the computer's: it never came, and nothing is known of what was asked. */
    public static boolean unanswered(final WorkDone done) {
        return !done.ok() && done.text().equals(NO_ANSWER);
    }

    /** Stops what is under way there for this player's agents. */
    public void stopWork() {
        if (!waiting.isEmpty()) {
            PacketDistributor.sendToServer(new StopWork(host));
        }
    }

    void stands(final Standing fresh) {
        standing = fresh;
        tellKnown(Integer.MAX_VALUE);
    }

    void done(final WorkDone done) {
        final Waiting asked = waiting.remove(done.id());
        if (asked != null) {
            asked.then().accept(done);
        }
    }

    void tick(final int now) {
        tellKnown(now);
        if (waiting.isEmpty()) {
            return;
        }
        final List<Integer> late = new ArrayList<>();
        waiting.forEach((id, asked) -> {
            if (now >= asked.until()) {
                late.add(id);
            }
        });
        late.forEach(id -> done(new WorkDone(id, false, NO_ANSWER)));
    }

    private void tellKnown(final int now) {
        final List<Runnable> due = toKnow.entrySet().stream().filter(each -> now >= each.getValue())
                .map(Map.Entry::getKey).toList();
        due.forEach(toKnow::remove);
        due.forEach(Runnable::run);
    }
}
