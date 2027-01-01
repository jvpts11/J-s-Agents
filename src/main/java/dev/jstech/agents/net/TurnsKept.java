/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import dev.jstech.agents.JsAgents;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Every turn the player's game still needs, said every few seconds and whenever one is over: any other of the player's
 * is let go, so a game that went away holds nobody's machine. Each says how long its conversation has grown, which is
 * how much of the machine's cards it takes.
 */
public record TurnsKept(List<Turn> turns) implements CustomPacketPayload {

    /** The most turns one player holds or waits for at once. */
    public static final int MOST = 16;

    public static final Type<TurnsKept> TYPE = new Type<>(JsAgents.id("turns_kept"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TurnsKept> CODEC = StreamCodec.composite(
            Turn.CODEC.apply(ByteBufCodecs.list(MOST)), TurnsKept::turns, TurnsKept::new);

    public TurnsKept {
        turns = List.copyOf(turns);
    }

    @Override
    public Type<TurnsKept> type() {
        return TYPE;
    }

    /** One turn still needed, and how many tokens its conversation is now. */
    public record Turn(UUID id, long tokens) {

        private static final StreamCodec<RegistryFriendlyByteBuf, Turn> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Turn::id, ByteBufCodecs.VAR_LONG, Turn::tokens, Turn::new);
    }
}
