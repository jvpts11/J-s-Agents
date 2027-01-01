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
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * How things stand on the computer an agent is open on: what it is, where its folders are, and which models it may be
 * answered by.
 *
 * @param at        the computer, and which one of its rack it is
 * @param computer  its name
 * @param domain    what the names of its network's machines end in, or empty while it is on none
 * @param system    the system it runs, as it is called
 * @param programs  the names of the programs on it, as its prompt has them
 * @param commands  the words its prompt knows as commands of its own
 * @param folders   the person's folders on it: home, documents and pictures, in that order
 * @param networked whether it is on a network at all
 * @param served    the models it may be answered by, its own network's and those of networks that let it call them,
 *                  each where there is the most room for it
 * @param rules     what the server lets here
 */
public record Standing(At at, String computer, String domain, String system, List<String> programs,
                       List<String> commands, List<String> folders, boolean networked, List<Served> served, Rules rules)
        implements CustomPacketPayload {

    /** The most characters of a name that go over. */
    static final int NAME = 256;
    /** The most programs of a computer that go over. */
    public static final int PROGRAMS = 128;
    private static final int COMMANDS = 512;
    private static final int WORD = 64;
    private static final int FOLDERS = 3;
    private static final int MODELS = 64;

    public static final Type<Standing> TYPE = new Type<>(JsAgents.id("standing"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Standing> CODEC = StreamCodec.of(
            (buf, standing) -> standing.write(buf), Standing::read);

    /**
     * One of the agents' models, loaded on a machine.
     *
     * @param model   which, by its id
     * @param host    the machine's name
     * @param network the network the machine is on, by its name; empty for the computer's own
     * @param window  the longest a conversation with it may be there, in tokens
     * @param room    how many conversations more it can carry now
     * @param keyed   whether the server has a provider of its own that answers for it
     */
    public record Served(String model, String host, String network, long window, int room, boolean keyed) {

        private static final StreamCodec<RegistryFriendlyByteBuf, Served> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(NAME), Served::model, ByteBufCodecs.stringUtf8(NAME), Served::host,
                ByteBufCodecs.stringUtf8(NAME), Served::network, ByteBufCodecs.VAR_LONG, Served::window,
                ByteBufCodecs.VAR_INT, Served::room, ByteBufCodecs.BOOL, Served::keyed, Served::new);
    }

    /**
     * What the server's owner lets.
     *
     * @param questions how many questions more the player may ask with the server's keys this hour
     * @param most      the hardest an agent tries with them, by its name
     * @param steps     how often one question may ask the server's provider; 0 for as often as it takes
     * @param auto      whether an agent may be set to go on by itself here
     */
    public record Rules(int questions, String most, int steps, boolean auto) {

        private static final StreamCodec<RegistryFriendlyByteBuf, Rules> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Rules::questions, ByteBufCodecs.stringUtf8(WORD), Rules::most,
                ByteBufCodecs.VAR_INT, Rules::steps, ByteBufCodecs.BOOL, Rules::auto, Rules::new);
    }

    /* A list longer than what goes over would throw whoever is sent it out of the game: it is cut here instead. */
    public Standing {
        programs = first(programs, PROGRAMS);
        commands = first(commands.stream().filter(word -> word.length() <= WORD).toList(), COMMANDS);
        folders = List.copyOf(folders);
        served = first(served, MODELS);
    }

    /** Where the computer is found. */
    public IHostAddress host() {
        return at.host();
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

    /** Whether a machine of that name is this computer, or one of its own network: what it sends is no stranger's. */
    public boolean ours(final String machine) {
        return ours(machine, domain);
    }

    /** The same for a computer whose network's machines have names that end in {@code domain}. */
    public static boolean ours(final String machine, final String domain) {
        final String name = machine.toLowerCase(Locale.ROOT);
        return name.equals("localhost") || name.equals("::1") || name.startsWith("127.") || name.equals("0.0.0.0")
                || !name.contains(".") && !name.contains(":") || !domain.isEmpty()
                && name.endsWith("." + domain.toLowerCase(Locale.ROOT));
    }

    @Override
    public Type<Standing> type() {
        return TYPE;
    }

    private void write(final RegistryFriendlyByteBuf buf) {
        At.CODEC.encode(buf, at);
        buf.writeUtf(computer, NAME);
        buf.writeUtf(domain, NAME);
        buf.writeUtf(system, NAME);
        names(PROGRAMS, NAME).encode(buf, programs);
        names(COMMANDS, WORD).encode(buf, commands);
        names(FOLDERS, NAME).encode(buf, folders);
        buf.writeBoolean(networked);
        Served.CODEC.apply(ByteBufCodecs.list(MODELS)).encode(buf, served);
        Rules.CODEC.encode(buf, rules);
    }

    private static Standing read(final RegistryFriendlyByteBuf buf) {
        final Standing read = new Standing(At.CODEC.decode(buf), buf.readUtf(NAME), buf.readUtf(NAME),
                buf.readUtf(NAME), names(PROGRAMS, NAME).decode(buf), names(COMMANDS, WORD).decode(buf),
                names(FOLDERS, NAME).decode(buf), buf.readBoolean(),
                Served.CODEC.apply(ByteBufCodecs.list(MODELS)).decode(buf), Rules.CODEC.decode(buf));
        if (read.folders().size() != FOLDERS) {
            throw new DecoderException("a computer with " + read.folders().size() + " folders of its person's");
        }
        return read;
    }

    private static <T> List<T> first(final List<T> of, final int most) {
        return List.copyOf(of.size() <= most ? of : of.subList(0, most));
    }

    private static StreamCodec<ByteBuf, List<String>> names(final int most, final int letters) {
        return ByteBufCodecs.stringUtf8(letters).apply(ByteBufCodecs.list(most));
    }
}
