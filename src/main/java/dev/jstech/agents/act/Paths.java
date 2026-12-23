/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import java.util.ArrayDeque;
import java.util.Deque;

/** Paths of the in-game computers, written as their prompts write them, with slashes either way. */
public final class Paths {

    private Paths() {
    }

    /** The path with its slashes one way and its steps back worked out. */
    public static String tidy(final String path) {
        final String one = path.strip().replace('\\', '/');
        final String root = one.matches("[A-Za-z]:.*") ? one.substring(0, 2) + "/" : one.startsWith("/") ? "/"
                : one.startsWith("~") ? "~" : "";
        final Deque<String> steps = new ArrayDeque<>();
        for (final String step : one.substring(Math.min(root.length(), one.length())).split("/")) {
            if (step.equals("..")) {
                steps.pollLast();
            } else if (!step.isEmpty() && !step.equals(".")) {
                steps.addLast(step);
            }
        }
        final String rest = String.join("/", steps);
        return root.equals("~") ? rest.isEmpty() ? "~" : "~/" + rest : root + rest;
    }

    /** Where {@code path} is for something standing in {@code folder}: itself when it says its root. */
    public static String in(final String folder, final String path) {
        final String one = path.strip().replace('\\', '/');
        if (one.isEmpty() || one.equals(".")) {
            return tidy(folder);
        }
        final boolean rooted = one.startsWith("/") || one.startsWith("~") || one.matches("[A-Za-z]:.*");
        return tidy(rooted ? one : folder + "/" + one);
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
}
