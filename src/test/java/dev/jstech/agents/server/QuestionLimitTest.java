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

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class QuestionLimitTest {

    private static final long HOUR = 3_600_000L;
    private static final UUID ONE = new UUID(0L, 1L);
    private static final UUID OTHER = new UUID(0L, 2L);

    private final AtomicInteger anHour = new AtomicInteger(3);
    private final QuestionLimit limit = new QuestionLimit(anHour::get);

    @Test
    void take_countsQuestionsAndNotTheirSteps() {
        final UUID question = UUID.randomUUID();
        for (int step = 0; step < QuestionLimit.STEPS; step++) {
            assertTrue(limit.take(ONE, question, step));
        }

        assertEquals(2, limit.left(ONE, 100L));
        assertTrue(limit.take(ONE, question, 100L), "an answer that goes on past them goes on");
        assertEquals(1, limit.left(ONE, 100L), "as another question of theirs");
        assertTrue(limit.take(ONE, question, 100L));
        assertEquals(1, limit.left(ONE, 100L));
    }

    @Test
    void take_refusesPastTheHoursQuestionsUntilOneIsAnHourOld() {
        for (int i = 0; i < 3; i++) {
            assertTrue(limit.take(ONE, UUID.randomUUID(), i * 1_000L));
        }

        assertFalse(limit.take(ONE, UUID.randomUUID(), 5_000L));
        assertTrue(limit.take(OTHER, UUID.randomUUID(), 5_000L), "each player has their own");
        assertFalse(limit.take(ONE, UUID.randomUUID(), HOUR - 1L));
        assertTrue(limit.take(ONE, UUID.randomUUID(), HOUR));
        assertFalse(limit.take(ONE, UUID.randomUUID(), HOUR + 1L));
    }

    @Test
    void left_followsAChangeOfTheSettingAtOnce() {
        limit.take(ONE, UUID.randomUUID(), 0L);
        assertEquals(2, limit.left(ONE, 0L));

        anHour.set(10);
        assertEquals(9, limit.left(ONE, 0L));
        anHour.set(0);
        assertEquals(0, limit.left(ONE, 0L));
        assertFalse(limit.take(ONE, UUID.randomUUID(), 0L));
    }
}
