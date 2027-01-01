/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.model;

/**
 * What one answer may take: the model's grade and the effort asked of it, worked out.
 *
 * @param effort  how hard it tries, held to what the model can
 * @param steps   how many times the real model is asked before the answer has to end; 0 for as often as it takes
 * @param reads   the most letters of a file or of what a command printed that it is shown at once
 * @param helpers how many helpers it leads at once
 * @param reviews how many times what it changed is looked over before it calls it done
 * @param memory  about how many tokens it keeps of a conversation when it is pressed into its memory
 * @param wits    how many times a conversation is pressed before it tries one step less hard
 */
public record Budget(Effort effort, int steps, int reads, int helpers, int reviews, int memory, int wits) {

    /**
     * The most tokens any one answer takes, whatever the effort: how hard a model tries says how much it thinks, and
     * never cuts what it writes. A provider that lets less says so, and is asked for that much from then on.
     */
    public static final int MOST_ANSWER = 65_536;
    private static final int LETTERS = 8_000;
    private static final int LEAST_MEMORY = 200;

    /** What an answer of {@code model} may take, trying as hard as {@code asked}. */
    public static Budget of(final AgentModel model, final Effort asked) {
        final Grade grade = model.grade();
        final Effort effort = asked.atMost(grade.most());
        return new Budget(effort, 0, reads(grade), grade.helpers(), reviews(grade, effort), grade.memory(),
                grade.wits());
    }

    /** The most tokens one step takes. */
    public int answer() {
        return MOST_ANSWER;
    }

    /** The same, held to that many steps; 0 for as many as it takes. */
    public Budget within(final int most) {
        return new Budget(effort, most, reads, helpers, reviews, memory, wits);
    }

    /** What a helper of whoever has this may take: it leads none itself, and nobody looks over what it found. */
    public Budget ofHelper() {
        return new Budget(effort, steps, reads, 0, 0, memory, wits);
    }

    /** The same with nobody to look over what was changed. */
    public Budget unseen() {
        return new Budget(effort, steps, reads, helpers, 0, memory, wits);
    }

    /**
     * The same for one whose conversation was pressed into its memory {@code times} times: it keeps less of it each
     * time, and every so many it tries a step less hard, leads a helper less, and has nobody look over its work.
     */
    public Budget duller(final int times) {
        if (times <= 0) {
            return this;
        }
        final int less = times / Math.max(1, wits);
        return new Budget(effort.lower(less), steps, reads, helpers == 0 ? 0 : Math.max(1, helpers - less),
                less > 0 ? 0 : reviews, Math.max(LEAST_MEMORY, memory * 2 / (2 + times)), wits);
    }

    private static int reads(final Grade grade) {
        return switch (grade) {
            case SMALL -> LETTERS;
            case MEDIUM -> 2 * LETTERS;
            case LARGE -> 3 * LETTERS;
            case HUGE -> 4 * LETTERS;
        };
    }

    private static int reviews(final Grade grade, final Effort effort) {
        if (effort.compareTo(Effort.HIGH) < 0) {
            return 0;
        }
        return switch (grade) {
            case SMALL, MEDIUM -> 0;
            case LARGE -> 1;
            case HUGE -> effort == Effort.MAX ? 2 : 1;
        };
    }
}
