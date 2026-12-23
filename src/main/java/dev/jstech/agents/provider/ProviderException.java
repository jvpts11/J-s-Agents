/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import java.io.IOException;

/** A provider that gave no answer, and why. */
public final class ProviderException extends IOException {

    private final transient Failure failure;

    public ProviderException(final Failure failure) {
        super(failure.kind() + (failure.detail().isEmpty() ? "" : ": " + failure.detail()));
        this.failure = failure;
    }

    public Failure failure() {
        return failure;
    }
}
