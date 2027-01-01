/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Diff;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Whether what an agent did since its player spoke is worth somebody else looking over before it says it is done: work
 * written over several files, or much of it in one. A command run, an item crafted or a few lines changed is not: a
 * second look at each of those is a wait for nothing, and a player who wants one has only to ask for it.
 */
final class SecondLook {

    private final Set<String> files = new HashSet<>();
    private int lines;

    /* How many files changed, or lines of them, make work worth a second look. */
    static final int MANY_FILES = 3;
    static final int MANY_LINES = 120;

    /** Its player spoke, or it was looked over: what it did before is no part of the next look. */
    void begins() {
        files.clear();
        lines = 0;
    }

    /** It did that, {@code diff} what changed in the file it names. */
    void did(final Act act, final Optional<Diff> diff) {
        final String file = switch (act) {
            case Act.WriteFile write -> write.path();
            case Act.EditFile edit -> edit.path();
            default -> "";
        };
        if (!file.isEmpty()) {
            files.add(file);
            lines += diff.map(each -> each.added() + each.removed()).orElse(0);
        }
    }

    /** Whether there is enough of it to be worth a look now. */
    boolean worth() {
        return files.size() >= MANY_FILES || lines >= MANY_LINES;
    }
}
