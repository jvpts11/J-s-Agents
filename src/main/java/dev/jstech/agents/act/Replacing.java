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
import java.util.regex.Pattern;
import org.jetbrains.annotations.Nullable;

/**
 * Puts new text in the place of text that stands in a file once. An agent copies that text from what it was shown, and
 * the smaller ones copy it a little wrong: with the numbers the lines were shown with, or with a blank more or less
 * before them. That is forgiven, as long as only one place in the file can be meant.
 */
public final class Replacing {

    private static final Pattern NUMBER = Pattern.compile("^ *\\d+(?: {2}|\\t)");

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
        final int first = before.indexOf(old);
        if (first >= 0) {
            if (before.indexOf(old, first + 1) >= 0) {
                throw twice();
            }
            return before.substring(0, first) + fresh + before.substring(first + old.length());
        }
        return byLines(before, old, fresh);
    }

    /* The same by whole lines, the blanks at their ends left out of what is compared. */
    private static String byLines(final String before, final String old, final String fresh) {
        final boolean numbered = whole(old).stream().filter(line -> !line.isBlank())
                .allMatch(line -> NUMBER.matcher(line).find());
        final List<String> wanted = numbered ? bare(whole(old)) : whole(old);
        final List<String> lines = new ArrayList<>(Arrays.asList(before.split("\n", -1)));
        int found = -1;
        for (int at = 0; at + wanted.size() <= lines.size(); at++) {
            if (same(lines, at, wanted)) {
                if (found >= 0) {
                    throw twice();
                }
                found = at;
            }
        }
        if (found < 0 || wanted.stream().allMatch(String::isBlank)) {
            throw new IllegalArgumentException("That text is not in the file as you wrote it. Read the file again.");
        }
        final List<String> place = lines.subList(found, found + wanted.size());
        final List<String> put = fresh.isEmpty() ? List.of() : moved(numbered ? bare(whole(fresh)) : whole(fresh),
                wanted, place);
        place.clear();
        place.addAll(put);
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
        return Arrays.asList(text.replaceAll("^\\n+|\\n+$", "").split("\n", -1));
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

    private static IllegalArgumentException twice() {
        return new IllegalArgumentException("That text is in the file more than once. Write more of what is around"
                + " it.");
    }
}
