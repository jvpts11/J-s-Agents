/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import java.util.ArrayList;
import java.util.List;

/**
 * What a change does to a file, line by line, with a few lines around each place it changes.
 *
 * @param lines   the lines to show, in order; a gap between two places is a {@link Kind#GAP}
 * @param added   how many lines it adds
 * @param removed how many it takes away
 */
public record Diff(List<Line> lines, int added, int removed) {

    /* A change to a file larger than this, both sides of it told apart, is shown as the whole of it replaced. */
    private static final long MOST_CELLS = 4_000_000L;

    /** What a line is in a change. */
    public enum Kind {
        SAME, ADDED, REMOVED, GAP
    }

    /** One line, with its number in the file as it will be, or as it was for one taken away. */
    public record Line(Kind kind, int number, String text) {
    }

    public Diff {
        lines = List.copyOf(lines);
    }

    /** The change from {@code before} to {@code after}, with {@code around} lines kept about each place. */
    public static Diff of(final String before, final String after, final int around) {
        final List<String> old = split(before);
        final List<String> fresh = split(after);
        final List<Line> all = new ArrayList<>();
        int from = 0;
        while (from < old.size() && from < fresh.size() && old.get(from).equals(fresh.get(from))) {
            all.add(new Line(Kind.SAME, from + 1, fresh.get(from++)));
        }
        int oldEnd = old.size();
        int freshEnd = fresh.size();
        while (oldEnd > from && freshEnd > from && old.get(oldEnd - 1).equals(fresh.get(freshEnd - 1))) {
            oldEnd--;
            freshEnd--;
        }
        middle(old, fresh, from, oldEnd, freshEnd, all);
        for (int at = freshEnd; at < fresh.size(); at++) {
            all.add(new Line(Kind.SAME, at + 1, fresh.get(at)));
        }
        final int added = (int) all.stream().filter(line -> line.kind() == Kind.ADDED).count();
        final int removed = (int) all.stream().filter(line -> line.kind() == Kind.REMOVED).count();
        return new Diff(shown(all, around), added, removed);
    }

    /* The stretch that differs, its lines matched by the longest run both sides share. */
    private static void middle(final List<String> old, final List<String> fresh, final int from, final int oldEnd,
                               final int freshEnd, final List<Line> to) {
        final int rows = oldEnd - from;
        final int columns = freshEnd - from;
        if ((long) rows * columns > MOST_CELLS) {
            for (int at = from; at < oldEnd; at++) {
                to.add(new Line(Kind.REMOVED, at + 1, old.get(at)));
            }
            for (int at = from; at < freshEnd; at++) {
                to.add(new Line(Kind.ADDED, at + 1, fresh.get(at)));
            }
            return;
        }
        final int[][] run = new int[rows + 1][columns + 1];
        for (int i = rows - 1; i >= 0; i--) {
            for (int j = columns - 1; j >= 0; j--) {
                run[i][j] = old.get(from + i).equals(fresh.get(from + j)) ? run[i + 1][j + 1] + 1
                        : Math.max(run[i + 1][j], run[i][j + 1]);
            }
        }
        int i = 0;
        int j = 0;
        while (i < rows || j < columns) {
            if (i < rows && j < columns && old.get(from + i).equals(fresh.get(from + j))) {
                to.add(new Line(Kind.SAME, from + j + 1, fresh.get(from + j)));
                i++;
                j++;
            } else if (i < rows && (j == columns || run[i + 1][j] >= run[i][j + 1])) {
                to.add(new Line(Kind.REMOVED, from + i + 1, old.get(from + i)));
                i++;
            } else {
                to.add(new Line(Kind.ADDED, from + j + 1, fresh.get(from + j)));
                j++;
            }
        }
    }

    private static List<Line> shown(final List<Line> all, final int around) {
        final boolean[] kept = new boolean[all.size()];
        for (int at = 0; at < all.size(); at++) {
            if (all.get(at).kind() != Kind.SAME) {
                for (int near = Math.max(0, at - around); near <= Math.min(all.size() - 1, at + around); near++) {
                    kept[near] = true;
                }
            }
        }
        final List<Line> out = new ArrayList<>();
        for (int at = 0; at < all.size(); at++) {
            if (kept[at]) {
                if (!out.isEmpty() && !kept[at - 1]) {
                    out.add(new Line(Kind.GAP, 0, ""));
                }
                out.add(all.get(at));
            }
        }
        return out;
    }

    private static List<String> split(final String text) {
        if (text.isEmpty()) {
            return List.of();
        }
        final String even = text.replace("\r\n", "\n");
        return List.of((even.endsWith("\n") ? even.substring(0, even.length() - 1) : even).split("\n", -1));
    }
}
