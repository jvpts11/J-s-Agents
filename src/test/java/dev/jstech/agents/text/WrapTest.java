/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class WrapTest {

    @Test
    void lines_breakAtTheSpaces() {
        assertEquals(List.of("one two", "three", "four"), wrap("one two three four", 8));
        assertEquals(List.of("one", "", "two"), wrap("one\n\ntwo", 8));
        assertEquals(List.of(""), wrap("", 8));
    }

    @Test
    void lines_breakAWordThatFitsNoLine() {
        assertEquals(List.of("abcd", "efgh", "ij k"), wrap("abcdefghij k", 4));
        assertEquals(List.of("a", "b"), wrap("ab", 0));
    }

    @Test
    void spans_sayWhereEachLineStands() {
        final String text = "one two\nthree";
        final List<Wrap.Span> spans = Wrap.spans(text, 5, String::length);

        assertEquals(List.of(new Wrap.Span(0, 3), new Wrap.Span(4, 7), new Wrap.Span(8, 13)), spans);
    }

    @Test
    void marked_tellsWordsAndCodeApart() {
        assertEquals(List.of(new Marked.Paragraph("Here is a page. It sums."), new Marked.Code("Pages/Sales.blz",
                        List.of("@page \"/sales\"", "    <h1>Sold</h1>")), new Marked.Paragraph("- one"),
                new Marked.Paragraph("- two more")), Marked.of("Here is a **page**.\nIt sums.\n```Pages/Sales.blz\n"
                + "@page \"/sales\"\n\t<h1>Sold</h1>\n```\n* one\n- two\n  more\n"));
        assertEquals(List.of(new Marked.Code("", List.of("half"))), Marked.of("```\nhalf"));
        assertEquals(List.of(new Marked.Paragraph("Plan"), new Marked.Paragraph("Do it")), Marked.of("## Plan\nDo it"));
    }

    @Test
    void editor_writesAtItsCaret() {
        final LineEditor editor = new LineEditor(12);
        editor.write("one three");
        editor.left(true);
        editor.write("two and more");
        assertEquals("one twothree", editor.text());

        editor.set("one two");
        editor.back(true);
        assertEquals("one ", editor.text());
        editor.home();
        editor.delete();
        assertEquals("ne ", editor.text());
        editor.write("\uD83D\uDE00");
        editor.back(false);
        assertEquals("ne ", editor.text());
        editor.write("x".repeat(40));
        assertEquals(12, editor.text().length());
        assertEquals(editor.text().length(), editor.take().length());
        assertEquals("", editor.text());
    }

    private static List<String> wrap(final String text, final int width) {
        return Wrap.lines(text, width, String::length);
    }
}
