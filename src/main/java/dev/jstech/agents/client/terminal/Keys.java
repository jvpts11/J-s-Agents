/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.text.LineEditor;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** What the keys of a terminal do to a line being written. */
final class Keys {

    private Keys() {
    }

    /** Whether that is Ctrl and the key; the two with Alt are AltGr, which writes a letter on many keyboards. */
    static boolean control(final int key, final int modifiers, final int wanted) {
        return key == wanted && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0 && (modifiers & GLFW.GLFW_MOD_ALT) == 0;
    }

    /** Whether that key does nothing by itself but change what the others do. */
    static boolean modifies(final int key) {
        return key >= GLFW.GLFW_KEY_LEFT_SHIFT && key <= GLFW.GLFW_KEY_RIGHT_SUPER;
    }

    /** Does what the key does to the line; whether it does anything. {@code left} is told what there was no room for. */
    static boolean edit(final LineEditor line, final int key, final int modifiers, final IntConsumer left) {
        final boolean word = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        if (control(key, modifiers, GLFW.GLFW_KEY_V)) {
            final StringBuilder clean = new StringBuilder();
            Minecraft.getInstance().keyboardHandler.getClipboard().codePoints()
                    .map(point -> Character.isWhitespace(point) ? ' ' : point).filter(point -> point >= ' ')
                    .forEach(clean::appendCodePoint);
            left.accept(line.write(clean.toString()));
            return true;
        }
        if (control(key, modifiers, GLFW.GLFW_KEY_U)) {
            line.set("");
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_BACKSPACE -> line.back(word);
            case GLFW.GLFW_KEY_DELETE -> line.delete();
            case GLFW.GLFW_KEY_LEFT -> line.left(word);
            case GLFW.GLFW_KEY_RIGHT -> line.right(word);
            case GLFW.GLFW_KEY_HOME -> line.home();
            case GLFW.GLFW_KEY_END -> line.end();
            default -> {
                return false;
            }
        }
        return true;
    }
}
