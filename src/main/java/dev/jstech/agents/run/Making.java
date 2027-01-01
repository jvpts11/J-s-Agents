/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import java.util.List;

/**
 * What an agent is writing into something as it writes it: a file that grows line by line, long before the whole of it
 * is there to be done. It is read out of the tool's input while that still comes, a letter at a time.
 */
public final class Making {

    private final String tool;
    private final StringBuilder key = new StringBuilder();
    private final StringBuilder path = new StringBuilder();
    private final StringBuilder text = new StringBuilder();
    private final StringBuilder code = new StringBuilder();
    private Place place = Place.OUTSIDE;
    private boolean escaped;
    private int depth;
    private int lines = 1;

    private static final int CODE = 4;
    private static final List<String> PATHS = List.of("path", "command", "name", "to");
    private static final List<String> TEXTS = List.of("content", "new", "instructions", "message", "task");

    /* Where in an object of plain texts the next letter stands. */
    private enum Place {
        OUTSIDE, KEY, COLON, VALUE, STRING, OTHER
    }

    Making(final String tool) {
        this.tool = tool;
    }

    /** The tool it is for. */
    public String tool() {
        return tool;
    }

    /** What it is about, a path or a command, as far as it came. */
    public String about() {
        return path.toString();
    }

    /** How many lines it has by now. */
    public int lines() {
        return text.isEmpty() ? 0 : lines;
    }

    /** The last lines written, no more than {@code most}, the one still being written the last. */
    public List<String> last(final int most) {
        if (text.isEmpty()) {
            return List.of();
        }
        int from = text.length();
        for (int left = most; left > 0 && from >= 0; left--) {
            from = text.lastIndexOf("\n", from - 1);
        }
        return List.of(text.substring(from + 1).split("\n", -1));
    }

    /** About how many tokens it is so far. */
    public long tokens() {
        return (text.length() + path.length()) / 4L;
    }

    void more(final String some) {
        for (int at = 0; at < some.length(); at++) {
            take(some.charAt(at));
        }
    }

    private void take(final char c) {
        switch (place) {
            case OUTSIDE -> {
                if (c == '"') {
                    key.setLength(0);
                    place = Place.KEY;
                }
            }
            case KEY, STRING -> letter(c);
            case COLON -> place = c == ':' ? Place.VALUE : place;
            case VALUE -> {
                if (c == '"') {
                    place = Place.STRING;
                } else if (!Character.isWhitespace(c)) {
                    depth = 0;
                    place = Place.OTHER;
                    other(c);
                }
            }
            case OTHER -> other(c);
        }
    }

    /* A letter of a text in quotes, what stands for another one read as that one. */
    private void letter(final char c) {
        if (escaped) {
            if (!code.isEmpty() || c == 'u') {
                code.append(c);
                if (code.length() > CODE) {
                    put(coded());
                    code.setLength(0);
                    escaped = false;
                }
                return;
            }
            escaped = false;
            put(switch (c) {
                case 'n' -> '\n';
                case 't' -> '\t';
                case 'r' -> '\r';
                case 'b', 'f' -> ' ';
                default -> c;
            });
        } else if (c == '\\') {
            escaped = true;
        } else if (c == '"') {
            place = place == Place.KEY ? Place.COLON : Place.OUTSIDE;
        } else {
            put(c);
        }
    }

    private char coded() {
        try {
            return (char) Integer.parseInt(code.substring(1), 16);
        } catch (final NumberFormatException noCode) {
            return '?';
        }
    }

    private void put(final char c) {
        if (place == Place.KEY) {
            key.append(c);
        } else if (PATHS.contains(key.toString())) {
            path.append(c);
        } else if (TEXTS.contains(key.toString())) {
            text.append(c);
            lines += c == '\n' ? 1 : 0;
        }
    }

    /* A number, a word or a list: nothing of it is shown, and it ends with the comma after it. */
    private void other(final char c) {
        if (c == '[' || c == '{') {
            depth++;
        } else if (c == ']' || c == '}') {
            depth--;
        } else if (c == ',' && depth <= 0) {
            place = Place.OUTSIDE;
        }
    }
}
