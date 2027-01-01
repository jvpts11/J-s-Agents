/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import dev.jstech.agents.talk.Question;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What each provider was found to take, remembered for as long as the game runs. Only what it then answered to is: a
 * refusal alone may be of anybody's making, and says nothing of the next question.
 */
final class Taken {

    private final Map<String, Manners> found = new ConcurrentHashMap<>();

    /** How {@code provider} is asked that question. */
    Manners of(final Provider provider, final Question question) {
        final Manners first = Manners.first(question);
        final Manners known = found.get(key(provider, question));
        return known == null ? first : new Manners(known.effort(), Math.min(first.answer(), known.answer()),
                known.pictures(), known.thinks(), known.turns(), true);
    }

    /** It answered that question, asked so. */
    void answered(final Provider provider, final Question question, final Manners asked) {
        final Manners first = Manners.first(question);
        final Manners now = new Manners(asked.effort(), asked.answer() < first.answer() ? asked.answer()
                : Integer.MAX_VALUE, asked.pictures(), asked.thinks(), asked.turns(), true);
        found.merge(key(provider, question), now, (before, after) -> new Manners(after.effort(),
                Math.min(before.answer(), after.answer()), after.pictures(), after.thinks(), after.turns(), true));
    }

    /** Whether it answers questions only once the pictures are left out of them, however hard it was to try. */
    boolean isBlind(final Provider provider) {
        final String model = model(provider);
        return found.entrySet().stream().anyMatch(each -> each.getKey().startsWith(model)
                && !each.getValue().pictures());
    }

    /** Forgets it all: the providers were set anew. */
    void clear() {
        found.clear();
    }

    private static String key(final Provider provider, final Question question) {
        return model(provider) + question.effort().id();
    }

    private static String model(final Provider provider) {
        return provider.url() + ' ' + provider.model() + ' ';
    }
}
