/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Names for the actions of a conversation that every provider takes. Each provider names them its own way and takes no
 * other's, some name them all alike, and a model now and then writes a tool's name with something stuck to it: what one
 * wrote and another refuses would have every question of the conversation refused from then on.
 */
public final class Calls {

    private int count;

    /** What a tool nobody can make out is called. */
    public static final String UNKNOWN = "unknown";
    private static final Pattern NOT_A_NAME = Pattern.compile("[^a-zA-Z0-9_-]");
    private static final Pattern BEFORE_IT = Pattern.compile("^(?:functions?|tools?|default_api)[.:/]");
    private static final int MOST_NAME = 64;

    /** The message with a name of its own for each action it asks for, and each tool's name one that can be sent. */
    public Message named(final Message message) {
        return new Message(message.role(), message.pieces().stream().map(piece -> piece instanceof Piece.Asks asks
                ? new Piece.Asks(next(), tool(asks.tool()), asks.input()) : piece).toList(), message.aside());
    }

    /**
     * The conversation with every action named afresh, and what came of each under its new name. What came of one is
     * looked for in the message right after the one that asked, since the old names may repeat.
     */
    public List<Message> named(final List<Message> messages) {
        final List<Message> out = new ArrayList<>();
        Map<String, String> asked = Map.of();
        for (final Message message : messages) {
            if (message.role() == Role.AGENT) {
                final Message fresh = named(message);
                asked = new HashMap<>();
                for (int at = 0; at < message.asks().size(); at++) {
                    asked.put(message.asks().get(at).id(), fresh.asks().get(at).id());
                }
                out.add(fresh);
            } else {
                final Map<String, String> now = asked;
                out.add(new Message(message.role(), message.pieces().stream().map(piece ->
                        piece instanceof Piece.Came came ? new Piece.Came(now.getOrDefault(came.id(), came.id()),
                                came.text(), came.failed(), came.from()) : piece).toList(), message.aside()));
            }
        }
        return out;
    }

    /* Nine letters and digits, which is what the strictest of them asks for. */
    private String next() {
        return String.format("c%08d", ++count);
    }

    /* The name up to the first thing in it that is no part of one: "read_file<|channel|>" is read_file. */
    private static String tool(final String name) {
        final String bare = BEFORE_IT.matcher(name.strip()).replaceFirst("");
        final String kept = NOT_A_NAME.split(bare, 2)[0];
        return kept.isEmpty() ? UNKNOWN : kept.length() > MOST_NAME ? kept.substring(0, MOST_NAME) : kept;
    }
}
