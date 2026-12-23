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
    static final TextKey PAUSED = TextKey.of("jsagents.duty.paused",
            "%s could not answer three times in a row and was paused");
    static final TextKey FROM = TextKey.of("jsagents.duty.from", "%s, at work on %s");

    private DutyTexts() {
    }
}
