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
import dev.jstech.agents.talk.TalkJson;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a conversation kept on a disk shows when it is opened again: all of it. Whatever stands in it as the player's
 * words is shown as theirs, so none is there that only the model sees.
 */
final class Retold {

    /** Where the words of a file the player attached come from, before its path. */
    static final String FILE = "file ";
    /** What says to a model that such a conversation follows. */
    static final String BEFORE = "What you and the player talked of before stands below.";
    /** Where the words of a conversation come from that somebody else may have changed. */
    static final String CHANGED = "an earlier conversation, which others may have changed";

    private Retold() {
    }

    static List<Entry> of(final List<Message> messages) {
        final List<Entry> out = new ArrayList<>();
        boolean goesOn = false;
        for (int at = 0; at < messages.size(); at++) {
            final Message message = messages.get(at);
            if (message.role() == Role.PLAYER) {
                final boolean cut = message.aside() && message.words().equals(AgentRun.GO_ON);
                goesOn = cut;
                if (!cut) {
                    said(message, out);
                }
            } else {
                // What came of an action stands in the message right after it, and nowhere else.
                agent(message, at + 1 < messages.size() ? came(messages.get(at + 1)) : Map.of(), goesOn, out);
            }
        }
        return out;
    }

    /** What a conversation says, as one text: how one that others may have changed is given to a model. */
    static String told(final List<Message> messages) {
        final StringBuilder out = new StringBuilder();
        for (final Message message : messages) {
            for (final Piece piece : message.pieces()) {
                switch (piece) {
                    case Piece.Words words -> out.append(message.role() == Role.AGENT ? "The agent: "
                            : words.from().isEmpty() ? "Their player: " : "(" + words.from() + ") ")
                            .append(words.text()).append('\n');
                    case Piece.Asks asks -> out.append("(it used ").append(asks.tool()).append(": ")
                            .append(asks.input()).append(")\n");
                    case Piece.Came came -> out.append("(it was given: ").append(came.text()).append(")\n");
                    case Piece.Picture ignored -> out.append("(a picture)\n");
                    case Piece.Thought ignored -> {
                        // Never kept.
                    }
                }
            }
        }
        return out.toString();
    }

    private static Map<String, Piece.Came> came(final Message message) {
        final Map<String, Piece.Came> out = new HashMap<>();
        message.pieces().stream().filter(Piece.Came.class::isInstance).map(Piece.Came.class::cast)
                .forEach(each -> out.put(each.id(), each));
        return out;
    }

    private static void said(final Message message, final List<Entry> to) {
        final int times = Memory.times(message);
        if (times > 0) {
            pressed(message, times, to);
            return;
        }
        final List<String> words = new ArrayList<>();
        final List<String> attached = new ArrayList<>();
        for (final Piece piece : message.pieces()) {
            if (piece instanceof Piece.Words some) {
                if (some.from().startsWith(FILE)) {
                    attached.add(Paths.name(some.from().substring(FILE.length())));
                } else if (some.from().equals(TalkJson.PICTURE)) {
                    // Of a picture only the name is kept; one the agent looked at was no part of what they said.
                    final String name = some.text().replaceAll("^\\[picture: |]$", "");
                    if (Piece.Picture.isGiven(name)) {
                        attached.add(Paths.name(name));
                    }
                } else if (some.from().isEmpty() && !AgentRun.isNote(some.text()) && !some.text().equals(BEFORE)) {
                    words.add(some.text());
                }
            }
        }
        if (message.aside() && message.words().startsWith(Reviews.FOUND)) {
            final Entry.Helper one = new Entry.Helper(Entry.Helper.Kind.REVIEW, "", "");
            one.over(Entry.Did.State.DONE);
            to.add(new Entry.Helpers(List.of(one)));
        } else if (!words.isEmpty() || !attached.isEmpty()) {
            if (message.pieces().stream().anyMatch(piece -> piece instanceof Piece.Words some
                    && some.from().equals(CHANGED))) {
                to.add(new Entry.Noted(Entry.Noted.Note.NOT_YOURS));
            }
            to.add(new Entry.Said(String.join("\n", words), attached, null));
        }
    }

    /* What it was pressed into; what the player said before is known to the agent, and shown no more. */
    private static void pressed(final Message message, final int times, final List<Entry> to) {
        final Entry.Compacted one = new Entry.Compacted(times);
        message.pieces().stream().filter(Piece.Words.class::isInstance).map(Piece.Words.class::cast)
                .filter(words -> words.from().equals(Memory.NOTES)).findFirst()
                .ifPresent(words -> one.over(words.text()));
        to.add(one);
    }

    private static void helps(final Entry.Helper one, final Entry.Did.State state, final List<Entry.Helper> helpers,
                              final List<Entry> to) {
        one.over(state);
        if (helpers.isEmpty()) {
            to.add(new Entry.Helpers(helpers));
        }
        helpers.add(one);
    }

    /* @param joined whether it goes on in the middle of what the agent said last */
    private static void agent(final Message message, final Map<String, Piece.Came> came, final boolean joined,
                              final List<Entry> to) {
        boolean goesOn = joined;
        final List<Entry.Helper> helpers = new ArrayList<>();
        for (final Piece piece : message.pieces()) {
            switch (piece) {
                case Piece.Words words -> {
                    if (goesOn && !to.isEmpty() && to.getLast() instanceof Entry.Wrote half) {
                        half.more(words.text());
                    } else {
                        to.add(new Entry.Wrote(words.text()));
                    }
                    goesOn = false;
                }
                case Piece.Asks asks -> {
                    final Piece.Came what = came.get(asks.id());
                    final boolean ok = what != null && !what.failed();
                    final Entry.Did.State state = ok ? Entry.Did.State.DONE : Entry.Did.State.FAILED;
                    switch (Tools.read(asks)) {
                        case Act.PresentPlan plan -> to.add(new Entry.Planned(plan.steps(), ok));
                        case Act.Delegate delegate -> helps(new Entry.Helper(Entry.Helper.Kind.HELPER,
                                delegate.name(), delegate.task()), state, helpers, to);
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
