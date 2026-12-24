/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import dev.jstech.agents.duty.Duty;
import java.util.List;
import java.util.Objects;

/**
 * Something an agent wants done on the in-game computer it is on. There is no act that reaches the player's real
 * machine: the paths are the game computer's, and the commands go to its prompt.
 */
public sealed interface Act {

    /** The most letters a file is written or changed with at once: a little over what a file of a computer holds. */
    int MOST_TEXT = 33_000;

    /** Lists a folder. */
    record ListFiles(String path) implements Act {
    }

    /** Reads a file: all of it, or {@code lines} lines from the line {@code from}, counted from 1; 0 lines for all. */
    record ReadFile(String path, int from, int lines) implements Act {
    }

    /** Looks for a text in the files under a folder. */
    record SearchFiles(String path, String text) implements Act {
    }

    /** Writes a whole file. */
    record WriteFile(String path, String content) implements Act {
    }

    /** Puts one text in the place of another in a file, where it stands once. */
    record EditFile(String path, String old, String fresh) implements Act {
    }

    record DeleteFile(String path) implements Act {
    }

    record MakeFolder(String path) implements Act {
    }

    /** Types a line at the computer's prompt. */
    record RunCommand(String command) implements Act {
    }

    /** Looks at the computer's screen. */
    record SeeScreen() implements Act {
    }

    /**
     * Makes a picture.
     *
     * @param paid whether a provider's model of pictures makes it, which is paid for; known only where it is done
     */
    record MakePicture(String name, String words, boolean wide, String drawing, boolean paid) implements Act {
    }

    /** Lays a plan before the player, for them to take or not. */
    record PresentPlan(List<String> steps) implements Act {

        public PresentPlan {
            steps = List.copyOf(steps);
        }
    }

    /** Hands a part of the work to an agent of its own. */
    record Delegate(String name, String task, boolean runs) implements Act {
    }

    /** Asks which other agents there are to write to, here and on the networks this one reaches. */
    record ListAgents() implements Act {
    }

    /** Asks another agent for something: one of this computer by its own name, or one deployed, by its address. */
    record AskAgent(String to, String words) implements Act {
    }

    /** Leaves an agent at work on its own. */
    record Deploy(Duty duty) implements Act {
    }

    /** Takes an agent off its work for good. */
    record Retire(String name) implements Act {
    }

    /** Tells the player something, from an agent that works on its own. */
    record Report(String words, boolean urgent) implements Act {
    }

    /** What the model asked for that is nothing it can have: an unknown tool, or an input that does not read. */
    record Unreadable(String why) implements Act {

        public Unreadable {
            Objects.requireNonNull(why, "why");
        }
    }

    /** Whether it changes anything on the computer. */
    default boolean changes() {
        return switch (this) {
            case WriteFile ignored -> true;
            case Deploy ignored -> true;
            case Retire ignored -> true;
            case EditFile ignored -> true;
            case DeleteFile ignored -> true;
            case MakeFolder ignored -> true;
            case RunCommand ignored -> true;
            default -> false;
        };
    }
}
