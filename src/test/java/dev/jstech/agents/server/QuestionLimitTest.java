/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class QuestionLimitTest {

    private static final long HOUR = 3_600_000L;
    private static final UUID ONE = new UUID(0L, 1L);
    private static final UUID OTHER = new UUID(0L, 2L);

    private final AtomicInteger anHour = new AtomicInteger(3);
    private final AtomicLong tokens = new AtomicLong();
    private final AtomicLong allTokens = new AtomicLong();
    private final AtomicLong now = new AtomicLong();
    private final QuestionLimit limit = new QuestionLimit(anHour::get, tokens::get, allTokens::get, now::get);

    @Test
    void take_countsQuestionsAndNotTheirSteps() {
        final UUID question = UUID.randomUUID();
        for (int step = 0; step < QuestionLimit.STEPS; step++) {
            assertTrue(take(ONE, question, step));
        }

        assertEquals(2, limit.left(ONE));
        assertTrue(take(ONE, question, 100L), "an answer that goes on past them goes on");
        assertEquals(1, limit.left(ONE), "as another question of theirs");
        assertTrue(take(ONE, question, 100L));
        assertEquals(1, limit.left(ONE));
    }

    @Test
    void take_refusesPastTheHoursQuestionsUntilOneIsAnHourOld() {
        for (int i = 0; i < 3; i++) {
            assertTrue(take(ONE, UUID.randomUUID(), i * 1_000L));
        }

        assertFalse(take(ONE, UUID.randomUUID(), 5_000L));
        assertTrue(take(OTHER, UUID.randomUUID(), 5_000L), "each player has their own");
        assertFalse(take(ONE, UUID.randomUUID(), HOUR - 1L));
        assertTrue(take(ONE, UUID.randomUUID(), HOUR));
        assertFalse(take(ONE, UUID.randomUUID(), HOUR + 1L));
    }

    @Test
    void take_countsWhatEachQuestionTook() {
        anHour.set(100);
        tokens.set(1_000L);
        assertTrue(limit.take(ONE, UUID.randomUUID(), 900L));
        assertTrue(limit.take(ONE, UUID.randomUUID(), 900L), "until the hour's are reached");
        assertFalse(limit.take(ONE, UUID.randomUUID(), 1L));
        assertTrue(limit.take(OTHER, UUID.randomUUID(), 1L));
        // It guessed far too much: what the provider counted is what counts.
        limit.took(ONE, 900L, 10L);
        assertTrue(limit.take(ONE, UUID.randomUUID(), 1L));
        allTokens.set(100L);
        assertFalse(limit.take(OTHER, UUID.randomUUID(), 1L), "and all the players' together");
        now.set(HOUR);
        assertTrue(limit.take(OTHER, UUID.randomUUID(), 1L));
    }

    @Test
    void take_keepsTheQuestionsOfManyAgentsApart() {
        anHour.set(30);
        final List<UUID> open = Stream.generate(UUID::randomUUID).limit(24L).toList();
        for (int step = 0; step < 20; step++) {
            open.forEach(each -> assertTrue(limit.take(ONE, each, 0L)));
        }
        assertEquals(6, limit.left(ONE), "however their steps come among one another");
    }

    private boolean take(final UUID player, final UUID question, final long at) {
        now.set(at);
        return limit.take(player, question, 0L);
    }

    @Test
    void left_followsAChangeOfTheSettingAtOnce() {
        take(ONE, UUID.randomUUID(), 0L);
        assertEquals(2, limit.left(ONE));

        anHour.set(10);
        assertEquals(9, limit.left(ONE));
        anHour.set(0);
        assertEquals(0, limit.left(ONE));
        assertFalse(take(ONE, UUID.randomUUID(), 0L));
    }
}
