/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.book.Leaves;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.net.AskOwner;
import dev.jstech.agents.net.OwnerSays;
import dev.jstech.agents.net.RelayPart;
import dev.jstech.agents.net.StopOwner;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.IAnswerListener;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.TalkJson;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/** Answers for the agents the player left at work, with the player's own provider, while the player is in the world. */
final class OwnerHand {

    private final Leaves leaves;
    private final Map<UUID, ByteArrayOutputStream> parts = new HashMap<>();
    private final Map<UUID, ProviderClient.Call> calls = new HashMap<>();

    private static final long NANOS = 1_000_000L;

    OwnerHand(final Leaves leaves) {
        this.leaves = leaves;
    }

    /** Takes a part of a question; with its last one, it is asked. */
    void asked(final AskOwner part) {
        final ByteArrayOutputStream whole = parts.computeIfAbsent(part.ask(), any -> new ByteArrayOutputStream());
        whole.writeBytes(part.bytes());
        if (whole.size() > RelayPart.WHOLE) {
            parts.remove(part.ask());
            failed(part.ask(), Failure.Kind.TOO_LONG);
        } else if (part.last()) {
            parts.remove(part.ask());
            ask(part, whole.toString(StandardCharsets.UTF_8));
        }
    }

    void stopped(final StopOwner stop) {
        parts.remove(stop.ask());
        final ProviderClient.Call call = calls.remove(stop.ask());
        if (call != null) {
            call.stop();
        }
    }

    /** The player left the world. */
    void leave() {
        calls.values().forEach(ProviderClient.Call::stop);
        calls.clear();
        parts.clear();
    }

    private void ask(final AskOwner asked, final String written) {
        final Provider provider = AgentModels.of(asked.model()).map(OwnerHand::provider).orElse(Provider.NONE);
        if (!provider.ready()) {
            failed(asked.ask(), Failure.Kind.NO_PROVIDER);
            return;
        }
        if (!Links.book().accepted() || !leaves.takes(asked.duty(), System.nanoTime() / NANOS)) {
            failed(asked.ask(), Failure.Kind.NOT_ACCEPTED);
            return;
        }
        final Question question;
        try {
            question = TalkJson.question(written);
        } catch (final IllegalArgumentException garbled) {
            failed(asked.ask(), Failure.Kind.REFUSED);
            return;
        }
        calls.put(asked.ask(), Links.providers().ask(provider, question, new IAnswerListener() {
            @Override
            public void words(final String more) {
                // Nobody watches it write.
            }

            @Override
            public void done(final Answer answer) {
                Minecraft.getInstance().execute(() -> answered(asked.ask(), answer));
            }

            @Override
            public void failed(final Failure failure) {
                Minecraft.getInstance().execute(() -> {
                    if (calls.remove(asked.ask()) != null) {
                        OwnerHand.failed(asked.ask(), failure.kind());
                    }
                });
            }
        }));
    }

    private void answered(final UUID ask, final Answer answer) {
        if (calls.remove(ask) == null) {
            return;
        }
        final byte[] whole = TalkJson.write(Question.holding(answer.message())).getBytes(StandardCharsets.UTF_8);
        for (int from = 0; from < whole.length; from += RelayPart.PART) {
            final int to = Math.min(whole.length, from + RelayPart.PART);
            PacketDistributor.sendToServer(new OwnerSays(ask, to == whole.length, true, answer.end().name(),
                    Arrays.copyOfRange(whole, from, to)));
        }
    }

    private static Provider provider(final AgentModel model) {
        return Links.book().of(model);
    }

    /* The provider's own words may say whose account it is, so the server is told only what kind of failure it was. */
    private static void failed(final UUID ask, final Failure.Kind kind) {
        PacketDistributor.sendToServer(new OwnerSays(ask, true, false, kind.name(), new byte[0]));
    }
}
