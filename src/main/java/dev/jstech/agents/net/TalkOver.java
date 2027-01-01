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
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * A conversation is over, or was cleared: whatever machine keeps the thread of it gives back the room it takes on its
 * cards.
 *
 * @param at   the computer it was held on
 * @param talk which conversation, by the name its turns carried
 */
public record TalkOver(At at, UUID talk) implements CustomPacketPayload {

    public static final Type<TalkOver> TYPE = new Type<>(JsAgents.id("talk_over"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TalkOver> CODEC = StreamCodec.composite(
            At.CODEC, TalkOver::at, UUIDUtil.STREAM_CODEC, TalkOver::talk, TalkOver::new);

    /** Where the computer is found. */
    public IHostAddress host() {
        return at.host();
    }

    @Override
    public Type<TalkOver> type() {
        return TYPE;
    }
}
