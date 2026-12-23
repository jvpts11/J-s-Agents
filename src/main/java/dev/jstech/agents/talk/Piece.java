/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import java.util.Objects;

/** One piece of a message: words, a picture, an action the agent asks for, or what came of one. */
public sealed interface Piece {

    /** Words, in the agent's light marking: paragraphs, and code between lines of three backticks. */
    record Words(String text) implements Piece {

        public Words {
            Objects.requireNonNull(text, "text");
        }
    }

    /** A picture shown to the agent, as the PNG a provider takes. */
    record Picture(String name, byte[] png) implements Piece {

        public Picture {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(png, "png");
        }
    }

    /**
     * An action the agent asks for.
     *
     * @param id    the provider's own name for this asking, which its answer goes back under
     * @param tool  the tool's name
     * @param input what the tool is given, a JSON object as text
     */
    record Asks(String id, String tool, String input) implements Piece {

        public Asks {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(tool, "tool");
            Objects.requireNonNull(input, "input");
        }
    }

    /** What came of an action: what it gave, or why it was not done. */
    record Came(String id, String text, boolean failed) implements Piece {

        public Came {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(text, "text");
        }
    }

    /**
     * What a provider's model thought before it answered, kept exactly as it came, since the provider wants it back
     * untouched while the same turn goes on. It means nothing to any other provider and is never kept on a disk.
     *
     * @param wire the format of the provider it came from
     * @param json the block as it came
     */
    record Thought(String wire, String json) implements Piece {

        public Thought {
            Objects.requireNonNull(wire, "wire");
            Objects.requireNonNull(json, "json");
        }
    }
}
