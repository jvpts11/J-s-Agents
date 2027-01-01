/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.agents.act.Tools;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.model.Effort;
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
import dev.jstech.agents.talk.Tokens;
import dev.jstech.agents.talk.Window;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Asks the server's own providers for the players who have none, one question to a turn, and passes on what they
 * answer. The player's game sends the conversation and nothing else: the address, the key and the real model are the
 * server's, and it says none of them. What goes to the provider is made anew from it here, with the tools the agents
 * have, the effort the server lets them and as much as their machine holds, so a game that was changed gets no more
 * than one that was not. Nothing of the server waits for a provider.
 */
public final class RelayDesk {

    private final AgentsServer desk;
    private final Map<UUID, Relay> relays = new HashMap<>();

    /* More than the longest an agent is told of itself, with a project's own words. */
    private static final int MOST_TOLD = 48_000;

    RelayDesk(final AgentsServer desk) {
        this.desk = desk;
    }

    /** One question on its way: its parts as they come in, and then the answer's words as they go out. */
    private static final class Relay {

        private final UUID player;
        private final ByteArrayOutputStream parts = new ByteArrayOutputStream();
        /* Written on the thread the answer is read on, taken out on the server's. */
        private final Deque<Chunk> words = new ArrayDeque<>();
        private boolean whole;
        @Nullable
        private ProviderClient.Call call;

        Relay(final UUID player) {
            this.player = player;
        }
    }

    /** Some of an answer as it comes: the agent's own words, or what a tool is given, by the tool's name. */
    private static final class Chunk {

        private final String tool;
        private final StringBuilder words = new StringBuilder();

        Chunk(final String tool) {
            this.tool = tool;
        }
    }

    /** Takes a part of a question; with its last one, it is asked. */
    public void part(final ServerPlayer player, final RelayPart part) {
        final AgentModel model = desk.turns().holding(player.getUUID(), part.turn()).orElse(null);
        if (model == null) {
            relays.remove(part.turn());
            fail(player, part.turn(), Failure.Kind.LOST);
            return;
        }
        final Relay relay = relays.computeIfAbsent(part.turn(), any -> new Relay(player.getUUID()));
        // One turn is one answer: a second question in it is not asked.
        if (relay.whole || !relay.player.equals(player.getUUID())) {
            return;
        }
        relay.parts.writeBytes(part.bytes());
        if (relay.parts.size() > RelayPart.WHOLE) {
            refuse(player, part.turn(), Failure.Kind.TOO_LONG);
        } else if (part.last()) {
            relay.whole = true;
            ask(player, part, model, relay);
        }
    }

    void kept(final UUID player, final Collection<UUID> needed) {
        final List<Relay> gone = new ArrayList<>();
        relays.entrySet().removeIf(each -> each.getValue().player.equals(player) && !needed.contains(each.getKey())
                && gone.add(each.getValue()));
        gone.forEach(RelayDesk::stop);
    }

    void tick() {
        relays.forEach(this::pour);
        // One whose turn went before it was whole is asked by nobody any more.
        relays.entrySet().removeIf(each -> !each.getValue().whole
                && !desk.turns().holds(each.getValue().player, each.getKey()));
    }

    void close() {
        final List<Relay> all = List.copyOf(relays.values());
        relays.clear();
        all.forEach(RelayDesk::stop);
    }

    private static void stop(final Relay relay) {
        if (relay.call != null) {
            relay.call.stop();
        }
    }

    /*
     * Counted before it is read: reading four megabytes that somebody made up is work too. It is read on a thread of
     * its own, for no question to hold the world up.
     */
    private void ask(final ServerPlayer player, final RelayPart part, final AgentModel model, final Relay relay) {
        final UUID turn = part.turn();
        final Provider provider = desk.book().of(model);
        if (!provider.ready()) {
            refuse(player, turn, Failure.Kind.NO_PROVIDER);
            return;
        }
        final byte[] sent = relay.parts.toByteArray();
        final long guess = sent.length / Tokens.LETTERS;
        if (!desk.limit().take(player.getUUID(), part.about(), guess)) {
            refuse(player, turn, Failure.Kind.OUT_OF_QUESTIONS);
            return;
        }
        final Effort most = desk.book().mostEffort();
        Thread.ofVirtual().name("jsagents-relay").start(() -> {
            final Question question;
            try {
                question = rebuilt(TalkJson.question(new String(sent, StandardCharsets.UTF_8)), model, most);
            } catch (final IllegalArgumentException garbled) {
                desk.later(() -> refused(turn, relay, Failure.Kind.REFUSED));
                return;
            }
            desk.later(() -> {
                if (relays.get(turn) == relay) {
                    relay.call = desk.client().ask(provider, question, new Hearing(turn, relay, guess));
                }
            });
        });
    }

