/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/** The letters that wait for the deployed agents, and the answers that wait to be asked for. */
final class LetterBox {

    private final Map<UUID, Deque<Letter>> waiting = new HashMap<>();
    private final Map<UUID, Answer> answers = new HashMap<>();

    /* More than this and whoever writes is told to come back later. */
    private static final int MOST = 8;
    /* How long an answer is kept for whoever asked, in ticks: past what anybody waits. */
    private static final int KEPT = 12_000;

    /** What came of a letter; no words while it is still being thought about. */
    record Answer(boolean ok, @Nullable String words, long at) {
    }

    /** Puts a letter in the box of {@code duty}; false when it is full. */
    boolean put(final UUID duty, final Letter letter, final long now) {
        final Deque<Letter> box = waiting.computeIfAbsent(duty, any -> new ArrayDeque<>());
        if (box.size() >= MOST) {
            return false;
        }
        box.addLast(letter);
        answers.put(letter.id(), new Answer(true, null, now));
        return true;
    }

    /** Whether there is a letter for it. */
    boolean any(final UUID duty) {
        final Deque<Letter> box = waiting.get(duty);
        return box != null && !box.isEmpty();
    }

    /** The oldest letter for it, taken out. */
    Letter take(final UUID duty) {
        return waiting.get(duty).removeFirst();
    }

    void answer(final UUID letter, final boolean ok, final String words, final long now) {
        answers.put(letter, new Answer(ok, words, now));
    }

    /** What came of that letter, or empty when there was none or its answer is no longer kept. */
    Optional<Answer> answer(final UUID letter) {
        return Optional.ofNullable(answers.get(letter));
    }

    /** Lets the box of an agent go; whoever waits for it is told. */
    void close(final UUID duty, final long now) {
        final Deque<Letter> box = waiting.remove(duty);
        if (box != null) {
            box.forEach(each -> answer(each.id(), false, "It was taken off its work.", now));
        }
    }

    void sweep(final long now) {
        answers.values().removeIf(each -> now - each.at() > KEPT);
    }
}
