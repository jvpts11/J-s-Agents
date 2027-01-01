/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.act.Mode;
import dev.jstech.agents.content.AgentOptions;
import dev.jstech.agents.model.Effort;
import dev.jstech.computers.api.client.ITerminal;
import java.util.Optional;

/**
 * What an agent's command was typed with: the folder it works in, what was said of how it is to work, what it is asked,
 * which may be nothing yet, and whether the player typed all that themself. The words come back from the server, so an
 * agent asks nothing on them alone when they are not the ones that stand in the line the player typed: they are shown,
 * and wait for a key of the player's.
 *
 * @param how what was said before the request; nothing of it holds when the player did not type it
 */
record Opening(String folder, How how, String request, boolean typed) {

    /**
     * How the agent is to work, as far as it was said.
     *
     * @param goal   whether the request is a goal
     * @param goesOn whether it goes on with the last conversation of the folder
     * @param picks  whether the player picks which one to go on with
     * @param prints whether it does what is asked and gives the prompt back
     */
    record How(Optional<Effort> effort, Optional<Mode> mode, boolean goal, boolean goesOn, boolean picks,
               boolean prints) {

        static final How USUAL = new How(Optional.empty(), Optional.empty(), false, false, false, false);
    }

    /** Reads what the terminal was opened with. */
    static Opening of(final ITerminal terminal) {
        return of(terminal.argument(), terminal.typedLine());
    }

    /** Reads what the command left for its program, the folder and what was typed under it, against {@code line}. */
    static Opening of(final String argument, final String line) {
        final String[] told = argument.split("\n", 2);
        final String said = told.length > 1 ? told[1].strip() : "";
        final boolean typed = spaced(line).contains(spaced(said));
        How how = How.USUAL;
        String rest = said;
        while (rest.startsWith("-") && rest.length() > 1) {
            final String[] parts = rest.split("\\s+", 2);
            final String after = parts.length > 1 ? parts[1].strip() : "";
            if (parts[0].equals(AgentOptions.EFFORT)) {
                final String[] hard = after.split("\\s+", 2);
                final Optional<Effort> effort = Effort.of(hard[0]);
                if (effort.isEmpty()) {
                    // What stands there is no effort, so all of it is what the agent is asked.
                    break;
                }
                how = new How(effort, how.mode(), how.goal(), how.goesOn(), how.picks(), how.prints());
                rest = hard.length > 1 ? hard[1].strip() : "";
            } else {
                final How next = one(how, parts[0]);
                if (next == null) {
                    break;
                }
                how = next;
                rest = after;
            }
        }
        return new Opening(told[0], typed ? how : How.USUAL, how == How.USUAL ? rest : unquoted(rest), typed);
    }

    /* The same with what that word says of it, or null when it says nothing. */
    private static How one(final How so, final String word) {
        return switch (word) {
            case AgentOptions.PLAN -> new How(so.effort(), Optional.of(Mode.PLAN), so.goal(), so.goesOn(), so.picks(),
                    so.prints());
            case AgentOptions.EDITS -> new How(so.effort(), Optional.of(Mode.EDITS), so.goal(), so.goesOn(), so.picks(),
                    so.prints());
            case AgentOptions.AUTO -> new How(so.effort(), Optional.of(Mode.AUTO), so.goal(), so.goesOn(), so.picks(),
                    so.prints());
            case AgentOptions.GOAL -> new How(so.effort(), so.mode(), true, so.goesOn(), so.picks(), so.prints());
            case AgentOptions.CONTINUE, AgentOptions.CONTINUE_SHORT -> new How(so.effort(), so.mode(), so.goal(), true,
                    so.picks(), so.prints());
            case AgentOptions.RESUME, AgentOptions.RESUME_SHORT -> new How(so.effort(), so.mode(), so.goal(),
                    so.goesOn(), true, so.prints());
            case AgentOptions.PRINT, AgentOptions.PRINT_SHORT -> new How(so.effort(), so.mode(), so.goal(),
                    so.goesOn(), so.picks(), true);
            default -> null;
        };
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
