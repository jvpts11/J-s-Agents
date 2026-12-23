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
import dev.jstech.agents.server.Serving;
import dev.jstech.agents.talk.Question;
import dev.jstech.computers.api.ai.ITokenLease;
import dev.jstech.computers.api.ai.LoadedLanguageModel;
import dev.jstech.computers.api.network.Networks;
import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * What answers for a deployed agent: a machine of its network with room for the conversation, and behind it the
 * provider of the player who deployed it, asked by their own game while they are in the world, or the server's.
 */
final class DutyBrain implements IBrain {

    private final DutyDesk desk;
    private final DutyState duty;
    private final AgentModel model;
    @Nullable
    private Asking asking;

    private static final int EVERY = 5;
    private static final int RENEW = 40;

    DutyBrain(final DutyDesk desk, final DutyState duty) {
        this.desk = desk;
        this.duty = duty;
        this.model = duty.duty().runsOn();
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
    public Runnable ask(final UUID about, final Question question, final IHearing to) {
        final Asking one = new Asking(about, question, to);
        asking = one;
        return () -> {
            if (asking == one) {
                letGo();
            }
        };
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
        final List<LoadedLanguageModel> serving = serving();
        if (serving.isEmpty()) {
            failed(now, Failure.of(Failure.Kind.NOT_SERVED));
            return;
        }
        now.lease = Serving.hold(serving, duty.duty().name()).orElse(null);
        if (now.lease == null) {
            now.to.queued(0);
        } else {
            begin(now);
        }
    }

    /* The player's own provider first, as in their windows; the server's when they have none or are not there. */
    private void begin(final Asking now) {
        if (!desk.owners().there(duty.owner())) {
            byServer(now);
            return;
        }
        now.stopping = desk.owners().ask(duty, now.question, answer -> done(now, answer), failure -> {
            final boolean none = failure.kind() == Failure.Kind.NO_PROVIDER
                    || failure.kind() == Failure.Kind.NOT_ACCEPTED || failure.kind() == Failure.Kind.UNREACHABLE;
            if (none && asking == now && desk.book().of(model).ready()) {
                byServer(now);
            } else {
                failed(now, failure);
            }
        });
    }

    private void byServer(final Asking now) {
        final Provider provider = desk.book().of(model);
        if (!provider.ready()) {
            failed(now, Failure.of(Failure.Kind.NO_PROVIDER));
            return;
        }
        if (!desk.takes(duty.owner(), now.about)) {
            failed(now, Failure.of(Failure.Kind.OUT_OF_QUESTIONS));
            return;
        }
        final ProviderClient.Call call = desk.client().ask(provider, now.question.trying(desk.book().mostEffort())
                .within(Budget.answer(desk.book().mostEffort())), new IAnswerListener() {
                    @Override
                    public void words(final String more) {
                        // Nobody watches it write.
                    }

                    @Override
                    public void done(final Answer answer) {
                        desk.server().execute(() -> DutyBrain.this.done(now, answer));
                    }

                    @Override
                    public void failed(final Failure failure) {
                        desk.server().execute(() -> DutyBrain.this.failed(now, failure));
                    }
                });
        now.stopping = call::stop;
    }

    private void done(final Asking now, final Answer answer) {
        if (asking == now) {
            now.stopping = null;
            letGo();
            // Told whole, at the end: they are what its log and whoever wrote to it are given.
            if (!answer.message().words().isBlank()) {
                now.to.words(answer.message().words());
            }
            now.to.done(answer);
        }
    }

    private void failed(final Asking now, final Failure failure) {
        if (asking == now) {
            now.stopping = null;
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

    private List<LoadedLanguageModel> serving() {
        return desk.computer(duty).flatMap(Networks::of).map(network -> Serving.of(network, model)).orElse(List.of());
    }
}
