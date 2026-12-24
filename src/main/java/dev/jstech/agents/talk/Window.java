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
 * Cuts a conversation to the context window its model was loaded with. The oldest messages are left out, whole turns at
 * a time, so what is sent still begins with something the player said and no action's answer is left without its
 * asking. Where the last turn alone is too long, what its first actions gave is left out of it.
 */
public final class Window {

    /** What stands for the text of an old result there was no more room for. */
    static final String LEFT_OUT = "[left out to make room; ask for it again if you need it]";
    /* How many pictures there may be before the older ones go; they all go at once, so it is seldom done. */
    private static final int MOST_PICTURES = 6;
    private static final int PICTURES_KEPT = 2;
    /* The results a model is working from now are never touched. */
    private static final int RESULTS_KEPT = 2;

    private Window() {
    }

    /**
     * A question as it fits.
     *
     * @param cut whether anything was left out: what is thought in answer to it holds for this shorter conversation
     *            alone, and not for the whole one
     */
    public record Fitted(Question question, boolean cut) {
    }

    /** What of {@code question} fits a window of {@code tokens}, room for the answer kept; 0 tokens for any length. */
    public static Fitted fit(final Question question, final long tokens) {
        final List<Message> all = withFewPictures(question.messages());
        List<Message> kept = all;
        if (tokens > 0L) {
            final long room = tokens - Tokens.frame(question) - Math.min(question.mostAnswer(), tokens / 4);
            kept = all.subList(start(all, room), all.size());
            if (taken(kept) > room) {
                kept = withoutOldResults(kept, room);
            }
        }
        if (kept.equals(question.messages())) {
            return new Fitted(question, false);
        }
        // A signed thought is refused once what stood before it is another; the others go back as they were.
        return new Fitted(question.over(kept.stream().map(Message::withoutBound).toList()), true);
    }

    /* Where the longest run of whole turns that has room for itself begins; the last turn always stays. */
    private static int start(final List<Message> all, final long room) {
        long taken = 0L;
        int kept = all.size();
        for (int from = all.size() - 1; from >= 0; from--) {
            taken += Tokens.of(all.get(from));
            if (taken > room && kept < all.size()) {
                break;
            }
            if (begins(all.get(from))) {
                kept = from;
            }
        }
        return kept == all.size() ? 0 : kept;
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

    private static List<Message> withoutOldResults(final List<Message> turn, final long room) {
        final List<Message> out = new ArrayList<>(turn);
        long results = out.stream().filter(Message::answersActions).count();
        for (int at = 0; at < out.size() && results > RESULTS_KEPT && taken(out) > room; at++) {
            if (out.get(at).answersActions()) {
                results--;
                out.set(at, new Message(out.get(at).role(), out.get(at).pieces().stream().map(piece ->
                        piece instanceof Piece.Came came && came.text().length() > LEFT_OUT.length()
                                ? new Piece.Came(came.id(), LEFT_OUT, came.failed()) : piece).toList(),
                        out.get(at).aside()));
            }
        }
        return out;
    }

    private static long taken(final List<Message> all) {
        return all.stream().mapToLong(Tokens::of).sum();
    }

    /* Whether a conversation may begin at this message: something the player said, not what came of an action. */
    private static boolean begins(final Message message) {
        return message.role() == Role.PLAYER && !message.aside() && !message.answersActions();
    }
}
