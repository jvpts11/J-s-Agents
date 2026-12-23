/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import dev.jstech.agents.JsAgents;
import dev.jstech.computers.host.IHostAddress;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The player stopped an agent: whatever it has under way on that computer stops too. */
public record StopWork(IHostAddress host) implements CustomPacketPayload {

    public static final Type<StopWork> TYPE = new Type<>(JsAgents.id("stop_work"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StopWork> CODEC = StreamCodec.composite(
            IHostAddress.STREAM_CODEC, StopWork::host, StopWork::new);

    @Override
    public Type<StopWork> type() {
        return TYPE;
    }
}
