/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What an answer took, as the provider counted it; nothing where it did not say.
 *
 * @param read    the tokens of what it was asked
 * @param written the tokens it answered with
 */
public record Spent(long read, long written) {

    public static final Spent NOTHING = new Spent(0L, 0L);
    public static final StreamCodec<ByteBuf, Spent> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Spent::read,
            ByteBufCodecs.VAR_LONG, Spent::written, Spent::new);

    public Spent {
        read = Math.max(0L, read);
        written = Math.max(0L, written);
    }
}
