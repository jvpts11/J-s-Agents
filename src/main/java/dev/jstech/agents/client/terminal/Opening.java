/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.model.Effort;
import dev.jstech.computers.api.client.ITerminal;
import java.util.Optional;

/**
 * What an agent's command was typed with: the folder it works in, how hard it is to try when that was said, what it is
 * asked, which may be nothing yet, and whether the player typed all that themself. The words come back from the server,
 * so an agent asks nothing on them alone when they are not the ones that stand in the line the player typed: they are
 * shown, and wait for a key of the player's.
 */
record Opening(String folder, Optional<Effort> effort, String request, boolean typed) {

    /* What stands before how hard it is to try, ahead of the request. */
    private static final String EFFORT = "--effort";

    /** Reads what the terminal was opened with. */
    static Opening of(final ITerminal terminal) {
        return of(terminal.argument(), terminal.typedLine());
    }

    /** Reads what the command left for its program, the folder and what was typed under it, against {@code line}. */
    static Opening of(final String argument, final String line) {
        final String[] told = argument.split("\n", 2);
        final String said = told.length > 1 ? told[1].strip() : "";
        final boolean typed = spaced(line).contains(spaced(said));
        final String[] parts = said.split("\\s+", 3);
        final Optional<Effort> effort = parts.length > 1 && parts[0].equals(EFFORT) ? Effort.of(parts[1])
                : Optional.empty();
        if (effort.isEmpty()) {
            return new Opening(told[0], effort, said, typed);
        }
        return new Opening(told[0], typed ? effort : Optional.empty(), parts.length > 2 ? unquoted(parts[2].strip())
                : "", typed);
    }

    private static String unquoted(final String text) {
        final boolean quoted = text.length() > 1 && text.startsWith("\"")
                && text.indexOf('"', 1) == text.length() - 1;
        return quoted ? text.substring(1, text.length() - 1) : text;
    }

    private static String spaced(final String text) {
        return text.strip().replaceAll("\\s+", " ");
    }
}
