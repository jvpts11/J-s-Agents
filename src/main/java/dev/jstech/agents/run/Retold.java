/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.act.Tools;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Role;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What a conversation kept on a disk shows when it is opened again. */
final class Retold {

    /** What a file the player attached begins with, in what the model is told. */
    static final String FILE = "[File: ";

    private Retold() {
    }

    static List<Entry> of(final List<Message> messages) {
        final Map<String, Piece.Came> came = new HashMap<>();
        messages.stream().flatMap(message -> message.pieces().stream()).filter(Piece.Came.class::isInstance)
                .map(Piece.Came.class::cast).forEach(each -> came.put(each.id(), each));
        final List<Entry> out = new ArrayList<>();
        for (final Message message : messages) {
            if (message.role() == Role.PLAYER) {
                said(message, out);
            } else {
                agent(message, came, out);
            }
        }
        return out;
    }

    /* The first words are the player's own; what stands after them is what they attached, or what the mod added. */
    private static void said(final Message message, final List<Entry> to) {
        String words = null;
        final List<String> attached = new ArrayList<>();
        for (final Piece piece : message.pieces()) {
            if (piece instanceof Piece.Words some) {
                if (words == null) {
                    words = some.text();
                } else if (some.text().startsWith(FILE)) {
                    attached.add(Paths.name(some.text().substring(FILE.length()).split("[]\\n]", 2)[0]));
                }
            }
        }
        if (words != null && words.startsWith(Reviews.FOUND)) {
            final Entry.Helper one = new Entry.Helper(Entry.Helper.Kind.REVIEW, "", "");
            one.over(Entry.Did.State.DONE);
            to.add(new Entry.Helpers(List.of(one)));
        } else if (words != null && !message.answersActions()) {
            to.add(new Entry.Said(words, attached, null));
        }
    }

    private static void helps(final Entry.Helper one, final Entry.Did.State state, final List<Entry.Helper> helpers,
                              final List<Entry> to) {
        one.over(state);
        if (helpers.isEmpty()) {
            to.add(new Entry.Helpers(helpers));
        }
        helpers.add(one);
    }

    private static void agent(final Message message, final Map<String, Piece.Came> came, final List<Entry> to) {
        final List<Entry.Helper> helpers = new ArrayList<>();
        for (final Piece piece : message.pieces()) {
            switch (piece) {
                case Piece.Words words -> to.add(new Entry.Wrote(words.text()));
                case Piece.Asks asks -> {
                    final Piece.Came what = came.get(asks.id());
                    final boolean ok = what != null && !what.failed();
                    final Entry.Did.State state = ok ? Entry.Did.State.DONE : Entry.Did.State.FAILED;
                    switch (Tools.read(asks)) {
                        case Act.PresentPlan plan -> to.add(new Entry.Planned(plan.steps(), ok));
                        case Act.Delegate delegate -> {
                            helps(new Entry.Helper(Entry.Helper.Kind.HELPER, delegate.name(), delegate.task()), state,
                                    helpers, to);
                        }
                        case Act.AskAgent ask when !ask.to().contains("@") -> helps(new Entry.Helper(
                                Entry.Helper.Kind.AGENT, ask.to(), ask.words()), state, helpers, to);
                        case Act act -> {
                            final Entry.Did did = new Entry.Did(act, state);
                            did.came(state, what == null ? "" : what.text());
                            to.add(did);
                        }
                    }
                }
                case Piece.Picture ignored -> {
                    // No agent shows pictures this way.
                }
                case Piece.Came ignored -> {
                    // Said by the player's side alone.
                }
                case Piece.Thought ignored -> {
                    // Never shown.
                }
            }
        }
    }
}
