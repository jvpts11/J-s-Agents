/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.core.gui.layout.GuiLayout;

/**
 * Where everything stands in an agent's window, by the size it is: the list of chats at its left, the conversation in
 * the middle with its head over it and what is written under it, and a project's files at its right when there is room.
 * In a wide window the conversation keeps to a column in the middle, no wider than words are read with ease.
 */
public record WindowLayout(int width, int height, boolean project) {

    /** How wide the panels at the sides are. */
    public static final int SIDE = 112;
    /** How tall the line over the conversation is. */
    public static final int HEAD = 28;
    /** The room of the box the player writes in, with one line of words. */
    public static final int INPUT = 40;
    public static final int MARGIN = 12;
    /** How tall the foot of the list of chats is: whose they are, and what serves them. */
    public static final int FOOT = 32;
    /** The room the files named under what is written take. */
    public static final int CHIPS = 13;
    /** How wide the conversation gets at most, and the page a window opens on. */
    public static final int COLUMN = 440;
    public static final int HOME = 330;
    private static final int MOST_LINES = 4;
    private static final int LINE = 10;
    private static final int LEAST_TALK = 24;
    private static final int LEAST_MIDDLE = 180;
    private static final int NARROW = 260;

    /** How wide the list of chats is: a window too narrow for it goes without. */
    public int side() {
        return width < NARROW ? 0 : SIDE;
    }

    /** How wide the panel of the project is: none in a window with no room for it. */
    public int panel() {
        return project && width - side() - SIDE >= LEAST_MIDDLE ? SIDE : 0;
    }

    public int middleX() {
        return side() + MARGIN + (room() - middleWidth()) / 2;
    }

    public int middleWidth() {
        return Math.min(COLUMN, room());
    }

    /** How many lines what is written grows to before it turns under itself. */
    public int lines() {
        return Math.clamp((height - HEAD - INPUT - CHIPS - LEAST_TALK) / LINE + 1, 1, MOST_LINES);
    }

    public int inputY(final int inputHeight) {
        return height - inputHeight - 6;
    }

    /** Everything that takes room of its own, for a test that nothing stands on anything else. */
    public GuiLayout layout(final int inputHeight) {
        final GuiLayout out = new GuiLayout(width, height);
        if (side() > 0) {
            out.box("chats", 0, 0, side(), height - FOOT);
            out.box("foot", 0, height - FOOT, side(), FOOT);
        }
        if (panel() > 0) {
            out.box("project", width - panel(), 0, panel(), height);
        }
        out.box("head", side(), 0, width - side() - panel(), HEAD);
        out.box("conversation", middleX(), HEAD + 1, middleWidth(), inputY(inputHeight) - HEAD - 5);
        out.box("input", middleX(), inputY(inputHeight), middleWidth(), inputHeight);
        return out;
    }

    private int room() {
        return width - side() - panel() - 2 * MARGIN;
    }
}
