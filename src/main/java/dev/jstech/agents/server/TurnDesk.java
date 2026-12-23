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
import dev.jstech.agents.net.TurnStands;
import dev.jstech.agents.net.TurnsKept;
import dev.jstech.computers.api.ai.ITokenLease;
import dev.jstech.computers.api.ai.LoadedLanguageModel;
import dev.jstech.computers.api.machine.Computers;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.network.Networks;
import dev.jstech.computers.host.IHostAddress;
import dev.jstech.core.uuid.NetworkUuid;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    /* A game that says nothing of its turns for this long has gone. */
    private static final int FORGOTTEN = 400;

    TurnDesk(final MinecraftServer server) {
        this.server = server;
    }

    /** A turn asked for, waiting or holding. */
    private static final class Turn {

        private final UUID player;
        private final ServerLevel level;
        private final IHostAddress computer;
        private final AgentModel model;
        private final String holder;
        private int heard;
        private int told = -1;
        @Nullable
        private ITokenLease lease;

        Turn(final ServerPlayer player, final IComputer computer, final AgentModel model, final int now) {
            this.player = player.getUUID();
            this.level = computer.level();
            this.computer = computer.address();
            this.model = model;
            this.holder = player.getGameProfile().getName() + ", " + model.brand().shown();
            this.heard = now;
        }
    }

    /** That player's agent, on that computer, wants an answer of that model. */
    public void take(final ServerPlayer player, final IComputer computer, final UUID turn, final String model) {
        final Optional<AgentModel> found = AgentModels.of(model);
        final long held = turns.values().stream().filter(each -> each.player.equals(player.getUUID())).count();
        if (found.isEmpty() || turns.containsKey(turn) || held >= TurnsKept.MOST) {
            PacketDistributor.sendToPlayer(player, new TurnStands(turn, TurnStands.NOT_SERVED, 0));
            return;
        }
        turns.put(turn, new Turn(player, computer, found.get(), ticks));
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

    void kept(final UUID player, final Collection<UUID> needed) {
        turns.entrySet().removeIf(each -> {
            final Turn turn = each.getValue();
            if (!turn.player.equals(player)) {
                return false;
            }
            turn.heard = ticks;
            if (needed.contains(each.getKey())) {
                return false;
            }
            letGo(turn);
            return true;
        });
        // Somebody may have waited for just this.
        look();
    }

    void tick() {
        ticks++;
        if (turns.isEmpty()) {
            return;
        }
        turns.values().removeIf(turn -> {
            final boolean gone = ticks - turn.heard > FORGOTTEN;
            if (gone) {
                letGo(turn);
            }
            return gone;
        });
        if (ticks % EVERY == 0) {
            look();
        }
    }

    /* Gives those waiting what there is, in the order they asked, and tells the ones whose machine went away. */
    private void look() {
        final Map<String, Integer> ahead = new LinkedHashMap<>();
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
            final Optional<NetworkUuid> network = Computers.at(turn.level, turn.computer)
                    .flatMap(IComputer::network);
            final List<LoadedLanguageModel> serving = network.flatMap(id -> Networks.of(turn.level, id))
                    .map(on -> Serving.of(on, turn.model)).orElse(List.of());
            if (serving.isEmpty()) {
                each.remove();
                tell(turn, one.getKey(), TurnStands.NOT_SERVED, 0);
                continue;
            }
            final String line = network.get() + turn.model.id();
            final int before = ahead.merge(line, 1, Integer::sum) - 1;
            // Whoever waits before it is served first, though a machine may have room for a smaller one.
            if (before == 0 && hold(turn, serving)) {
                ahead.remove(line);
                tell(turn, one.getKey(), TurnStands.GRANTED, 0);
            } else if (turn.told != before) {
                turn.told = before;
                tell(turn, one.getKey(), TurnStands.WAITS, before);
            }
        }
    }

    private static boolean hold(final Turn turn, final List<LoadedLanguageModel> serving) {
        turn.lease = Serving.hold(serving, turn.holder).orElse(null);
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
