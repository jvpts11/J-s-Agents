/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Drawing;
import dev.jstech.agents.talk.Piece;
import java.util.Optional;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

/**
 * What an agent does things with: the in-game computer it is on, with the rights of the player at it. What came of an
 * act is told on the game's own thread, once; by then the player may have stopped the agent.
 */
public interface IHands {

    /** What a read says of a file that is not there, and of none that is but cannot be read. */
    String NO_FILE = "There is no such file.";

    /**
     * What came of an act.
     *
     * @param ok      whether it was done
     * @param text    what it gave, or why it was not done
     * @param picture what was seen, for a look at the screen
     * @param drawing what was made, for a picture
     * @param strange whether it holds words of somebody who is not the agent's own player, as another player's agent or
     *                a site: after them the agent asks again before what it had leave for
     */
    record Outcome(boolean ok, String text, Optional<Piece.Picture> picture, Optional<Drawing> drawing,
                   boolean strange) {

        public static Outcome of(final boolean ok, final String text) {
            return new Outcome(ok, text, Optional.empty(), Optional.empty(), false);
        }

        /** The same, holding a stranger's words. */
        public Outcome ofAStranger() {
            return new Outcome(ok, text, picture, drawing, true);
        }
    }

    /** The folder the agent works in, whole, as the computer writes it. */
    String folder();

    /** The folder of whoever the computer is, which {@code ~} stands for; empty when nobody knows. */
    default String home() {
        return "";
    }

    /** Whether a picture made here is paid for, as one a provider makes is. */
    default boolean paints() {
        return false;
    }

    /** Does that, its path whole. A file read comes back as it is in the file. */
    void act(Act act, Consumer<Outcome> then);

    /**
     * Writes a whole file in the place of what it held when the agent read it.
     *
     * @param before what it held, or null for a file that was not there; when it holds something else by now, nothing
     *               is written
     */
    void write(String path, String content, @Nullable String before, Consumer<Outcome> then);

    /** Stops whatever is under way, a command that takes its time above all. */
    void stop();

    /** Stops the commands left running in the background too: whoever could look at them is gone. */
    default void letGo() {
        stop();
    }
}
