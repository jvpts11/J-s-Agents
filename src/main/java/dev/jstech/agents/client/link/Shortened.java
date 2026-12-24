/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Nesting;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.TalkJson;

/**
 * A message brought down to what one line of a kept chat holds: the longest texts in it are cut, and say so. Every
 * question, action and result keeps its place, since a chat with one of them missing is another chat.
 */
final class Shortened {

    private static final int LEAST = 200;
    private static final String CUT = "\n[the rest was left out as this was kept]";

    private Shortened() {
    }

    /** The line of {@code message}, {@code most} letters long at most. */
    static String line(final Message message, final int most) {
        String line = TalkJson.line(message);
        Message so = message;
        for (int each = most / 2; line.length() > most && each >= LEAST; each /= 2) {
            so = cut(so, each);
            line = TalkJson.line(so);
        }
        return line.length() <= most ? line : TalkJson.line(new Message(message.role(), message.pieces().stream()
                .limit(1L).map(piece -> cut(piece, LEAST)).toList(), message.aside()));
    }

    private static Message cut(final Message message, final int most) {
        return new Message(message.role(), message.pieces().stream().map(piece -> cut(piece, most)).toList(),
                message.aside());
    }

    private static Piece cut(final Piece piece, final int most) {
        return switch (piece) {
            case Piece.Words words -> new Piece.Words(cut(words.text(), most), words.from());
            case Piece.Came came -> new Piece.Came(came.id(), cut(came.text(), most), came.failed(), came.from());
            case Piece.Asks asks -> new Piece.Asks(asks.id(), asks.tool(), asks.input().length() <= most
                    ? asks.input() : input(asks.input(), most));
            default -> piece;
        };
    }

    /* What an action was asked with is an object of texts: each of those is cut, for the whole to read as one still. */
    private static String input(final String input, final int most) {
        final JsonObject in = Nesting.object(input).orElseGet(JsonObject::new);
        final JsonObject out = new JsonObject();
        in.entrySet().forEach(each -> {
            if (each.getValue() instanceof JsonPrimitive text && text.isString()) {
                out.addProperty(each.getKey(), cut(text.getAsString(), most));
            } else if (each.getValue().toString().length() <= most) {
                out.add(each.getKey(), each.getValue());
            }
        });
        return out.toString();
    }

    private static String cut(final String text, final int most) {
        return text.length() <= most || text.endsWith(CUT) && text.length() <= most + CUT.length() ? text
                : text.substring(0, most) + CUT;
    }
}
