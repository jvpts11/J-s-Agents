/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;

/** What is said of the deployed agents outside their own words. */
@TextHolder
final class DutyTexts {

    static final TextKey DEPLOYED = TextKey.of("jsagents.duty.deployed", "%s left %s at work here");
    static final TextKey RETIRED = TextKey.of("jsagents.duty.retired", "%s took %s off its work");
    static final TextKey HELD = TextKey.of("jsagents.duty.held", "%s paused %s");
    static final TextKey PAUSED = TextKey.of("jsagents.duty.paused",
            "%s could not answer three times in a row and was paused");
    static final TextKey SHUT_OUT = TextKey.of("jsagents.duty.shut_out",
            "%s was paused: this computer takes no work from other computers any more");
    static final TextKey NOT_WELCOME = TextKey.of("jsagents.duty.not_welcome",
            "%s was paused: its player may not play here any more");
    static final TextKey FROM = TextKey.of("jsagents.duty.from", "%s, at work on %s");
    static final TextKey AFTER_LETTER = TextKey.of("jsagents.duty.after_letter", "%s (after a letter from %s)");
    static final TextKey LEFT_HERE = TextKey.of("jsagents.duty.left_here", "An agent was left at work here");
    static final TextKey LEFT_BY = TextKey.of("jsagents.duty.left_by", "%s left %s from another computer");

    private DutyTexts() {
    }
}
