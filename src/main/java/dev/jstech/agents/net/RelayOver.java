/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import dev.jstech.agents.JsAgents;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The server's provider has answered, or will not.
 *
 * @param how  the {@code Answer.End} it ended with, by name, or the {@code Failure.Kind} it failed with
 * @param ok   whether there is an answer
 * @param body the answer's message as JSON, or the provider's words about the failure
 */
public record RelayOver(UUID turn, boolean ok, String how, byte[] body) implements CustomPacketPayload {

    private static final int MOST = 1024 * 1024;
    private static final int NAME = 64;

    public static final Type<RelayOver> TYPE = new Type<>(JsAgents.id("relay_over"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RelayOver> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, RelayOver::turn, ByteBufCodecs.BOOL, RelayOver::ok, ByteBufCodecs.stringUtf8(NAME),
            RelayOver::how, ByteBufCodecs.byteArray(MOST), RelayOver::body, RelayOver::new);

    public RelayOver(final UUID turn, final boolean ok, final String how, final String body) {
        this(turn, ok, how, body.getBytes(StandardCharsets.UTF_8));
    }

    public String text() {
        return new String(body, StandardCharsets.UTF_8);
    }

    @Override
    public Type<RelayOver> type() {
        return TYPE;
    }
}
