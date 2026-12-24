/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.model.Budget;

/**
 * How often a provider is asked over one question of the player's, by the agent and by everybody it sets to work for
 * it. Each of them has steps of its own, so without one count for them all a question would have no end the player was
 * told of.
 */
final class Steps {

    private int left;

    /** How many times over an agent's own steps all of them together take, as the handbook tells the player. */
    static final int TIMES = 2;

    Steps(final Budget budget) {
        this.left = budget.steps() * TIMES;
    }

    /** Takes one. */
    void take() {
        left--;
    }

    /** Whether there are any left for whoever helps: the last ones are the agent's, to say how it stands. */
    boolean spent() {
        return left <= 1;
    }
}
