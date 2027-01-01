/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import java.util.List;
import java.util.function.IntConsumer;

/** Something to pick one of, by moving to it or by its number. */
final class Menu {

    private final Object about;
    private final List<String> options;
    private final IntConsumer then;
    private int at;

    /** @param about what it is about, which tells one menu from the next */
    Menu(final Object about, final List<String> options, final IntConsumer then) {
        this.about = about;
        this.options = List.copyOf(options);
        this.then = then;
    }

    /** The same menu, opened at the one that is in use now; at the first where none of them is. */
    Menu from(final int current) {
        at = Math.clamp(current, 0, options.size() - 1);
        return this;
    }

    Object about() {
        return about;
    }

    List<String> options() {
        return options;
    }

    int at() {
        return at;
    }

    void move(final int by) {
        at = Math.floorMod(at + by, options.size());
    }

    /** Picks the one it is at. */
    void pick() {
        then.accept(at);
    }

    /** Picks the one of that number, counted from 1; nothing when there is none. */
    void pick(final int number) {
        if (number >= 1 && number <= options.size()) {
            at = number - 1;
            pick();
        }
    }
}
