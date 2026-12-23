/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import java.util.Objects;

/**
 * The real service behind an in-game model: how it is spoken to, where it is, the key it wants and which of its models
 * answers.
 *
 * @param format       how it is spoken to
 * @param url          where it is: {@code https://api.example.com}, or {@code http://localhost:11434} for one on the
 *                     player's own machine
 * @param key          the key it wants, empty for one that wants none
 * @param model        its own name for the model that answers
 * @param pictureModel its own name for the model that makes pictures, empty when the answering one draws them itself
 */
public record Provider(WireFormat format, String url, String key, String model, String pictureModel) {

    /** No provider: nothing set. */
    public static final Provider NONE = new Provider(WireFormat.ANTHROPIC, "", "", "", "");

    public Provider {
        Objects.requireNonNull(format, "format");
        url = url.strip();
        key = key.strip();
        model = model.strip();
        pictureModel = pictureModel.strip();
    }

    /** Whether there is enough set to ask it something. */
    public boolean ready() {
        return !url.isEmpty() && !model.isEmpty() && Endpoint.problem(url).isEmpty();
    }

    /** Never the key: what is printed ends in a log, and a log ends in a report anybody reads. */
    @Override
    public String toString() {
        return format.id() + " " + url + " " + model + (key.isEmpty() ? " with no key" : " with a key");
    }
}
