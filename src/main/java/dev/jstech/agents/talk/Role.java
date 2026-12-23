/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

/** Whose turn a message is. */
public enum Role {

    /** The player, and what came of the actions the agent took, which go back to it as if the player said them. */
    PLAYER,

    /** The agent. */
    AGENT
}
