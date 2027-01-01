/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.provider.IAnswerListener;
import dev.jstech.agents.talk.Question;
import java.util.UUID;

/**
 * What answers an agent: a model of the network, whose tokens are held while it does, and the provider behind it.
 * Everything it tells is told on the game's own thread.
 */
public interface IBrain {

    /** Who hears an answer, and how long the wait for one is. */
    interface IHearing extends IAnswerListener {

        /** Every token of the machine is taken; this many are asked for before this one. */
        void queued(int before);
    }

    /**
     * Which conversation an answer is in: the machine that answers keeps the thread of it on its cards.
     *
     * @param id    the same for all of it
     * @param title what it is called, empty for nothing yet
     */
    record Talk(UUID id, String title) {
    }

    /** The context window of the model that would answer now, in tokens; 0 when none would. */
    long window();

    /**
     * Asks it.
     *
     * @param about the player's question this is a step of; every step of one question carries the same
     * @return what stops it
     */
    Runnable ask(UUID about, Talk talk, Question question, IHearing to);

    /** That conversation is over: whatever a machine keeps of it, it gives back. */
    default void over(final UUID talk) {
    }
}
