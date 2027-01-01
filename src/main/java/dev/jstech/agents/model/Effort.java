/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.model;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * How hard an agent tries: what the real model behind it is asked for, and how far the agent goes on its own before it
 * calls a thing done ({@link Budget}).
 */
public enum Effort {

    LOW("low", "low"),
    MEDIUM("medium", "medium"),
    HIGH("high", "high"),
    EXTRA("extra", "xhigh"),
    MAX("max", "max");

    private final String id;
    private final String word;

    Effort(final String id, final String word) {
        this.id = id;
        this.word = word;
    }

    /** Its name in files, in a terminal and in the keys of its texts. */
    public String id() {
        return id;
    }

    /** The word the providers know it by. */
    public String word() {
        return word;
    }

    /** This one, or {@code most} when that is lower. */
    public Effort atMost(final Effort most) {
        return compareTo(most) <= 0 ? this : most;
    }

    /** The one {@code steps} below it, or the lowest there is. */
    public Effort lower(final int steps) {
        final List<Effort> all = upTo(this);
        return all.get(Math.max(0, all.size() - 1 - Math.max(0, steps)));
    }

    /** The ones from the lowest up to that one. */
    public static List<Effort> upTo(final Effort most) {
        return Arrays.stream(values()).filter(each -> each.compareTo(most) <= 0).toList();
    }

    /** The one of that name, by either of its words, or empty for none. */
    public static Optional<Effort> of(final String name) {
        final String wanted = name.strip().toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(each -> each.id.equals(wanted) || each.word.equals(wanted)).findFirst();
    }
}
