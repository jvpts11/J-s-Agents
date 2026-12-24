/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class NestingTest {

    private static final String DEEP = "[".repeat(50_000);

    @Test
    void isDeep_countsWhatStandsInsideAnother() {
        assertTrue(Nesting.isDeep(DEEP));
        assertFalse(Nesting.isDeep("{\"a\":[1,2,{\"b\":\"" + DEEP + "\"}]}"), "brackets in a text are letters");
        assertFalse(Nesting.isDeep("{\"a\":\"it's # / \\\" \\\\ ; =\"}"));
        assertFalse(Nesting.isDeep("[" + "[],".repeat(500) + "[]]"), "one after another is not one inside another");
    }

    @Test
    void isDeep_isNotFooledByWhatIsNoJson() {
        // What reads these is lenient: each has it see brackets where a careless count sees a text.
        for (final String attack : List.of("{\"a\":'\"',\"b\":" + DEEP, "{\"a\":1/*\"*/,\"b\":" + DEEP,
                "{\"a\":1 #\"\n,\"b\":" + DEEP, "{a:x\"y,b:" + DEEP, "{\"a\":x\"y,\"b\":" + DEEP)) {
            assertTrue(Nesting.isDeep(attack), attack.substring(0, 24));
            assertTrue(Nesting.object(attack).isEmpty());
        }
    }
}
