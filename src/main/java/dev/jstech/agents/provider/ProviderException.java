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

    private final transient Refusal refusal;

    public ProviderException(final Failure failure) {
        this(new Refusal(failure, "", failure.detail()));
    }

    ProviderException(final Refusal refusal) {
        super(refusal.failure().kind() + (refusal.failure().detail().isEmpty() ? ""
                : ": " + refusal.failure().detail()));
        this.refusal = refusal;
    }

    public Failure failure() {
        return refusal.failure();
    }

    Refusal refusal() {
        return refusal;
    }
}
