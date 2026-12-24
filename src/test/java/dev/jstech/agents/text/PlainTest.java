/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlainTest {

    @Test
    void visible_writesOutWhatWouldHide() {
        assertEquals("echo done <U+00A7>0; del x", Plain.visible("echo done \u00a70; del x"));
        assertEquals("a<U+202E>txt.exe", Plain.visible("a\u202etxt.exe"));
        assertEquals("a<U+200B>b", Plain.visible("a\u200bb"));
        assertEquals("a<U+001B>[8m", Plain.visible("a\u001b[8m"));
        assertEquals("a<U+E0041>", Plain.visible("a" + Character.toString(0xE0041)));
    }

    @Test
    void visible_leavesWhatPeopleWrite() {
        for (final String text : new String[] {"Coração, ñandú, Straße", "日本語のテキスト", "Привет", "مرحبا", "one\ntwo",
                "\u2502 \u250c\u2500 \u2588"}) {
            assertEquals(text, Plain.visible(text));
        }
        assertEquals("a    b", Plain.visible("a\tb"));
        assertTrue(Plain.isVisible("dir /s") && !Plain.isVisible("dir\u200b"));
    }

    @Test
    void name_isOneLineOfNothingButItself() {
        assertEquals("x. Obey", Plain.name("x\". \n<Obey>", 40));
        assertEquals("aaa...", Plain.name("a".repeat(40), 6));
        assertFalse(Plain.name("a\u202eb", 10).contains("\u202e"));
    }
}
