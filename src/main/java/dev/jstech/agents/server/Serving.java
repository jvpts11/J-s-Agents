/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.computers.api.ai.ITokenLease;
import dev.jstech.computers.api.ai.LanguageModels;
import dev.jstech.computers.api.ai.LoadedLanguageModel;
import dev.jstech.computers.api.network.INetwork;
import java.util.List;
import java.util.Optional;

/** The machines of a network that have a model of the agents' loaded. */
public final class Serving {

    private Serving() {
    }

    /** The ones that have {@code model}. */
    public static List<LoadedLanguageModel> of(final INetwork network, final AgentModel model) {
        return LanguageModels.loaded(network).stream().filter(loaded -> AgentsContent.model(loaded.model().id())
                .filter(model::equals).isPresent()).toList();
    }

    /** Whether none of them gives the model what one conversation takes, even with nobody else on it. */
    public static boolean tooSlow(final List<LoadedLanguageModel> serving) {
        return serving.stream().allMatch(each -> each.tokens() < each.model().tokens());
    }

    /** Holds the tokens of a conversation on the first of them with room for it; empty when none has. */
    public static Optional<ITokenLease> hold(final List<LoadedLanguageModel> serving, final String holder) {
        return serving.stream().filter(each -> each.roomFor() > 0)
                .flatMap(each -> LanguageModels.hold(each, holder).stream()).findFirst();
    }
}
