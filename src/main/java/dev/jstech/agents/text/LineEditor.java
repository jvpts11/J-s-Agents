/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.text;

/** Words being written: where the caret is in them, and what a key does to them. */
public final class LineEditor {

    private final StringBuilder words = new StringBuilder();
    private final int most;
    private int caret;
    /* Whether all of it is picked: what is written next takes its place. */
    private boolean picked;

    /** @param most the most letters it takes */
    public LineEditor(final int most) {
        this.most = most;
    }

    public String text() {
        return words.toString();
    }

    public int caret() {
        return caret;
    }

    public boolean isEmpty() {
        return words.isEmpty();
    }

    /** Picks all of it, for the next key to do away with or to copy. */
    public void pickAll() {
        picked = !words.isEmpty();
    }

    /** Whether all of it is picked. */
    public boolean picked() {
        return picked;
    }

    /** Puts others in the place of what is there, the caret after them. */
    public LineEditor set(final String fresh) {
        words.setLength(0);
        words.append(fresh, 0, Math.min(fresh.length(), most));
        caret = words.length();
        picked = false;
        return this;
    }

    /** Takes what is there out, and gives it back. */
    public String take() {
        final String out = text();
        set("");
        return out;
    }

    /** Writes at the caret as much of that as there is room for; how many letters there was none for. */
    public int write(final String some) {
        away();
        final String even = some.replace("\r\n", "\n").replace('\r', '\n').replace("\t", "    ");
        final String fits = even.substring(0, Math.min(even.length(), most - words.length()));
        words.insert(caret, fits);
        caret += fits.length();
        return even.length() - fits.length();
    }

    /** Takes out the letter before the caret, or the whole word. */
    public void back(final boolean word) {
        if (away()) {
            return;
        }
        final int to = word ? wordBefore() : before();
        words.delete(to, caret);
        caret = to;
    }

    /** Takes out the letter after the caret. */
    public void delete() {
        if (!away()) {
            words.delete(caret, after());
        }
    }

    public void left(final boolean word) {
        caret = picked ? 0 : word ? wordBefore() : before();
        picked = false;
    }

    public void right(final boolean word) {
        caret = picked ? words.length() : word ? wordAfter() : after();
        picked = false;
    }

    /** To the beginning of its line. */
    public void home() {
        caret = words.lastIndexOf("\n", caret - 1) + 1;
        picked = false;
    }

    /** To the end of its line. */
    public void end() {
        final int line = words.indexOf("\n", caret);
        caret = line < 0 ? words.length() : line;
        picked = false;
    }

    /** Puts the caret there. */
    public void caret(final int at) {
        caret = Math.clamp(at, 0, words.length());
        picked = false;
    }

    /* Does away with all of it where all of it is picked; whether it was. */
    private boolean away() {
        final boolean was = picked;
        if (was) {
            words.setLength(0);
            caret = 0;
            picked = false;
        }
        return was;
    }

    /* A letter outside the first plane of them is two places wide, and the caret never stands inside one. */
    private int before() {
        return caret == 0 ? 0 : words.offsetByCodePoints(caret, -1);
    }

    private int after() {
        return caret == words.length() ? caret : words.offsetByCodePoints(caret, 1);
    }

    private int wordBefore() {
        int at = caret;
        while (at > 0 && Character.isWhitespace(words.charAt(at - 1))) {
            at--;
        }
        while (at > 0 && !Character.isWhitespace(words.charAt(at - 1))) {
            at--;
        }
        return at;
    }

    private int wordAfter() {
        int at = caret;
        while (at < words.length() && !Character.isWhitespace(words.charAt(at))) {
            at++;
        }
        while (at < words.length() && Character.isWhitespace(words.charAt(at))) {
            at++;
        }
        return at;
    }
}
