/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.jstech.testkit.check.ApiUse;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class PromisedApiTest {

    @Test
    void mod_usesOnlyWhatTheSeriesPromises() {
        final ApiUse use = ApiUse.builder()
                .own("dev.jstech.agents")
                .photoOf("core")
                .photoOf("computers")
                .forbid("dev.jstech.industrial", "dev.jstech.space", "dev.jstech.testkit", "dev.jstech.tests")
                .build();

        assertEquals(List.of(), use.problems(Path.of("build", "classes", "java", "main")));
    }
}
