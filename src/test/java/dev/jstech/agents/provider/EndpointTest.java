/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class EndpointTest {

    @Test
    void address_putsTheVersionInOnlyWhereThereIsNone() {
        assertEquals("https://api.example.com/v1/messages", anthropic("https://api.example.com"));
        assertEquals("https://api.example.com/v1/messages", anthropic("https://api.example.com/v1/"));
        assertEquals("https://api.example.com/anthropic/v1/messages", anthropic("https://api.example.com/anthropic"));
        assertEquals("https://api.example.com/v1/chat/completions", openAi("https://api.example.com"));
        assertEquals("http://localhost:11434/v1/chat/completions", openAi("http://localhost:11434/v1"));
        assertEquals("https://example.com/v1beta/openai/chat/completions",
                openAi("https://example.com/v1beta/openai/"));
    }

    @Test
    void problem_isSaidOfWhatIsNoWebAddress() {
        assertEquals(Optional.empty(), Endpoint.problem("https://api.example.com/v1"));
        assertEquals(Optional.of(Endpoint.Problem.NOT_AN_ADDRESS), Endpoint.problem("api.example.com"));
        assertEquals(Optional.of(Endpoint.Problem.NOT_AN_ADDRESS), Endpoint.problem("https://a b"));
        assertEquals(Optional.of(Endpoint.Problem.NOT_AN_ADDRESS), Endpoint.problem("https://me:key@example.com"));
        assertEquals(Optional.of(Endpoint.Problem.NOT_WEB), Endpoint.problem("file://host/etc/passwd"));
    }

    @Test
    void inTheClear_isAnAddressThatLeavesTheHouseUnencrypted() {
        assertTrue(Endpoint.inTheClear("http://api.example.com"));
        assertTrue(Endpoint.inTheClear("http://8.8.8.8/v1"));
        assertFalse(Endpoint.inTheClear("https://api.example.com"));
        assertFalse(Endpoint.inTheClear("http://localhost:1234"));
        assertFalse(Endpoint.inTheClear("http://192.168.1.20:8080"));
        assertFalse(Endpoint.inTheClear("http://[::1]:8080"));
    }

    private static String anthropic(final String url) {
        return new AnthropicWire().address(url).toString();
    }

    private static String openAi(final String url) {
        return new OpenAiWire().address(url).toString();
    }
}
