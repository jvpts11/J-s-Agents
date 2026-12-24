/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import dev.jstech.computers.api.network.StatementDeeds;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What a statement to the network does, in the words leave is given by: {@code iql query} for any that only looks, and
 * {@code iql} with the verb for each thing any other does, the network it hands things to beside it. What it does is
 * asked of the parser that would run it, never guessed from its words.
 */
final class IqlWords {

    /** The names its command goes by at a prompt. */
    static final Set<String> COMMANDS = Set.of("iql", "sql", "op", "operation");

    private static final String IQL = "iql ";
    private static final String LOOKS = "query";
    private static final Set<String> LOOKING = Set.of(LOOKS, "show", "count", "check", "describe", "explain", "help",
            "list");
    /* What takes things out of the network, or destroys them: told to do so to all there is, it is always asked. */
    private static final Set<String> LOSING = Set.of("send", "delete", "drop");
    /** A verb, and after it the network it is about, with or without the words the language has before its name. */
    private static final Pattern LEAVE = Pattern.compile("([a-z_]+)(?:\\s+(?:to\\s+|from\\s+)?(?:network\\s+)?"
            + "(?:'([^']+)'|\"([^\"]+)\"|(\\S+)))?", Pattern.CASE_INSENSITIVE);

    private IqlWords() {
    }

    /** The words of {@code statement}, each after the command's own name. */
    static Set<String> of(final String statement) {
        final String said = unwrapped(statement.strip());
        if (said.isEmpty()) {
            return Set.of("iql");
        }
        final List<StatementDeeds.Deed> deeds = StatementDeeds.of(said);
        final Set<String> out = new LinkedHashSet<>();
        for (final StatementDeeds.Deed deed : deeds) {
            final boolean away = !deed.network().isEmpty() && !LOOKING.contains(deed.verb());
            out.add(word(deed.verb(), away ? deed.network() : ""));
            if (deed.everything() && (LOSING.contains(deed.verb()) || away)) {
                out.add(CommandWords.HIDDEN);
            }
        }
        // What the network itself cannot read does nothing yet, and nobody can say what it is meant to do.
        return out.isEmpty() ? Set.of("iql", CommandWords.HIDDEN) : out;
    }

    /** The word {@code phrase} asks leave by: a verb alone, a verb and a network, or a whole statement. */
    static Set<String> leave(final String phrase) {
        final Matcher read = LEAVE.matcher(unwrapped(phrase.strip()));
        if (read.matches()) {
            final String verb = read.group(1).toLowerCase(Locale.ROOT);
            final String named = read.group(2) != null ? read.group(2) : read.group(3) != null ? read.group(3)
                    : read.group(4);
            return Set.of(word(verb, named == null || LOOKING.contains(verb) ? "" : named));
        }
        final Set<String> out = new LinkedHashSet<>(of(phrase));
        out.remove(CommandWords.HIDDEN);
        return out;
    }

    private static String word(final String verb, final String network) {
        return IQL + (LOOKING.contains(verb) ? LOOKS : verb)
                + (network.isEmpty() ? "" : " '" + network.toLowerCase(Locale.ROOT) + "'");
    }

    /* A statement may be given to the prompt whole in quotes, which its command takes off just so. */
    private static String unwrapped(final String text) {
        final boolean quoted = text.length() > 1 && (text.charAt(0) == '"' || text.charAt(0) == '\'')
                && text.charAt(text.length() - 1) == text.charAt(0);
        return quoted ? text.substring(1, text.length() - 1) : text;
    }
}
