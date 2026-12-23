/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.book.Leaves;
import dev.jstech.agents.book.ProviderBook;
import dev.jstech.agents.net.AskOwner;
import dev.jstech.agents.net.IFromServer;
import dev.jstech.agents.net.RelayOver;
import dev.jstech.agents.net.RelayWords;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.StopOwner;
import dev.jstech.agents.net.TurnStands;
import dev.jstech.agents.net.TurnsKept;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.provider.IAnswerListener;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.talk.Question;
import dev.jstech.computers.host.IHostAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;

/** The player's own side of everything that goes to the server and comes back: their providers, turns and computers. */
public final class Links {

    private static final ProviderBook BOOK = new ProviderBook(FMLPaths.CONFIGDIR.get(), ProviderBook.Side.PLAYER);
    private static final ProviderClient PROVIDERS = new ProviderClient(ProviderClient.Patience.USUAL);
    private static final Map<IHostAddress, ComputerLink> COMPUTERS = new HashMap<>();
    private static final Map<UUID, Answering> TURNS = new LinkedHashMap<>();
    private static final Leaves LEAVES = new Leaves(FMLPaths.CONFIGDIR.get());
    private static final OwnerHand OWNER = new OwnerHand(LEAVES);
    /* How often the server is told which turns are still needed: well inside what it waits before it lets one go. */
    private static final int KEEP = 100;

    private static int ticks;

    private Links() {
    }

    /** Reads the player's file, and listens to the server. */
    public static void open() {
        BOOK.load();
        LEAVES.load();
        IFromServer.Holder.set(payload -> {
            switch (payload) {
                case Standing standing -> to(standing.host()).stands(standing);
                case WorkDone done -> COMPUTERS.values().forEach(computer -> computer.done(done));
                case TurnStands turn -> {
                    final Answering answering = TURNS.get(turn.turn());
                    if (answering != null) {
                        answering.stands(turn);
                    }
                }
                case RelayWords words -> {
                    final Answering answering = TURNS.get(words.turn());
                    if (answering != null) {
                        answering.relayed(words.words());
                    }
                }
                case RelayOver over -> {
                    final Answering answering = TURNS.get(over.turn());
                    if (answering != null) {
                        answering.relayedLast(over);
                    }
                }
                case AskOwner asked -> OWNER.asked(asked);
                case StopOwner stop -> OWNER.stopped(stop);
                default -> throw new IllegalArgumentException("nothing the server sends: " + payload);
            }
        });
    }

    /** The player's own providers. */
    public static ProviderBook book() {
        return BOOK;
    }

    /** The deployed agents the player's own provider answers for. */
    public static Leaves leaves() {
        return LEAVES;
    }

    /** Asks a provider something of its own, apart from any agent, as the test of one does. */
    public static void ask(final Provider provider, final Question question, final IAnswerListener to) {
        PROVIDERS.ask(provider, question, to);
    }

    static ProviderClient providers() {
        return PROVIDERS;
    }

    /** The computer at that address. */
    public static ComputerLink to(final IHostAddress host) {
        return COMPUTERS.computeIfAbsent(host, ComputerLink::new);
    }

    /** Once a tick of the player's game. */
    public static void tick() {
        ticks++;
        COMPUTERS.values().forEach(computer -> computer.tick(ticks));
        if (ticks % KEEP == 0 && !TURNS.isEmpty()) {
            tellTurns();
        }
    }

    /** The player left the world: nothing goes on, and nothing of its computers is kept. */
    public static void leave() {
        new ArrayList<>(TURNS.values()).forEach(Answering::stop);
        TURNS.clear();
        COMPUTERS.clear();
        OWNER.leave();
    }

    static int now() {
        return ticks;
    }

    static void began(final UUID turn, final Answering answering) {
        TURNS.put(turn, answering);
    }

    static void over(final UUID turn) {
        if (TURNS.remove(turn) != null) {
            tellTurns();
        }
    }

    private static void tellTurns() {
        final List<UUID> needed = TURNS.keySet().stream().limit(TurnsKept.MOST).toList();
        PacketDistributor.sendToServer(new TurnsKept(needed));
    }
}
