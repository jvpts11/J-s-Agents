/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import dev.jstech.agents.model.Effort;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * How one provider is spoken to, within its form. The forms are spoken by hundreds of programs, and not all know every
 * word of them: what one refuses is left out, one thing at a time, until it answers.
 *
 * @param effort   the word for how hard its model is to try, or empty to say nothing of it
 * @param answer   the most tokens of an answer it is asked for
 * @param pictures whether it is shown pictures, or told their names alone
 * @param thinks   whether each step with an action goes back with what was thought before it, be it nothing
 * @param turns    whether the player may only speak after the agent did
 * @param thoughts whether what its model thought goes back at all
 */
record Manners(String effort, int answer, boolean pictures, boolean thinks, boolean turns, boolean thoughts) {

    /** Nothing is said of the effort. */
    static final String UNSAID = "";
    private static final Pattern OF_EFFORT = Pattern.compile("effort|output_config|reasoning(?!_content)|think"
            + "|extra inputs|(unknown|unrecognized|unsupported|unexpected|invalid) (parameter|field|argument|name|key)");
    private static final Pattern OF_LENGTH = Pattern.compile("max_tokens|max_completion_tokens|maximum output");
    /* What one says that counts the room for the answer among what is too long. */
    private static final Pattern OF_ROOM = Pattern.compile("max_tokens|max_completion_tokens|in the completion"
            + "|completion tokens|output tokens|maximum output");
    private static final Pattern OF_PICTURES = Pattern.compile("image|picture|vision|multimodal|multi-modal");
    private static final Pattern OF_TURNS = Pattern.compile("role.{0,40}after role|alternat|unexpected role");
    private static final Pattern OF_THOUGHTS = Pattern.compile("signature|redacted_thinking|thinking.{0,40}block"
            + "|expected.{0,10}thinking");
    /* No model worth asking writes less than this. */
    private static final int LEAST_ANSWER = 2_048;

    /** How it is spoken to before anything is known of it. */
    static Manners first(final Question question) {
        return new Manners(question.effort().word(), question.mostAnswer(), true, false, false, true);
    }

    /** The question as it is asked so. */
    Question of(final Question question) {
        final Question within = question.within(answer);
        return pictures && thoughts ? within : within.over(within.messages().stream().map(this::of).toList());
    }

    /**
     * How to ask {@code question} instead after that refusal, or empty when it is about nothing that can be left out.
     *
     * @param last whether everything it might be about was tried, so the effort goes on a guess
     */
    Optional<Manners> after(final Refusal refused, final Question question, final boolean last) {
        final String said = refused.words().toLowerCase(Locale.ROOT);
        if (refused.failure().kind() == Failure.Kind.TOO_LONG && answer > LEAST_ANSWER && OF_ROOM.matcher(said).find()) {
            // What is asked and the room kept for the answer are too long together: the answer is given less of it.
            return Optional.of(new Manners(effort, Math.max(LEAST_ANSWER, answer / 2), pictures, thinks, turns,
                    thoughts));
        }
        if (refused.failure().kind() != Failure.Kind.REFUSED) {
            return Optional.empty();
        }
        final String about = refused.param().toLowerCase(Locale.ROOT);
        if (pictures && shows(question) && OF_PICTURES.matcher(said).find()) {
            return Optional.of(new Manners(effort, answer, false, thinks, turns, thoughts));
        }
        if (!thinks && said.contains("reasoning_content") && thoughts) {
            return Optional.of(new Manners(effort, answer, pictures, true, turns, true));
        }
        if (thoughts && OF_THOUGHTS.matcher(said).find() && thought(question)) {
            return Optional.of(new Manners(effort, answer, pictures, thinks, turns, false));
        }
        if (!turns && OF_TURNS.matcher(said).find()) {
            return Optional.of(new Manners(effort, answer, pictures, thinks, true, thoughts));
        }
        final boolean ofLength = about.isEmpty() ? OF_LENGTH.matcher(said).find() : OF_LENGTH.matcher(about).find();
        if (ofLength && answer > LEAST_ANSWER) {
            return Optional.of(new Manners(effort, Math.max(LEAST_ANSWER, answer / 2), pictures, thinks, turns,
                    thoughts));
        }
        final boolean ofEffort = about.isEmpty() ? OF_EFFORT.matcher(said).find() : OF_EFFORT.matcher(about).find();
        if (!effort.isEmpty() && (ofEffort || last)) {
            return Optional.of(new Manners(ofEffort ? below(effort) : UNSAID, answer, pictures, thinks, turns,
                    thoughts));
        }
        return Optional.empty();
    }

    private Message of(final Message message) {
        final Message so = thoughts ? message : message.withoutThoughts();
        return pictures ? so : new Message(so.role(), so.pieces().stream().map(piece ->
                piece instanceof Piece.Picture picture ? new Piece.Words("[a picture this model cannot see: "
                        + picture.name() + "]") : piece).toList(), so.aside());
    }

    private static boolean shows(final Question question) {
        return question.messages().stream().flatMap(message -> message.pieces().stream())
                .anyMatch(Piece.Picture.class::isInstance);
    }

    private static boolean thought(final Question question) {
        return question.messages().stream().flatMap(message -> message.pieces().stream())
                .anyMatch(Piece.Thought.class::isInstance);
    }

    private static String below(final String word) {
        if (word.equals(Effort.MAX.word())) {
            return Effort.EXTRA.word();
        }
        return word.equals(Effort.EXTRA.word()) ? Effort.HIGH.word() : UNSAID;
    }
}
