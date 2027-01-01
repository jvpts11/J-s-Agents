/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.IAnswerListener;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.run.IBrain;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.agents.server.Serving;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.Tokens;
import dev.jstech.computers.api.ai.ITokenLease;
import dev.jstech.computers.api.ai.LanguageModels;
import dev.jstech.computers.api.ai.LoadedLanguageModel;
import dev.jstech.computers.api.ai.ModelConversation;
import dev.jstech.computers.api.network.INetwork;
import dev.jstech.computers.api.network.Networks;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * What answers for a deployed agent: a machine of its network with room for the conversation, and behind it the
 * provider of the player who deployed it, asked by their own game while they are in the world, or the server's where
 * that player said it may.
 */
final class DutyBrain implements IBrain {

    private final DutyDesk desk;
    private final DutyState duty;
    private final AgentModel model;
    /* Whose questions are counted when the server's provider answers: whoever wrote the letter that woke it. */
    private final UUID payer;
    @Nullable
    private Asking asking;
    private Talk talk = new Talk(UUID.randomUUID(), "");

    private static final int EVERY = 5;
    private static final int RENEW = 40;

    DutyBrain(final DutyDesk desk, final DutyState duty, final UUID payer) {
        this.desk = desk;
        this.duty = duty;
        this.model = duty.duty().runsOn();
        this.payer = payer;
    }

    /** One step of its answer: what waits for a machine, and then what holds one. */
    private static final class Asking {

        private final UUID about;
        private final Question question;
        private final IHearing to;
        private int waited;
        @Nullable
        private ITokenLease lease;
        @Nullable
        private Runnable stopping;

        Asking(final UUID about, final Question question, final IHearing to) {
            this.about = about;
            this.question = question;
            this.to = to;
        }
    }

    @Override
    public long window() {
        return serving().stream().mapToLong(LoadedLanguageModel::window).max().orElse(0L);
    }

    @Override
    public Runnable ask(final UUID about, final Talk which, final Question question, final IHearing to) {
        talk = which;
        final Asking one = new Asking(about, question, to);
        asking = one;
        return () -> {
            if (asking == one) {
                letGo();
            }
        };
    }

    @Override
    public void over(final UUID which) {
        network().ifPresent(on -> LanguageModels.forget(on, which));
    }

    /** Goes on: takes a machine's tokens once there are some, and holds on to them while the answer comes. */
    void tick() {
        final Asking now = asking;
        if (now == null) {
            return;
        }
        if (now.lease == null) {
            if (now.waited++ % EVERY == 0) {
                take(now);
            }
        } else if (!now.lease.stands()) {
            failed(now, Failure.of(Failure.Kind.LOST));
        } else if (++now.waited % RENEW == 0) {
            now.lease.renew();
        }
    }

    private void take(final Asking now) {
        final Optional<INetwork> network = network();
        final List<LoadedLanguageModel> serving = serving();
        if (serving.isEmpty()) {
            failed(now, Failure.of(Failure.Kind.NOT_SERVED));
            return;
        }
        if (Serving.tooSlow(serving)) {
            failed(now, Failure.of(Failure.Kind.MACHINE_TOO_SLOW));
            return;
        }
        // A player who waits at a screen is served before one nobody watches.
        final boolean waits = network.filter(on -> desk.agents().turns().waits(on.id(), model)).isPresent();
        now.lease = waits ? null : Serving.hold(serving, new ModelConversation(talk.id(), duty.duty().name(),
                duty.ownerName(), Tokens.of(now.question))).orElse(null);
        if (now.lease == null) {
            now.to.queued(0);
        } else {
            begin(now);
        }
    }

    /*
     * The player's own provider while they are there, as in their windows. The server's when they are not or have none,
     * and only where they said so as they left it: a player who refused, or whose own machine is off for a while, did
     * not mean for all of it to go to somebody else instead.
     */
    private void begin(final Asking now) {
        if (!desk.owners().there(duty.owner())) {
            byServer(now);
            return;
        }
        now.stopping = desk.owners().ask(duty, now.question, answer -> done(now, answer), failure -> {
            if (asking != now) {
                return;
            }
            now.stopping = null;
            if (failure.kind() == Failure.Kind.NO_PROVIDER) {
                byServer(now);
            } else {
                failed(now, failure);
            }
        });
    }

    private void byServer(final Asking now) {
        final AgentsServer agents = desk.agents();
        final Provider provider = agents.book().of(model);
        if (!duty.duty().byServer() || !provider.ready()) {
            failed(now, Failure.of(Failure.Kind.NO_PROVIDER));
            return;
        }
        final long guess = Tokens.of(now.question);
        if (!agents.limit().take(payer, now.about, guess)) {
            failed(now, Failure.of(Failure.Kind.OUT_OF_QUESTIONS));
            return;
        }
        final ProviderClient.Call call = agents.client().ask(provider, now.question.trying(agents.book().mostEffort())
                .within(Budget.MOST_ANSWER), new IAnswerListener() {
                    @Override
                    public void words(final String more) {
                        // Nobody watches it write.
                    }

                    @Override
                    public void done(final Answer answer) {
                        agents.later(() -> {
                            agents.limit().took(payer, guess, answer.read() + answer.written());
                            DutyBrain.this.ended(now);
                            DutyBrain.this.done(now, answer);
                        });
                    }

                    @Override
                    public void failed(final Failure failure) {
                        agents.later(() -> {
                            DutyBrain.this.ended(now);
                            DutyBrain.this.failed(now, failure);
                        });
                    }
                });
        now.stopping = call::stop;
    }

    /* Its provider is done with it: there is nothing left to stop. */
    private void ended(final Asking now) {
        now.stopping = null;
    }

    private void done(final Asking now, final Answer answer) {
        if (asking == now) {
            now.stopping = null;
            letGo();
            duty.took(answer.read() + answer.written());
            // Told whole, at the end: they are what its log and whoever wrote to it are given.
            if (!answer.message().words().isBlank()) {
                now.to.words(answer.message().words());
            }
            now.to.done(answer);
        }
    }

    /* What is still being asked is stopped with it: an answer nobody takes would be paid for all the same. */
    private void failed(final Asking now, final Failure failure) {
        if (asking == now) {
            letGo();
            now.to.failed(failure);
        }
    }

    private void letGo() {
        final Asking was = asking;
        asking = null;
        if (was != null && was.stopping != null) {
            was.stopping.run();
        }
        if (was != null && was.lease != null) {
            was.lease.release();
        }
    }

    private Optional<INetwork> network() {
        return desk.computer(duty).flatMap(Networks::of);
    }

    private List<LoadedLanguageModel> serving() {
        return network().map(network -> Serving.of(network, model)).orElse(List.of());
    }
}
