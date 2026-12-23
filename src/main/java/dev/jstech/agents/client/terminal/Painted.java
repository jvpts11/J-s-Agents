/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A line of a program or of a page in colours: its own words, what it says between quotes, and its comments. */
final class Painted {

    private static final Pattern PIECE = Pattern.compile("//.*|#.*|\"[^\"]*\"?"
            + "|\\b(?:using|namespace|class|static|void|public|private|return|if|else"
            + "|for|foreach|while|new|var|int|long|bool|string|double|true|false|null)\\b");

    private Painted() {
    }

    static List<Scroll.Run> of(final String line, final int ink, final TerminalLook.Inks inks) {
        final String plain = line.stripLeading();
        if (plain.startsWith("<") || plain.startsWith("@")) {
            return List.of(new Scroll.Run(line, plain.startsWith("<") ? inks.markup() : inks.script()));
        }
        final List<Scroll.Run> out = new ArrayList<>();
        final Matcher piece = PIECE.matcher(line);
        int from = 0;
        while (piece.find()) {
            if (piece.start() > from) {
                out.add(new Scroll.Run(line.substring(from, piece.start()), ink));
            }
            final char first = piece.group().charAt(0);
            out.add(new Scroll.Run(piece.group(), first == '"' ? inks.script() : first == '/' || first == '#'
                    ? inks.dim() : inks.markup()));
            from = piece.end();
        }
        if (from < line.length()) {
            out.add(new Scroll.Run(line.substring(from), ink));
        }
        return out;
    }
}
