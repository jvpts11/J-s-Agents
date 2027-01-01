/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.book.ProviderBook;
import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.net.At;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.TurnsKept;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.server.duty.DutyDesk;
import dev.jstech.computers.api.ai.LanguageModels;
import dev.jstech.computers.api.ai.LoadedLanguageModel;
import dev.jstech.computers.api.machine.ComputerFolder;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.network.INetwork;
import dev.jstech.computers.api.network.Networks;
import dev.jstech.core.uuid.NetworkUuid;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Everything the agents need of the server while it runs: the turns, the work on the computers and its own keys. */
public final class AgentsServer {

    private final MinecraftServer server;
    private final ProviderBook book = ProviderBook.ofServer(FMLPaths.CONFIGDIR.get());
    private final QuestionLimit limit = new QuestionLimit(book::questionsAnHour, book::tokensAnHour,
            book::allTokensAnHour, AgentsServer::clock);
    private final ProviderClient client = new ProviderClient(ProviderClient.Patience.USUAL);
    private final TurnDesk turns;
    private final WorkDesk work = new WorkDesk();
    private final RelayDesk relay;
    private final DutyDesk duties;
    private boolean closed;

    private static final Logger LOGGER = LoggerFactory.getLogger("J's Agents");
    @Nullable
    private static AgentsServer running;
    private static final long NANOS = 1_000_000L;
    private static final ResourceLocation WINDOW = JsAgents.id("agents");
    /* A prompt answers only while nothing is wrong with its computer; what it knows is asked of nobody in particular. */
    private static final UUID NOBODY = new UUID(0L, 0L);
    private static final String ANOTHER = "This computer's screen shows another one of its rack now. Turn it back to go"
            + " on with this one.";

    private AgentsServer(final MinecraftServer server) {
        this.server = server;
        this.turns = new TurnDesk(server);
        this.relay = new RelayDesk(this);
        this.duties = new DutyDesk(this);
        this.book.load();
    }

    public static void start(final MinecraftServer server) {
        running = new AgentsServer(server);
    }

    /** Lets go of everything as the server goes, before its world is saved. */
    public static void stop() {
        final AgentsServer was = running;
        if (was != null) {
            running = null;
            was.closed = true;
            was.relay.close();
            was.duties.close();
        }
    }

    public static void tick() {
        if (running != null) {
            guarded(() -> {
                final boolean runs = running.server.tickRateManager().runsNormally();
                running.turns.tick();
                running.work.tick(running.server, runs);
                running.relay.tick();
                running.duties.tick(runs);
            });
        }
    }

    /**
     * Does that, and lets the world go on without the agents where it breaks: what broke may be kept with the world,
     * and would stop the server again every time it starts. They are back the next time it does.
     */
    public static void guarded(final Runnable what) {
        try {
            what.run();
        } catch (final RuntimeException | LinkageError | StackOverflowError broken) {
            LOGGER.error("the agents are off until the server starts again: something broke in them", broken);
            try {
                stop();
            } catch (final RuntimeException | LinkageError more) {
                LOGGER.error("and so did what was to stop them", more);
            }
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

    /** The time in milliseconds, of the one clock every limit here is held to: it never goes back. */
    public static long clock() {
        return System.nanoTime() / NANOS;
    }

    /**
     * Has {@code then} done on the server's thread, for what a provider's thread hears. Once the server is going it is
     * dropped: what would be done then would be done on that other thread, in the middle of the world being saved.
     */
    public void later(final Runnable then) {
        if (!closed && !server.isStopped()) {
            server.execute(() -> {
                if (!closed) {
                    then.run();
                }
            });
        }
    }

    public MinecraftServer server() {
        return server;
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

    public RelayDesk relay() {
        return relay;
    }

    /** The server's own providers. */
    public ProviderBook book() {
        return book;
    }

    /** How much is asked with them. */
    public QuestionLimit limit() {
        return limit;
    }

    /** What asks them. */
    public ProviderClient client() {
        return client;
    }

    /** Does what a player's agent asks of the computer they are at. */
    public void does(final ServerPlayer player, final IComputer computer, final DoWork asked) {
        if (!asked.at().is(computer)) {
            PacketDistributor.sendToPlayer(player, new WorkDone(asked.id(), false, ANOTHER));
        } else if (asked.known() != null && asked.known().ofDuties()) {
            duties.does(player, computer, asked, done -> PacketDistributor.sendToPlayer(player, done));
        } else {
            work.does(player, computer, asked);
        }
    }

    /** Lets go of every turn of that player's but these. */
    public void kept(final UUID player, final List<TurnsKept.Turn> needed) {
        turns.kept(player, needed);
        relay.kept(player, needed.stream().map(TurnsKept.Turn::id).toList());
    }

    /** Tells a player how things stand on the computer they are at. */
    public void tellStanding(final ServerPlayer player, final IComputer computer) {
        if (!computer.ready()) {
            return;
        }
        final Optional<INetwork> network = Networks.of(computer);
        PacketDistributor.sendToPlayer(player, new Standing(At.of(computer), computer.name(), domain(computer),
                computer.system().map(system -> system.displayName()).orElse(""), computer.programs().stream()
                .map(ResourceLocation::getPath).distinct().sorted().toList(),
                computer.promptFor(WINDOW, NOBODY).commands(), List.of(
                computer.files().folder(ComputerFolder.HOME), computer.files().folder(ComputerFolder.DOCUMENTS),
                computer.files().folder(ComputerFolder.PICTURES)), network.isPresent(),
                network.map(this::served).orElse(List.of()), new Standing.Rules(limit.left(player.getUUID()),
                book.mostEffort().id(), book.mostSteps(), book.auto())));
    }

    /** What the full names of the machines of its network end in, as its own does; empty on none. */
    public static String domain(final IComputer computer) {
        final String name = computer.hostname().orElse("");
        return name.substring(name.indexOf('.') + 1);
    }

    /*
     * Each model once, where there is the most room for it: that is where a turn is taken. The network's own machines
     * go before those of another that lets this one call them.
     */
    private List<Standing.Served> served(final INetwork network) {
        final Map<NetworkUuid, String> names = new HashMap<>();
        network.federated().forEach(far -> names.put(far.network().id(), far.name()));
        final Map<AgentModel, LoadedLanguageModel> best = new LinkedHashMap<>();
        for (final LoadedLanguageModel loaded : LanguageModels.reachable(network)) {
            AgentsContent.model(loaded.model().id()).ifPresent(model -> best.merge(model, loaded, (one, other) ->
                    Serving.near(network, one) == Serving.near(network, other) ? other.roomFor() > one.roomFor() ? other
                            : one : Serving.near(network, one) ? one : other));
        }
        return best.entrySet().stream().map(each -> new Standing.Served(each.getKey().id(),
                each.getValue().computer().name(), Serving.near(network, each.getValue()) ? ""
                : each.getValue().computer().network().map(id -> names.getOrDefault(id, "")).orElse(""),
                each.getValue().window(), each.getValue().roomFor(), book.of(each.getKey()).ready())).toList();
    }
}
