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
 * What the provider of a deployed agent's player answered, on its way back.
 *
 * @param ask   the question it answers
 * @param last  whether this is the last part of it
 * @param ok    whether there is an answer
 * @param how   how it ended, or what kind of failure it was; said with the last part
 * @param bytes the part, of an answer as {@code TalkJson} writes it
 * @param spent what the answer took; said with the last part
 */
public record OwnerSays(UUID ask, boolean last, boolean ok, String how, byte[] bytes, Spent spent)
        implements CustomPacketPayload {

    private static final int HOW = 64;

    public static final Type<OwnerSays> TYPE = new Type<>(JsAgents.id("owner_says"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OwnerSays> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, OwnerSays::ask, ByteBufCodecs.BOOL, OwnerSays::last, ByteBufCodecs.BOOL,
            OwnerSays::ok, ByteBufCodecs.stringUtf8(HOW), OwnerSays::how, ByteBufCodecs.byteArray(RelayPart.PART),
            OwnerSays::bytes, Spent.CODEC, OwnerSays::spent, OwnerSays::new);

    @Override
    public Type<OwnerSays> type() {
        return TYPE;
    }
}
