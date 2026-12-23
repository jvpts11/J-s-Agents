/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class DiffTest {

    @Test
    void of_showsALineAddedWithTheOnesAroundIt() {
        final Diff diff = Diff.of("one\ntwo\nthree\nfour\n", "one\ntwo\nnew\nthree\nfour\n", 1);

        assertEquals("=2 two|+3 new|=4 three", shown(diff));
        assertEquals(1, diff.added());
        assertEquals(0, diff.removed());
    }

    @Test
    void of_showsWhatAFileNotThereWillHold() {
        final Diff diff = Diff.of("", "a\nb\n", 2);

        assertEquals("+1 a|+2 b", shown(diff));
        assertEquals(2, diff.added());
    }

    @Test
    void of_partsTwoPlacesFarApart() {
        final String before = IntStream.rangeClosed(1, 20).mapToObj(String::valueOf).collect(Collectors.joining("\n"));

        final Diff diff = Diff.of(before, before.replace("\n3\n", "\nthree\n").replace("\n18\n", "\n"), 1);

        assertEquals("=2 2|-3 3|+3 three|=4 4|...|=17 17|-18 18|=18 19", shown(diff));
        assertEquals(1, diff.added());
        assertEquals(2, diff.removed());
    }

    @Test
    void of_isEmptyForNoChange() {
        assertTrue(Diff.of("a\nb", "a\r\nb\n", 3).lines().isEmpty());
    }

    private static String shown(final Diff diff) {
        return diff.lines().stream().map(line -> switch (line.kind()) {
            case SAME -> "=" + line.number() + " " + line.text();
            case ADDED -> "+" + line.number() + " " + line.text();
            case REMOVED -> "-" + line.number() + " " + line.text();
            case GAP -> "...";
        }).collect(Collectors.joining("|"));
    }
}
