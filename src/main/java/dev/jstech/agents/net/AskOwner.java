/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import dev.jstech.agents.JsAgents;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * A question of a deployed agent, for the game of the player who deployed it to ask that player's own provider, whose
 * key never leaves it. The game answers for the agents its player left at work and for no other.
 *
 * @param ask   which question it is
 * @param duty  the agent that asks
 * @param model the model it runs on, by its id
 * @param last  whether this is the last part of it
 * @param bytes the part
 */
public record AskOwner(UUID ask, UUID duty, String model, boolean last, byte[] bytes) implements CustomPacketPayload {

    private static final int MODEL = 64;

    public static final Type<AskOwner> TYPE = new Type<>(JsAgents.id("ask_owner"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AskOwner> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, AskOwner::ask, UUIDUtil.STREAM_CODEC, AskOwner::duty,
            ByteBufCodecs.stringUtf8(MODEL), AskOwner::model, ByteBufCodecs.BOOL, AskOwner::last,
            ByteBufCodecs.byteArray(RelayPart.PART), AskOwner::bytes, AskOwner::new);

    @Override
    public Type<AskOwner> type() {
        return TYPE;
    }
}
