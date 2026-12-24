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
 * How a turn asked for stands.
 *
 * @param how    how it stands, by its {@link How}'s number on the wire
 * @param before how many wait before it, while it waits
 */
public record TurnStands(UUID turn, int how, int before) implements CustomPacketPayload {

    /** It has to wait for the machine to have room. */
    public static final int WAITS = 0;
    /** It holds its tokens: the agent may be answered. */
    public static final int GRANTED = 1;
    /** No machine of the network has that model loaded. */
    public static final int NOT_SERVED = 2;
    /** The machine went off, or let the model go, while it held them. */
    public static final int LOST = 3;
    /** The machines that have it loaded never have the tokens one answer takes. */
    public static final int TOO_SLOW = 4;

    public static final Type<TurnStands> TYPE = new Type<>(JsAgents.id("turn_stands"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TurnStands> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, TurnStands::turn, ByteBufCodecs.VAR_INT, TurnStands::how, ByteBufCodecs.VAR_INT,
            TurnStands::before, TurnStands::new);

    @Override
    public Type<TurnStands> type() {
        return TYPE;
    }
}
