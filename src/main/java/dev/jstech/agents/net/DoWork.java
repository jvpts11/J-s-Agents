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
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Something done on the computer an agent is on, as its player: what the agent asked for and the player let it, or
 * what its program keeps there of its own. Answered with a {@link WorkDone}.
 *
 * @param id     the number the player's game gives it
 * @param kind   what is done, by its {@link Kind}'s number on the wire
 * @param path   the file or folder, whole; for a command, the folder it is typed in
 * @param text   what is written, looked for or typed
 * @param before for a file written: what it held when it was read, or empty for one that was not there; nothing is
 *               written when it holds something else by now
 */
public record DoWork(IHostAddress host, int id, int kind, String path, String text, Optional<String> before)
        implements CustomPacketPayload {

    /** The most a file of a computer holds, and a little over: past it the computer itself refuses. */
    public static final int MOST_TEXT = 33_000;
    private static final int MOST_PATH = 1_024;

    public static final Type<DoWork> TYPE = new Type<>(JsAgents.id("do_work"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DoWork> CODEC = StreamCodec.composite(
            IHostAddress.STREAM_CODEC, DoWork::host, ByteBufCodecs.VAR_INT, DoWork::id, ByteBufCodecs.VAR_INT,
            DoWork::kind, ByteBufCodecs.stringUtf8(MOST_PATH), DoWork::path, ByteBufCodecs.stringUtf8(MOST_TEXT),
            DoWork::text, ByteBufCodecs.optional(ByteBufCodecs.stringUtf8(MOST_TEXT)), DoWork::before, DoWork::new);

    /** What can be done; the number of each is its place here, and new ones come last. */
    public enum Kind {
        LIST, READ, SEARCH, WRITE, DELETE, FOLDER, RUN, WALLPAPER,
        /** Writes a file whatever it held, for what a program keeps of its own. */
        KEEP,
        /** Lists the deployed agents to write to. */
        AGENTS,
        /** Writes to a deployed agent, and waits for its answer. */
        LETTER,
        /** Leaves an agent at work, the text saying which. */
        DEPLOY,
        /** Takes one off its work. */
        RETIRE,
        /** Lists the ones of this network, for the player. */
        DUTIES,
        /** Has the one the path names pause, resume or wake now. */
        DUTY;

        /** Whether it is about deployed agents, rather than the computer's own files and prompt. */
        public boolean ofDuties() {
            return compareTo(AGENTS) >= 0;
        }
    }

    /** The kind of that number, or null for one this game does not know. */
    public Kind known() {
        return kind >= 0 && kind < KINDS.length ? KINDS[kind] : null;
    }

    private static final Kind[] KINDS = Kind.values();

    /** The number {@code kind} goes over the wire as. */
    public static int number(final Kind kind) {
        for (int at = 0; at < KINDS.length; at++) {
            if (KINDS[at] == kind) {
                return at;
            }
        }
        throw new IllegalArgumentException("no such kind of work: " + kind);
    }

    /** Whether it fits in what goes over; what does not is refused where it was asked for. */
    public boolean fits() {
        return path.length() <= MOST_PATH && text.length() <= MOST_TEXT
                && before.filter(held -> held.length() > MOST_TEXT).isEmpty();
    }

    @Override
    public Type<DoWork> type() {
        return TYPE;
    }
}
