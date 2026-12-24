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

    private static final int ANSWER = 100;

    @Test
    void fit_leavesAConversationThatFitsAlone() {
        final Question question = asked(turns(3));

        assertSame(question, Window.fit(question, 100_000L).question());
        assertFalse(Window.fit(question, 100_000L).cut());
    }

    @Test
    void fit_leavesOutTheOldestTurnsWhole() {
        final Question cut = Window.fit(asked(turns(10)), 1_600L).question();

        assertTrue(cut.messages().size() < 40 && !cut.messages().isEmpty());
        assertTrue(cut.messages().getFirst().words().startsWith("question"));
        assertEquals("question 9", cut.messages().get(cut.messages().size() - 4).words().substring(0, 10));
        assertTrue(Tokens.of(cut) <= 1_600L);
    }

    @Test
    void fit_dropsEveryThoughtOnceItCuts() {
        final Question cut = Window.fit(asked(turns(10)), 1_600L).question();

        assertTrue(cut.messages().stream().flatMap(message -> message.pieces().stream())
                .noneMatch(Piece.Thought.class::isInstance));
    }

    @Test
    void fit_keepsTheLastTurnHoweverSmallTheWindow() {
        final Question cut = Window.fit(asked(turns(4)), 10L).question();

        assertEquals(4, cut.messages().size());
        assertTrue(cut.messages().getFirst().words().startsWith("question 3"));
    }

    @Test
    void fit_neverBeginsWithWhatCameOfAnAction() {
        for (long window = 200L; window < 6_000L; window += 37L) {
            assertTrue(!Window.fit(asked(turns(10)), window).question().messages().getFirst().answersActions());
        }
    }

    @Test
    void fit_neverBeginsWithSomethingTheModItselfPutThere() {
        final List<Message> talk = new ArrayList<>(turns(1));
        talk.add(Message.aside(new Piece.Words("Tell the player what came of it. " + "z".repeat(400))));
        for (long window = 200L; window < 2_000L; window += 37L) {
            final Message first = Window.fit(asked(talk), window).question().messages().getFirst();
            assertTrue(!first.aside() && first.words().startsWith("question 0"),
                    "what the player asked is never left out for a word about it");
        }
    }

    private static Question asked(final List<Message> messages) {
        return new Question("who", messages, List.of(), ANSWER, Effort.MEDIUM);
    }

    /* Turns of four messages each: a question, an action asked for, what came of it, and the answer. */
    private static List<Message> turns(final int count) {
        final List<Message> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(Message.said("question " + i + " " + "x".repeat(400)));
            out.add(new Message(Role.AGENT, List.of(new Piece.Thought("anthropic", "{}"),
                    new Piece.Asks("id" + i, "read_file", "{}"))));
            out.add(new Message(Role.PLAYER, List.of(new Piece.Came("id" + i, "y".repeat(400), false))));
            out.add(new Message(Role.AGENT, List.of(new Piece.Words("answer " + i))));
        }
        return out;
    }
}
