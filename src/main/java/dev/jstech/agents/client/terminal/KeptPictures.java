/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.ComputerLink;
import dev.jstech.agents.client.link.Pictures;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.run.Entry;
import dev.jstech.computers.api.client.Desktops;
import dev.jstech.computers.api.machine.PaintPicture;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The pictures an agent makes in a terminal, which shows none: each is kept among the player's own as soon as it is
 * made, under a name nothing there has, so that no picture of theirs is ever written over.
 */
final class KeptPictures {

    private final AgentSession session;
    /* One for each picture of the conversation, in the order they were made. */
    private final List<Kept> all = new ArrayList<>();

    private static final int MOST_NAMES = 50;

    /** A picture on its way to a file: where to, and whether it came there, or why it did not. */
    private static final class Kept {

        private String path = "";
        private boolean over;
        private String why = "";
    }

    KeptPictures(final AgentSession session) {
        this.session = session;
    }

    /** Keeps what was made since it was last asked; whether every one is kept by now, or given up on. */
    boolean keep() {
        int at = 0;
        for (final Entry entry : session.entries()) {
            if (entry instanceof Entry.Drew drew && at++ == all.size()) {
                final Kept one = new Kept();
                all.add(one);
                write(drew, one, 1);
            }
        }
        return all.stream().allMatch(each -> each.over);
    }

    /** Where the picture of that number is, or is on its way to; empty for one not looked at yet. */
    String path(final int at) {
        return at < all.size() ? all.get(at).path : "";
    }

    /** Why the picture of that number is kept nowhere; empty while it may be. */
    String why(final int at) {
        return at < all.size() ? all.get(at).why : "";
    }

    /* A name somebody else's picture has is left to it, and the next one tried. */
    private void write(final Entry.Drew drew, final Kept one, final int tried) {
        final String plain = drew.name().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        one.path = session.link().standing().map(Standing::pictures).orElseGet(session::folder) + "/"
                + (plain.isEmpty() ? "picture" : plain) + (tried == 1 ? "" : "-" + tried) + "."
                + PaintPicture.EXTENSION;
        session.link().work(DoWork.Kind.WRITE, one.path, Pictures.file(drew.drawing()), null, done -> {
            if (!done.ok() && done.text().equals(DoWork.CHANGED) && tried < MOST_NAMES) {
                write(drew, one, tried + 1);
                return;
            }
            one.over = true;
            one.why = done.ok() ? "" : ComputerLink.unanswered(done) ? "..." : done.text();
            Desktops.filesChanged();
        });
    }
}
