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

/**
 * Makes a conversation one that can be sent as it is. Only what the agent itself writes fills its window, and what it
 * reads does not: how long it may grow is no matter of what is sent. Old pictures go all the same, since each is sent
 * whole again with every step.
 */
public final class Window {

    /* How many pictures there may be before the older ones go; they all go at once, so it is seldom done. */
    private static final int MOST_PICTURES = 6;
    private static final int PICTURES_KEPT = 2;

    private Window() {
    }

    /**
     * A question as it is sent.
     *
     * @param cut whether anything was left out: what is thought in answer to it holds for this shorter conversation
     *            alone, and not for the whole one
     */
    public record Fitted(Question question, boolean cut) {
    }

    /** {@code question} as it is sent. */
    public static Fitted fit(final Question question) {
        final List<Message> kept = withFewPictures(question.messages());
        if (kept.equals(question.messages())) {
            return new Fitted(question, false);
        }
        // A signed thought is refused once what stood before it is another; the others go back as they were.
        return new Fitted(question.over(kept.stream().map(Message::withoutBound).toList()), true);
    }

    private static List<Message> withFewPictures(final List<Message> all) {
        final long many = all.stream().flatMap(message -> message.pieces().stream())
                .filter(Piece.Picture.class::isInstance).count();
        if (many <= MOST_PICTURES) {
            return all;
        }
        final List<Message> out = new ArrayList<>(all);
        long over = many - PICTURES_KEPT;
        for (int at = 0; at < out.size() && over > 0; at++) {
            final List<Piece> pieces = new ArrayList<>();
            for (final Piece piece : out.get(at).pieces()) {
                final boolean goes = piece instanceof Piece.Picture && over-- > 0;
                pieces.add(goes ? new Piece.Words("[a picture that was here: "
                        + ((Piece.Picture) piece).name() + "]", "a picture") : piece);
            }
            out.set(at, new Message(out.get(at).role(), pieces, out.get(at).aside()));
        }
        return out;
    }
}
