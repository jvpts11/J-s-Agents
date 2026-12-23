/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

class CommandWordsTest {

    @Test
    void of_tellsWhatAStatementLooksAtFromWhatItMoves() {
        assertEquals(Set.of("iql query"), CommandWords.of("iql QUERY items WHERE qty > 100"));
        assertEquals(Set.of("iql query"), CommandWords.of("iql QUERY items WHERE qty >= 5 AND item <> 'a'"));
        assertEquals(Set.of(CommandWords.HIDDEN, "iql query"), CommandWords.of("iql QUERY items > 1x.txt > all.txt"));
        assertEquals(Set.of("iql query"), CommandWords.of("sql show dns"));
        assertEquals(Set.of("iql query"), CommandWords.of("iql COUNT iron_ingot ON NETWORK 'Base B'"));
        assertEquals(Set.of("iql select"), CommandWords.of("iql SELECT 64 iron_ingot"));
        assertEquals(Set.of("iql send"), CommandWords.of("iql \"SEND 64 iron_ingot TO NETWORK 'Base B'\""));
    }

    @Test
    void of_findsEveryVerbOfAStatementMadeOfSeveral() {
        assertEquals(Set.of("iql craft", "iql send"), CommandWords.of("iql CRAFT SEND 64 torch TO NETWORK 'B'"));
        assertEquals(Set.of("iql lock", "iql craft", "iql send"),
                CommandWords.of("iql LOCK 128 coal THEN CRAFT 64 torch THEN SEND 64 torch TO NETWORK 'B'"));
        assertEquals(Set.of("iql create", "iql delete"),
                CommandWords.of("iql CREATE JOB x AS DELETE ALL dirt EVERY 5m"));
        assertEquals(Set.of("iql query", "iql drop"), CommandWords.of("iql QUERY items; iql DROP JOB x"));
    }

    @Test
    void of_isNotFooledByWhatStandsInQuotes() {
        assertEquals(Set.of("iql send"), CommandWords.of("iql SEND 1 dirt TO NETWORK 'delete drop'"));
        assertEquals(Set.of("iql"), CommandWords.of("iql"));
        assertEquals(Set.of("iql frobnicate"), CommandWords.of("iql frobnicate all"));
    }

    @Test
    void of_takesTheFirstWordOfAnythingElse() {
        assertEquals(Set.of("dir", "sigma"), CommandWords.of("dir | sigma run a.sgs"));
    }
}
