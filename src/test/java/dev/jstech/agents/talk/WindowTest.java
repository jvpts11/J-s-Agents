/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jstech.agents.model.Effort;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class WindowTest {

    @Test
    void shown_isAsShortAsAModelsMakerWritesIt() {
        assertEquals("512", Tokens.shown(512L));
        assertEquals("8K", Tokens.shown(8_192L));
        assertEquals("200K", Tokens.shown(200_000L));
        assertEquals("1M", Tokens.shown(1_000_000L));
        assertEquals("1.5M", Tokens.shown(1_550_000L));
        assertEquals("4M", Tokens.shown(4_000_000L));
    }

    @Test
    void written_goesUpWhileOneLooksAtIt() {
        assertEquals("80", Tokens.written(80L));
        assertEquals("0.9K", Tokens.written(940L));
        assertEquals("3.1K", Tokens.written(3_190L));
        assertEquals("14K", Tokens.written(14_900L));
    }

    @Test
    void written_countsWhatTheAgentWroteAndNothingItRead() {
        final List<Message> talk = List.of(Message.said("x".repeat(4_000)),
                new Message(Role.AGENT, List.of(new Piece.Words("y".repeat(400)))),
                new Message(Role.PLAYER, List.of(new Piece.Came("a", "z".repeat(40_000), false))));

        assertEquals(Tokens.of(talk.get(1)), Tokens.written(talk));
    }

    @Test
    void fit_leavesAConversationAloneHoweverLongItIs() {
        final List<Message> talk = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            talk.add(Message.said("question " + "x".repeat(4_000)));
            talk.add(new Message(Role.AGENT, List.of(new Piece.Words("answer"))));
        }
        final Question question = asked(talk);

        assertSame(question, Window.fit(question).question());
        assertFalse(Window.fit(question).cut());
    }

    @Test
    void fit_keepsTheNewestPicturesAndDropsEveryThoughtOnceItCuts() {
        final List<Message> talk = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            talk.add(new Message(Role.PLAYER, List.of(new Piece.Picture("screen " + i, new byte[1]))));
            talk.add(new Message(Role.AGENT, List.of(new Piece.Thought("anthropic", "{}"),
                    new Piece.Words("I see."))));
        }

        final Window.Fitted fitted = Window.fit(asked(talk));

        final List<Piece> pieces = fitted.question().messages().stream().flatMap(each -> each.pieces().stream())
                .toList();
        assertTrue(fitted.cut());
        assertEquals(List.of("screen 6", "screen 7"), pieces.stream().filter(Piece.Picture.class::isInstance)
                .map(each -> ((Piece.Picture) each).name()).toList());
        assertTrue(pieces.stream().noneMatch(Piece.Thought.class::isInstance));
    }

    private static Question asked(final List<Message> messages) {
        return new Question("who", messages, List.of(), 100, Effort.MEDIUM);
    }
}
