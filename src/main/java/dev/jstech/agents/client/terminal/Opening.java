/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.model.Effort;
import java.util.Optional;

/**
 * What an agent's command was typed with: the folder it works in, how hard it is to try when that was said, and what
 * it is asked, which may be nothing yet.
 */
record Opening(String folder, Optional<Effort> effort, String request) {

    /* What stands before how hard it is to try, ahead of the request. */
    private static final String EFFORT = "--effort";

    /** Reads what the command left for its program: the folder, and on the lines under it what was typed. */
    static Opening of(final String argument) {
        final String[] told = argument.split("\n", 2);
        final String typed = told.length > 1 ? told[1].strip() : "";
        final String[] parts = typed.split("\\s+", 3);
        final Optional<Effort> effort = parts.length > 1 && parts[0].equals(EFFORT) ? Effort.of(parts[1])
                : Optional.empty();
        return effort.isEmpty() ? new Opening(told[0], effort, typed)
                : new Opening(told[0], effort, parts.length > 2 ? unquoted(parts[2].strip()) : "");
    }

    private static String unquoted(final String text) {
        final boolean quoted = text.length() > 1 && text.startsWith("\"")
                && text.indexOf('"', 1) == text.length() - 1;
        return quoted ? text.substring(1, text.length() - 1) : text;
    }
}
