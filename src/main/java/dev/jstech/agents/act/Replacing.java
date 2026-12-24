/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jetbrains.annotations.Nullable;

/**
 * Puts new text in the place of text that stands in a file once. An agent copies that text from what it was shown, and
 * the smaller ones copy it a little wrong: with the numbers the lines were shown with, or with a blank more or less
 * before them. That is forgiven, as long as only one place in the file can be meant.
 */
public final class Replacing {

    /* A line as an agent is shown it: its number, and two blanks. */
    private static final Pattern NUMBER = Pattern.compile("^ *(\\d{1,9})(?: {2}|\\t)");
    private static final int NONE = -1;

    private Replacing() {
    }

    /**
     * The file with that done.
     *
     * @param before what the file holds, or null when there is no such file
     * @throws IllegalArgumentException when it cannot be done, saying why in words for the agent
     */
    public static String in(@Nullable final String before, final String old, final String fresh) {
        if (before == null) {
            throw new IllegalArgumentException("There is no such file. Use write_file to make it.");
        }
        if (old.length() > Act.MOST_TEXT || fresh.length() > Act.MOST_TEXT) {
            throw new IllegalArgumentException("That is more text than a file holds. Change less of it at a time.");
        }
        final int first = before.indexOf(old);
        if (first >= 0) {
            if (before.indexOf(old, first + 1) >= 0) {
                throw twice();
            }
            return before.substring(0, first) + fresh + before.substring(first + old.length());
        }
        return byLines(before, old, fresh);
    }

    /*
     * The same by whole lines, the blanks at their ends left out of what is compared. As they were written first: a
     * file may well hold lines that begin with a number of its own. Only when no place holds them is a number at their
     * head taken for the one the line was shown with, and then it has to be that very line's.
     */
    private static String byLines(final String before, final String old, final String fresh) {
        final List<String> lines = new ArrayList<>(Arrays.asList(before.split("\n", -1)));
        final List<String> written = whole(old);
        if (written.stream().allMatch(String::isBlank)) {
            throw missing();
        }
        final int plain = place(lines, written);
        if (plain != NONE) {
            return put(lines, plain, written, whole(fresh), fresh.isEmpty());
        }
        final int said = number(written.getFirst());
        if (!numbered(written, said)) {
            throw missing();
        }
        final List<String> wanted = bare(written);
        final int at = place(lines, wanted);
        if (at == NONE || at != said - 1) {
            throw missing();
        }
        final List<String> given = whole(fresh);
        return put(lines, at, wanted, numbered(given, number(given.getFirst())) ? bare(given) : given,
                fresh.isEmpty());
    }

    /* Where those lines stand, one after another; NONE for nowhere. */
    private static int place(final List<String> lines, final List<String> wanted) {
        int found = NONE;
        for (int at = 0; at + wanted.size() <= lines.size(); at++) {
            if (same(lines, at, wanted)) {
                if (found != NONE) {
                    throw twice();
                }
                found = at;
            }
        }
        return found;
    }

    private static String put(final List<String> lines, final int at, final List<String> wanted,
                              final List<String> fresh, final boolean nothing) {
        final List<String> place = lines.subList(at, at + wanted.size());
        final List<String> moved = nothing ? List.of() : moved(fresh, wanted, place);
        place.clear();
        place.addAll(moved);
        return String.join("\n", lines);
    }

    /*
     * Each line moved as far as the one it takes the place of stood from where the agent had it; the ones past them as
     * far as the last.
     */
    private static List<String> moved(final List<String> fresh, final List<String> wanted, final List<String> place) {
        final List<String> out = new ArrayList<>();
        int by = 0;
        for (int i = 0; i < fresh.size(); i++) {
            if (i < wanted.size() && !wanted.get(i).isBlank()) {
                by = indent(place.get(i)) - indent(wanted.get(i));
            }
            out.add(shifted(fresh.get(i), by));
        }
        return out;
    }

    private static boolean same(final List<String> lines, final int at, final List<String> wanted) {
        for (int i = 0; i < wanted.size(); i++) {
            if (!lines.get(at + i).strip().equals(wanted.get(i).strip())) {
                return false;
            }
        }
        return true;
    }

    /* Its lines, without the breaks it begins and ends with. */
    private static List<String> whole(final String text) {
        int from = 0;
        int to = text.length();
        while (from < to && text.charAt(from) == '\n') {
            from++;
        }
        while (to > from && text.charAt(to - 1) == '\n') {
            to--;
        }
        return Arrays.asList(text.substring(from, to).split("\n", -1));
    }

    /* The number a line begins with, as lines are shown; NONE when it begins with none. */
    private static int number(final String line) {
        final Matcher read = NUMBER.matcher(line);
        return read.find() ? Integer.parseInt(read.group(1)) : NONE;
    }

    /* Whether each of those lines begins with its number, one more than the line before it; a blank one may not. */
    private static boolean numbered(final List<String> lines, final int from) {
        if (from == NONE) {
            return false;
        }
        for (int i = 0; i < lines.size(); i++) {
            final int its = number(lines.get(i));
            if (its != from + i && !(its == NONE && lines.get(i).isBlank())) {
                return false;
            }
        }
        return true;
    }

    private static List<String> bare(final List<String> lines) {
        return lines.stream().map(line -> NUMBER.matcher(line).replaceFirst("")).toList();
    }

    /* How many blanks a line begins with. */
    private static int indent(final String line) {
        return line.length() - line.stripLeading().length();
    }

    /* A line moved to the right, or to the left as far as it has blanks to give. */
    private static String shifted(final String line, final int by) {
        if (line.isBlank() || by == 0) {
            return line;
        }
        return by > 0 ? " ".repeat(by) + line : line.substring(Math.min(-by, indent(line)));
    }

    private static IllegalArgumentException missing() {
        return new IllegalArgumentException("That text is not in the file as you wrote it. Read the file again.");
    }

    private static IllegalArgumentException twice() {
        return new IllegalArgumentException("That text is in the file more than once. Write more of what is around"
                + " it.");
    }
}
