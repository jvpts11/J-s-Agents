/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.model;

import java.util.List;

/**
 * The three agents and the houses that make them. The names are brands of the game's world, the same in every language.
 */
public enum Brand {

    /** Neurotic's, the best at code and at long tasks. */
    BRENT("brent", "Brent", "Neurotic", "Brent Code", "1.4", "brent"),
    /** ClosedAI's, the one that makes pictures. */
    GFT("gft", "GFT", "ClosedAI", "tome", "0.9", "tome"),
    /** Doodle's, with the largest window, and the one that sees the screen. */
    ORION("orion", "Orion", "Doodle", "Orion-CLI", "2.1", "orion");

    private final String id;
    private final String shown;
    private final String house;
    private final String terminal;
    private final String version;
    private final String command;

    Brand(final String id, final String shown, final String house, final String terminal, final String version,
          final String command) {
        this.id = id;
        this.shown = shown;
        this.house = house;
        this.terminal = terminal;
        this.version = version;
        this.command = command;
    }

    /** Its name in files and in ids. */
    public String id() {
        return id;
    }

    /** The agent's name, as every screen shows it. */
    public String shown() {
        return shown;
    }

    /** The house that makes it. */
    public String house() {
        return house;
    }

    /** The name of its program for the terminal. */
    public String terminal() {
        return terminal;
    }

    /** That program's version. */
    public String version() {
        return version;
    }

    /** What is typed at a prompt to open that program. */
    public String command() {
        return command;
    }

    /** Its models, from the smallest. */
    public List<AgentModel> models() {
        return AgentModels.ALL.stream().filter(model -> model.brand() == this).toList();
    }
}
