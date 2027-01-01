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
 * More of what the server's provider is answering with.
 *
 * @param tool  the tool those words are being written for, or empty when they are the agent's own
 * @param words more of them
 */
public record RelayWords(UUID turn, String tool, String words) implements CustomPacketPayload {

    /** The most in one. */
    public static final int MOST = 8_192;

    public static final Type<RelayWords> TYPE = new Type<>(JsAgents.id("relay_words"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RelayWords> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, RelayWords::turn, ByteBufCodecs.stringUtf8(Standing.NAME), RelayWords::tool,
            ByteBufCodecs.stringUtf8(MOST), RelayWords::words, RelayWords::new);

    public RelayWords {
        tool = tool.length() <= Standing.NAME ? tool : tool.substring(0, Standing.NAME);
    }

    @Override
    public Type<RelayWords> type() {
        return TYPE;
    }
}
