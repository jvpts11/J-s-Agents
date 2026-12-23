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
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The answer to that question of a deployed agent's is wanted no more. */
public record StopOwner(UUID ask) implements CustomPacketPayload {

    public static final Type<StopOwner> TYPE = new Type<>(JsAgents.id("stop_owner"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StopOwner> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, StopOwner::ask, StopOwner::new);

    @Override
    public Type<StopOwner> type() {
        return TYPE;
    }
}
