/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.net.RelayOver;
import dev.jstech.agents.net.RelayPart;
import dev.jstech.agents.net.RelayWords;
import dev.jstech.agents.net.TakeTurn;
import dev.jstech.agents.net.TurnStands;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.run.IBrain;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.TalkJson;
import dev.jstech.agents.talk.Tokens;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/**
 * One answer on its way: first a turn with a machine that has the model loaded, then the provider, the player's own
 * or, when they have none for that model, the server's. The player's key stays in the player's game either way, and
 * what the server says of an answer is heard only where it was the server that was asked for one.
 */
final class Answering {

    private final ComputerLink link;
    private final AgentModel model;
    @Nullable
    private final Provider provider;
    private final UUID about;
    private final IBrain.Talk talk;
    private final Question question;
    private final long asked;
    private final IBrain.IHearing to;
    private UUID turn = UUID.randomUUID();
    @Nullable
    private ProviderClient.Call call;
    /* When the turn was asked for, for as long as nothing was heard of it; NONE once something was. */
    private int askedAt;
    private int tries;
    private boolean begun;
    private boolean over;
    /* How many letters came of the answer so far: the conversation is as much longer. */
    private long letters;

    private static final int NONE = -1;
    /* A turn asked for while the computer's screen was closed is asked of nobody: it is asked again, a few times. */
    private static final int AGAIN = 200;
    private static final int TRIES = 3;

    /** @param provider the player's own provider, or null when the server's is to be asked */
    Answering(final ComputerLink link, final AgentModel model, @Nullable final Provider provider, final UUID about,
              final IBrain.Talk talk, final Question question, final IBrain.IHearing to) {
        this.link = link;
        this.model = model;
        this.provider = provider;
        this.about = about;
        this.talk = talk;
        this.question = question;
        this.asked = Tokens.of(question);
        this.to = to;
    }

    void begin() {
        askedAt = Links.now();
        Links.began(turn, this);
        if (!Links.send(new TakeTurn(link.at(), turn, model.id(), talk.id(), talk.title(), tokens()))) {
            fail(Failure.of(Failure.Kind.LOST));
        }
    }

    void tick(final int now) {
        if (over || askedAt == NONE || now - askedAt < AGAIN || !Links.hears()) {
            return;
        }
        if (++tries >= TRIES) {
            fail(Failure.of(Failure.Kind.LOST));
            return;
        }
        // Under another name: should the first have come through after all, it is let go as one nobody needs.
        final UUID was = turn;
        turn = UUID.randomUUID();
        begin();
        Links.over(was);
    }

    /** Stops it, whoever listens told nothing: the player who stopped it knows. */
    void stop() {
        end();
    }

    void stands(final TurnStands how) {
        askedAt = NONE;
        switch (how.how()) {
            case TurnStands.WAITS -> to.queued(how.before());
            case TurnStands.GRANTED -> granted();
            case TurnStands.NOT_SERVED -> fail(Failure.of(Failure.Kind.NOT_SERVED));
            case TurnStands.TOO_SLOW -> fail(Failure.of(Failure.Kind.MACHINE_TOO_SLOW));
            case TurnStands.LOST -> fail(Failure.of(Failure.Kind.LOST));
            default -> {
                // A server that says more than this game knows: what it granted already stands.
            }
        }
    }

    /** About how long the conversation is by now, all that the model reads of it and what it wrote since. */
    long tokens() {
        return asked + letters / Tokens.LETTERS;
    }

    void relayed(final RelayWords some) {
        if (over || !byServer()) {
            return;
        }
        letters += some.words().length();
        if (some.tool().isEmpty()) {
            to.words(some.words());
        } else if (some.words().isEmpty()) {
            to.asking(some.tool());
        } else {
            to.giving(some.words());
        }
    }

    void relayedLast(final RelayOver last) {
        if (over || !byServer()) {
            return;
        }
        if (!last.ok()) {
            fail(new Failure(named(last.how()), last.text()));
            return;
        }
        final Answer answer;
        try {
            final List<Message> read = TalkJson.question(last.text()).messages();
            if (read.isEmpty()) {
                fail(Failure.of(Failure.Kind.BROKEN));
                return;
            }
            answer = new Answer(read.getFirst(), Answer.End.valueOf(last.how()), last.spent().read(),
                    last.spent().written());
        } catch (final IllegalArgumentException garbled) {
            fail(Failure.of(Failure.Kind.BROKEN));
            return;
        }
        end();
        to.done(answer);
    }

    /* Whether the server was asked for this one; of any other it has nothing to say. */
    private boolean byServer() {
        return begun && provider == null;
    }

    private void granted() {
        if (begun || over) {
            return;
        }
        begun = true;
        to.thinking();
        if (provider != null) {
            call = Links.providers().ask(provider, question, new Hopping());
        } else {
            relay();
        }
    }

    private void relay() {
        final byte[] whole = TalkJson.write(question).getBytes(StandardCharsets.UTF_8);
        if (whole.length > RelayPart.WHOLE) {
            fail(Failure.of(Failure.Kind.TOO_LONG));
            return;
        }
        for (int from = 0; from < whole.length; from += RelayPart.PART) {
            final int until = Math.min(whole.length, from + RelayPart.PART);
            Links.send(new RelayPart(turn, about, until == whole.length, Arrays.copyOfRange(whole, from, until)));
        }
    }

    private void fail(final Failure failure) {
        if (!over) {
            end();
            to.failed(failure);
        }
    }

    private void end() {
        over = true;
        if (call != null) {
            call.stop();
        }
        Links.over(turn);
    }

    private static Failure.Kind named(final String kind) {
        try {
            return Failure.Kind.valueOf(kind);
        } catch (final IllegalArgumentException newer) {
            return Failure.Kind.BROKEN;
        }
    }

    /** Brings what is heard on the thread an answer is read on to the game's own. */
    private final class Hopping implements IBrain.IHearing {

        @Override
        public void queued(final int before) {
            throw new IllegalStateException("a provider has no turns");
        }

        @Override
        public void words(final String more) {
            hop(() -> {
                letters += more.length();
                to.words(more);
            });
        }

        @Override
        public void asking(final String tool) {
            hop(() -> to.asking(tool));
        }

        @Override
        public void giving(final String more) {
            hop(() -> {
                letters += more.length();
                to.giving(more);
            });
        }

        @Override
        public void thinking() {
            hop(to::thinking);
        }

        @Override
        public void done(final Answer answer) {
            hop(() -> {
                call = null;
                end();
                to.done(answer);
            });
        }

        @Override
        public void failed(final Failure failure) {
            hop(() -> {
                call = null;
                fail(failure);
            });
        }

        private void hop(final Runnable then) {
            Minecraft.getInstance().execute(() -> {
                if (!over) {
                    then.run();
                }
            });
        }
    }
}
