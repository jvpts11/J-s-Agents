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
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * An agent wants to be answered once by a model of its computer's network, and to hold that machine's tokens
 * meanwhile. Answered with {@link TurnStands}, more than once when it has to wait.
 *
 * @param at     the computer the agent is open on
 * @param turn   the name the player's game gives this answer
 * @param model  which model, by its id
 * @param talk   which conversation it is an answer in, which the machine keeps the thread of
 * @param title  what that conversation is called, as the machine lists it
 * @param tokens how long it is now, everything the model reads of it counted
 */
public record TakeTurn(At at, UUID turn, String model, UUID talk, String title, long tokens)
        implements CustomPacketPayload {

    public static final Type<TakeTurn> TYPE = new Type<>(JsAgents.id("take_turn"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TakeTurn> CODEC = StreamCodec.composite(
            At.CODEC, TakeTurn::at, UUIDUtil.STREAM_CODEC, TakeTurn::turn, ByteBufCodecs.stringUtf8(Standing.NAME),
            TakeTurn::model, UUIDUtil.STREAM_CODEC, TakeTurn::talk, ByteBufCodecs.stringUtf8(Standing.NAME),
            TakeTurn::title, ByteBufCodecs.VAR_LONG, TakeTurn::tokens, TakeTurn::new);

    private static final int TITLE = 48;

    public TakeTurn {
        Objects.requireNonNull(talk, "talk");
        title = title.length() <= TITLE ? title : title.substring(0, TITLE);
        tokens = Math.max(0L, tokens);
    }

    /** Where the computer is found. */
    public IHostAddress host() {
        return at.host();
    }

    @Override
    public Type<TakeTurn> type() {
        return TYPE;
    }
}
