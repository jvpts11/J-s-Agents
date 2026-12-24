/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.Optional;

/**
 * Reads JSON others wrote. What is read of it is walked by code that calls itself for each thing inside another, so a
 * text of nothing but brackets would run the game out of room: how deep it goes is counted before it is read.
 */
public final class Nesting {

    /** Deeper than anything the agents and the providers write. */
    private static final int MOST = 64;
    /* What a text in quotes may stand after. */
    private static final String OPENS = "{[,:";
    private static final String NOT_JSON = "'#/\\;=";

    private Nesting() {
    }

    /** The object that text is, or empty when it is none, or goes too deep. */
    public static Optional<JsonObject> object(final String json) {
        if (isDeep(json)) {
            return Optional.empty();
        }
        try {
            return JsonParser.parseString(json) instanceof JsonObject read ? Optional.of(read) : Optional.empty();
        } catch (final JsonParseException notJson) {
            return Optional.empty();
        }
    }

    /**
     * Whether things stand inside one another in it further than anything honest. So is one written in a way JSON has
     * not, with other quotes or with notes in it: what reads it lets those pass, and would then see brackets where
     * this sees a text.
     */
    public static boolean isDeep(final String json) {
        int depth = 0;
        boolean quoted = false;
        char before = ',';
        for (int at = 0; at < json.length(); at++) {
            final char c = json.charAt(at);
            if (quoted) {
                if (c == '\\') {
                    at++;
                } else if (c == '"') {
                    quoted = false;
                }
                continue;
            }
            if (c == '"') {
                if (OPENS.indexOf(before) < 0) {
                    return true;
                }
                quoted = true;
            } else if (NOT_JSON.indexOf(c) >= 0) {
                return true;
            } else if (c == '[' || c == '{') {
                if (++depth > MOST) {
                    return true;
                }
            } else if (c == ']' || c == '}') {
                depth--;
            }
            before = Character.isWhitespace(c) ? before : c;
        }
        return false;
    }
}
