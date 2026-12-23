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
 * A part of a question the server asks its own provider for a player who has none, in a turn the player holds. What
 * goes over is the conversation alone: which provider it is, and its key, never leave the server.
 *
 * @param about the player's question this is a step of
 * @param last  whether the question is whole with this part
 */
public record RelayPart(UUID turn, UUID about, boolean last, byte[] bytes) implements CustomPacketPayload {

    /** The most of one part. */
    public static final int PART = 30_000;
    /** The most of a whole question. */
    public static final int WHOLE = 4 * 1024 * 1024;

    public static final Type<RelayPart> TYPE = new Type<>(JsAgents.id("relay_part"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RelayPart> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, RelayPart::turn, UUIDUtil.STREAM_CODEC, RelayPart::about, ByteBufCodecs.BOOL,
            RelayPart::last, ByteBufCodecs.byteArray(PART), RelayPart::bytes, RelayPart::new);

    @Override
    public Type<RelayPart> type() {
        return TYPE;
    }
}
