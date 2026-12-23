/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import dev.jstech.agents.model.Effort;
import java.util.List;
import java.util.Objects;

/**
 * Everything a provider is asked at once: who the agent is, the conversation so far and the tools it has.
 *
 * <p>Who the agent is and its tools stay the same for as long as a conversation lasts. A provider's model may bind what
 * it thought to exactly what came before it, and refuses the conversation when any of that changed since.
 *
 * @param system     who the agent is and how it works
 * @param messages   the conversation, the oldest first, the player's last
 * @param tools      the tools it may ask for
 * @param mostAnswer the most tokens one answer takes
 * @param effort     how hard the model is asked to try
 */
public record Question(String system, List<Message> messages, List<ToolSpec> tools, int mostAnswer, Effort effort) {

    public Question {
        Objects.requireNonNull(system, "system");
        Objects.requireNonNull(effort, "effort");
        messages = List.copyOf(messages);
        tools = List.copyOf(tools);
        if (mostAnswer < 1) {
            throw new IllegalArgumentException("an answer has room for a token at least: " + mostAnswer);
        }
    }

    /** One that asks nothing and only holds a message, for an answer to be written as a question is. */
    public static Question holding(final Message message) {
        return new Question("", List.of(message), List.of(), 1, Effort.MEDIUM);
    }

    /** The same question for an answer of no more than that many tokens. */
    public Question within(final int most) {
        return most >= mostAnswer ? this : new Question(system, messages, tools, most, effort);
    }

    /** The same question, tried no harder than that. */
    public Question trying(final Effort most) {
        return new Question(system, messages, tools, mostAnswer, effort.atMost(most));
    }

    /** The same question over other messages. */
    public Question over(final List<Message> others) {
        return new Question(system, others, tools, mostAnswer, effort);
    }
}
