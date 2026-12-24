/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import com.google.gson.JsonObject;
import dev.jstech.agents.talk.Nesting;
import dev.jstech.agents.text.Plain;
import dev.jstech.core.uuid.NetworkUuid;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * What somebody wrote to an agent at work, and who it was: as this server knows it from handing the letter over
 * itself, never as the letter says.
 *
 * @param id     which it is, for its answer to be asked for
 * @param from   who wrote it, as whoever reads it is told; an address, and never the name of a player's account
 * @param sender the player whose agent wrote it; null for one nobody vouches for, as one typed at a prompt
 * @param network the network it was sent from; null for one nobody vouches for
 * @param chain  the agents that wait for its answer, by their ids, the one that wrote it last: an agent among them is
 *               not asked again, or each would wait for the other
 * @param words  what it says
 */
record Letter(UUID id, String from, @Nullable UUID sender, @Nullable NetworkUuid network, List<UUID> chain,
              String words) {

    /** The most agents that may wait one on another. */
    static final int MOST_CHAIN = 4;
    /** The most letters of one. */
    static final int MOST_WORDS = 8_000;
    /** The most of a request with one in it. */
    private static final int MOST_BODY = 64_000;
    private static final String ID = "id";
    private static final String TEXT = "text";

    Letter {
        chain = List.copyOf(chain);
    }

    /** What a request with a letter in it says of itself: its text, and an id the server may know it by. */
    record Body(Optional<UUID> id, String words) {
    }

    /** One of somebody nobody vouches for: whatever it says of who wrote it, nobody knows. */
    static Letter ofAStranger(final String words) {
        return new Letter(UUID.randomUUID(), "somebody", null, null, List.of(), words);
    }

    /** Who wrote it, for an agent of {@code owner} to read. */
    String told(final UUID owner) {
        return from + (sender == null ? ", and nobody knows who that is" : isOf(owner) ? ", an agent your player left at work"
                : ", an agent of another player");
    }

    /** Whether it was left by an agent of that player's own. */
    boolean isOf(final UUID player) {
        return player.equals(sender);
    }

    /** It as it goes over the network. */
    String json() {
        final JsonObject out = new JsonObject();
        out.addProperty(ID, id.toString());
        out.addProperty(TEXT, words);
        return out.toString();
    }

    /** What such a request holds, or empty when it is no letter. */
    static Optional<Body> read(final String body) {
        if (body.length() > MOST_BODY) {
            return Optional.empty();
        }
        return Nesting.object(body).flatMap(in -> {
            final String words = Mail.text(in, TEXT);
            return words.isBlank() || words.length() > MOST_WORDS ? Optional.empty()
                    : Optional.of(new Body(Mail.id(Mail.text(in, ID)), Plain.visible(words)));
        });
    }
}
