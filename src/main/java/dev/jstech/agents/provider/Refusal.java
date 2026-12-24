/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

/**
 * What a provider said instead of answering, as it is learned from.
 *
 * @param failure what of it the player is told
 * @param param   the part of the question it is about, by its own name, empty when it names none
 * @param words   all it said, more than a player is shown
 */
record Refusal(Failure failure, String param, String words) {

    /** A failure nobody said anything about. */
    static Refusal of(final Failure.Kind kind) {
        return new Refusal(Failure.of(kind), "", "");
    }
}
