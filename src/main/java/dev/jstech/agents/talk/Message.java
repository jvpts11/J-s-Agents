/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import java.util.List;
import java.util.stream.Collectors;

/** One message of a conversation: whose it is, and its pieces in order. */
public record Message(Role role, List<Piece> pieces) {

    public Message {
        pieces = List.copyOf(pieces);
    }

    /** The player's words, and nothing else. */
    public static Message said(final String words) {
        return new Message(Role.PLAYER, List.of(new Piece.Words(words)));
    }

    /** Its words alone, one piece after another. */
    public String words() {
        return pieces.stream().filter(Piece.Words.class::isInstance).map(piece -> ((Piece.Words) piece).text())
                .collect(Collectors.joining("\n"));
    }

    /** The actions it asks for, in order. */
    public List<Piece.Asks> asks() {
        return pieces.stream().filter(Piece.Asks.class::isInstance).map(Piece.Asks.class::cast).toList();
    }

    /** The same message with none of what the model thought. */
    public Message withoutThoughts() {
        return pieces.stream().noneMatch(Piece.Thought.class::isInstance) ? this
                : new Message(role, pieces.stream().filter(piece -> !(piece instanceof Piece.Thought)).toList());
    }

    /** The same message with none of the actions it asks for. */
    public Message withoutAsking() {
        return new Message(role, pieces.stream().filter(piece -> !(piece instanceof Piece.Asks)).toList());
    }

    /** Whether it carries what came of an action, which only follows the message that asked for it. */
    public boolean answersActions() {
        return pieces.stream().anyMatch(Piece.Came.class::isInstance);
    }
}
