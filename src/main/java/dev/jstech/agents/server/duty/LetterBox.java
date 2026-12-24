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

    private final Map<UUID, Deque<Waiting>> waiting = new HashMap<>();
    private final Map<UUID, Answer> answers = new HashMap<>();

    /* More than this and whoever writes is told to come back later. */
    private static final int MOST = 8;
    /* How long an answer is kept for whoever asked, in ticks: past what anybody waits. */
    private static final int KEPT = 12_000;
    private static final String LATE = "It did not come to it in time.";

    /** What came of a letter; no words while it is still being thought about. */
    record Answer(boolean ok, @Nullable String words, long at) {
    }

    private record Waiting(Letter letter, long since) {
    }

    /** Puts a letter in the box of {@code duty}; false when it is full. */
    boolean put(final UUID duty, final Letter letter, final long now) {
        final Deque<Waiting> box = waiting.computeIfAbsent(duty, any -> new ArrayDeque<>());
        dropLate(box, now);
        if (box.size() >= MOST) {
            return false;
        }
        box.addLast(new Waiting(letter, now));
        answers.put(letter.id(), new Answer(true, null, now));
        return true;
    }

    /** Whether there is a letter for it that somebody still waits for the answer of. */
    boolean any(final UUID duty, final long now) {
        final Deque<Waiting> box = waiting.get(duty);
        if (box != null) {
            dropLate(box, now);
        }
        return box != null && !box.isEmpty();
    }

    /** The oldest letter for it, taken out. */
    Letter take(final UUID duty) {
        return waiting.get(duty).removeFirst().letter();
    }

    void answer(final UUID letter, final boolean ok, final String words, final long now) {
        answers.put(letter, new Answer(ok, words, now));
    }

    /** What came of that letter, or empty when there was none or its answer is no longer kept. */
    Optional<Answer> answer(final UUID letter) {
        return Optional.ofNullable(answers.get(letter));
    }

    /** Lets the box of an agent go; whoever waits for it is told why. */
    void close(final UUID duty, final String why, final long now) {
        final Deque<Waiting> box = waiting.remove(duty);
        if (box != null) {
            box.forEach(each -> answer(each.letter().id(), false, why, now));
        }
    }

    void sweep(final long now) {
        waiting.values().forEach(box -> dropLate(box, now));
        waiting.values().removeIf(Deque::isEmpty);
        answers.values().removeIf(each -> now - each.at() > KEPT);
    }

    /* Whoever wrote one this old was told that no answer came, and may have written again: it is not acted on twice. */
    private void dropLate(final Deque<Waiting> box, final long now) {
        while (!box.isEmpty() && now - box.peekFirst().since() > Mail.LONGEST) {
            answer(box.removeFirst().letter().id(), false, LATE, now);
        }
    }
}
