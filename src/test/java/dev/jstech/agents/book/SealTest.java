/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.book;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SealTest {

    @TempDir
    private Path home;

    @Test
    void is_onlyWhatThisPlayersMachineMarked() {
        final String mark = new Seal(home).of("chat", "id", "words");
        assertTrue(new Seal(home).is(mark, "chat", "id", "words"), "the next time the game is open too");
        assertFalse(new Seal(home).is(mark, "chat", "id", "other words"));
        assertFalse(new Seal(home.resolve("somebody else")).is(mark, "chat", "id", "words"));
        assertFalse(new Seal(home).is("", "chat", "id", "words"));
    }

    @Test
    void is_notFooledByWordsMovedFromOneTextToTheNext() {
        final Seal seal = new Seal(home);
        assertFalse(seal.is(seal.of("project", "Shop", "C:/shop"), "project", "ShopC:/", "shop"));
    }

    @Test
    void of_goesOnWithoutAFileThatReads() throws IOException {
        final String before = new Seal(home).of("a");
        Files.writeString(home.resolve("seal.key"), "not a key");
        final Seal fresh = new Seal(home);
        assertFalse(fresh.is(before, "a"));
        assertTrue(new Seal(home).is(fresh.of("a"), "a"));
    }
}
