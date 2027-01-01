/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MakingTest {

    @Test
    void more_readsAFileAsItIsWrittenHoweverItIsCut() {
        final String whole = "{\"path\": \"shop/sales.blz\", \"wide\": true, \"list\": [1, {\"a\": 2}],"
                + " \"content\": \"<h1>Sales \\u201Ctoday\\u201D</h1>\\n\\tone \\\\ two\\nthree\"}";
        for (int size = 1; size < 9; size++) {
            final Making making = new Making("write_file");
            for (int from = 0; from < whole.length(); from += size) {
                making.more(whole.substring(from, Math.min(whole.length(), from + size)));
            }

            assertEquals("shop/sales.blz", making.about());
            assertEquals(3, making.lines());
            assertEquals(List.of("<h1>Sales \u201Ctoday\u201D</h1>", "\tone \\ two", "three"), making.last(9));
            assertEquals(List.of("three"), making.last(1));
        }
    }

    @Test
    void more_tellsWhatItHasBeforeTheEnd() {
        final Making making = new Making("write_file");
        assertTrue(making.last(4).isEmpty() && making.about().isEmpty() && making.lines() == 0);

        making.more("{\"path\":\"a.txt\",\"content\":\"one\\ntw");

        assertEquals("a.txt", making.about());
        assertEquals(List.of("one", "tw"), making.last(4));
        assertEquals(2, making.lines());
    }
}
