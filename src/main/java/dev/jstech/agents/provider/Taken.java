/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import dev.jstech.agents.model.Effort;
import dev.jstech.agents.talk.Question;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * What each provider was found to take. The forms are spoken by hundreds of programs, and not all know every word of
 * them: one that refuses the effort asked is told the next one down and then none, one that finds an answer too long is
 * asked for half, and either is remembered for as long as the game runs.
 */
final class Taken {

    private final Map<String, String> efforts = new ConcurrentHashMap<>();
    private final Map<String, Integer> answers = new ConcurrentHashMap<>();

    /** Nothing is said of the effort. */
    static final String UNSAID = "";
    private static final Pattern OF_EFFORT = Pattern.compile("effort|output_config|reasoning|extra inputs"
            + "|(unknown|unrecognized|unsupported|unexpected|invalid) (parameter|field|argument|name|key)");
    private static final Pattern OF_LENGTH = Pattern.compile("max_tokens|max_completion_tokens|maximum output");
    /* No model worth asking writes less than this. */
    private static final int LEAST_ANSWER = 2_048;

    /** The word {@code provider} is told for that effort, or {@link #UNSAID}. */
    String effort(final Provider provider, final Effort effort) {
        return efforts.getOrDefault(key(provider) + effort.id(), effort.word());
    }

    /** The most tokens of an answer {@code provider} is asked for, of the {@code wanted} ones. */
    int answer(final Provider provider, final int wanted) {
        return Math.min(wanted, answers.getOrDefault(key(provider), wanted));
    }

    /** Learns from a refusal of {@code question}; whether there is something else to try because of it. */
    boolean learns(final Provider provider, final Question question, final Failure why) {
        if (why.kind() != Failure.Kind.REFUSED) {
            return false;
        }
        final String said = why.detail().toLowerCase(Locale.ROOT);
        final int asked = answer(provider, question.mostAnswer());
        if (OF_LENGTH.matcher(said).find() && asked > LEAST_ANSWER) {
            answers.put(key(provider), Math.max(LEAST_ANSWER, asked / 2));
            return true;
        }
        final String told = effort(provider, question.effort());
        if (told.isEmpty() || !OF_EFFORT.matcher(said).find()) {
            return false;
        }
        efforts.put(key(provider) + question.effort().id(), below(told));
        return true;
    }

    private static String below(final String word) {
        if (word.equals(Effort.MAX.word())) {
            return Effort.EXTRA.word();
        }
        return word.equals(Effort.EXTRA.word()) ? Effort.HIGH.word() : UNSAID;
    }

    private static String key(final Provider provider) {
        return provider.url() + ' ' + provider.model() + ' ';
    }
}
