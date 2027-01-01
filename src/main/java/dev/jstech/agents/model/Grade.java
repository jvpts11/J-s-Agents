/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.model;

/**
 * How large a model is for what it is asked to do: how hard it can be made to try, how much it takes on by itself, and
 * how much it still knows of a long talk. It is what a network gets for the memory a larger model takes, whatever real
 * model stands behind it.
 */
public enum Grade {

    /** Quick and light, for a question or a small change. */
    SMALL(Effort.MEDIUM, Effort.MEDIUM, 2, 600, 1),
    /** Everyday work. */
    MEDIUM(Effort.MEDIUM, Effort.HIGH, 3, 1_200, 1),
    /** Work in several parts; what it did is looked over by a second pair of eyes. */
    LARGE(Effort.HIGH, Effort.EXTRA, 5, 2_400, 2),
    /** Whatever there is, looked over as many times as it takes. */
    HUGE(Effort.HIGH, Effort.MAX, 8, 4_000, 3);

    private final Effort usual;
    private final Effort most;
    private final int helpers;
    private final int memory;
    private final int wits;

    Grade(final Effort usual, final Effort most, final int helpers, final int memory, final int wits) {
        this.usual = usual;
        this.most = most;
        this.helpers = helpers;
        this.memory = memory;
        this.wits = wits;
    }

    /** How hard it tries when nobody said. */
    public Effort usual() {
        return usual;
    }

    /** The hardest it can be made to try. */
    public Effort most() {
        return most;
    }

    /** How many helpers it leads at once. */
    int helpers() {
        return helpers;
    }

    /** About how many tokens it keeps of a conversation the first time it is pressed into its memory. */
    int memory() {
        return memory;
    }

    /** How many times that is done before it is any duller for it. */
    int wits() {
        return wits;
    }
}
