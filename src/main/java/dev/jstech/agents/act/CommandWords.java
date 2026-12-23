/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * The commands a line would run, by their first words: one for each part of a line whose parts are joined by pipes and
 * the like. A player who says "don't ask again for ls" has said nothing about the {@code rm} behind it on one line. A
 * statement to the network counts by its verbs, {@code iql query} and {@code iql send}, for the same reason.
 */
public final class CommandWords {

    /**
     * What stands among the words of a line whose commands cannot all be told from it, since one is run inside another
     * or its answer is written over a file: no such line is ever let through by what was allowed before.
     */
    public static final String HIDDEN = "$(";

    private CommandWords() {
    }

    /** Those words, in the order they stand, in lower case. */
    public static Set<String> of(final String line) {
        final Set<String> out = new LinkedHashSet<>();
        // In a statement to the network, an arrow before a number compares; nothing is written over there.
        final boolean statement = IqlWords.COMMANDS.contains(line.strip().split("\\s+", 2)[0].toLowerCase(Locale.ROOT));
        final String arrows = statement ? IqlWords.COMPARED.matcher(line).replaceAll(" ") : line;
        if (line.contains("$(") || line.contains("`") || arrows.contains(">")) {
            out.add(HIDDEN);
        }
        final StringBuilder part = new StringBuilder();
        char quote = 0;
        for (int at = 0; at <= line.length(); at++) {
            final char c = at < line.length() ? line.charAt(at) : ';';
            if (quote != 0) {
                quote = c == quote ? 0 : quote;
                part.append(c);
            } else if (c == '"' || c == '\'') {
                quote = c;
                part.append(c);
            } else if (c == ';' || c == '|' || c == '&' || c == '\n' || c == '`' || c == '(' || c == ')') {
                add(out, part.toString());
                part.setLength(0);
            } else {
                part.append(c);
            }
        }
        // A quote never closed runs to the end of the line, and what is in it is part of the last command.
        add(out, quote == 0 ? "" : part.toString());
        return out;
    }

    /** Whether a word stands for every statement there is to the network, those that take and destroy among them. */
    public static boolean tooWide(final String word) {
        return IqlWords.COMMANDS.contains(word.strip().toLowerCase(Locale.ROOT));
    }

    private static void add(final Set<String> to, final String part) {
        final String[] said = part.strip().split("\\s+", 2);
        String word = said[0].toLowerCase(Locale.ROOT);
        if (IqlWords.COMMANDS.contains(word)) {
            to.addAll(IqlWords.of(said.length < 2 ? "" : said[1]));
            return;
        }
        // sudo runs what comes after it, which is what the player is asked about.
        if (word.equals("sudo") || word.equals("doas")) {
            word = word + " " + part.strip().replaceFirst("\\S+\\s*", "").split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        }
        if (!word.isBlank()) {
            to.add(word.strip());
        }
    }
}
