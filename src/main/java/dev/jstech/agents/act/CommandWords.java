/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The words of a line typed at a prompt that say what it runs, which is what leave is given by: the first word of each
 * of its commands, and for a statement to the network what the network's own parser says it does ({@link IqlWords}).
 * Read as the shell reads it, quotes and all, since a line that means one thing here and another there is one nobody
 * said yes to.
 */
public final class CommandWords {

    /**
     * What stands among the words of a line whose commands cannot all be told from it: one is run inside another, its
     * answer is written over a file, or a name on it stands for something else. No such line is ever let through by
     * what was allowed before.
     */
    public static final String HIDDEN = "$(";

    /* What runs whatever stands after it, now or later, or takes the lines that follow to another shell. */
    private static final Set<String> CARRIERS = Set.of("start", "run", "runbackground", "at", "schedule", "crontab",
            "cmd", "command", "megashell", "ssh", "zlogin", "virsh", "hpvmconsole", "harborer", "helmsman", "sh",
            "bash", "ksh", "csh", "zsh", "fish", "ash", "dash", "exec", "eval", "env", "nohup", "time", "xargs",
            "watch", "alias", "psql", "sqlplus", "sqlcmd", "mysql", "invoke-expression", "iex", "start-process",
            "saps");
    /* What builds and runs programs, which an agent may have written itself. */
    private static final Set<String> MAKERS = Set.of("sigma", "make", "adk");
    /* What only shows something. It is asked about like any other; nothing has to be looked over after it. */
    private static final Set<String> LOOKS = Set.of("iql query", "dir", "ls", "cat", "type", "more", "less", "head",
            "tail", "help", "man", "pwd", "cd", "tree", "find", "grep", "findstr", "wc", "whoami", "ver", "uname",
            "ps", "tasklist", "df", "du", "free", "echo");
    /* What prints what another machine sent, which anybody may have written. */
    private static final Set<String> REACHES_OUT = Set.of("curl", "wget", "fetch", "lynx", "ssh", "scp", "sftp", "ftp",
            "telnet", "nc", "invoke-webrequest", "invoke-restmethod", "iwr", "irm");
    /* What builds and never runs, and the words after {@code sigma} that do. */
    private static final Set<String> COMPILERS = Set.of("sgsc", "sgas");
    private static final Set<String> BUILDING = Set.of("build", "check", "new", "clean");
    /* What runs the rest of the line as somebody else. */
    private static final Set<String> AS_ANOTHER = Set.of("sudo", "doas");
    private static final Set<String> TAKES_A_NAME = Set.of("-u", "-g", "-U", "-C");

    private CommandWords() {
    }

    /** One command of a line: its words as the shell reads them, and the line's own text from its second word on. */
    private record Part(List<String> words, String rest) {
    }

    /** Those words, in the order they stand, in lower case. */
    public static Set<String> of(final String line) {
        final Set<String> out = new LinkedHashSet<>();
        if (line.contains("$(") || line.contains("`")) {
            out.add(HIDDEN);
        }
        split(line, out).forEach(part -> add(out, part, ""));
        return out;
    }

    /**
     * The words that {@code phrase}, which says in short what leave is asked for, stands for: {@code iql query},
     * {@code iql send 'Base B'}, or a whole line.
     */
    public static Set<String> leave(final String phrase) {
        final List<Part> parts = split(phrase, new LinkedHashSet<>());
        if (parts.size() == 1 && IqlWords.COMMANDS.contains(command(parts.getFirst()))) {
            return IqlWords.leave(parts.getFirst().rest());
        }
        final Set<String> out = of(phrase);
        out.remove(HIDDEN);
        return out;
    }

    /** Whether leave for that word would be leave for anything at all: it is given to nobody. */
    public static boolean tooWide(final String word) {
        final String bare = bare(word);
        return bare.isEmpty() || AS_ANOTHER.contains(bare) || IqlWords.COMMANDS.contains(bare)
                || CARRIERS.contains(bare) || opaque(bare);
    }

