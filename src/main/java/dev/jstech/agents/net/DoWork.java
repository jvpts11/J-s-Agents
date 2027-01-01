/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.act.Act;
import dev.jstech.computers.host.IHostAddress;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Something done on the computer an agent is on, as its player: what the agent asked for and the player let it, or
 * what its program keeps there of its own. Answered with a {@link WorkDone}.
 *
 * @param at     the computer it is done on
 * @param id     the number the player's game gives it
 * @param kind   what is done, by its {@link Kind}'s number on the wire
 * @param path   the file or folder, whole; for a command, the folder it is typed in; to look at one left running, its
 *               number
 * @param text   what is written, looked for or typed; to look at a command left running, the words waited for
 * @param before for a file written: what it held when it was read, or empty for one that was not there; nothing is
 *               written when it holds something else by now. For a command, the lines typed to what it starts, one
 *               under another. To look at one left running, how many seconds to wait, or {@link #STOP}
 */
public record DoWork(At at, int id, int kind, String path, String text, Optional<String> before)
        implements CustomPacketPayload {

    /** The most a file of a computer holds, and a little over: past it the computer itself refuses. */
    public static final int MOST_TEXT = Act.MOST_TEXT;
    /** What is said of a {@link Kind#WRITE} of a file that holds something else by now. */
    public static final String CHANGED = "The file changed since it was read. Read it again.";
    /** What a {@link Kind#CHECK} says to have the command stopped. */
    public static final String STOP = "stop";
    private static final int MOST_PATH = 1_024;

    public static final Type<DoWork> TYPE = new Type<>(JsAgents.id("do_work"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DoWork> CODEC = StreamCodec.composite(
            At.CODEC, DoWork::at, ByteBufCodecs.VAR_INT, DoWork::id, ByteBufCodecs.VAR_INT,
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
        DUTY,
        /** Types a command that goes on in the background. */
        START,
        /** Looks at one that does, waits for it or stops it. */
        CHECK;

        /** Whether it is about deployed agents, rather than the computer's own files and prompt. */
        public boolean ofDuties() {
            return switch (this) {
                case AGENTS, LETTER, DEPLOY, RETIRE, DUTIES, DUTY -> true;
                default -> false;
            };
        }

        /** Whether it may go on for more than a moment, the server saying now and again that it does. */
        public boolean lasts() {
            return switch (this) {
                case SEARCH, RUN, START, CHECK -> true;
                default -> false;
            };
        }

        /** Whether it changes something, so that one nobody answered may have been done all the same. */
        public boolean changes() {
            return switch (this) {
                case LIST, READ, SEARCH, AGENTS, DUTIES, CHECK -> false;
                default -> true;
            };
        }
    }

    private static final List<Kind> KINDS = List.of(Kind.values());

    /** Where the computer it is done on is found. */
    public IHostAddress host() {
        return at.host();
    }

    /** The kind of that number, or null for one this game does not know. */
    public Kind known() {
        return kind >= 0 && kind < KINDS.size() ? KINDS.get(kind) : null;
    }

    /** The number {@code kind} goes over the wire as. */
    public static int number(final Kind kind) {
        return KINDS.indexOf(kind);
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
