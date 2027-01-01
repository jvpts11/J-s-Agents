/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.model.Brand;
import java.util.Arrays;
import net.minecraft.Util;

/**
 * How worn an agent is by how often its conversation was pressed into its memory: it says sillier things while it works,
 * and Brent Code's drop of ink looks the part. {@code /clear} gives it all back.
 */
public enum Wear {

    FRESH(0),
    SLEEPY(1),
    APART(2),
    TONGUE(3),
    DIZZY(5),
    GONE(8);

    private final int from;

    private static final int VERB = 2_400;

    Wear(final int from) {
        this.from = from;
    }

    /** That of an agent whose conversation was pressed so many times. */
    public static Wear of(final int pressed) {
        return Arrays.stream(values()).filter(each -> each.from <= pressed).reduce(FRESH, (one, next) -> next);
    }

    /** What an agent worn so says it is doing now: another thing every few seconds. */
    public String verb(final Brand brand) {
        final String[] all = AgentTexts.say(WearTexts.of(brand, this)).split("\n");
        return all[(int) (Util.getMillis() / VERB % all.length)];
    }
}
