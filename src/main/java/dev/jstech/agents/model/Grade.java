/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.model;

/**
 * How large a model is for what it is asked to do: how hard it can be made to try, and how much it takes on by itself.
 * It is what a network gets for the memory a larger model takes, whatever real model stands behind it.
 */
public enum Grade {

    /** Quick and light, for a question or a small change. */
    SMALL(Effort.MEDIUM, Effort.MEDIUM, 20, 2),
    /** Everyday work. */
    MEDIUM(Effort.MEDIUM, Effort.HIGH, 40, 3),
    /** Work in several parts; what it did is looked over by a second pair of eyes. */
    LARGE(Effort.HIGH, Effort.EXTRA, 60, 5),
    /** Whatever there is, looked over as many times as it takes. */
    HUGE(Effort.HIGH, Effort.MAX, 100, 8);

    private final Effort usual;
    private final Effort most;
    private final int steps;
    private final int helpers;

    Grade(final Effort usual, final Effort most, final int steps, final int helpers) {
        this.usual = usual;
        this.most = most;
        this.steps = steps;
        this.helpers = helpers;
    }

    /** How hard it tries when nobody said. */
    public Effort usual() {
        return usual;
    }

    /** The hardest it can be made to try. */
    public Effort most() {
        return most;
    }

    /** How many steps one question of it takes at most, trying moderately. */
    int steps() {
        return steps;
    }

    /** How many helpers it leads at once. */
    int helpers() {
        return helpers;
    }
}
