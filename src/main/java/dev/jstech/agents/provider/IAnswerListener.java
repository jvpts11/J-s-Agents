/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

/**
 * Who hears an answer as it is written. It is called on the thread the answer is read on, never the game's, and ends
 * with one of {@link #done} and {@link #failed}, once.
 */
public interface IAnswerListener {

    /** More of the agent's words. */
    void words(String more);

    /** The model is thinking, which shows nothing yet. */
    default void thinking() {
    }

    /** It is asking for an action with that tool, whose input is still coming. */
    default void asking(final String tool) {
    }

    /** More of what that tool is given, as the JSON it is, cut anywhere. */
    default void giving(final String more) {
    }

    /** The whole answer. */
    void done(Answer answer);

    /** There is none. */
    void failed(Failure failure);
}
