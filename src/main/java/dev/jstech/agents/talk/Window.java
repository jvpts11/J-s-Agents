/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import java.util.List;

/**
 * Cuts a conversation to the context window its model was loaded with: the oldest messages are left out, whole turns
 * at a time, so what is sent still begins with something the player said and no action's answer is left without its
 * asking.
 */
public final class Window {

    private Window() {
    }

    /**
     * What of {@code question} fits a window of {@code tokens}, room for the answer kept. The last thing the player
     * said is always in it. A question that had to be cut carries nothing of what the model thought: that is bound to
     * the messages before it, and some of those are gone.
     */
    public static Question fit(final Question question, final long tokens) {
        final long room = tokens - Tokens.frame(question) - Math.min(question.mostAnswer(), tokens / 4);
        final List<Message> all = question.messages();
        long taken = 0L;
        int from = all.size();
        int kept = all.size();
        while (from > 0) {
            taken += Tokens.of(all.get(from - 1));
            if (taken > room && kept < all.size()) {
                break;
            }
            from--;
            if (starts(all.get(from))) {
                kept = from;
            }
        }
        if (kept == 0) {
            return question;
        }
        // Not even the last turn fits whole, or the conversation has none: it goes as it is, and the provider says.
        final int start = kept == all.size() ? 0 : kept;
        return start == 0 ? question
                : question.over(all.subList(start, all.size()).stream().map(Message::withoutThoughts).toList());
    }

    /* Whether a conversation may begin at this message: something the player said, not what came of an action. */
    private static boolean starts(final Message message) {
        return message.role() == Role.PLAYER && !message.answersActions();
    }
}
