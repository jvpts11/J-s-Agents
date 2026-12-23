/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

/** What stands in the middle of an agent's window. */
enum Page {
    CHAT,
    /** The chat, every request of it for a picture. */
    IMAGES,
    /** The pictures saved. */
    LIBRARY,
    /** The agents left at work. */
    DUTIES,
    /** A project being written down. */
    PROJECT
}
