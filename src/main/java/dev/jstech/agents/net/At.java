/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.host.IHostAddress;
import dev.jstech.core.uuid.NodeUuid;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Which computer a message is about: where it is found, and which one it is. The servers of a rack are all found at
 * the rack, and its monitor may be turned to another while an agent works: what it asks then is for the one it began
 * on, and is not done on the one shown.
 *
 * @param node the computer's own id, or empty for whichever one is there
 */
public record At(IHostAddress host, Optional<UUID> node) {

    public static final StreamCodec<RegistryFriendlyByteBuf, At> CODEC = StreamCodec.composite(
            IHostAddress.STREAM_CODEC, At::host, ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), At::node, At::new);

    /** That computer, and no other that stands where it does. */
    public static At of(final IComputer computer) {
        return new At(computer.address(), computer.node().map(NodeUuid::value));
    }

    /** Whether {@code computer} is the one meant. */
    public boolean is(final IComputer computer) {
        return node.isEmpty() || computer.node().map(NodeUuid::value).equals(node);
    }
}
