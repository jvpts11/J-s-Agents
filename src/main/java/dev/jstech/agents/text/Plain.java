/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.text;

/**
 * Text as it can be seen. Some characters show nothing, turn round what stands after them, or change its colour, so
 * that what a player reads before saying yes is not what stands there: each of them is written out instead.
 */
public final class Plain {

    private static final String BLANKS = "    ";
    /* What begins the game's own codes of colour, which its letters eat with the letter after it. */
    private static final int SECTION = 0xA7;
    private static final int TEXT_LOOK = 0xFE0E;
    private static final int PICTURE_LOOK = 0xFE0F;
    private static final String CUT = "...";

    private Plain() {
    }

    /** {@code text} with nothing in it hidden: line breaks stay, a tab is blanks, and the rest shows its number. */
    public static String visible(final String text) {
        int from = 0;
        while (from < text.length() && plain(text.codePointAt(from))) {
            from += Character.charCount(text.codePointAt(from));
        }
        if (from == text.length()) {
            return text;
        }
        final StringBuilder out = new StringBuilder(text.length() + BLANKS.length()).append(text, 0, from);
        int before = 0;
        for (int at = from; at < text.length(); at += Character.charCount(before)) {
            final int each = text.codePointAt(at);
            if (plain(each)) {
                out.appendCodePoint(each);
            } else if (each == '\t') {
                out.append(BLANKS);
            } else if (Character.getType(each) == Character.SPACE_SEPARATOR) {
                // A blank as wide as another, or one no line breaks at: it is seen as the blank it is.
                out.append(' ');
            } else if (each != TEXT_LOOK && each != PICTURE_LOOK
                    || Character.getType(before) != Character.OTHER_SYMBOL) {
                // What says how a symbol before it is drawn is part of that symbol; anywhere else it says something else.
                out.append(String.format("<U+%04X>", each));
            }
            before = each;
        }
        return out.toString();
    }

    /** Whether nothing in {@code text} hides. */
    public static boolean isVisible(final String text) {
        return text.codePoints().allMatch(Plain::plain);
    }

    /** {@code text} as a label: one line with nothing hidden, no quotes nor angle brackets, {@code most} at most. */
    public static String name(final String text, final int most) {
        final StringBuilder out = new StringBuilder();
        text.codePoints().filter(each -> plain(each) && each != '\n' && "\"'`<>".indexOf(each) < 0)
                .forEach(out::appendCodePoint);
        final String whole = out.toString().strip();
        return whole.length() <= most ? whole : whole.substring(0, Math.max(0, most - CUT.length())) + CUT;
    }

    private static boolean plain(final int each) {
        if (each == '\n' || each >= ' ' && each < 0x7F) {
            return true;
        }
        if (each == SECTION || each >= 0xE0100 && each <= 0xE01EF) {
            return false;
        }
        return switch (Character.getType(each)) {
            case Character.CONTROL, Character.FORMAT, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR,
                 Character.SPACE_SEPARATOR, Character.SURROGATE, Character.PRIVATE_USE, Character.UNASSIGNED -> false;
            default -> each < 0xFE00 || each > PICTURE_LOOK;
        };
    }
}
