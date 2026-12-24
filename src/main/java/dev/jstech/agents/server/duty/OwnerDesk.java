/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.agents.net.AskOwner;
import dev.jstech.agents.net.OwnerSays;
import dev.jstech.agents.net.RelayPart;
import dev.jstech.agents.net.StopOwner;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.TalkJson;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Has the game of a deployed agent's player ask that player's provider, and brings the answer back. */
public final class OwnerDesk {

    private final MinecraftServer server;
    private final Map<UUID, Waiting> waiting = new HashMap<>();

    /*
     * In milliseconds of its player's, whatever the world's own time does. A game gives up on its provider in an hour;
     * one that has said nothing for longer went away.
     */
    private static final long LONGEST = 3_900_000L;

    OwnerDesk(final MinecraftServer server) {
        this.server = server;
    }

    /** A question a player's game was handed. */
    private record Waiting(UUID owner, Consumer<Answer> done, Consumer<Failure> failed, ByteArrayOutputStream parts,
                           long until) {
    }

    /** Whether that player is there to be asked. */
    boolean there(final UUID owner) {
        return server.getPlayerList().getPlayer(owner) != null;
    }

    /** Asks the game of {@code owner}, who is there; what comes back stops it. */
    Runnable ask(final DutyState duty, final Question question, final Consumer<Answer> done,
                 final Consumer<Failure> failed) {
        final UUID ask = UUID.randomUUID();
        waiting.put(ask, new Waiting(duty.owner(), done, failed, new ByteArrayOutputStream(),
                AgentsServer.clock() + LONGEST));
        final byte[] whole = TalkJson.write(question).getBytes(StandardCharsets.UTF_8);
        for (int from = 0; from < whole.length; from += RelayPart.PART) {
            final int to = Math.min(whole.length, from + RelayPart.PART);
            tell(duty.owner(), new AskOwner(ask, duty.duty().id(), duty.duty().model(), to == whole.length,
                    Arrays.copyOfRange(whole, from, to)));
        }
        return () -> {
            if (waiting.remove(ask) != null) {
                tell(duty.owner(), new StopOwner(ask));
            }
        };
    }

    /** Takes a part of what a player's game says. */
    public void said(final ServerPlayer from, final OwnerSays part) {
        final Waiting asked = waiting.get(part.ask());
        if (asked == null || !asked.owner().equals(from.getUUID())) {
            return;
        }
        asked.parts().writeBytes(part.bytes());
        if (asked.parts().size() > RelayPart.WHOLE) {
            waiting.remove(part.ask());
            asked.failed().accept(Failure.of(Failure.Kind.BROKEN));
        } else if (part.last()) {
            waiting.remove(part.ask());
            over(asked, part);
        }
    }

    void tick() {
        if (!waiting.isEmpty()) {
            final long now = AgentsServer.clock();
            end(each -> now > each.until(), Failure.Kind.TOO_SLOW);
        }
    }

    /** That player left: what their game was asked is answered by nobody. */
    void left(final UUID player) {
        end(each -> each.owner().equals(player), Failure.Kind.UNREACHABLE);
    }

    /** The server goes: nobody waits for anything any more. */
    void close() {
        waiting.clear();
    }

    private void end(final Predicate<Waiting> which, final Failure.Kind why) {
        final List<Map.Entry<UUID, Waiting>> gone = waiting.entrySet().stream().filter(each ->
                which.test(each.getValue())).toList();
        gone.forEach(each -> {
            waiting.remove(each.getKey());
            tell(each.getValue().owner(), new StopOwner(each.getKey()));
            each.getValue().failed().accept(Failure.of(why));
        });
    }

    private static void over(final Waiting asked, final OwnerSays last) {
        if (!last.ok()) {
            asked.failed().accept(Failure.of(kind(last.how())));
            return;
        }
        final Answer answer;
        try {
            final List<Message> read = TalkJson.question(asked.parts().toString(StandardCharsets.UTF_8)).messages();
            if (read.isEmpty()) {
                asked.failed().accept(Failure.of(Failure.Kind.BROKEN));
                return;
            }
            answer = new Answer(read.getFirst(), Answer.End.valueOf(last.how()), last.spent().read(),
                    last.spent().written());
        } catch (final IllegalArgumentException garbled) {
            asked.failed().accept(Failure.of(Failure.Kind.BROKEN));
            return;
        }
        asked.done().accept(answer);
    }

    private static Failure.Kind kind(final String name) {
        return Arrays.stream(Failure.Kind.values()).filter(each -> each.name().equals(name)).findFirst()
                .orElse(Failure.Kind.BROKEN);
    }

    private void tell(final UUID player, final CustomPacketPayload what) {
        final ServerPlayer there = server.getPlayerList().getPlayer(player);
        if (there != null) {
            PacketDistributor.sendToPlayer(there, what);
        }
    }
}
