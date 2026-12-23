/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReplacingTest {

    private static final String FILE = """
            class Stock {
                static void Main() {
                    int total = 12
                    Console.PrintLine(total);
                }
            }
            """;
    private static final String FIXED = FILE.replace("12\n", "12;\n");

    @Test
    void in_replacesTheTextThatStandsThereOnce() {
        assertEquals(FIXED, Replacing.in(FILE, "total = 12", "total = 12;"));
        assertEquals(FILE.replace("        int total = 12\n", ""), Replacing.in(FILE, "        int total = 12\n", ""));
    }

    @Test
    void in_forgivesTheBlanksBeforeTheLines() {
        assertEquals(FIXED, Replacing.in(FILE, "          int total = 12\n", "          int total = 12;\n"));
        assertEquals(FIXED, Replacing.in(FILE, "  int total = 12\n  Console.PrintLine(total);",
                "  int total = 12;\n  Console.PrintLine(total);"));
        assertEquals(FIXED, Replacing.in(FILE, "int total = 12\n          Console.PrintLine(total);",
                "int total = 12;\n          Console.PrintLine(total);"), "each line by itself");
        assertEquals(FILE.replace("        int total = 12\n",
                        "        if (open) {\n            total = 1;\n        }\n"),
                Replacing.in(FILE, "    int total = 12 ", "    if (open) {\n        total = 1;\n    }"),
                "what is put there keeps its own steps");
    }

    @Test
    void in_leavesOutTheNumbersTheLinesWereShownWith() {
        assertEquals(FIXED, Replacing.in(FILE, "    3          int total = 12", "    3          int total = 12;"));
        assertEquals(FIXED, Replacing.in(FILE,
                "    3          int total = 12\n    4          Console.PrintLine(total);",
                "        int total = 12;\n        Console.PrintLine(total);"));
    }

    @Test
    void in_refusesWhatItCannotTell() {
        assertTrue(why(null, "a", "b").contains("no such file"));
        assertTrue(why("a a", "a", "b").contains("more than once"));
        assertTrue(why("  a\nb\n    a\n", " a ", "c").contains("more than once"));
        assertTrue(why(FILE, "int count = 12", "x").contains("not in the file"));
        assertTrue(why("a\n\nb", "  \n", "x").contains("not in the file"));
    }

    private static String why(final String before, final String old, final String fresh) {
        return assertThrows(IllegalArgumentException.class, () -> Replacing.in(before, old, fresh)).getMessage();
    }
}
