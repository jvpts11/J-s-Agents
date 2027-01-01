/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.model.Brand;
import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;
import java.util.Map;

/** What the agents say they are doing while they work, a line for each: sillier the more they forgot. */
@TextHolder
final class WearTexts {

    static final TextKey BRENT_FRESH = TextKey.of("jsagents.terminal.busy.brent",
            "Versifying...\nRhyming...\nCounting syllables...\nDipping the quill...");
    static final TextKey BRENT_SLEEPY = TextKey.of("jsagents.busy.brent.sleepy",
            "Versifying, sort of...\nRhyming, mostly...\nDipping the other end...");
    static final TextKey BRENT_APART = TextKey.of("jsagents.busy.brent.apart",
            "Moon, spoon, moon...\nRhyming moon with moon...\nCounting the same syllable...");
    static final TextKey BRENT_TONGUE = TextKey.of("jsagents.busy.brent.tongue",
            "Counting to syllable...\nLooking for the ink...\nRhyming orange...");
    static final TextKey BRENT_DIZZY = TextKey.of("jsagents.busy.brent.dizzy",
            "Where was I...\nWho wrote this...\nHolding the paper upside down...");
    static final TextKey BRENT_GONE = TextKey.of("jsagents.busy.brent.gone",
            "Eating the quill...\nBeing a puddle...\nThe...");
    static final TextKey ORION_FRESH = TextKey.of("jsagents.terminal.busy.orion",
            "Stargazing...\nTracing lines...\nLooking closer...\nTwinkling...");
    static final TextKey ORION_SLEEPY = TextKey.of("jsagents.busy.orion.sleepy",
            "Stargazing, eyes shut...\nTracing some of the lines...");
    static final TextKey ORION_APART = TextKey.of("jsagents.busy.orion.apart",
            "Counting the same star...\nLooking closer at the frame...");
    static final TextKey ORION_TONGUE = TextKey.of("jsagents.busy.orion.tongue",
            "Mistaking a lamp for a star...\nTracing a smudge...");
    static final TextKey ORION_DIZZY = TextKey.of("jsagents.busy.orion.dizzy",
            "Which way is up...\nSeeing two moons...");
    static final TextKey ORION_GONE = TextKey.of("jsagents.busy.orion.gone", "It is dark in here...\nBlinking...");
    static final TextKey GFT_FRESH = TextKey.of("jsagents.busy.gft.fresh",
            "Being delighted...\nAdding a smile...\nHaving a great idea...");
    static final TextKey GFT_SLEEPY = TextKey.of("jsagents.busy.gft.sleepy",
            "Being mostly delighted...\nHaving that idea again...");
    static final TextKey GFT_APART = TextKey.of("jsagents.busy.gft.apart",
            "Agreeing with you twice...\nLoving whatever it was...");
    static final TextKey GFT_TONGUE = TextKey.of("jsagents.busy.gft.tongue",
            "Congratulating the wrong person...\nInventing a memory...");
    static final TextKey GFT_DIZZY = TextKey.of("jsagents.busy.gft.dizzy",
            "Great question, what was it...\nSmiling at the wall...");
    static final TextKey GFT_GONE = TextKey.of("jsagents.busy.gft.gone", "Yay...\nWhat a day it is, or is not...");

    private static final Map<Brand, Map<Wear, TextKey>> ALL = Map.of(
            Brand.BRENT, Map.of(Wear.FRESH, BRENT_FRESH, Wear.SLEEPY, BRENT_SLEEPY, Wear.APART, BRENT_APART,
                    Wear.TONGUE, BRENT_TONGUE, Wear.DIZZY, BRENT_DIZZY, Wear.GONE, BRENT_GONE),
            Brand.GFT, Map.of(Wear.FRESH, GFT_FRESH, Wear.SLEEPY, GFT_SLEEPY, Wear.APART, GFT_APART,
                    Wear.TONGUE, GFT_TONGUE, Wear.DIZZY, GFT_DIZZY, Wear.GONE, GFT_GONE),
            Brand.ORION, Map.of(Wear.FRESH, ORION_FRESH, Wear.SLEEPY, ORION_SLEEPY, Wear.APART, ORION_APART,
                    Wear.TONGUE, ORION_TONGUE, Wear.DIZZY, ORION_DIZZY, Wear.GONE, ORION_GONE));

    private WearTexts() {
    }

    static TextKey of(final Brand brand, final Wear wear) {
        return ALL.get(brand).get(wear);
    }
}
