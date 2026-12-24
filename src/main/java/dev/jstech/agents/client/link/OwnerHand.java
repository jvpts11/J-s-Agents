/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.act.Tools;
import dev.jstech.agents.book.Leaves;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.net.AskOwner;
import dev.jstech.agents.net.OwnerSays;
import dev.jstech.agents.net.RelayPart;
import dev.jstech.agents.net.Spent;
import dev.jstech.agents.net.StopOwner;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.IAnswerListener;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.TalkJson;
import dev.jstech.agents.talk.Window;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/**
 * Answers for the agents the player left at work, with the player's own provider, while the player is in the world.
 * Only for the ones they left here, on the model and by the provider they left each on; of any other the server is told
 * the same whatever it asks, so it learns nothing of what the player has set up. What goes to the provider is made anew
 * from what the server sends, within what such an agent may take.
 */
final class OwnerHand {

    private final Leaves leaves;
    /* One question at a time for each agent, by the agent. */
    private final Map<UUID, Asked> asked = new HashMap<>();
    private final Set<UUID> toldOf = new HashSet<>();

    private static final long NANOS = 1_000_000L;
    /* As many as a player may have at work. */
    private static final int MOST = 24;
    /* A server that never sends the rest of a question asks another in its place. */
    private static final int LONGEST = 600;

    OwnerHand(final Leaves leaves) {
        this.leaves = leaves;
    }

    /** A question of one of them: its parts as they come, and then what answers it. */
    private static final class Asked {

        private final UUID ask;
        private final ByteArrayOutputStream parts = new ByteArrayOutputStream();
        private final int since = Links.now();
        @Nullable
        private ProviderClient.Call call;

        Asked(final UUID ask) {
            this.ask = ask;
        }

        void stop() {
            if (call != null) {
                call.stop();
            }
        }
    }

    /** Takes a part of a question; with its last one, it is asked. */
    void asked(final AskOwner part) {
        final Optional<Leaves.Leave> leave = leaves.of(part.duty(), Links.place()).filter(each ->
                each.model().equals(part.model()));
        if (leave.isEmpty()) {
            refuse(part, Failure.Kind.NOT_ACCEPTED);
            return;
        }
        final Asked before = asked.get(part.duty());
        if (before != null && !before.ask.equals(part.ask())) {
            if (before.call != null || Links.now() - before.since < LONGEST) {
                refuse(part, Failure.Kind.OVERLOADED);
                return;
            }
            asked.remove(part.duty());
        }
        if (asked.size() >= MOST && !asked.containsKey(part.duty())) {
            refuse(part, Failure.Kind.OVERLOADED);
            return;
        }
        final Asked one = asked.computeIfAbsent(part.duty(), any -> new Asked(part.ask()));
        if (one.call != null) {
            return;
        }
        one.parts.writeBytes(part.bytes());
        if (one.parts.size() > RelayPart.WHOLE) {
            asked.remove(part.duty());
            failed(part.ask(), Failure.Kind.TOO_LONG);
        } else if (part.last()) {
            ask(part.duty(), one, leave.get());
        }
    }

    void stopped(final StopOwner stop) {
        asked.values().removeIf(one -> {
            if (!one.ask.equals(stop.ask())) {
                return false;
            }
            one.stop();
            return true;
        });
    }

    /** The player left the world. */
    void leave() {
        asked.values().forEach(Asked::stop);
        asked.clear();
        toldOf.clear();
    }

    private void ask(final UUID duty, final Asked one, final Leaves.Leave leave) {
        final AgentModel model = AgentModels.of(leave.model()).orElseThrow();
        final Provider provider = Links.book().of(model);
        if (!provider.ready()) {
            over(duty, one, Failure.Kind.NO_PROVIDER);
            return;
        }
        // Left while the model cost nothing, it does not go on by itself on the one that is paid for since.
        if (!Recipient.of(provider).id().equals(leave.who())) {
            tellOnce(leave);
            over(duty, one, Failure.Kind.NOT_ACCEPTED);
            return;
        }
        final Question question;
        try {
            question = within(TalkJson.question(one.parts.toString(StandardCharsets.UTF_8)), model, leave);
        } catch (final IllegalArgumentException garbled) {
            over(duty, one, Failure.Kind.REFUSED);
            return;
        }
        if (!leaves.takes(duty, System.nanoTime() / NANOS)) {
            over(duty, one, Failure.Kind.TOO_MANY);
            return;
        }
        one.call = Links.providers().ask(provider, question, new IAnswerListener() {
            @Override
            public void words(final String more) {
                // Nobody watches it write.
            }

            @Override
            public void done(final Answer answer) {
                Minecraft.getInstance().execute(() -> answered(duty, one, answer));
            }

            @Override
            public void failed(final Failure failure) {
                Minecraft.getInstance().execute(() -> over(duty, one, failure.kind()));
            }
        });
    }

    /* What such an agent may ask, of what the server wants asked: its own tools, no pictures, and its own measure. */
    private static Question within(final Question sent, final AgentModel model, final Leaves.Leave leave) {
        final Budget budget = Budget.of(model, sent.effort().atMost(leave.effort()));
        return Window.fit(new Question(sent.system(), sent.messages().stream().map(OwnerHand::unseeing).toList(),
                Tools.known(sent.tools()).stream().filter(Tools.ofDuty()::contains).toList(),
                Math.min(sent.mostAnswer(), budget.answer()), budget.effort()), model.window()).question();
    }

    private static Message unseeing(final Message message) {
        return new Message(message.role(), message.pieces().stream().filter(piece ->
                !(piece instanceof Piece.Picture)).toList(), message.aside());
    }

    private void answered(final UUID duty, final Asked one, final Answer answer) {
        if (!asked.remove(duty, one)) {
            return;
        }
        final byte[] whole = TalkJson.write(Question.holding(answer.message())).getBytes(StandardCharsets.UTF_8);
        if (whole.length > RelayPart.WHOLE) {
            failed(one.ask, Failure.Kind.TOO_LONG);
            return;
        }
        for (int from = 0; from < whole.length; from += RelayPart.PART) {
            final int to = Math.min(whole.length, from + RelayPart.PART);
            Links.send(new OwnerSays(one.ask, to == whole.length, true, answer.end().name(),
                    Arrays.copyOfRange(whole, from, to), new Spent(answer.read(), answer.written())));
        }
    }

    private void over(final UUID duty, final Asked one, final Failure.Kind why) {
        if (asked.remove(duty, one)) {
            failed(one.ask, why);
        }
    }

    /* Said once for a whole question: of its other parts there is nothing more to say. */
    private static void refuse(final AskOwner part, final Failure.Kind why) {
        if (part.last()) {
            failed(part.ask(), why);
        }
    }

    private void tellOnce(final Leaves.Leave leave) {
        final Minecraft game = Minecraft.getInstance();
        if (toldOf.add(leave.id()) && game.player != null) {
            game.player.displayClientMessage(AgentTexts.anotherProvider(leave.name()), false);
        }
    }

    /* The provider's own words may say whose account it is, so the server is told only what kind of failure it was. */
    private static void failed(final UUID ask, final Failure.Kind kind) {
        Links.send(new OwnerSays(ask, true, false, kind.name(), new byte[0], Spent.NOTHING));
    }
}
