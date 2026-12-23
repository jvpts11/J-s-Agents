/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.yard;

import dev.jstech.agents.JsAgents;
import dev.jstech.testkit.gametest.GameTestPlayers;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** A player of a test, with everything the mod told their game. */
public final class Listener implements AutoCloseable {

    private final ServerPlayer player;
    private final List<CustomPacketPayload> heard = new ArrayList<>();
    private boolean closed;

    public Listener(final GameTestHelper helper, final String name) {
        this.player = GameTestPlayers.connected(helper, name);
    }

    public ServerPlayer player() {
        return player;
    }

    public UUID id() {
        return player.getUUID();
    }

    /** Everything of that kind it was told, the oldest first. */
    public <P extends CustomPacketPayload> List<P> all(final Class<P> kind) {
        listen();
        return heard.stream().filter(kind::isInstance).map(kind::cast).toList();
    }

    /** What it was told last of that kind. */
    public <P extends CustomPacketPayload> Optional<P> last(final Class<P> kind) {
        final List<P> all = all(kind);
        return all.isEmpty() ? Optional.empty() : Optional.of(all.getLast());
    }

    /** The same, the test failing when it was told nothing of that kind: any other error would stop the server. */
    public <P extends CustomPacketPayload> P must(final Class<P> kind) {
        return last(kind).orElseThrow(() -> new GameTestAssertException("told no " + kind.getSimpleName() + ", only "
                + heard));
    }

    /** Everything the mod told it, of every kind. */
    public List<CustomPacketPayload> everything() {
        listen();
        return List.copyOf(heard);
    }

    /** They leave the world; a second time does nothing. */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        GameTestPlayers.leave(player);
    }

    private void listen() {
        final EmbeddedChannel line = (EmbeddedChannel) player.connection.getConnection().channel();
        // A server's tick keeps what it sends to its end; a test reads it within the tick.
        line.flushOutbound();
        for (Object one = line.readOutbound(); one != null; one = line.readOutbound()) {
            if (one instanceof ClientboundCustomPayloadPacket packet
                    && packet.payload().type().id().getNamespace().equals(JsAgents.MODID)) {
                heard.add(packet.payload());
            }
        }
    }
}
