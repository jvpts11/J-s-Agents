/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class CommandWordsTest {

    @Test
    void of_tellsWhatAStatementLooksAtFromWhatItMoves() {
        assertEquals(Set.of("iql query"), CommandWords.of("iql QUERY items WHERE qty > 100"));
        assertEquals(Set.of("iql query"), CommandWords.of("iql QUERY items WHERE qty >= 5 AND item != 'a'"));
        assertTrue(CommandWords.of("iql QUERY items > 1x.txt > all.txt").contains(CommandWords.HIDDEN),
                "what the network does not read is not known to be harmless");
        assertEquals(Set.of("iql query"), CommandWords.of("sql show dns"));
        assertEquals(Set.of("iql query"), CommandWords.of("iql COUNT iron_ingot ON NETWORK 'Base B'"));
        assertEquals(Set.of("iql select"), CommandWords.of("iql SELECT 64 iron_ingot"));
        assertEquals(Set.of("iql send 'base b'"), CommandWords.of("iql \"SEND 64 iron_ingot TO NETWORK 'Base B'\""));
        assertTrue(CommandWords.of("iql SEND ALL TO NETWORK 'Base B'").contains(CommandWords.HIDDEN),
                "all there is of everything is never let through by what was allowed before");
    }

    @Test
    void of_findsEveryVerbOfAStatementMadeOfSeveral() {
        assertEquals(Set.of("iql craft", "iql send 'b'"), CommandWords.of("iql CRAFT SEND 64 torch TO NETWORK 'B'"));
        assertEquals(Set.of("iql lock", "iql craft", "iql send 'b'"),
                CommandWords.of("iql LOCK 128 coal THEN CRAFT 64 torch THEN SEND 64 torch TO NETWORK 'B'"));
        assertEquals(Set.of("iql create", "iql drop"),
                CommandWords.of("iql CREATE PROCEDURE x AS { DROP 5 dirt }"));
        assertEquals(Set.of("iql query", "iql drop"), CommandWords.of("iql QUERY items; iql DROP JOB x"));
    }

    @Test
    void of_isNotFooledByWhatStandsInQuotes() {
        assertEquals(Set.of("iql send 'delete drop'"), CommandWords.of("iql SEND 1 dirt TO NETWORK 'delete drop'"));
        assertEquals(Set.of("iql"), CommandWords.of("iql"));
        assertTrue(CommandWords.of("iql frobnicate all").contains(CommandWords.HIDDEN));
    }

    @Test
    void of_takesTheFirstWordOfAnythingElse() {
        assertEquals(Set.of("dir", "sigma"), CommandWords.of("dir | sigma run a.sgs"));
    }

    @Test
    void reachesOut_onlyToAMachineThatIsNoneOfOurs() {
        final Predicate<String> ours = List.of("localhost", "shop-1")::contains;
        assertFalse(CommandWords.reachesOut("curl -s http://localhost:8080/sales", ours));
        assertFalse(CommandWords.reachesOut("scp me@shop-1:/a.txt .".replace(" .", ""), ours));
        assertTrue(CommandWords.reachesOut("curl https://other.example.com/page?x=localhost", ours));
        assertTrue(CommandWords.reachesOut("dir && curl http://localhost http://elsewhere.net", ours));
        assertTrue(CommandWords.reachesOut("curl", ours), "one that names nobody may ask anybody");
        assertFalse(CommandWords.reachesOut("dir", ours));
    }

    @Test
    void builds_isBuildingAndLookingButNeverRunning() {
        assertTrue(CommandWords.builds("sigma build Shop.sgs && dir"));
        assertFalse(CommandWords.builds("sigma run Shop.sgs"));
        assertFalse(CommandWords.builds("sigma build Shop.sgs > log.txt"));
        assertEquals(List.of("Shop.sgs"), CommandWords.named("sgsc -o Shop.sgs http://a/b"));
    }
}
