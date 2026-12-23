/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import dev.jstech.agents.talk.Message;

/**
 * A provider's whole answer.
 *
 * @param message what the agent says and asks for
 * @param end     why it ended there
 * @param read    how many tokens the provider counted in what it was asked, 0 when it did not say
 * @param written how many it counted in its answer, 0 when it did not say
 */
public record Answer(Message message, End end, long read, long written) {

    /** Why an answer ended. */
    public enum End {
        /** The agent said all it had to. */
        DONE,
        /** It waits for what comes of the actions it asked for. */
        ACTS,
        /** It reached the most an answer takes, or the end of the window. */
        CUT,
        /** The provider would not let its model answer this. */
        DECLINED
    }
}
