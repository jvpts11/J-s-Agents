/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class WrapSpeedTest {

    /* A model that repeats itself writes one paragraph of tens of thousands of letters, laid out as it grows. */
    @Test
    void lines_ofALongParagraphMeasuresLittleMoreThanItsLetters() {
        final String text = "the ".repeat(15_000);
        final AtomicLong measured = new AtomicLong();
        final int lines = Wrap.lines(text, 80, some -> {
            measured.addAndGet(some.length());
            return some.length();
        }).size();
        assertEquals(750, lines, 5);
        assertTrue(measured.get() < 40L * text.length(), "measured " + measured.get() + " letters");
    }
}
