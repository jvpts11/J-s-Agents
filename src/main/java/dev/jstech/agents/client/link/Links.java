/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.book.KeyRing;
import dev.jstech.agents.book.Leaves;
import dev.jstech.agents.book.ProviderBook;
import dev.jstech.agents.book.Seal;
import dev.jstech.agents.net.AskOwner;
import dev.jstech.agents.net.IFromServer;
import dev.jstech.agents.net.RelayOver;
import dev.jstech.agents.net.RelayWords;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.StopOwner;
import dev.jstech.agents.net.TurnStands;
import dev.jstech.agents.net.TurnsKept;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.net.WorkGoesOn;
import dev.jstech.agents.provider.IAnswerListener;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.talk.Question;
import dev.jstech.computers.host.IHostAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** The player's own side of everything that goes to the server and comes back: their providers, turns and computers. */
public final class Links {

    /*
     * The player's own folder and not the game's, which is what modpacks are made of: their keys, who they were told
     * their words go to, and what they left at work.
     */
    private static final Path HOME = Path.of(System.getProperty("jsagents.home",
            Path.of(System.getProperty("user.home"), ".jsagents").toString()));
    private static final KeyRing KEYS = new KeyRing(HOME);
    private static final ProviderBook BOOK = ProviderBook.ofPlayer(FMLPaths.CONFIGDIR.get(), KEYS);
    private static final ProviderClient PROVIDERS = new ProviderClient(ProviderClient.Patience.USUAL);
    private static final Map<IHostAddress, ComputerLink> COMPUTERS = new HashMap<>();
    private static final Map<UUID, Answering> TURNS = new LinkedHashMap<>();
    private static final List<AgentSession> SESSIONS = new ArrayList<>();
    private static final Leaves LEAVES = new Leaves(HOME);
    private static final OwnerHand OWNER = new OwnerHand(LEAVES);
    /* How often the server is told which turns are still needed: well inside what it waits before it lets one go. */
    private static final int KEEP = 100;
    @Nullable
    private static Seal seal;
    private static int ticks;
    private static int heardAt;

    private Links() {
    }

    /** Reads the player's file, and listens to the server. */
    public static void open() {
        BOOK.load();
        LEAVES.load();
        IFromServer.Holder.set(payload -> {
            heardAt = ticks;
            switch (payload) {
                case Standing standing -> known(standing.host()).ifPresent(computer -> computer.stands(standing));
                case WorkDone done -> List.copyOf(COMPUTERS.values()).forEach(computer -> computer.done(done));
                case WorkGoesOn on -> COMPUTERS.values().forEach(computer -> computer.goesOn(on.ids()));
                case TurnStands turn -> turn(turn.turn()).ifPresent(answering -> answering.stands(turn));
                case RelayWords words -> turn(words.turn()).ifPresent(answering -> answering.relayed(words));
                case RelayOver over -> turn(over.turn()).ifPresent(answering -> answering.relayedLast(over));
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

    /** The player's keys, and who they were told their words go to. */
    public static KeyRing keys() {
        return KEYS;
    }

    /** The deployed agents the player's own provider answers for. */
    public static Leaves leaves() {
        return LEAVES;
    }

    /** What tells what this player's games wrote on a computer from what others did. */
    public static Seal seal() {
        if (seal == null) {
            seal = new Seal(HOME);
        }
        return seal;
    }

    /** Which world this is, by the server's address or by the name of its folder: a leave given in one is for no other. */
    public static String place() {
        final Minecraft game = Minecraft.getInstance();
        if (game.getSingleplayerServer() != null) {
            return "world " + game.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath()
                    .normalize().getFileName();
        }
        final ServerData server = game.getCurrentServer();
        return server == null ? "nowhere" : "server " + server.ip.strip().toLowerCase(Locale.ROOT);
    }

    /** What this server is remembered by when the player says their words may go to it; their own machine is one. */
    static String server() {
        return Minecraft.getInstance().getSingleplayerServer() != null ? "server of my own worlds" : place();
    }

    /** Asks a provider something of its own, apart from any agent, as the test of one does. */
    public static ProviderClient.Call ask(final Provider provider, final Question question, final IAnswerListener to) {
        return PROVIDERS.ask(provider, question, to);
    }

    static ProviderClient providers() {
        return PROVIDERS;
    }

    /** What was found of the providers holds no more: they were set anew. */
    public static void setAnew() {
        PROVIDERS.forget();
    }

    /** The computer at that address. */
    public static ComputerLink to(final IHostAddress host) {
        return COMPUTERS.computeIfAbsent(host, ComputerLink::new);
    }

    /** Once a tick of the player's game. */
    public static void tick() {
        ticks++;
        // Something told to one of them may open another.
        List.copyOf(COMPUTERS.values()).forEach(computer -> computer.tick(ticks));
        List.copyOf(TURNS.values()).forEach(turn -> turn.tick(ticks));
        if (ticks % KEEP == 0 && !TURNS.isEmpty()) {
            tellTurns();
        }
    }

    /** The player left the world: nothing goes on, and nothing of its computers is kept. */
    public static void leave() {
        List.copyOf(SESSIONS).forEach(AgentSession::close);
        SESSIONS.clear();
        List.copyOf(TURNS.values()).forEach(Answering::stop);
        TURNS.clear();
        COMPUTERS.clear();
        OWNER.leave();
    }

    /** Sends that to the server, when there still is one; whether there was. */
    static boolean send(final CustomPacketPayload what) {
        if (Minecraft.getInstance().getConnection() == null) {
            return false;
        }
        PacketDistributor.sendToServer(what);
        return true;
    }

    static void opened(final AgentSession session) {
        SESSIONS.add(session);
    }

    static void closed(final AgentSession session) {
        SESSIONS.remove(session);
    }

    static int now() {
        return ticks;
    }

    /** Whether the server said anything at all lately: while it does not, nothing is late. */
    static boolean hears() {
        return ticks - heardAt <= KEEP;
    }

    static void began(final UUID turn, final Answering answering) {
        TURNS.put(turn, answering);
    }

    static void over(final UUID turn) {
        if (TURNS.remove(turn) != null) {
            tellTurns();
        }
    }

    private static Optional<Answering> turn(final UUID turn) {
        return Optional.ofNullable(TURNS.get(turn));
    }

    /* Only one an agent is open on: the server has no say in which computers the player's game knows of. */
    private static Optional<ComputerLink> known(final IHostAddress host) {
        return Optional.ofNullable(COMPUTERS.get(host));
    }

    private static void tellTurns() {
        send(new TurnsKept(TURNS.entrySet().stream().limit(TurnsKept.MOST).map(each ->
                new TurnsKept.Turn(each.getKey(), each.getValue().tokens())).toList()));
    }
}
