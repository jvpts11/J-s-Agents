/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Breaks the marks the models' own templates tell turns apart by. Many servers on a player's own machine write a whole
 * conversation as one text and read such a mark in it as their own, wherever it stands: a file that holds one would
 * open a turn of the player's, or of the system's. Broken, it still reads as what it was.
 */
public final class TurnMarks {

    private static final Pattern PIPED = Pattern.compile("<([|\uff5c])([^<>|\uff5c\\n]{1,40})([|\uff5c])>");
    private static final Pattern TAGS = Pattern.compile("<(/?(?:s|bos|eos|start_of_turn|end_of_turn|tool_call|"
            + "tool_calls|tool_response|tool_result|think|start_of_image|end_of_utterance|system|user|assistant|"
            + "\\[?SEP]?|unk|pad))>", Pattern.CASE_INSENSITIVE);
    private static final Pattern SQUARE = Pattern.compile("\\[(/?(?:INST|SYSTEM_PROMPT|AVAILABLE_TOOLS|TOOL_CALLS|"
            + "TOOL_RESULTS|TOOL_CONTENT|ARGS|IMG|THINK))]", Pattern.CASE_INSENSITIVE);
    private static final Pattern DOUBLE = Pattern.compile("<<(/?SYS)>>", Pattern.CASE_INSENSITIVE);

    private TurnMarks() {
    }

    /** The question with every such mark in it broken; what a model thought goes back untouched. */
    public static Question broken(final Question question) {
        final List<Message> messages = question.messages().stream().map(message -> new Message(message.role(),
                message.pieces().stream().map(TurnMarks::broken).toList(), message.aside())).toList();
        return new Question(broken(question.system()), messages, question.tools(), question.mostAnswer(),
                question.effort());
    }

    static String broken(final String text) {
        if (text.indexOf('<') < 0 && text.indexOf('[') < 0) {
            return text;
        }
        // Another bracket each time, that looks alike and is no mark; no quote is touched, so JSON stays sound.
        final String piped = PIPED.matcher(text).replaceAll("<\u00a6$2\u00a6>");
        final String doubled = DOUBLE.matcher(piped).replaceAll("\u2039\u2039$1>>");
        final String tagged = TAGS.matcher(doubled).replaceAll("\u2039$1>");
        return SQUARE.matcher(tagged).replaceAll("\u2045$1]");
    }

    private static Piece broken(final Piece piece) {
        return switch (piece) {
            case Piece.Words words -> new Piece.Words(broken(words.text()), words.from());
            case Piece.Came came -> new Piece.Came(came.id(), broken(came.text()), came.failed(), came.from());
            case Piece.Asks asks -> new Piece.Asks(asks.id(), asks.tool(), broken(asks.input()));
            case Piece.Picture picture -> picture;
            case Piece.Thought thought -> thought;
        };
    }
}