    /* What is asked of the provider, from what a player's game says it wants to ask. */
    private static Question rebuilt(final Question sent, final AgentModel model, final Effort most) {
        final Budget budget = Budget.of(model, sent.effort().atMost(most));
        final String told = sent.system().substring(0, Math.min(sent.system().length(), MOST_TOLD));
        return Window.fit(new Question(told, sent.messages(), Tools.known(sent.tools()),
                Math.min(sent.mostAnswer(), budget.answer()), budget.effort())).question();
    }

    /** Hears the provider on a thread of its own, and says what it heard on the server's. */
    private final class Hearing implements IAnswerListener {

        private final UUID turn;
        private final Relay relay;
        private final long guess;
        private String tool = "";

        Hearing(final UUID turn, final Relay relay, final long guess) {
            this.turn = turn;
            this.relay = relay;
            this.guess = guess;
        }

        @Override
        public void words(final String more) {
            poured("", more);
        }

        @Override
        public void asking(final String tool) {
            synchronized (relay.words) {
                relay.words.add(new Chunk(tool));
            }
            this.tool = tool;
        }

        @Override
        public void giving(final String more) {
            poured(tool, more);
        }

        @Override
        public void done(final Answer answer) {
            final RelayOver last = RelayOver.answered(turn, answer);
            desk.later(() -> {
                desk.limit().took(relay.player, guess, answer.read() + answer.written());
                over(turn, relay, last);
            });
        }

        @Override
        public void failed(final Failure failure) {
            // The provider's words may say whose account it is, so the player is told only what kind of failure.
            desk.later(() -> refused(turn, relay, failure.kind()));
        }

        /* Joined to what came before it, as much as goes over at once; what a tool begins with says it begins. */
        private void poured(final String to, final String more) {
            synchronized (relay.words) {
                for (int from = 0; from < more.length(); from += RelayWords.MOST) {
                    final String some = more.substring(from, Math.min(more.length(), from + RelayWords.MOST));
                    final Chunk last = relay.words.peekLast();
                    if (last == null || last.words.isEmpty() || !last.tool.equals(to)
                            || last.words.length() + some.length() > RelayWords.MOST) {
                        relay.words.add(new Chunk(to));
                    }
                    relay.words.getLast().words.append(some);
                }
            }
        }
    }

    private void refused(final UUID turn, final Relay relay, final Failure.Kind kind) {
        over(turn, relay, RelayOver.failed(turn, Failure.of(kind)));
    }

    private void over(final UUID turn, final Relay relay, final RelayOver last) {
        if (relays.remove(turn, relay)) {
            pour(turn, relay);
            final ServerPlayer player = desk.server().getPlayerList().getPlayer(relay.player);
            if (player != null) {
                PacketDistributor.sendToPlayer(player, last);
            }
        }
    }

    /* Sends the words that came since the last tick, all of one tick's together. */
    private void pour(final UUID turn, final Relay relay) {
        final ServerPlayer player = desk.server().getPlayerList().getPlayer(relay.player);
        final List<Chunk> some;
        synchronized (relay.words) {
            some = List.copyOf(relay.words);
            relay.words.clear();
        }
        if (player != null) {
            some.forEach(each -> PacketDistributor.sendToPlayer(player,
                    new RelayWords(turn, each.tool, each.words.toString())));
        }
    }

    private void refuse(final ServerPlayer player, final UUID turn, final Failure.Kind kind) {
        relays.remove(turn);
        // Whoever asked what cannot be asked waits for its next turn like everybody else.
        desk.turns().letGo(turn);
        fail(player, turn, kind);
    }

    private static void fail(final ServerPlayer player, final UUID turn, final Failure.Kind kind) {
        PacketDistributor.sendToPlayer(player, RelayOver.failed(turn, Failure.of(kind)));
    }
}
