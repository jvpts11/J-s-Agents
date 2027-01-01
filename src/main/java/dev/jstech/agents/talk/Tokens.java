/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import java.util.List;

/**
 * About how many tokens something takes. A provider counts them exactly and each its own way; this is the reckoning
 * the in-game context window is filled by, close enough for a meter and for what to leave out.
 */
public final class Tokens {

    /** A token is about four letters of English; code and other languages take a little more. */
    public static final int LETTERS = 4;
    /* What a message costs besides its words: whose it is and where it ends. */
    private static final int PER_MESSAGE = 4;
    /* A picture of a computer's screen, by what the providers say one of about a megapixel takes. */
    private static final int PER_PICTURE = 1_500;
    private static final long K = 1_000L;
    private static final long M = 1_000_000L;
    private static final int TENTH = 10;

    private Tokens() {
    }

    /** So many tokens as a count that goes up while one looks at it: {@code 80}, {@code 0.9K}, {@code 14K}. */
    public static String written(final long tokens) {
        return tokens < K / TENTH ? Long.toString(Math.max(0L, tokens)) : tokens < TENTH * K
                ? tokens / K + "." + tokens % K * TENTH / K + "K" : shown(tokens);
    }

    /** So many tokens, as short as models' makers write them: {@code 200K}, {@code 1M}, {@code 1.5M}. */
    public static String shown(final long tokens) {
        return tokens < K ? Long.toString(tokens) : tokens < M ? tokens / K + "K"
                : tokens % M < M / TENTH ? tokens / M + "M" : tokens / M + "." + tokens % M * TENTH / M + "M";
    }

    public static long of(final String text) {
        return (text.length() + LETTERS - 1L) / LETTERS;
    }

    public static long of(final Piece piece) {
        return switch (piece) {
            case Piece.Words words -> of(words.text());
            case Piece.Picture ignored -> PER_PICTURE;
            case Piece.Asks asks -> of(asks.tool()) + of(asks.input());
            case Piece.Came came -> of(came.text());
            case Piece.Thought thought -> of(thought.json());
        };
    }

    public static long of(final Message message) {
        return PER_MESSAGE + message.pieces().stream().mapToLong(Tokens::of).sum();
    }

    /**
     * What the agent itself wrote of a conversation: its words, and the actions it asked for. This is what fills its
     * context window; what it is told and what it reads does not.
     */
    public static long written(final List<Message> messages) {
        return messages.stream().filter(message -> message.role() == Role.AGENT).mapToLong(Tokens::of).sum();
    }

    /** All of a question but its messages: who the agent is, and its tools. */
    public static long frame(final Question question) {
        return of(question.system()) + question.tools().stream()
                .mapToLong(tool -> of(tool.name()) + of(tool.description()) + of(tool.schema())).sum();
    }

    public static long of(final Question question) {
        return frame(question) + question.messages().stream().mapToLong(Tokens::of).sum();
    }
}
