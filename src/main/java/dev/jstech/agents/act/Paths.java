/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/** Paths of the in-game computers, written as their prompts write them, with slashes either way. */
public final class Paths {

    /* A folder another computer shares: two slashes, its name, the share's. */
    private static final String SHARE = "//";
    private static final int HOST_AND_SHARE = 2;

    private Paths() {
    }

    /**
     * The path with its slashes one way and its steps back worked out. A share of another computer keeps that
     * computer's name and its own at its root, which no step back climbs over.
     */
    public static String tidy(final String path) {
        final String one = path.strip().replace('\\', '/');
        if (one.startsWith(SHARE)) {
            final List<String> steps = Arrays.stream(one.split("/")).filter(step -> !step.isEmpty()).toList();
            if (steps.size() >= HOST_AND_SHARE && !steps.get(0).equals("..") && !steps.get(1).equals("..")) {
                final String rest = worked(String.join("/", steps.subList(HOST_AND_SHARE, steps.size())));
                return SHARE + steps.get(0) + "/" + steps.get(1) + (rest.isEmpty() ? "" : "/" + rest);
            }
        }
        if (drive(one)) {
            // D:notes.txt is what D:/notes.txt is to these prompts, which keep no folder for each drive.
            return one.substring(0, 2) + "/" + worked(one.substring(2));
        }
        if (home(one)) {
            // What steps back out of the home folder goes past it only once somebody says where that is.
            final String rest = one.substring(1);
            return rest.contains("..") ? "~" + (rest.startsWith("/") ? rest : "/" + rest)
                    : worked(rest).isEmpty() ? "~" : "~/" + worked(rest);
        }
        return (one.startsWith("/") ? "/" : "") + worked(one);
    }

    /** Where {@code path} is for something standing in {@code folder}: itself when it says its root. */
    public static String in(final String folder, final String path) {
        final String one = path.strip().replace('\\', '/');
        if (one.isEmpty() || one.equals(".")) {
            return tidy(folder);
        }
        return tidy(one.startsWith("/") || home(one) || drive(one) ? one : folder + "/" + one);
    }

    /** The same, with {@code ~} opened to {@code home}, the folder of whoever the computer is; empty for unknown. */
    public static String in(final String folder, final String path, final String home) {
        final String one = path.strip().replace('\\', '/');
        return home.isEmpty() || !home(one) ? in(folder, path) : tidy(home + "/" + one.substring(1));
    }

    /** The path as it reads from {@code folder}: the rest of it when it is in there, the whole of it otherwise. */
    public static String from(final String folder, final String path) {
        final String whole = tidy(path);
        final String base = tidy(folder);
        final String start = base.endsWith("/") ? base : base + "/";
        return !folder.isBlank() && whole.regionMatches(true, 0, start, 0, start.length())
                ? whole.substring(start.length()) : whole;
    }

    /** The last part of a path: the file's or the folder's own name. */
    public static String name(final String path) {
        final String whole = tidy(path);
        return whole.substring(whole.lastIndexOf('/') + 1);
    }

    /** Whether {@code path}, tidied, is {@code folder} or in it; the root of a disk holds no other computer's share. */
    static boolean within(final String folder, final String path) {
        // A step back that is still in it (from a home folder nobody placed) may lead anywhere.
        if (path.startsWith(SHARE) != folder.startsWith(SHARE) || path.endsWith("/..") || path.contains("/../")) {
            return false;
        }
        return path.equals(folder) || path.startsWith(folder.endsWith("/") ? folder : folder + "/");
    }

    private static boolean drive(final String path) {
        return path.length() > 1 && path.charAt(1) == ':' && Character.isLetter(path.charAt(0))
                && path.charAt(0) < 128;
    }

    /* The home folder, by itself or with what is in it; ~name is a name as any other. */
    private static boolean home(final String path) {
        return path.equals("~") || path.startsWith("~/");
    }

    private static String worked(final String path) {
        final Deque<String> steps = new ArrayDeque<>();
        for (final String step : path.split("/")) {
            if (step.equals("..")) {
                steps.pollLast();
            } else if (!step.isEmpty() && !step.equals(".")) {
                steps.addLast(step);
            }
        }
        return String.join("/", steps);
    }
}
