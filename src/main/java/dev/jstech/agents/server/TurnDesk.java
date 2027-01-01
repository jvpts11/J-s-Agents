/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.net.At;
import dev.jstech.agents.net.TakeTurn;
import dev.jstech.agents.net.TurnStands;
import dev.jstech.agents.net.TurnsKept;
import dev.jstech.computers.api.ai.ITokenLease;
import dev.jstech.computers.api.ai.LanguageModels;
import dev.jstech.computers.api.ai.LoadedLanguageModel;
import dev.jstech.computers.api.ai.ModelConversation;
import dev.jstech.computers.api.machine.Computers;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.network.INetwork;
import dev.jstech.computers.api.network.Networks;
import dev.jstech.core.uuid.NetworkUuid;
import dev.jstech.core.uuid.NodeUuid;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Whose turn it is with the network's models. An answer holds its share of the tokens of the machine its model is
 * loaded on for as long as it is being written; when a machine has none left the next waits, and whoever asked first
 * is first.
 */
public final class TurnDesk {

    private final MinecraftServer server;
    private final Map<UUID, Turn> turns = new LinkedHashMap<>();
    private int ticks;

    /* How often the ones waiting are looked at, and the ones holding renewed: well inside what a lease stands for. */
    private static final int EVERY = 5;
    private static final int RENEW = 40;
    /*
     * A game that says nothing of its turns for this long has gone; in the time of people, which no tick rate moves,
     * as the game it is heard from does not tick any faster.
     */
    private static final long FORGOTTEN = 25_000L;
    /* An answer may take its hour on a slow machine, but past this it gives way to whoever waits. */
    private static final long LONG = 600_000L;

    TurnDesk(final MinecraftServer server) {
        this.server = server;
    }

    /** A turn asked for, waiting or holding. */
    private static final class Turn {

        private final UUID player;
        private final ServerLevel level;
        private final At computer;
        private final AgentModel model;
        private final UUID talk;
        private final String title;
        private final String holder;
        /* How long its conversation is, as the player's game last said. */
        private long tokens;
        private long heard = AgentsServer.clock();
        private long granted;
        private int told = -1;
        @Nullable
        private ITokenLease lease;

        Turn(final ServerPlayer player, final IComputer computer, final AgentModel model, final TakeTurn asked) {
            this.player = player.getUUID();
            this.level = computer.level();
            this.computer = At.of(computer);
            this.model = model;
            this.talk = asked.talk();
            this.title = asked.title().isBlank() ? model.brand().shown() : asked.title();
            this.tokens = asked.tokens();
            this.holder = player.getGameProfile().getName();
        }

        /* The network of the computer it was asked for on, whichever one its rack's screen shows by now. */
        private Optional<INetwork> network() {
            return computer.node().flatMap(node -> Computers.at(level, computer.host(), new NodeUuid(node)))
                    .or(() -> computer.node().isEmpty() ? Computers.at(level, computer.host()) : Optional.empty())
                    .flatMap(Networks::of);
        }
    }

    /** The machines that have a model loaded on a network, looked for once each time the line is gone through. */
    private record Line(NetworkUuid network, AgentModel model) {
    }

    /** That player's agent, on that computer, wants an answer of that model. */
    public void take(final ServerPlayer player, final IComputer computer, final TakeTurn asked) {
        final Optional<AgentModel> found = AgentModels.of(asked.model());
        final long held = turns.values().stream().filter(each -> each.player.equals(player.getUUID())).count();
        if (!asked.at().is(computer) || found.isEmpty() || turns.containsKey(asked.turn())
                || held >= TurnsKept.MOST) {
            PacketDistributor.sendToPlayer(player, new TurnStands(asked.turn(), TurnStands.NOT_SERVED, 0));
            return;
        }
        turns.put(asked.turn(), new Turn(player, computer, found.get(), asked));
        look();
    }

    /** Whether that player holds that turn now. */
    public boolean holds(final UUID player, final UUID turn) {
        return holding(player, turn).isPresent();
    }

    /** The model of a turn that player holds now. */
    public Optional<AgentModel> holding(final UUID player, final UUID turn) {
        final Turn found = turns.get(turn);
        return found != null && found.player.equals(player) && found.lease != null && found.lease.stands()
                ? Optional.of(found.model) : Optional.empty();
    }

    /** The most tokens the machines that could answer that turn have a conversation in; empty when none has it. */
    OptionalLong window(final UUID turn) {
        final Turn found = turns.get(turn);
        return found == null ? OptionalLong.empty() : found.network().map(on -> Serving.of(on, found.model))
                .orElse(List.of()).stream().mapToLong(LoadedLanguageModel::window).max();
    }

    /** Whether somebody waits in line for that model on that network. */
    public boolean waits(final NetworkUuid network, final AgentModel model) {
        return turns.values().stream().anyMatch(each -> each.lease == null && each.model.equals(model)
                && each.network().filter(on -> on.id().equals(network)).isPresent());
    }

    /** Lets a turn go, of a player who asked nothing in it that could be answered. */
    void letGo(final UUID turn) {
        final Turn found = turns.remove(turn);
        if (found != null) {
            letGo(found);
        }
    }