    /** Whether that word runs what an agent may have written itself: a program it builds, a script by its name. */
    public static boolean runsWhatItWrites(final String word) {
        final String bare = bare(word);
        return MAKERS.contains(bare) || bare.indexOf('.') >= 0 || bare.indexOf('/') >= 0 || bare.indexOf('\\') >= 0;
    }

    /** Whether leave for that word may last: not for one that runs what it is given, or what was just written. */
    public static boolean lasting(final String word) {
        return !word.equals(HIDDEN) && !tooWide(word) && !runsWhatItWrites(word);
    }

    /** Whether a line only shows something, and changes nothing. */
    public static boolean onlyLooks(final String line) {
        final Set<String> words = of(line);
        return !words.isEmpty() && words.stream().allMatch(word -> LOOKS.contains(bare(word)))
                // One that finds files may be told to do away with them.
                && !line.contains("-delete") && !line.contains("-exec");
    }

    /**
     * Whether a line prints what somebody else's machine sent: one that is none of {@code ours}, told by its name. A
     * line that names no machine is taken for one that does.
     */
    public static boolean reachesOut(final String line, final Predicate<String> ours) {
        for (final Part part : split(line, new LinkedHashSet<>())) {
            final Part run = AS_ANOTHER.contains(command(part)) ? read(part.rest()) : part;
            if (run.words().isEmpty() || !REACHES_OUT.contains(command(run))) {
                continue;
            }
            final List<String> hosts = run.words().stream().skip(1).filter(each -> !each.startsWith("-"))
                    .map(CommandWords::host).filter(each -> !each.isEmpty()).toList();
            if (hosts.isEmpty() || !hosts.stream().allMatch(ours)) {
                return true;
            }
        }
        return false;
    }

    /** Whether that word builds or runs programs, which an agent may have written itself. */
    public static boolean makes(final String word) {
        return MAKERS.contains(bare(word)) && !word.contains(" ");
    }

    /** Whether all a line does is build something, or look: nothing it built is run. */
    public static boolean builds(final String line) {
        final Set<String> hidden = new LinkedHashSet<>();
        final List<Part> parts = split(line, hidden);
        return !line.contains("$(") && hidden.isEmpty() && !parts.isEmpty() && parts.stream().allMatch(part ->
                COMPILERS.contains(command(part)) || LOOKS.contains(command(part)) || command(part).equals("sigma")
                        && part.words().size() > 1 && BUILDING.contains(part.words().get(1).toLowerCase(Locale.ROOT)));
    }

    /** What a line names that may be a file or a folder: every word of it after a command that is no option. */
    public static List<String> named(final String line) {
        return split(line, new LinkedHashSet<>()).stream().flatMap(part -> part.words().stream().skip(1))
                .filter(each -> !each.startsWith("-") && !each.contains("://")).toList();
    }

    /* The machine a word names: of an address, of user@machine:path, or the word itself. */
    private static String host(final String word) {
        String out = word.toLowerCase(Locale.ROOT);
        final int scheme = out.indexOf("://");
        out = scheme < 0 ? out : out.substring(scheme + 3);
        out = out.substring(out.indexOf('@') + 1);
        if (out.startsWith("[")) {
            final int end = out.indexOf(']');
            return end < 0 ? out : out.substring(1, end);
        }
        for (final char c : new char[] {'/', '?', '#', ':'}) {
            final int at = out.indexOf(c);
            out = at < 0 ? out : out.substring(0, at);
        }
        return out;
    }

    /** The command that word is about, without who runs it: {@code rm} of {@code sudo rm}, {@code iql} of a verb. */
    public static String bare(final String word) {
        final String[] parts = word.strip().toLowerCase(Locale.ROOT).split("\\s+");
        final int at = parts.length > 1 && AS_ANOTHER.contains(parts[0]) ? 1 : 0;
        return parts.length - at > 1 && IqlWords.COMMANDS.contains(parts[at]) ? "iql " + parts[at + 1] : parts[at];
    }

