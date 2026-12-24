/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * One message of a conversation: whose it is, and its pieces in order.
 *
 * @param aside whether the mod itself put it there on the player's side, to go on with an answer; the player said
 *              nothing in it, and it is never where a conversation begins
 */
public record Message(Role role, List<Piece> pieces, boolean aside) {

    public Message {
        pieces = List.copyOf(pieces);
    }

    public Message(final Role role, final List<Piece> pieces) {
        this(role, pieces, false);
    }

    /** The player's words, and nothing else. */
    public static Message said(final String words) {
        return new Message(Role.PLAYER, List.of(new Piece.Words(words)));
    }

    /** What the mod has to say on the way, beside anything the player said. */
    public static Message aside(final Piece... pieces) {
        return new Message(Role.PLAYER, List.of(pieces), true);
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
        return without(Piece.Thought.class::isInstance);
    }

    /** The same message without the thoughts that hold only behind exactly what stood before them. */
    public Message withoutBound() {
        return without(piece -> piece instanceof Piece.Thought thought && thought.bound());
    }

    /** The same message with none of the actions it asks for. */
    public Message withoutAsking() {
        return without(Piece.Asks.class::isInstance);
    }

    /** The same message with that piece at its end. */
    public Message with(final Piece piece) {
        final List<Piece> more = new ArrayList<>(pieces);
        more.add(piece);
        return new Message(role, more, aside);
    }

    /** Whether it carries what came of an action, which only follows the message that asked for it. */
    public boolean answersActions() {
        return pieces.stream().anyMatch(Piece.Came.class::isInstance);
    }

    private Message without(final Predicate<Piece> what) {
        return pieces.stream().noneMatch(what) ? this
                : new Message(role, pieces.stream().filter(what.negate()).toList(), aside);
    }
}
