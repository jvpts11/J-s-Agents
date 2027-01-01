/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * How much an agent does before it asks its player, as the player set it: each lets it do more than the one before it,
 * but {@link #PLAN}, which lets it change nothing at all.
 */
public enum Mode {

    /** Every change and every command is shown to the player before it is made. */
    ASK("ask"),
    /** Files are changed without asking; a deletion and a command are asked about. */
    EDITS("edits"),
    /** Only reads, and shows what it would do. */
    PLAN("plan"),
    /** Goes on by itself until it is done and asks about nothing: files, commands, queries, other machines. */
    AUTO("auto");

    private final String id;

    Mode(final String id) {
        this.id = id;
    }

    /** Its name in files, at a prompt and in the keys of its texts. */
    public String id() {
        return id;
    }

    /** The one after it among {@code all}, the first again after the last. */
    public Mode next(final List<Mode> all) {
        return all.get((all.indexOf(this) + 1) % all.size());
    }

    /** The one of that name, or empty for none. */
    public static Optional<Mode> of(final String name) {
        final String wanted = name.strip().toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(each -> each.id.equals(wanted)).findFirst();
    }
}
