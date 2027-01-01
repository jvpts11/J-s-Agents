/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.content;

import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Effort;
import java.util.Set;

/** The words that stand before what an agent is asked at a prompt, and say how it is to work. */
public final class AgentOptions {

    public static final String EFFORT = "--effort";
    public static final String PLAN = "--plan";
    public static final String EDITS = "--edits";
    public static final String AUTO = "--auto";
    public static final String GOAL = "--goal";
    public static final String CONTINUE = "--continue";
    public static final String CONTINUE_SHORT = "-c";
    public static final String RESUME = "--resume";
    public static final String RESUME_SHORT = "-r";
    public static final String PRINT = "--print";
    public static final String PRINT_SHORT = "-p";

    private static final Set<String> EVERYBODY = Set.of(EDITS, AUTO, GOAL, CONTINUE, CONTINUE_SHORT);
    /* What only one that stays in the terminal can do. */
    private static final Set<String> STAYS = Set.of(RESUME, RESUME_SHORT, PRINT, PRINT_SHORT);

    private AgentOptions() {
    }

    /** The first word of what was typed after that agent's command that means nothing to it, or empty for none. */
    public static String wrong(final Brand brand, final String typed) {
        String rest = typed.strip();
        while (rest.startsWith("-") && rest.length() > 1) {
            final String[] parts = rest.split("\\s+", 2);
            rest = parts.length > 1 ? parts[1].strip() : "";
            if (parts[0].equals(EFFORT)) {
                final String[] hard = rest.split("\\s+", 2);
                if (Effort.of(hard[0]).isEmpty()) {
                    return (EFFORT + " " + hard[0]).strip();
                }
                rest = hard.length > 1 ? hard[1].strip() : "";
            } else if (!EVERYBODY.contains(parts[0]) && !(brand != Brand.GFT && STAYS.contains(parts[0]))
                    && !(brand == Brand.BRENT && parts[0].equals(PLAN))) {
                return parts[0];
            }
        }
        return "";
    }
}
