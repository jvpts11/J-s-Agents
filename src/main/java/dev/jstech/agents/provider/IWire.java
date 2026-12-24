/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import com.google.gson.JsonObject;
import dev.jstech.agents.talk.Nesting;
import dev.jstech.agents.talk.Question;
import java.net.URI;
import java.util.Map;
import java.util.Optional;

/** One of the forms a provider is spoken to in: what is sent, where, and how its stream is read. */
interface IWire {

    /** Where a question goes, under the address its player typed. */
    URI address(String url);

    /** The headers that carry the key. */
    Map<String, String> headers(String key);

    /** The question as this form writes it, for the provider's model of that name, spoken to so. */
    String body(Question question, String model, Manners manners);

    /** A fresh reader for one answer. */
    IReading reading();

    /** The answer such an object is, from a provider that gives it whole though it was asked for a stream. */
    Optional<Answer> whole(JsonObject body);

    /**
     * What a tool is given, as it is sent back: a model may write what is no JSON at all, and a provider refuses the
     * whole conversation for it.
     */
    static JsonObject input(final String written) {
        return Nesting.object(written).orElseGet(JsonObject::new);
    }

    /** Reads one answer out of the events of its stream. */
    interface IReading {

        /**
         * One event, by its name, which may be empty, and its data; what it brings is told to {@code to}.
         *
         * @return whether more of the answer may come after it
         */
        boolean event(String name, String data, IAnswerListener to) throws ProviderException;

        /** Whether the answer said it was over; a stream that just stops is one that broke. */
        boolean over();

        /** How many letters it grew to, its thoughts and what it gives its tools among them. */
        long letters();

        /** The whole answer, once it is over. */
        Answer answer();
    }
}
