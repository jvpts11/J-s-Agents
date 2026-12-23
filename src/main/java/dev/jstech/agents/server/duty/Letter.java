/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What one agent writes to another.
 *
 * @param id    which it is, for its answer to be asked for
 * @param via   the addresses of the agents that wait for its answer, the one that wrote it last: an agent among them is
 *              not asked again, or each would wait for the other
 * @param words what it says
 */
record Letter(UUID id, List<String> via, String words) {

    /** The most agents that may wait one on another. */
    static final int MOST_VIA = 4;
    /** The most letters of one. */
    static final int MOST_WORDS = 8_000;

    Letter {
        via = List.copyOf(via);
    }

    /** Who wrote it. */
    String from() {
        return via.isEmpty() ? "somebody" : via.getLast();
    }

    /** It as it goes over the network. */
    String json() {
        final JsonObject out = new JsonObject();
        final JsonArray names = new JsonArray();
        via.forEach(names::add);
        out.add("via", names);
        out.addProperty("text", words);
        return out.toString();
    }

    /** The letter such a text holds, under an id of its own, or empty when it holds none. */
    static Optional<Letter> read(final String json) {
        try {
            final JsonObject in = JsonParser.parseString(json).getAsJsonObject();
            final List<String> via = new ArrayList<>();
            in.getAsJsonArray("via").forEach(each -> via.add(each.getAsString()));
            final String words = in.get("text").getAsString();
            return words.isBlank() || words.length() > MOST_WORDS ? Optional.empty()
                    : Optional.of(new Letter(UUID.randomUUID(), via, words));
        } catch (final JsonParseException | IllegalStateException | UnsupportedOperationException
                       | NullPointerException spoiled) {
            return Optional.empty();
        }
    }
}
