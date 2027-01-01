/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.Role;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/** A brain that answers what it was told to: at once, or each time it is let. */
final class FakeBrain implements IBrain {

    final List<Question> asked = new ArrayList<>();
    final List<UUID> over = new ArrayList<>();
    long window = 200_000L;
    /* Whether each answer waits for {@link #answer}. */
    boolean waits;
    private final Deque<Object> answers = new ArrayDeque<>();
    private Runnable next = () -> { };
    private int ids;

    FakeBrain says(final String words) {
        return says(words, Answer.End.DONE, 0L);
    }

    FakeBrain says(final String words, final Answer.End end, final long written) {
        answers.add(new Answer(new Message(Role.AGENT, words.isEmpty() ? List.of()
                : List.of(new Piece.Words(words))), end, 0L, written));
        return this;
    }

    FakeBrain asksAll(final String tool, final String... inputs) {
        final List<Piece> all = new ArrayList<>();
        for (final String input : inputs) {
            all.add(new Piece.Asks("t" + ids++, tool, input));
        }
        answers.add(new Answer(new Message(Role.AGENT, all), Answer.End.ACTS, 0L, 0L));
        return this;
    }

    FakeBrain asks(final String tool, final String input) {
        return asksAll(tool, input);
    }

    /** Was cut off by its provider while it was writing what that tool is given. */
    FakeBrain cutWhileAsking(final String tool, final String some) {
        answers.add(new Cut(tool, some));
        return this;
    }

    FakeBrain answers(final Answer answer) {
        answers.add(answer);
        return this;
    }

    FakeBrain fails(final Failure.Kind kind) {
        answers.add(Failure.of(kind));
        return this;
    }

    /** Lets the answer that waits come. */
    void answer() {
        final Runnable now = next;
        next = () -> { };
        now.run();
    }

    @Override
    public long window() {
        return window;
    }

    @Override
    public Runnable ask(final UUID about, final Talk talk, final Question question, final IHearing to) {
        asked.add(question);
        final Object answer = answers.poll();
        if (answer == null) {
            throw new AssertionError("asked once more than it was told to answer: " + question.messages().getLast());
        }
        next = () -> hear(answer, to);
        if (!waits) {
            answer();
        }
        return () -> next = () -> { };
    }

    @Override
    public void over(final UUID talk) {
        over.add(talk);
    }

    private static void hear(final Object said, final IHearing to) {
        switch (said) {
            case Answer answer -> {
                if (!answer.message().words().isEmpty()) {
                    to.words(answer.message().words());
                }
                to.done(answer);
            }
            case Failure failure -> to.failed(failure);
            case Cut cut -> {
                to.asking(cut.tool());
                to.giving(cut.some());
                to.done(new Answer(new Message(Role.AGENT, List.of()), Answer.End.CUT, 0L, 0L));
            }
            default -> throw new AssertionError(said);
        }
    }

    private record Cut(String tool, String some) {
    }
}
