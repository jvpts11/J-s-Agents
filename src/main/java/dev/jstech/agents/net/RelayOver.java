/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.TalkJson;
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
 * @param body  the answer's message as JSON, or the provider's words about the failure
 * @param spent what it took
 */
public record RelayOver(UUID turn, boolean ok, String how, byte[] body, Spent spent) implements CustomPacketPayload {

    private static final int MOST = 1024 * 1024;
    private static final int NAME = 64;

    public static final Type<RelayOver> TYPE = new Type<>(JsAgents.id("relay_over"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RelayOver> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, RelayOver::turn, ByteBufCodecs.BOOL, RelayOver::ok, ByteBufCodecs.stringUtf8(NAME),
            RelayOver::how, ByteBufCodecs.byteArray(MOST), RelayOver::body, Spent.CODEC, RelayOver::spent,
            RelayOver::new);

    /** There is no answer, and why. */
    public static RelayOver failed(final UUID turn, final Failure failure) {
        return new RelayOver(turn, false, failure.kind().name(), failure.detail().getBytes(StandardCharsets.UTF_8),
                Spent.NOTHING);
    }

    /** The answer, or that it is more than goes over: a message too long would throw its player out of the game. */
    public static RelayOver answered(final UUID turn, final Answer answer) {
        final byte[] whole = TalkJson.write(Question.holding(answer.message())).getBytes(StandardCharsets.UTF_8);
        return whole.length > MOST ? failed(turn, Failure.of(Failure.Kind.TOO_LONG))
                : new RelayOver(turn, true, answer.end().name(), whole, new Spent(answer.read(), answer.written()));
    }

    public String text() {
        return new String(body, StandardCharsets.UTF_8);
    }

    @Override
    public Type<RelayOver> type() {
        return TYPE;
    }
}
