/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Role;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Makes a conversation one a provider takes: every action asked for has something said of what came of it, right after
 * it. One stopped midway, or read from a disk somebody wrote on, may lack that.
 */
final class Mending {

    private static final String STOPPED = "The player stopped this.";

    private Mending() {
    }

    static List<Message> whole(final List<Message> messages) {
        final List<Message> out = new ArrayList<>();
        Message asking = null;
        for (final Message message : messages) {
            final Message sound = message.answersActions() ? answering(message, asking) : message;
            if (asking != null && !message.answersActions()) {
                out.add(stopped(asking, Set.of()));
            }
            if (!sound.pieces().isEmpty()) {
                out.add(sound);
            }
            asking = message.role() == Role.AGENT && !message.asks().isEmpty() ? message : null;
        }
        if (asking != null) {
            out.add(stopped(asking, Set.of()));
        }
        return out;
    }

    /* Keeps of a message what answers the one before it, and adds what of that one it leaves unanswered. */
    private static Message answering(final Message message, final Message asking) {
        final Set<String> open = new HashSet<>();
        if (asking != null) {
            asking.asks().forEach(asks -> open.add(asks.id()));
        }
        final List<Piece> pieces = new ArrayList<>();
        final Set<String> told = new HashSet<>();
        for (final Piece piece : message.pieces()) {
            if (!(piece instanceof Piece.Came came) || open.contains(came.id()) && told.add(came.id())) {
                pieces.add(piece);
            }
        }
        if (asking != null) {
            pieces.addAll(0, stopped(asking, told).pieces());
        }
        return new Message(message.role(), pieces, message.aside());
    }

    private static Message stopped(final Message asking, final Set<String> told) {
        return new Message(Role.PLAYER, asking.asks().stream().filter(asks -> !told.contains(asks.id()))
                .map(asks -> (Piece) new Piece.Came(asks.id(), STOPPED, true)).toList());
    }
}
