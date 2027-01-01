/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.run.Entry;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;

/**
 * Has an agent's words appear a little at a time, evenly, however they come: a provider sends them in lumps, some all of
 * an answer at once. What was there before anybody looked is there whole.
 */
public final class Reveal {

    private final Map<Entry.Wrote, Shown> all = new WeakHashMap<>();

    /* So many letters a second at least, and all that is behind within so long. */
    private static final double LEAST = 90.0;
    private static final double BEHIND = 0.35;
    private static final double MILLIS = 1_000.0;

    /** How far one of them is, and when it was last looked at. */
    private static final class Shown {

        private double letters;
        private long at;
    }

    /** As much of it as is to be seen now; {@code goes} is whether it is still being written. */
    public String of(final Entry.Wrote wrote, final boolean goes) {
        final String words = wrote.words();
        final long now = Util.getMillis();
        Shown so = all.get(wrote);
        if (so == null) {
            so = new Shown();
            so.at = now;
            so.letters = goes ? 0.0 : words.length();
            all.put(wrote, so);
        }
        final double left = words.length() - so.letters;
        if (left > 0.0) {
            so.letters = Math.min(words.length(), so.letters
                    + Math.max(LEAST, left / BEHIND) * (now - so.at) / MILLIS);
        }
        so.at = now;
        final int shown = (int) Math.min(words.length(), so.letters);
        // Never between the two halves of one letter.
        return shown >= words.length() ? words : words.substring(0, shown > 0
                && Character.isHighSurrogate(words.charAt(shown - 1)) ? shown - 1 : shown);
    }
}
