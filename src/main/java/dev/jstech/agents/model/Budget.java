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
 * @param steps   how many times the real model is asked before the answer has to end
 * @param answer  the most tokens of one step, what it thinks among them
 * @param reads   the most letters of a file or of what a command printed that it is shown at once
 * @param helpers how many helpers it leads at once
 * @param reviews how many times what it changed is looked over before it calls it done
 */
public record Budget(Effort effort, int steps, int answer, int reads, int helpers, int reviews) {

    /** The most tokens any step takes. */
    public static final int MOST_ANSWER = 65_536;
    private static final int K = 1_024;
    private static final int LETTERS = 8_000;
    /* A helper has one part of the work, and half the steps for it. */
    private static final int HELPER = 2;

    /** What an answer of {@code model} may take, trying as hard as {@code asked}. */
    public static Budget of(final AgentModel model, final Effort asked) {
        final Grade grade = model.grade();
        final Effort effort = asked.atMost(grade.most());
        return new Budget(effort, steps(grade.steps(), effort), answer(effort), reads(grade), grade.helpers(),
                reviews(grade, effort));
    }

    /** What a helper of whoever has this may take: it leads none itself, and nobody looks over what it found. */
    public Budget ofHelper() {
        return new Budget(effort, Math.max(1, steps / HELPER), answer, reads, 0, 0);
    }

    /** The same with nobody to look over what was changed. */
    public Budget unseen() {
        return new Budget(effort, steps, answer, reads, helpers, 0);
    }

    private static int steps(final int moderately, final Effort effort) {
        return switch (effort) {
            case LOW -> moderately / 2;
            case MEDIUM -> moderately;
            case HIGH -> moderately * 3 / 2;
            case EXTRA -> moderately * 2;
            case MAX -> moderately * 3;
        };
    }

    /** The most tokens one step takes, trying that hard. */
    public static int answer(final Effort effort) {
        return switch (effort) {
            case LOW -> 4 * K;
            case MEDIUM -> 8 * K;
            case HIGH -> 16 * K;
            case EXTRA -> 32 * K;
            case MAX -> MOST_ANSWER;
        };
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
