/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.text.LineEditor;
import dev.jstech.agents.text.Wrap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Something the player writes in on a window: words over one line or several, with a caret. */
final class InputBox {

    private final LineEditor editor;
    private final boolean lines;
    private boolean masked;

    private static final int BLINK = 500;

    /** @param lines whether Enter breaks the line rather than sending what is written */
    InputBox(final int most, final boolean lines) {
        this.editor = new LineEditor(most);
        this.lines = lines;
    }

    /** The same, what is written in it shown to nobody who looks over the player's shoulder. */
    InputBox masked() {
        masked = true;
        return this;
    }

    LineEditor editor() {
        return editor;
    }

    String text() {
        return editor.text();
    }

    /** How many lines it takes at that width, no more than {@code most}. */
    int tall(final Pen pen, final int width, final int most) {
        return Math.min(most, Wrap.spans(editor.text(), width, pen::width).size());
    }

    /**
     * Draws what is written, the last lines of it when there is not room for all, and the caret when it has the
     * keyboard; {@code hint} stands there while nothing is.
     */
    void draw(final Pen pen, final int x, final int y, final int width, final int most, final String hint,
              final int ink, final int dim, final boolean focused) {
        if (most == 1) {
            line(pen, x, y, width, hint, ink, dim, focused);
            return;
        }
        final String text = shown();
        final List<Wrap.Span> spans = Wrap.spans(text, width, pen::width);
        int at = 0;
        while (at + 1 < spans.size() && editor.caret() >= spans.get(at + 1).from()) {
            at++;
        }
        final int first = Math.clamp(at - most + 1L, 0, Math.max(0, spans.size() - most));
        if (text.isEmpty()) {
            pen.words(pen.cut(hint, width), x, y, dim);
        }
        for (int i = first; i < Math.min(spans.size(), first + most); i++) {
            if (editor.picked()) {
                pen.fill(x, y + (i - first) * Pen.LINE - 1, pen.width(spans.get(i).of(text)) + 1, Pen.LINE, dim);
            }
            pen.words(spans.get(i).of(text), x, y + (i - first) * Pen.LINE, ink);
        }
        if (focused && Util.getMillis() / BLINK % 2 == 0) {
            final Wrap.Span line = spans.get(at);
            final int along = pen.width(text.substring(line.from(), Math.min(editor.caret(), line.to())));
            pen.fill(x + Math.min(along, width), y + (at - first) * Pen.LINE - 1, 1, Pen.LINE, ink);
        }
    }

    /*
     * One line of it, as much as there is room for round the caret: never wrapped, since the end of a long name alone
     * looks like all there is.
     */
    private void line(final Pen pen, final int x, final int y, final int width, final String hint, final int ink,
                      final int dim, final boolean focused) {
        final String text = shown().replace('\n', ' ');
        if (text.isEmpty()) {
            pen.words(pen.cut(hint, width), x, y, dim);
        }
        final int caret = Math.min(editor.caret(), text.length());
        int from = focused ? caret : 0;
        while (from > 0 && pen.width(text.substring(from - 1, caret)) <= width) {
            from--;
        }
        int to = Math.max(from, focused ? caret : 0);
        while (to < text.length() && pen.width(text.substring(from, to + 1)) <= width) {
            to++;
        }
        final String seen = text.substring(from, to);
        if (editor.picked()) {
            pen.fill(x, y - 1, pen.width(seen) + 1, Pen.LINE, dim);
        }
        pen.words(seen, x, y, ink);
        if (focused && Util.getMillis() / BLINK % 2 == 0) {
            pen.fill(x + pen.width(text.substring(from, caret)), y - 1, 1, Pen.LINE, ink);
        }
    }

    /* What is written, or so many stars: never longer than its box, so not even how long a key is shows. */
    private String shown() {
        return masked ? "*".repeat(Math.min(24, editor.text().length())) : editor.text();
    }

    /** What a key does to it; whether it did anything. Enter is told to whoever holds it unless it breaks lines. */
    boolean key(final int key, final int modifiers) {
        final boolean word = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        if (Screen.isSelectAll(key)) {
            editor.pickAll();
            return true;
        }
        if (Screen.isCut(key) && !masked && editor.picked()) {
            Minecraft.getInstance().keyboardHandler.setClipboard(editor.take());
            return true;
        }
        if (Screen.isPaste(key)) {
            editor.write(clean(Minecraft.getInstance().keyboardHandler.getClipboard()));
            return true;
        }
        if (Screen.isCopy(key) && !masked) {
            Minecraft.getInstance().keyboardHandler.setClipboard(editor.text());
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_BACKSPACE -> editor.back(word);
            case GLFW.GLFW_KEY_DELETE -> editor.delete();
            case GLFW.GLFW_KEY_LEFT -> editor.left(word);
            case GLFW.GLFW_KEY_RIGHT -> editor.right(word);
            case GLFW.GLFW_KEY_HOME -> editor.home();
            case GLFW.GLFW_KEY_END -> editor.end();
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                // Shift breaks the line even where Enter sends it, as such programs have it.
                if (!lines && (modifiers & GLFW.GLFW_MOD_SHIFT) == 0) {
                    return false;
                }
                editor.write("\n");
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    void typed(final char c) {
        if (c >= ' ' && c != 127) {
            editor.write(String.valueOf(c));
        }
    }

    private String clean(final String pasted) {
        final StringBuilder out = new StringBuilder();
        pasted.codePoints().filter(point -> point >= ' ' || point == '\n' || point == '\t')
                .forEach(out::appendCodePoint);
        return out.toString();
    }
}
