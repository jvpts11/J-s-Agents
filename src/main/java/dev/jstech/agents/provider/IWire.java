/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import dev.jstech.agents.talk.Question;
import java.net.URI;
import java.util.Map;

/** One of the forms a provider is spoken to in: what is sent, where, and how its stream is read. */
interface IWire {

    /** Where a question goes, under the address its player typed. */
    URI address(String url);

    /** The headers that carry the key. */
    Map<String, String> headers(String key);

    /**
     * The question as this form writes it, for the provider's model of that name.
     *
     * @param effort the word for how hard it is to try, or empty to say nothing of it
     */
    String body(Question question, String model, String effort);

    /** A fresh reader for one answer. */
    IReading reading();

    /** Reads one answer out of the events of its stream. */
    interface IReading {

        /** One event, by its name, which may be empty, and its data; what it brings is told to {@code to}. */
        void event(String name, String data, IAnswerListener to) throws ProviderException;

        /** Whether the answer said it was over; a stream that just stops is one that broke. */
        boolean over();

        /** The whole answer, once it is over. */
        Answer answer();
    }
}
