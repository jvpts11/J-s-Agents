/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.act.Tools;
import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.IAnswerListener;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.ToolSpec;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

/**
 * Asks a provider one small thing, to see that it answers, with the tools every agent asks with: a model that takes
 * none answers a greeting and refuses all that comes after it.
 */
final class ProviderTest {

    private static final int MOST = 512;

    private ProviderTest() {
    }

    /** What a test came to when it answered. */
    enum Came {
        ANSWERED,
        /** It answers, and refuses the same question with tools in it: an agent can do nothing with it. */
        WITHOUT_TOOLS,
        /** It sent an answer with nothing in it. */
        SILENT
    }

    /** Runs one of the two on the game's own thread, once it is known. */
    static void run(final Provider provider, final Consumer<Came> answered, final Consumer<Failure> failed) {
        ask(provider, Tools.ofHelper(false), Came.ANSWERED, answered, failure -> {
            if (failure.kind() == Failure.Kind.REFUSED || failure.kind() == Failure.Kind.NO_MODEL) {
                // Asked once more without them, for what stands in the way to be said and not guessed.
                ask(provider, List.of(), Came.WITHOUT_TOOLS, answered, failed);
            } else {
                failed.accept(failure);
            }
        });
    }

    private static void ask(final Provider provider, final List<ToolSpec> tools, final Came when,
                            final Consumer<Came> answered, final Consumer<Failure> failed) {
        Links.ask(provider, new Question("Answer in one word.", List.of(Message.said("Say hello.")), tools, MOST,
                Effort.LOW), new IAnswerListener() {
                    @Override
                    public void words(final String more) {
                        // That it answers is all there is to know.
                    }

                    @Override
                    public void done(final Answer answer) {
                        final boolean nothing = answer.end() == Answer.End.DECLINED
                                || answer.message().words().isBlank() && answer.message().asks().isEmpty();
                        Minecraft.getInstance().execute(() -> answered.accept(nothing ? Came.SILENT : when));
                    }

                    @Override
                    public void failed(final Failure failure) {
                        Minecraft.getInstance().execute(() -> failed.accept(failure));
                    }
                });
    }
}
