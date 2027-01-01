/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.TalkOver;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.run.IBrain;
import dev.jstech.agents.talk.Question;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Answers with whichever model is picked at that moment, on the network of the computer the agent is on. */
public final class ClientBrain implements IBrain {

    private final ComputerLink link;
    private final Supplier<AgentModel> model;

    public ClientBrain(final ComputerLink link, final Supplier<AgentModel> model) {
        this.link = link;
        this.model = model;
    }

    @Override
    public long window() {
        return link.serving(model.get()).map(Standing.Served::window).orElse(0L);
    }

    @Override
    public Runnable ask(final UUID about, final Talk talk, final Question question, final IHearing to) {
        final AgentModel now = model.get();
        final Optional<Failure.Kind> stands = trouble(link, now);
        if (stands.isPresent()) {
            to.failed(Failure.of(stands.get()));
            return () -> { };
        }
        final Provider mine = Links.book().of(now);
        final Answering answering = new Answering(link, now, mine.ready() ? mine : null, about, talk, question, to);
        answering.begin();
        return answering::stop;
    }

    @Override
    public void over(final UUID talk) {
        Links.send(new TalkOver(link.at(), talk));
    }

    /**
     * What stands in the way of an answer by that model there, or empty when nothing does. A provider of the player's
     * that is only half set is said to be so, and never passed over for the server's: they meant their words for it.
     */
    public static Optional<Failure.Kind> trouble(final ComputerLink link, final AgentModel model) {
        final Optional<Standing.Served> served = link.serving(model);
        if (served.isEmpty()) {
            return Optional.of(Failure.Kind.NOT_SERVED);
        }
        final Provider mine = Links.book().of(model);
        if (!mine.ready() && !mine.url().isEmpty()) {
            return Optional.of(Failure.Kind.HALF_SET);
        }
        final Optional<Recipient> to = Recipient.of(link, model);
        if (to.isEmpty()) {
            return Optional.of(Failure.Kind.NO_PROVIDER);
        }
        return to.get().told() ? Optional.empty() : Optional.of(Failure.Kind.NOT_ACCEPTED);
    }
}
