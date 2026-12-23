/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import java.util.Locale;
import java.util.Optional;

/** The two forms the providers' services are spoken to in; every provider speaks at least one of them. */
public enum WireFormat {

    ANTHROPIC("anthropic", "Anthropic", new AnthropicWire()),
    OPENAI("openai", "OpenAI", new OpenAiWire());

    private final String id;
    private final String shown;
    private final IWire wire;

    WireFormat(final String id, final String shown, final IWire wire) {
        this.id = id;
        this.shown = shown;
        this.wire = wire;
    }

    /** The form of that name in a settings file, whatever its case. */
    public static Optional<WireFormat> named(final String name) {
        final String wanted = name.strip().toLowerCase(Locale.ROOT);
        for (final WireFormat each : values()) {
            if (each.id.equals(wanted)) {
                return Optional.of(each);
            }
        }
        return Optional.empty();
    }

    /** Its name in a settings file. */
    public String id() {
        return id;
    }

    /** Its name on a screen, which is its maker's and is never translated. */
    public String shown() {
        return shown;
    }

    IWire wire() {
        return wire;
    }
}
