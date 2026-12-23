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

import org.junit.jupiter.api.Test;

class LineEditorTest {

    private final LineEditor line = new LineEditor(12);

    @Test
    void write_putsWhatIsTypedWhereTheCaretIs() {
        line.write("helo");
        line.left(false);
        line.write("l");

        assertEquals("hello", line.text());
        assertEquals(4, line.caret());
    }

    @Test
    void write_keepsToItsRoom() {
        line.write("one two three four");

        assertEquals("one two thre", line.text());
    }

    @Test
    void back_takesALetterOrAWholeWord() {
        line.write("one two");
        line.back(false);
        assertEquals("one tw", line.text());
        line.back(true);
        assertEquals("one ", line.text());
        line.home();
        line.back(true);
        assertEquals("one ", line.text());
        line.delete();
        assertEquals("ne ", line.text());
    }

    @Test
    void back_takesALetterOfTwoHalvesWhole() {
        line.write("a\uD83D\uDE00");
        line.back(false);

        assertEquals("a", line.text());
    }

    @Test
    void take_givesTheLineAndLeavesNone() {
        line.write("done");

        assertEquals("done", line.take());
        assertTrue(line.isEmpty());
        assertEquals(0, line.caret());
    }
}