    /* The commands of a line, cut where the shell or Megashell cuts it, outside quotes; what hides is added. */
    private static List<Part> split(final String line, final Set<String> hidden) {
        final List<Part> out = new ArrayList<>();
        final StringBuilder part = new StringBuilder();
        char quote = 0;
        for (int at = 0; at < line.length(); at++) {
            final char c = line.charAt(at);
            if (quote != 0) {
                quote = c == quote ? 0 : quote;
                part.append(c);
            } else if (c == '"' || c == '\'') {
                quote = c;
                part.append(c);
            } else if (c == ';' || c == '|' || c == '&' || c == '\n' || c == '`'
                    || (c == '(' || c == ')') && !statement(part)) {
                end(out, part, hidden);
            } else {
                part.append(c);
            }
        }
        end(out, part, hidden);
        return out;
    }

    private static void end(final List<Part> out, final StringBuilder part, final Set<String> hidden) {
        final Part read = read(part.toString());
        part.setLength(0);
        if (read.words().isEmpty()) {
            return;
        }
        // A statement compares with an arrow, which its own parser reads; anywhere else it writes over a file.
        if (!IqlWords.COMMANDS.contains(command(read)) && arrows(read.words().getFirst() + " " + read.rest())) {
            hidden.add(HIDDEN);
        }
        out.add(read);
    }

    private static boolean statement(final CharSequence part) {
        final Part read = read(part.toString());
        return !read.words().isEmpty() && IqlWords.COMMANDS.contains(command(read));
    }

    /* The words with their quotes taken off wherever they stand in them, as the shell does. */
    private static Part read(final String text) {
        final List<String> words = new ArrayList<>();
        final StringBuilder word = new StringBuilder();
        char quote = 0;
        boolean in = false;
        int rest = text.length();
        for (int at = 0; at <= text.length(); at++) {
            final char c = at < text.length() ? text.charAt(at) : ' ';
            if (quote != 0 && at < text.length()) {
                if (c == quote) {
                    quote = 0;
                } else {
                    word.append(c);
                }
            } else if (c == '"' || c == '\'') {
                quote = c;
                in = true;
            } else if (Character.isWhitespace(c)) {
                if (in) {
                    words.add(word.toString());
                    word.setLength(0);
                    in = false;
                    rest = words.size() == 1 ? at : rest;
                }
            } else {
                word.append(c);
                in = true;
            }
        }
        return new Part(words, text.substring(rest).strip());
    }

    private static void add(final Set<String> to, final Part part, final String before) {
        if (part.words().isEmpty()) {
            if (!before.isEmpty()) {
                to.add(before.strip());
            }
            return;
        }
        final String word = command(part);
        if (IqlWords.COMMANDS.contains(word)) {
            IqlWords.of(part.rest()).forEach(each -> to.add(each.equals(HIDDEN) ? HIDDEN : before + each));
        } else if (AS_ANOTHER.contains(word)) {
            // It runs what comes after it, which is what the player is asked about.
            Part after = read(part.rest());
            while (!after.words().isEmpty() && after.words().getFirst().startsWith("-")) {
                final boolean named = TAKES_A_NAME.contains(after.words().getFirst());
                after = read(after.rest());
                after = named ? read(after.rest()) : after;
            }
            add(to, after, word + " ");
        } else if (!word.isBlank()) {
            to.add(before + word);
            if (CARRIERS.contains(word) || opaque(word)) {
                to.add(HIDDEN);
            }
        }
    }

    private static String command(final Part part) {
        return part.words().getFirst().toLowerCase(Locale.ROOT);
    }

    /* Whether a word stands for something this cannot see: a name's value, the files that match, an escaped letter. */
    private static boolean opaque(final String word) {
        return word.chars().anyMatch(c -> c == '$' || c == '%' || c == '*' || c == '?' || c == '^' || c > '~');
    }

    private static boolean arrows(final String text) {
        char quote = 0;
        for (int at = 0; at < text.length(); at++) {
            final char c = text.charAt(at);
            if (quote != 0) {
                quote = c == quote ? 0 : quote;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '>') {
                return true;
            }
        }
        return false;
    }
}
