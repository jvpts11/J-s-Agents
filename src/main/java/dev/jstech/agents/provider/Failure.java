/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import java.util.Objects;

/**
 * Why there is no answer.
 *
 * @param kind   what kind of failure it is, which is what the agent says of it
 * @param detail the provider's own words about it, empty when it said none
 */
public record Failure(Kind kind, String detail) {

    /** The most of a provider's words kept, which is enough to understand it and not a page. */
    private static final int MOST_DETAIL = 300;

    /** The kinds of failure a player can do something different about. */
    public enum Kind {
        /** The provider refused the key. */
        KEY_REFUSED,
        /** The account behind the key has no credit left, or reached the limit set on it. */
        NO_CREDIT,
        /** The provider knows no model of that name, or serves nothing at that address. */
        NO_MODEL,
        /** The conversation is longer than the real model takes. */
        TOO_LONG,
        /** Asked too often; the provider wants a pause. */
        TOO_MANY,
        /** The provider has more to do than it can. */
        OVERLOADED,
        /** Something broke on the provider's side. */
        BROKEN,
        /** Nobody answered at that address. */
        UNREACHABLE,
        /** It stopped answering midway, or never began. */
        TOO_SLOW,
        /** The provider would not take the request as it is. */
        REFUSED,
        /** The address is not encrypted, so the key was not sent to it: anybody on its way could have read it. */
        IN_THE_CLEAR,
        /** The player stopped it. */
        STOPPED,
        /** The player was not told yet what leaves the game, or said no to it. */
        NOT_ACCEPTED,
        /** No machine of the computer's network has the model loaded. */
        NOT_SERVED,
        /** The machines that have the model loaded are too slow for one answer of it. */
        MACHINE_TOO_SLOW,
        /** The machine that served the model went off, or let it go. */
        LOST,
        /** The player's own provider for the model has no whole address, or no model named: it is not passed over. */
        HALF_SET,
        /** Neither the player nor the server has a provider for the model. */
        NO_PROVIDER,
        /** The player asked all the questions the server's keys give them this hour. */
        OUT_OF_QUESTIONS;

        /** Whether asking again a moment later may go better. */
        public boolean passing() {
            return this == TOO_MANY || this == OVERLOADED || this == BROKEN || this == UNREACHABLE;
        }
    }

    public Failure {
        Objects.requireNonNull(kind, "kind");
        detail = detail.strip();
        if (detail.length() > MOST_DETAIL) {
            detail = detail.substring(0, MOST_DETAIL) + "...";
        }
    }

    public static Failure of(final Kind kind) {
        return new Failure(kind, "");
    }

    /** The same with {@code key} taken out of the provider's words, since some repeat the key they refuse. */
    public Failure hiding(final String key) {
        return key.isEmpty() || !detail.contains(key) ? this : new Failure(kind, detail.replace(key, "..."));
    }
}