    /** Gives back the room that conversation takes on whatever machine keeps the thread of it. */
    public void over(final IComputer computer, final UUID talk) {
        Networks.of(computer).ifPresent(network -> LanguageModels.forget(network, talk));
    }

    void kept(final UUID player, final Collection<TurnsKept.Turn> needed) {
        final Map<UUID, Long> lengths = new HashMap<>();
        needed.forEach(each -> lengths.put(each.id(), each.tokens()));
        final boolean freed = turns.entrySet().removeIf(each -> {
            final Turn turn = each.getValue();
            if (!turn.player.equals(player)) {
                return false;
            }
            turn.heard = AgentsServer.clock();
            if (lengths.containsKey(each.getKey())) {
                // What it takes of the machine's cards grows as the answer is written.
                turn.tokens = Math.max(0L, lengths.get(each.getKey()));
                if (turn.lease != null) {
                    turn.lease.reaches(turn.tokens);
                }
                return false;
            }
            letGo(turn);
            return true;
        });
        if (freed) {
            // Somebody may have waited for just this.
            look();
        }
    }

    void tick() {
        ticks++;
        if (turns.isEmpty()) {
            return;
        }
        final long now = AgentsServer.clock();
        turns.entrySet().removeIf(each -> {
            final boolean gone = now - each.getValue().heard > FORGOTTEN;
            if (gone) {
                letGo(each.getValue());
                tell(each.getValue(), each.getKey(), TurnStands.LOST, 0);
            }
            return gone;
        });
        if (ticks % EVERY == 0) {
            look();
        }
    }

    /* Gives those waiting what there is, in the order they asked, and tells the ones whose machine went away. */
    private void look() {
        final Map<Line, Integer> ahead = new HashMap<>();
        final Map<Line, List<LoadedLanguageModel>> loaded = new HashMap<>();
        for (final Iterator<Map.Entry<UUID, Turn>> each = turns.entrySet().iterator(); each.hasNext();) {
            final Map.Entry<UUID, Turn> one = each.next();
            final Turn turn = one.getValue();
            if (turn.lease != null) {
                if (!turn.lease.stands()) {
                    each.remove();
                    tell(turn, one.getKey(), TurnStands.LOST, 0);
                } else if (ticks % RENEW == 0) {
                    turn.lease.renew();
                }
                continue;
            }
            final Optional<INetwork> network = turn.network();
            final Optional<Line> line = network.map(on -> new Line(on.id(), turn.model));
            final List<LoadedLanguageModel> serving = line.isEmpty() ? List.of() : loaded.computeIfAbsent(line.get(),
                    any -> Serving.of(network.get(), turn.model));
            if (serving.isEmpty()) {
                each.remove();
                tell(turn, one.getKey(), TurnStands.NOT_SERVED, 0);
                continue;
            }
            if (Serving.tooSlow(serving)) {
                // No wait would do: the machine never has what one answer takes.
                each.remove();
                tell(turn, one.getKey(), TurnStands.TOO_SLOW, 0);
                continue;
            }
            final int before = ahead.merge(line.get(), 1, Integer::sum) - 1;
            // Whoever waits before it is served first, though a machine may have room for a smaller one.
            if (before == 0 && hold(turn, serving)) {
                ahead.remove(line.get());
                tell(turn, one.getKey(), TurnStands.GRANTED, 0);
            } else if (turn.told != before) {
                turn.told = before;
                tell(turn, one.getKey(), TurnStands.WAITS, before);
            }
        }
        if (!ahead.isEmpty()) {
            makeRoom(ahead.keySet());
        }
    }

    /* Has the ones that held a machine for very long give way where somebody waits for it. */
    private void makeRoom(final Collection<Line> waited) {
        final long now = AgentsServer.clock();
        turns.entrySet().removeIf(each -> {
            final Turn turn = each.getValue();
            final boolean gone = turn.lease != null && now - turn.granted > LONG && turn.network()
                    .filter(on -> waited.contains(new Line(on.id(), turn.model))).isPresent();
            if (gone) {
                letGo(turn);
                tell(turn, each.getKey(), TurnStands.LOST, 0);
            }
            return gone;
        });
    }

    private static boolean hold(final Turn turn, final List<LoadedLanguageModel> serving) {
        turn.lease = Serving.hold(serving, new ModelConversation(turn.talk, turn.title, turn.holder, turn.tokens))
                .orElse(null);
        turn.granted = AgentsServer.clock();
        return turn.lease != null;
    }

    private static void letGo(final Turn turn) {
        if (turn.lease != null) {
            turn.lease.release();
        }
    }

    private void tell(final Turn turn, final UUID id, final int how, final int before) {
        final ServerPlayer player = server.getPlayerList().getPlayer(turn.player);
        if (player != null) {
            PacketDistributor.sendToPlayer(player, new TurnStands(id, how, before));
        }
    }

    /** The turns waiting or holding, for a test. */
    public List<UUID> all() {
        return new ArrayList<>(turns.keySet());
    }
}
