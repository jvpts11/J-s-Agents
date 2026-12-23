/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.IAnswerListener;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Question;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

/** Asks a provider one small thing, to see that it answers. */
final class ProviderTest {

    private static final Question HELLO = new Question("Answer in one word.", List.of(Message.said("Say hello.")),
            List.of(), 512, Effort.LOW);

    private ProviderTest() {
    }

    /** Runs one of the two on the game's own thread, once it is known. */
    static void run(final Provider provider, final Runnable answered, final Consumer<Failure> failed) {
        Links.ask(provider, HELLO, new IAnswerListener() {
            @Override
            public void words(final String more) {
                // That it answers is all there is to know.
            }

            @Override
            public void done(final Answer answer) {
                Minecraft.getInstance().execute(answered);
            }

            @Override
            public void failed(final Failure failure) {
                Minecraft.getInstance().execute(() -> failed.accept(failure));
            }
        });
    }
}
