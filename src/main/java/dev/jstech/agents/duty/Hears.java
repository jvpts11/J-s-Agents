/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.duty;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Whose letters an agent left at work answers. */
public enum Hears {
    /** It is woken by the clock alone. */
    NOBODY,
    /** The other agents of the player who left it there. */
    MINE,
    /** Those, and any player's on the same network. */
    NETWORK,
    /** Whoever can reach it, from another network too. */
    ANYBODY;

    /** Its name in a request and in the world's files. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The one of that name, or empty when there is none. */
    public static Optional<Hears> of(final String id) {
        return Arrays.stream(values()).filter(each -> each.id().equalsIgnoreCase(id.strip())).findFirst();
    }
}
