/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.text;

import java.util.ArrayList;
import java.util.List;

/**
 * An agent's words told apart into paragraphs and code. The models mark their words for a page the game does not have,
 * so the marks of weight and of headings are taken off, and what they mark stays.
 */
public sealed interface Marked {

    /** A paragraph, or one point of a list with its mark before it. */
    record Paragraph(String text) implements Marked {
    }

    /** Lines of code, under the name of a file or of a language, or under none. */
    record Code(String title, List<String> lines) implements Marked {

        public Code {
            lines = List.copyOf(lines);
        }
    }

    /** What {@code words} are made of. Code whose end has not been written yet is code already. */
    static List<Marked> of(final String words) {
        final List<Marked> out = new ArrayList<>();
        final StringBuilder paragraph = new StringBuilder();
        List<String> code = null;
        String title = "";
        for (final String line : words.split("\n", -1)) {
            final String plain = line.strip();
            if (plain.startsWith("```")) {
                if (code == null) {
                    end(paragraph, out);
                    code = new ArrayList<>();
                    title = plain.substring(3).replace("`", "").strip();
                } else {
                    out.add(new Code(title, code));
                    code = null;
                }
            } else if (code != null) {
                code.add(line.replace("\t", "    "));
            } else if (plain.isEmpty()) {
                end(paragraph, out);
            } else if (point(plain) || heading(plain)) {
                end(paragraph, out);
                paragraph.append(bare(plain));
                if (heading(plain)) {
                    end(paragraph, out);
                }
            } else {
                paragraph.append(paragraph.isEmpty() ? "" : " ").append(bare(plain));
            }
        }
        if (code != null) {
            out.add(new Code(title, code));
        }
        end(paragraph, out);
        return out;
    }

    private static void end(final StringBuilder paragraph, final List<Marked> to) {
        if (!paragraph.isEmpty()) {
            to.add(new Paragraph(paragraph.toString()));
            paragraph.setLength(0);
        }
    }

    private static boolean point(final String line) {
        return line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ")
                || line.matches("\\d{1,2}[.)] .*");
    }

    private static boolean heading(final String line) {
        return line.matches("#{1,6} .*");
    }

    /* The words with the marks of weight, of code in a line and of a heading taken off. */
    private static String bare(final String line) {
        final String text = line.replaceFirst("^#{1,6} ", "").replaceFirst("^[*•] ", "- ");
        return text.replace("**", "").replace("__", "").replace("`", "");
    }
}
