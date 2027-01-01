/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.talk.Piece;
import java.util.HashMap;
import java.util.Map;

/**
 * Tells an agent that goes round in circles: one that asks for the very same thing and is told the very same, again
 * and again. No number of steps ends an answer, and this is what ends one that gets nowhere.
 */
final class Again {

    /* What failed since anything last went well, each with how often it did, the same way. */
    private final Map<String, Integer> failed = new HashMap<>();
    private String last = "";
    private int same;
    /* Whether the last one was counted in the answer it was asked for in: one that asks twice at once asks once. */
    private boolean counted;

    /** How often the same thing may fail the same way. */
    static final int FAILURES = 6;
    /* How often it may go well the same way, one time right after another: a machine at work is looked at for a while. */
    private static final int LOOKS = 40;
    private static final int WARNED = 3;

    /** Another answer begins. */
    void next() {
        counted = false;
    }

    /** What came of that asking; whether it is one time too many. */
    boolean stuck(final Piece.Asks asks, final boolean ok, final String text) {
        final String key = asks.tool() + '\n' + asks.input() + '\n' + text;
        if (!ok) {
            last = "";
            return failed.merge(key, 1, Integer::sum) >= FAILURES;
        }
        failed.clear();
        same = !key.equals(last) ? 1 : counted ? same : same + 1;
        last = key;
        counted = true;
        return same >= LOOKS;
    }

    /** What the agent is told beside what came of it when it asked for the same in vain before; empty for nothing. */
    String warning(final Piece.Asks asks, final String text) {
        final int times = failed.getOrDefault(asks.tool() + '\n' + asks.input() + '\n' + text, 0);
        return times < WARNED ? "" : "\n[This was asked for " + times + " times now and failed the same way each time."
                + " Asking for it again changes nothing: find out why, or do it another way.]";
    }
}
