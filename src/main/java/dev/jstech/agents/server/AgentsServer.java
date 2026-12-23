/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.agents.book.ProviderBook;
import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.server.duty.DutyDesk;
import dev.jstech.computers.api.ai.LanguageModels;
import dev.jstech.computers.api.ai.LoadedLanguageModel;
import dev.jstech.computers.api.machine.ComputerFolder;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.network.INetwork;
import dev.jstech.computers.api.network.Networks;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;

/** Everything the agents need of the server while it runs: the turns, the work on the computers and its own keys. */
public final class AgentsServer {

    private final MinecraftServer server;
    private final ProviderBook book = new ProviderBook(FMLPaths.CONFIGDIR.get(), ProviderBook.Side.SERVER);
    private final QuestionLimit limit = new QuestionLimit(book::questionsAnHour);
    private final TurnDesk turns;
    private final WorkDesk work = new WorkDesk();
    private final RelayDesk relay;
    private final DutyDesk duties;

    private static AgentsServer running;

    private AgentsServer(final MinecraftServer server) {
        this.server = server;
        this.turns = new TurnDesk(server);
        final ProviderClient client = new ProviderClient(ProviderClient.Patience.USUAL);
        this.relay = new RelayDesk(server, book, limit, turns, client);
        this.duties = new DutyDesk(server, book, limit, client, work);
        this.book.load();
    }

    public static void start(final MinecraftServer server) {
        running = new AgentsServer(server);
    }

    /** Lets go of everything as the server goes. */
    public static void stop() {
        if (running != null) {
            running.relay.close();
            running.duties.close();
            running = null;
        }
    }

    public static void tick() {
        if (running != null) {
            running.turns.tick();
            running.work.tick();
            running.relay.tick();
            running.duties.tick();
        }
    }

    /** A player left: nothing of theirs goes on. */
    public static void left(final UUID player) {
        if (running != null) {
            running.kept(player, List.of());
            running.work.stop(player);
            running.duties.left(player);
        }
    }

    /** What runs now, or empty when no server does. */
    public static Optional<AgentsServer> now() {
        return Optional.ofNullable(running);
    }

    public TurnDesk turns() {
        return turns;
    }

    public WorkDesk work() {
        return work;
    }

    /** The agents left at work on their own. */
    public DutyDesk duties() {
        return duties;
    }

    /** Does what a player's agent asks of the computer they are at. */
    public void does(final ServerPlayer player, final IComputer computer, final DoWork asked) {
        if (asked.known() != null && asked.known().ofDuties()) {
            duties.does(player, computer, asked, done -> PacketDistributor.sendToPlayer(player, done));
        } else {
            work.does(player, computer, asked);
        }
    }

    public RelayDesk relay() {
        return relay;
    }

    /** The server's own providers. */
    public ProviderBook book() {
        return book;
    }

    /** Lets go of every turn of that player's but these. */
    public void kept(final UUID player, final List<UUID> needed) {
        turns.kept(player, needed);
        relay.kept(player, needed);
    }

    /** Tells a player how things stand on the computer they are at. */
    public void tellStanding(final ServerPlayer player, final IComputer computer) {
        if (!computer.ready()) {
            return;
        }
        final Optional<INetwork> network = Networks.of(computer);
        final List<Standing.Served> served = new ArrayList<>();
        network.ifPresent(on -> LanguageModels.loaded(on).forEach(loaded -> served(loaded).ifPresent(served::add)));
        PacketDistributor.sendToPlayer(player, new Standing(computer.address(), computer.name(),
                computer.system().map(system -> system.displayName()).orElse(""), computer.programs().stream()
                .map(ResourceLocation::getPath).distinct().sorted().limit(Standing.PROGRAMS).toList(), List.of(
                computer.files().folder(ComputerFolder.HOME), computer.files().folder(ComputerFolder.DOCUMENTS),
                computer.files().folder(ComputerFolder.PICTURES)), network.isPresent(), served,
                limit.left(player.getUUID(), server.getNextTickTime() / 1_000_000L)));
    }

    private Optional<Standing.Served> served(final LoadedLanguageModel loaded) {
        final Optional<AgentModel> model = AgentsContent.model(loaded.model().id());
        return model.map(each -> new Standing.Served(each.id(), loaded.computer().name(), loaded.window(),
                loaded.roomFor(), book.of(each).ready()));
    }
}
