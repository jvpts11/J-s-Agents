/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.talk.Piece;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Something the player said while an agent was at work, which waits its turn: the agent reads it between two steps, or
 * once it is done.
 *
 * @param attached the files that go with it
 * @param screen   the computer's screen as it was when they said it, or null when they do not share it
 * @param goal     whether it is a goal rather than something to do, which waits for the end of what is under way
 */
public record Waiting(String words, List<AgentRun.Attached> attached, @Nullable Piece.Picture screen, boolean goal) {

    public Waiting {
        words = words.strip();
        attached = List.copyOf(attached);
    }

    /** Whether there is nothing in it. */
    boolean empty() {
        return words.isBlank() && attached.isEmpty();
    }
}
