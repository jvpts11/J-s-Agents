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
 * What a player's agents asked for and is still under way, said every few seconds: the server alone knows how long a
 * thing may take, so the game goes on waiting for as long as it hears of it.
 */
public record WorkGoesOn(List<Integer> ids) implements CustomPacketPayload {

    private static final int MOST = 64;

    public static final Type<WorkGoesOn> TYPE = new Type<>(JsAgents.id("work_goes_on"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WorkGoesOn> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(MOST)), WorkGoesOn::ids, WorkGoesOn::new);

    public WorkGoesOn {
        ids = List.copyOf(ids.subList(0, Math.min(ids.size(), MOST)));
    }

    @Override
    public Type<WorkGoesOn> type() {
        return TYPE;
    }
}
