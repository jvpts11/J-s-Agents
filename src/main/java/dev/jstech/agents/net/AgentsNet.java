/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import dev.jstech.agents.server.AgentsServer;
import dev.jstech.computers.api.machine.ComputerMessages;
import java.util.function.BiConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * What goes between a player's game and the server. Whatever acts on a computer is taken only from a player who has
 * that computer's screen open; the rest names a turn, which only the player it was given to can use.
 */
public final class AgentsNet {

    /**
     * What a server and a game have to agree on before they talk: raised by one in every release that changes anything
     * of what goes between them, a message, its parts or the names in it. A test keeps the shape each number stands for.
     */
    public static final String VERSION = "1";

    private AgentsNet() {
    }

    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(VERSION);
        ComputerMessages.register(registrar, AskStanding.TYPE, AskStanding.CODEC, AskStanding::host,
                (message, sender, computer) -> AgentsServer.now().ifPresent(server ->
                        server.tellStanding(sender, computer)));
        ComputerMessages.register(registrar, TakeTurn.TYPE, TakeTurn.CODEC, TakeTurn::host,
                (message, sender, computer) -> AgentsServer.now().ifPresent(server ->
                        server.turns().take(sender, computer, message)));
        ComputerMessages.register(registrar, TalkOver.TYPE, TalkOver.CODEC, TalkOver::host,
                (message, sender, computer) -> AgentsServer.now().ifPresent(server ->
                        server.turns().over(computer, message.talk())));
        ComputerMessages.register(registrar, DoWork.TYPE, DoWork.CODEC, DoWork::host,
                (message, sender, computer) -> AgentsServer.now().ifPresent(server ->
                        server.does(sender, computer, message)));
        toServer(registrar, StopWork.TYPE, StopWork.CODEC, (message, sender) -> AgentsServer.now()
                .ifPresent(server -> server.work().stop(sender.getUUID(), message.ids())));
        toServer(registrar, TurnsKept.TYPE, TurnsKept.CODEC, (message, sender) -> AgentsServer.now()
                .ifPresent(server -> server.kept(sender.getUUID(), message.turns())));
        toServer(registrar, RelayPart.TYPE, RelayPart.CODEC, (message, sender) -> AgentsServer.now()
                .ifPresent(server -> server.relay().part(sender, message)));
        toServer(registrar, OwnerSays.TYPE, OwnerSays.CODEC, (message, sender) -> AgentsServer.now()
                .ifPresent(server -> server.duties().owners().said(sender, message)));
        toPlayer(registrar, AskOwner.TYPE, AskOwner.CODEC);
        toPlayer(registrar, StopOwner.TYPE, StopOwner.CODEC);
        toPlayer(registrar, Standing.TYPE, Standing.CODEC);
        toPlayer(registrar, TurnStands.TYPE, TurnStands.CODEC);
        toPlayer(registrar, WorkDone.TYPE, WorkDone.CODEC);
        toPlayer(registrar, WorkGoesOn.TYPE, WorkGoesOn.CODEC);
        toPlayer(registrar, RelayWords.TYPE, RelayWords.CODEC);
        toPlayer(registrar, RelayOver.TYPE, RelayOver.CODEC);
    }

    private static <P extends CustomPacketPayload> void toServer(
            final PayloadRegistrar registrar, final CustomPacketPayload.Type<P> type,
            final StreamCodec<RegistryFriendlyByteBuf, P> codec, final BiConsumer<P, ServerPlayer> to) {
        registrar.playToServer(type, codec, (message, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sender) {
                to.accept(message, sender);
            }
        }));
    }

    private static <P extends CustomPacketPayload> void toPlayer(
            final PayloadRegistrar registrar, final CustomPacketPayload.Type<P> type,
            final StreamCodec<RegistryFriendlyByteBuf, P> codec) {
        registrar.playToClient(type, codec, (message, context) -> context.enqueueWork(() -> {
            IFromServer.Holder.give(message);
        }));
    }
}
