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

/** An agent's program asks how things stand on its computer; answered with a {@link Standing}. */
public record AskStanding(IHostAddress host) implements CustomPacketPayload {

    public static final Type<AskStanding> TYPE = new Type<>(JsAgents.id("ask_standing"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AskStanding> CODEC = StreamCodec.composite(
            IHostAddress.STREAM_CODEC, AskStanding::host, AskStanding::new);

    @Override
    public Type<AskStanding> type() {
        return TYPE;
    }
}
