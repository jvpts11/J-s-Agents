/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import dev.jstech.agents.JsAgents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * What came of a {@link DoWork}, by the number it was given.
 *
 * @param strange whether it holds words of somebody who is not the agent's own player: another player's agent, a site
 */
public record WorkDone(int id, boolean ok, String text, boolean strange) implements CustomPacketPayload {

    public static final Type<WorkDone> TYPE = new Type<>(JsAgents.id("work_done"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WorkDone> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WorkDone::id, ByteBufCodecs.BOOL, WorkDone::ok,
            ByteBufCodecs.stringUtf8(DoWork.MOST_TEXT), WorkDone::text, ByteBufCodecs.BOOL, WorkDone::strange,
            WorkDone::new);

    public WorkDone {
        text = text.length() <= DoWork.MOST_TEXT ? text : text.substring(0, DoWork.MOST_TEXT);
    }

    public WorkDone(final int id, final boolean ok, final String text) {
        this(id, ok, text, false);
    }

    @Override
    public Type<WorkDone> type() {
        return TYPE;
    }
}
