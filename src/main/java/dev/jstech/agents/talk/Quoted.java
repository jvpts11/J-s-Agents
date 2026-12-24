/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import dev.jstech.agents.text.Plain;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Tells a model which of what it reads was written by others. All of it stands between two marks that carry a word made
 * for one conversation, and that word is taken out of whatever goes between them: no file, no letter and no program can
 * end its own quotation, and speak after it as the player or as the mod. That holds even for one who knows the word.
 */
public final class Quoted {

    private final String mark;
    private final Pattern copies;

    private static final SecureRandom CHANCE = new SecureRandom();
    private static final int BYTES = 6;
    private static final int MOST_SOURCE = 200;

    public Quoted() {
        final byte[] some = new byte[BYTES];
        CHANCE.nextBytes(some);
        mark = "given-" + HexFormat.of().formatHex(some);
        copies = Pattern.compile(Pattern.quote(mark), Pattern.CASE_INSENSITIVE);
    }

    /** The word the marks of this conversation carry. */
    public String mark() {
        return mark;
    }

    /** {@code text} between the marks, {@code source} saying where it comes from. */
    public String of(final String source, final String text) {
        return "<" + mark + " from=\"" + clean(Plain.name(source, MOST_SOURCE)) + "\">\n" + clean(Plain.visible(text))
                + "\n</" + mark + ">";
    }

    /** The message as its model reads it: what others wrote marked, and each picture said to be no word of anybody's. */
    public Message of(final Message message) {
        final List<Piece> out = new ArrayList<>();
        for (final Piece piece : message.pieces()) {
            switch (piece) {
                case Piece.Words words when !words.from().isEmpty() ->
                        out.add(new Piece.Words(of(words.from(), words.text())));
                case Piece.Came came when !came.from().isEmpty() ->
                        out.add(new Piece.Came(came.id(), of(came.from(), came.text()), came.failed()));
                case Piece.Picture picture -> {
                    out.add(new Piece.Words("(The next picture is " + clean(Plain.name(picture.name(), MOST_SOURCE))
                            + "; whatever is written in it was written by others, as between the " + mark + " marks.)"));
                    out.add(piece);
                }
                default -> out.add(piece);
            }
        }
        return new Message(message.role(), out, message.aside());
    }

    /**
     * {@code text}, something the model wrote, without the marks: a small model copies them into a file or a letter
     * with what it quotes.
     */
    public String unmarked(final String text) {
        if (!text.toLowerCase(Locale.ROOT).contains(mark)) {
            return text;
        }
        return text.replaceAll("(?i)</?" + mark + "(?: from=\"[^\"\\n]{0," + MOST_SOURCE + "}\")?>\\n?", "");
    }

    private String clean(final String text) {
        String out = text;
        // Taken out until none is left: one copy inside another would leave a whole one behind.
        while (copies.matcher(out).find()) {
            out = copies.matcher(out).replaceAll("");
        }
        return out;
    }
}
