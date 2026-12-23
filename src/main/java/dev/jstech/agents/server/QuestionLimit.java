/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntSupplier;

/**
 * How many questions each player asks with the server's keys: so many in any hour. One question may take an agent many
 * steps, each asked of the provider, so a question counts once and its steps are held to a number of their own.
 */
public final class QuestionLimit {

    private final IntSupplier anHour;
    private final Map<UUID, Player> players = new HashMap<>();

    /** How many steps count as one question, the agent's helpers' among them. */
    public static final int STEPS = 60;
    private static final long HOUR = 3_600_000L;
    /* The questions whose steps are still counted; an older one that goes on counts as a new one. */
    private static final int OPEN = 4;

    /** @param anHour how many questions an hour, asked for each time so that a change of it counts at once */
    public QuestionLimit(final IntSupplier anHour) {
        this.anHour = anHour;
    }

    /** Whether that player may ask this now, at {@code now} in milliseconds; when so, it is counted. */
    public boolean take(final UUID player, final UUID question, final long now) {
        final Player asks = players.computeIfAbsent(player, any -> new Player());
        final Integer steps = asks.open.get(question);
        if (steps != null && steps < STEPS) {
            asks.open.put(question, steps + 1);
            return true;
        }
        // An answer longer than that goes on, as another question of theirs.
        if (left(player, now) <= 0) {
            return false;
        }
        asks.asked.addLast(now);
        asks.open.put(question, 1);
        if (asks.open.size() > OPEN) {
            asks.open.remove(asks.open.keySet().iterator().next());
        }
        return true;
    }

    /** How many questions more that player may ask within the hour. */
    public int left(final UUID player, final long now) {
        final Player asks = players.get(player);
        if (asks == null) {
            return anHour.getAsInt();
        }
        while (!asks.asked.isEmpty() && now - asks.asked.peekFirst() >= HOUR) {
            asks.asked.removeFirst();
        }
        return Math.max(0, anHour.getAsInt() - asks.asked.size());
    }

    /** What one player asked. */
    private static final class Player {

        private final Deque<Long> asked = new ArrayDeque<>();
        private final Map<UUID, Integer> open = new LinkedHashMap<>();
    }
}
