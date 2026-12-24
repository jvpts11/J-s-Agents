/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.jstech.agents.act.Act;
import org.junit.jupiter.api.Test;

class TellingTest {

    @Test
    void brief_ofASearchSaysWhere() {
        assertEquals("\"password\" in C:/", Telling.brief(new Act.SearchFiles("C:/", "password"), "C:/work"));
    }

    @Test
    void brief_namesAPathAsItReadsFromTheFolder() {
        assertEquals("shop", Telling.brief(new Act.ListFiles("."), "C:/work/shop"));
        assertEquals("C:/", Telling.brief(new Act.ListFiles(""), "C:/"));
        assertEquals("shop", Telling.brief(new Act.ListFiles("C:/work/shop"), "C:/work"));
        assertEquals("D:/other", Telling.brief(new Act.ListFiles("D:/other"), "C:/work"));
    }
}
