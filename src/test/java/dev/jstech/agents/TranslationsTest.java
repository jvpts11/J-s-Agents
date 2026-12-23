/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class TranslationsTest {

    private static final Path ENGLISH = Path.of("src", "generated", "resources", "assets", "jsagents", "lang",
            "en_us.json");
    private static final Path PORTUGUESE = Path.of("src", "main", "resources", "assets", "jsagents", "lang",
            "pt_br.json");
    private static final Pattern FILLED = Pattern.compile("%(\\d\\$)?s|%%");

    @Test
    void portuguese_saysEverythingTheGameSays() throws IOException {
        assertEquals(read(ENGLISH).keySet(), read(PORTUGUESE).keySet());
    }

    @Test
    void portuguese_isFilledInWithTheSameThings() throws IOException {
        final JsonObject english = read(ENGLISH);
        final JsonObject portuguese = read(PORTUGUESE);
        for (final String key : english.keySet()) {
            assertEquals(filled(english.get(key).getAsString()), filled(portuguese.get(key).getAsString()), key);
        }
    }

    private static List<String> filled(final String text) {
        return FILLED.matcher(text).results().map(MatchResult::group).sorted().toList();
    }

    private static JsonObject read(final Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }
}
