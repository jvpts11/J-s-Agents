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
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

/**
 * How much each player asks with the server's keys: so many questions in any hour, and so many tokens, the players'
 * own and everybody's together. One question may take an agent many steps, each asked of the provider, so a question
 * counts once and its steps are held to a number of their own; which question a step belongs to is what the player's
 * game says, and the tokens are what bound one that says it wrong.
 */
public final class QuestionLimit {

    private final IntSupplier anHour;
    private final LongSupplier tokens;
    private final LongSupplier allTokens;
    private final LongSupplier clock;
    private final Map<UUID, Player> players = new HashMap<>();
    private final Taken everybody = new Taken();

    /** How many steps count as one question, the agent's helpers' among them. */
    public static final int STEPS = 60;
    private static final long HOUR = 3_600_000L;
    /*
     * The questions whose steps are still counted, the one longest without a step going first: more than the agents a
     * player may have at work and the windows they may have open.
     */
    private static final int OPEN = 64;

    /**
     * @param anHour    how many questions an hour, asked for each time so that a change of it counts at once
     * @param tokens    how many tokens an hour one player's questions take, 0 for any
     * @param allTokens the same for everybody's together
     * @param clock     the time in milliseconds, of one clock that never goes back
     */
    public QuestionLimit(final IntSupplier anHour, final LongSupplier tokens, final LongSupplier allTokens,
                         final LongSupplier clock) {
        this.anHour = anHour;
        this.tokens = tokens;
        this.allTokens = allTokens;
        this.clock = clock;
    }

    /** What was asked by one player within the hour. */
    public record Usage(int questions, long tokens) {
    }

    /**
     * Whether that player may ask this now; when so, it is counted.
     *
     * @param guess about how many tokens it takes, counted until {@link #took} says how many it did
     */
    public boolean take(final UUID player, final UUID question, final long guess) {
        final long now = clock.getAsLong();
        final Player asks = players.computeIfAbsent(player, any -> new Player());
        if (over(asks.tokens, tokens.getAsLong(), now) || over(everybody, allTokens.getAsLong(), now)) {
            return false;
        }
        final Integer steps = asks.open.get(question);
        if (steps != null && steps < STEPS) {
            asks.open.put(question, steps + 1);
        } else if (left(player) <= 0) {
            // An answer longer than that goes on only as another question of theirs.
            return false;
        } else {
            asks.asked.addLast(now);
            asks.open.put(question, 1);
            if (asks.open.size() > OPEN) {
                final Iterator<UUID> oldest = asks.open.keySet().iterator();
                oldest.next();
                oldest.remove();
            }
        }
        asks.tokens.add(now, guess);
        everybody.add(now, guess);
        return true;
    }

    /** One of that player's took {@code tokens}, which were counted as {@code guess}. */
    public void took(final UUID player, final long guess, final long tokens) {
        final Player asks = players.get(player);
        if (asks != null && tokens > 0L) {
            asks.tokens.add(clock.getAsLong(), tokens - guess);
            everybody.add(clock.getAsLong(), tokens - guess);
        }
    }

    /** How many questions more that player may ask within the hour. */
    public int left(final UUID player) {
        final Player asks = players.get(player);
        if (asks == null) {
            return anHour.getAsInt();
        }
        while (!asks.asked.isEmpty() && clock.getAsLong() - asks.asked.peekFirst() >= HOUR) {
            asks.asked.removeFirst();
        }
        return Math.max(0, anHour.getAsInt() - asks.asked.size());
    }

    /** What each player asked within the hour, for whoever runs the server. */
    public Map<UUID, Usage> usage() {
        final Map<UUID, Usage> out = new LinkedHashMap<>();
        final long now = clock.getAsLong();
        players.forEach((player, asks) -> {
            left(player);
            if (!asks.asked.isEmpty()) {
                out.put(player, new Usage(asks.asked.size(), asks.tokens.sum(now)));
            }
        });
        return out;
    }

    private static boolean over(final Taken taken, final long most, final long now) {
        return most > 0L && taken.sum(now) >= most;
    }

    /** What one player asked. */
    private static final class Player {

        private final Deque<Long> asked = new ArrayDeque<>();
        /* By the last step of each, so that the first of them is the one longest without any. */
        private final Map<UUID, Integer> open = new LinkedHashMap<>(16, 0.75f, true);
        private final Taken tokens = new Taken();
    }

    /** Tokens by when they were taken. */
    private static final class Taken {

        private final Deque<long[]> all = new ArrayDeque<>();
        private long sum;

        void add(final long at, final long many) {
            all.addLast(new long[]{at, many});
            sum += many;
        }

        long sum(final long now) {
            while (!all.isEmpty() && now - all.peekFirst()[0] >= HOUR) {
                sum -= all.removeFirst()[1];
            }
            return sum;
        }
    }
}
