/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.net.RelayOver;
import dev.jstech.agents.net.RelayPart;
import dev.jstech.agents.net.TakeTurn;
import dev.jstech.agents.net.TurnStands;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.run.IBrain;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.TalkJson;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * One answer on its way: first a turn with a machine that has the model loaded, then the provider, the player's own
 * or, when they have none for that model, the server's. The player's key stays in the player's game either way.
 */
final class Answering {

    private final ComputerLink link;
    private final AgentModel model;
    @Nullable
    private final Provider provider;
    private final UUID about;
    private final Question question;
    private final IBrain.IHearing to;
    private final UUID turn = UUID.randomUUID();
    @Nullable
    private ProviderClient.Call call;
    private boolean begun;
    private boolean over;

    /** @param provider the player's own provider, or null when the server's is to be asked */
    Answering(final ComputerLink link, final AgentModel model, @Nullable final Provider provider, final UUID about,
              final Question question, final IBrain.IHearing to) {
        this.link = link;
        this.model = model;
        this.provider = provider;
        this.about = about;
        this.question = question;
        this.to = to;
    }

    void begin() {
        Links.began(turn, this);
        PacketDistributor.sendToServer(new TakeTurn(link.host(), turn, model.id()));
    }

    /** Stops it, whoever listens told nothing: the player who stopped it knows. */
    void stop() {
        end();
    }

    void stands(final TurnStands how) {
        switch (how.how()) {
            case TurnStands.WAITS -> to.queued(how.before());
            case TurnStands.GRANTED -> granted();
            case TurnStands.NOT_SERVED -> fail(Failure.of(Failure.Kind.NOT_SERVED));
            case TurnStands.LOST -> fail(Failure.of(Failure.Kind.LOST));
            default -> {
                // A server that says more than this game knows: what it granted already stands.
            }
        }
    }

    void relayed(final String words) {
        if (!over) {
            to.words(words);
        }
    }

    void relayedLast(final RelayOver last) {
        if (over) {
            return;
        }
        if (!last.ok()) {
            fail(new Failure(named(last.how()), last.text()));
            return;
        }
        try {
            final Answer answer = new Answer(TalkJson.question(last.text()).messages().getFirst(),
                    Answer.End.valueOf(last.how()), 0L, 0L);
            end();
            to.done(answer);
        } catch (final IllegalArgumentException garbled) {
            fail(Failure.of(Failure.Kind.BROKEN));
        }
    }

    private void granted() {
        if (begun || over) {
            return;
        }
        begun = true;
        to.thinking();
        if (provider != null) {
            call = Links.providers().ask(provider, question, new Hopping());
        } else {
            relay();
        }
    }

    private void relay() {
        final byte[] whole = TalkJson.write(question).getBytes(StandardCharsets.UTF_8);
        if (whole.length > RelayPart.WHOLE) {
            fail(Failure.of(Failure.Kind.TOO_LONG));
            return;
        }
        for (int at = 0; at < whole.length; at += RelayPart.PART) {
            final int to = Math.min(whole.length, at + RelayPart.PART);
            PacketDistributor.sendToServer(new RelayPart(turn, about, to == whole.length,
                    Arrays.copyOfRange(whole, at, to)));
        }
    }

    private void fail(final Failure failure) {
        if (!over) {
            end();
            to.failed(failure);
        }
    }

    private void end() {
        over = true;
        if (call != null) {
            call.stop();
        }
        Links.over(turn);
    }

    private static Failure.Kind named(final String kind) {
        try {
            return Failure.Kind.valueOf(kind);
        } catch (final IllegalArgumentException newer) {
            return Failure.Kind.BROKEN;
        }
    }

    /** Brings what is heard on the thread an answer is read on to the game's own. */
    private final class Hopping implements IBrain.IHearing {

        @Override
        public void queued(final int before) {
            throw new IllegalStateException("a provider has no turns");
        }

        @Override
        public void words(final String more) {
            hop(() -> to.words(more));
        }

        @Override
        public void thinking() {
            hop(to::thinking);
        }

        @Override
        public void done(final Answer answer) {
            hop(() -> {
                call = null;
                end();
                to.done(answer);
            });
        }

        @Override
        public void failed(final Failure failure) {
            hop(() -> {
                call = null;
                fail(failure);
            });
        }

        private void hop(final Runnable then) {
            Minecraft.getInstance().execute(() -> {
                if (!over) {
                    then.run();
                }
            });
        }
    }
}
