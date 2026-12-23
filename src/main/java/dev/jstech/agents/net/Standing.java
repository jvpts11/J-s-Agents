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
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * How things stand on the computer an agent is open on: what it is, where its folders are, and which models its
 * network's machines have loaded.
 *
 * @param host      the computer
 * @param computer  its name
 * @param system    the system it runs, as it is called
 * @param programs  the names of the programs on it, as its prompt has them
 * @param folders   the person's folders on it: home, documents and pictures, in that order
 * @param networked whether it is on a network at all
 * @param served    the models the network's machines have loaded
 * @param questions how many questions more the player may ask with the server's keys this hour
 */
public record Standing(IHostAddress host, String computer, String system, List<String> programs, List<String> folders,
                       boolean networked, List<Served> served, int questions) implements CustomPacketPayload {

    /** The most characters of a name that go over. */
    static final int NAME = 256;
    /** The most programs of a computer that go over. */
    public static final int PROGRAMS = 128;
    private static final int FOLDERS = 3;
    private static final int MODELS = 64;

    public static final Type<Standing> TYPE = new Type<>(JsAgents.id("standing"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Standing> CODEC = StreamCodec.of(
            (buf, standing) -> standing.write(buf), Standing::read);

    /**
     * One of the agents' models, loaded on a machine.
     *
     * @param model  which, by its id
     * @param host   the machine's name
     * @param window the context window it was loaded with, in tokens
     * @param room   how many conversations more it can carry now
     * @param keyed  whether the server has a provider of its own that answers for it
     */
    public record Served(String model, String host, long window, int room, boolean keyed) {

        private static final StreamCodec<RegistryFriendlyByteBuf, Served> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(NAME), Served::model, ByteBufCodecs.stringUtf8(NAME), Served::host,
                ByteBufCodecs.VAR_LONG, Served::window, ByteBufCodecs.VAR_INT, Served::room, ByteBufCodecs.BOOL,
                Served::keyed, Served::new);
    }

    public Standing {
        programs = List.copyOf(programs);
        folders = List.copyOf(folders);
        served = List.copyOf(served);
    }

    /** The person's own folder. */
    public String home() {
        return folders.get(0);
    }

    public String documents() {
        return folders.get(1);
    }

    public String pictures() {
        return folders.get(2);
    }

    @Override
    public Type<Standing> type() {
        return TYPE;
    }

    private void write(final RegistryFriendlyByteBuf buf) {
        IHostAddress.STREAM_CODEC.encode(buf, host);
        buf.writeUtf(computer, NAME);
        buf.writeUtf(system, NAME);
        names(PROGRAMS).encode(buf, programs);
        names(FOLDERS).encode(buf, folders);
        buf.writeBoolean(networked);
        Served.CODEC.apply(ByteBufCodecs.list(MODELS)).encode(buf, served);
        buf.writeVarInt(questions);
    }

    private static Standing read(final RegistryFriendlyByteBuf buf) {
        return new Standing(IHostAddress.STREAM_CODEC.decode(buf), buf.readUtf(NAME), buf.readUtf(NAME),
                names(PROGRAMS).decode(buf), names(FOLDERS).decode(buf), buf.readBoolean(),
                Served.CODEC.apply(ByteBufCodecs.list(MODELS)).decode(buf), buf.readVarInt());
    }

    private static StreamCodec<ByteBuf, List<String>> names(final int most) {
        return ByteBufCodecs.stringUtf8(NAME).apply(ByteBufCodecs.list(most));
    }
}
