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

    /**
     * Words, in the agent's light marking: paragraphs, and code between lines of three backticks.
     *
     * @param from who else wrote them, as {@code file C:/shop/a.txt}; empty when they are the player's, the agent's or
     *             the mod's own. The model is told such words apart ({@link Quoted})
     */
    record Words(String text, String from) implements Piece {

        public Words {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(from, "from");
        }

        public Words(final String text) {
            this(text, "");
        }
    }

    /** A picture shown to the agent, as the PNG a provider takes; its name says what it is of. */
    record Picture(String name, byte[] png) implements Piece {

        /** What the picture of the whole screen is called. */
        public static final String SCREEN = "screen";
        /** What the name of a window's picture begins with. */
        public static final String WINDOW = "the window ";

        public Picture {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(png, "png");
        }

        /** Whether a picture called that is one the player gave by their own hand, and none the agent looked at. */
        public static boolean isGiven(final String name) {
            return !name.equals(SCREEN) && !name.startsWith(WINDOW);
        }
    }

    /**
     * An action the agent asks for.
     *
     * @param id    the name for this asking, which its answer goes back under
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

    /**
     * What came of an action: what it gave, or why it was not done.
     *
     * @param from where what it gave comes from, as {@code run_command dir}; empty when it is the mod or the player
     *             that says it, as a no is
     */
    record Came(String id, String text, boolean failed, String from) implements Piece {

        public Came {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(from, "from");
        }

        public Came(final String id, final String text, final boolean failed) {
            this(id, text, failed, "");
        }
    }

    /**
     * What a provider's model thought before it answered, kept as it came, since the provider wants it back untouched
     * while the same turn goes on. It means nothing to any other provider and is never kept on a disk.
     *
     * @param wire  the form of the provider it came from
     * @param json  what of it goes back, as an object
     * @param maker which provider, address and model it came from, as a word that says nothing else; empty until known
     */
    record Thought(String wire, String json, String maker) implements Piece {

        /* The form whose thoughts are signed for exactly the conversation they came of. */
        private static final String SIGNED = "anthropic";

        public Thought {
            Objects.requireNonNull(wire, "wire");
            Objects.requireNonNull(json, "json");
            Objects.requireNonNull(maker, "maker");
        }

        public Thought(final String wire, final String json) {
            this(wire, json, "");
        }

        /** Whether it is refused once anything that stood before it is another. */
        public boolean bound() {
            return wire.equals(SIGNED);
        }
    }
}
