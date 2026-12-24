/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import dev.jstech.agents.JsAgents;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * An agent of a player's was stopped: what it has under way on any computer is stopped, and what other agents of the
 * same player do goes on. It is heard wherever the player is, since a command goes on after they leave its computer.
 *
 * @param ids the numbers of what is stopped, as {@link DoWork} gave them
 */
public record StopWork(List<Integer> ids) implements CustomPacketPayload {

    /** The most one message stops, far more than one agent has under way. */
    public static final int MOST = 64;

    public static final Type<StopWork> TYPE = new Type<>(JsAgents.id("stop_work"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StopWork> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(MOST)), StopWork::ids, StopWork::new);

    public StopWork {
        ids = List.copyOf(ids.subList(0, Math.min(ids.size(), MOST)));
    }

    @Override
    public Type<StopWork> type() {
        return TYPE;
    }
}
