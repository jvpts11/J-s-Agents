/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The verbs of a statement in the network's language, each a command of its own to whoever lets an agent type it: a
 * leave to look at what is stored is none to take it out, nor to send it away. Every word that only looks counts as
 * {@code query}. A statement may hold several, chained or one inside another, and each has to be let.
 */
final class IqlWords {

    /** The names its command goes by at a prompt. */
    static final Set<String> COMMANDS = Set.of("iql", "sql", "op", "operation");

    /** A comparison with a number, as {@code > 100}, or of two things that differ. */
    static final Pattern COMPARED = Pattern.compile("<>|[<>]=?\\s*-?\\d+");

    private static final String LOOKS = "query";
    private static final Set<String> LOOKING = Set.of("query", "show", "count", "describe", "explain", "check",
            "help", "list");
    private static final Set<String> DOING = Set.of("select", "insert", "update", "delete", "move", "send", "receive",
            "craft", "drop", "lock", "unlock", "create", "alter", "truncate", "restore", "backup", "load", "unload",
            "train", "exec", "execute", "call", "grant", "revoke", "merge", "optimize", "crack", "analyze", "reindex",
            "vacuum", "set", "run", "use", "attach", "detach", "enable", "disable", "start", "stop", "fetch",
            "store", "pause", "resume", "migrate", "rename");
    private static final Pattern QUOTED = Pattern.compile("'[^']*'|\"[^\"]*\"");
    private static final Pattern BREAK = Pattern.compile("[^a-z0-9_:]+");

    private IqlWords() {
    }

    /** The words of {@code statement}, each after the command's own name. */
    static Set<String> of(final String statement) {
        final String bare = QUOTED.matcher(unwrapped(statement.strip())).replaceAll(" ").toLowerCase(Locale.ROOT);
        final List<String> words = Arrays.stream(BREAK.split(bare)).filter(each -> !each.isEmpty()).toList();
        final Set<String> out = new LinkedHashSet<>();
        for (final String word : words) {
            if (DOING.contains(word)) {
                out.add("iql " + word);
            }
        }
        // What none of the known verbs begins is called by its first word, for the player to judge.
        if (!words.isEmpty() && !DOING.contains(words.getFirst())) {
            out.add("iql " + (LOOKING.contains(words.getFirst()) ? LOOKS : words.getFirst()));
        }
        return out.isEmpty() ? Set.of("iql") : out;
    }

    /* A statement may be given to the prompt whole in quotes. */
    private static String unwrapped(final String text) {
        final boolean quoted = text.length() > 1 && (text.charAt(0) == '"' || text.charAt(0) == '\'')
                && text.charAt(text.length() - 1) == text.charAt(0);
        return quoted ? text.substring(1, text.length() - 1) : text;
    }
}
