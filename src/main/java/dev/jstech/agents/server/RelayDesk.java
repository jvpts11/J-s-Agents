/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.agents.book.ProviderBook;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.net.RelayOver;
import dev.jstech.agents.net.RelayPart;
import dev.jstech.agents.net.RelayWords;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.IAnswerListener;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.TalkJson;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Asks the server's own providers for the players who have none, one question to a turn, and passes on what they
 * answer. The player's game sends the conversation and nothing else: the address, the key and the real model are the
 * server's, and it says none of them. Nothing of the server waits for a provider.
 */
public final class RelayDesk {

    private final MinecraftServer server;
    private final ProviderBook book;
    private final QuestionLimit limit;
    private final TurnDesk turns;
    private final ProviderClient client;
    private final Map<UUID, Relay> relays = new HashMap<>();

    private static final long NANOS = 1_000_000L;

    RelayDesk(final MinecraftServer server, final ProviderBook book, final QuestionLimit limit, final TurnDesk turns,
              final ProviderClient client) {
        this.server = server;
        this.book = book;
        this.limit = limit;
        this.turns = turns;
        this.client = client;
    }

    /** One question on its way: its parts as they come in, and then the answer's words as they go out. */
    private static final class Relay {

        private final UUID player;
        private final ByteArrayOutputStream parts = new ByteArrayOutputStream();
        /* Written on the thread the answer is read on, taken out on the server's. */
        private final StringBuffer words = new StringBuffer();
        @Nullable
        private ProviderClient.Call call;

        Relay(final UUID player) {
            this.player = player;
        }
    }

    /** Takes a part of a question; with its last one, it is asked. */
    public void part(final ServerPlayer player, final RelayPart part) {
        final AgentModel model = turns.holding(player.getUUID(), part.turn()).orElse(null);
        if (model == null) {
            relays.remove(part.turn());
            fail(player, part.turn(), Failure.of(Failure.Kind.LOST));
            return;
        }
        final Relay relay = relays.computeIfAbsent(part.turn(), any -> new Relay(player.getUUID()));
        // One turn is one answer: a second question in it is not asked.
        if (relay.call != null || !relay.player.equals(player.getUUID())) {
            return;
        }
        relay.parts.writeBytes(part.bytes());
        if (relay.parts.size() > RelayPart.WHOLE) {
            relays.remove(part.turn());
            fail(player, part.turn(), Failure.of(Failure.Kind.TOO_LONG));
        } else if (part.last()) {
            ask(player, part, model, relay);
        }
    }

    void kept(final UUID player, final Collection<UUID> needed) {
        relays.entrySet().removeIf(each -> {
            final boolean gone = each.getValue().player.equals(player) && !needed.contains(each.getKey());
            if (gone && each.getValue().call != null) {
                each.getValue().call.stop();
            }
            return gone;
        });
    }

    void tick() {
        relays.forEach((turn, relay) -> pour(turn, relay));
    }

    void close() {
        relays.values().forEach(relay -> {
            if (relay.call != null) {
                relay.call.stop();
            }
        });
        relays.clear();
    }

    private void ask(final ServerPlayer player, final RelayPart part, final AgentModel model, final Relay relay) {
        final Provider provider = book.of(model);
        if (!provider.ready()) {
            refuse(player, part.turn(), Failure.Kind.NO_PROVIDER);
            return;
        }
        final Question sent;
        try {
            sent = TalkJson.question(relay.parts.toString(StandardCharsets.UTF_8));
        } catch (final IllegalArgumentException garbled) {
            refuse(player, part.turn(), Failure.Kind.REFUSED);
            return;
        }
        if (!limit.take(player.getUUID(), part.about(), server.getNextTickTime() / NANOS)) {
            refuse(player, part.turn(), Failure.Kind.OUT_OF_QUESTIONS);
            return;
        }
        // The server's owner pays for it, so how hard it is tried is theirs to say.
        final Question question = sent.trying(book.mostEffort()).within(Budget.answer(book.mostEffort()));
        relay.call = client.ask(provider, question, new IAnswerListener() {
            @Override
            public void words(final String more) {
                relay.words.append(more);
            }

            @Override
            public void done(final Answer answer) {
                server.execute(() -> over(part.turn(), relay, new RelayOver(part.turn(), true, answer.end().name(),
                        TalkJson.write(Question.holding(answer.message())))));
            }

            @Override
            public void failed(final Failure failure) {
                // The provider's words may say whose account it is, so the player is told only what kind of failure.
                server.execute(() -> over(part.turn(), relay, new RelayOver(part.turn(), false, failure.kind().name(),
                        "")));
            }
        });
    }

    private void over(final UUID turn, final Relay relay, final RelayOver last) {
        if (relays.remove(turn, relay)) {
            pour(turn, relay);
            final ServerPlayer player = server.getPlayerList().getPlayer(relay.player);
            if (player != null) {
                PacketDistributor.sendToPlayer(player, last);
            }
        }
    }

    /* Sends the words that came since the last tick, all of one tick's together. */
    private void pour(final UUID turn, final Relay relay) {
        final ServerPlayer player = server.getPlayerList().getPlayer(relay.player);
        while (player != null && !relay.words.isEmpty()) {
            final String some;
            synchronized (relay.words) {
                some = relay.words.substring(0, Math.min(relay.words.length(), RelayWords.MOST));
                relay.words.delete(0, some.length());
            }
            PacketDistributor.sendToPlayer(player, new RelayWords(turn, some));
        }
    }

    private void refuse(final ServerPlayer player, final UUID turn, final Failure.Kind kind) {
        relays.remove(turn);
        fail(player, turn, Failure.of(kind));
    }

    private static void fail(final ServerPlayer player, final UUID turn, final Failure failure) {
        PacketDistributor.sendToPlayer(player, new RelayOver(turn, false, failure.kind().name(), failure.detail()));
    }
}
