/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import java.util.Objects;

/**
 * A tool as the model is told of it.
 *
 * @param name        its name, lower case with underscores
 * @param description what it does and when to use it
 * @param schema      what it takes, as a JSON schema of an object
 */
public record ToolSpec(String name, String description, String schema) {

    public ToolSpec {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(schema, "schema");
    }
}
