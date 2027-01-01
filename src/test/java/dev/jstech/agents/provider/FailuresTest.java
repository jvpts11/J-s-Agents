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

import org.junit.jupiter.api.Test;

class FailuresTest {

    @Test
    void of_tellsTheKindsApart() {
        assertEquals(Failure.Kind.KEY_REFUSED, kind(401, "authentication_error", "invalid x-api-key"));
        assertEquals(Failure.Kind.NO_CREDIT, kind(402, "billing_error", "no credit"));
        assertEquals(Failure.Kind.NO_CREDIT, kind(429, "insufficient_quota", "you exceeded your current quota"));
        assertEquals(Failure.Kind.NO_MODEL, kind(404, "not_found_error", "model: nobody"));
        assertEquals(Failure.Kind.TOO_LONG, kind(400, "invalid_request_error", "prompt is too long: 9 > 8"));
        assertEquals(Failure.Kind.REFUSED, kind(400, "invalid_request_error", "tools.0: bad schema"));
        assertEquals(Failure.Kind.TOO_MANY, kind(429, "rate_limit_error", "slow down"));
        assertEquals(Failure.Kind.OVERLOADED, kind(529, "overloaded_error", "Overloaded"));
        assertEquals(Failure.Kind.BROKEN, kind(500, "api_error", "oops"));
    }

    @Test
    void of_knowsAMissingModelByItsWords() {
        assertEquals(Failure.Kind.NO_MODEL, kind(400, "invalid_request_error", "The model `x-9` does not exist"));
        assertEquals(Failure.Kind.NO_MODEL, kind(422, "", "Invalid model name passed in model=x-9"));
        assertEquals(Failure.Kind.REFUSED, kind(400, "invalid_request_error", "max_tokens: the model takes 8192"));
    }

    @Test
    void of_readsTheSpendLimitFromItsCode() {
        assertEquals(Failure.Kind.NO_CREDIT, Failures.of(429, "{\"type\":\"error\",\"error\":{\"type\":"
                + "\"rate_limit_error\",\"message\":\"m\",\"details\":{\"error_code\":"
                + "\"enforced_spend_limit_reached\"}}}").failure().kind());
    }

    @Test
    void of_saysNothingOfAPageThatIsNoJson() {
        final Failure failure = Failures.of(502, "<html>bad gateway</html>").failure();

        assertEquals(Failure.Kind.BROKEN, failure.kind());
        assertTrue(failure.detail().isEmpty());
    }

    @Test
    void hiding_takesTheKeyOutOfTheProvidersWords() {
        final Failure failure = Failures.of(401, "{\"error\":{\"message\":\"Incorrect key: sk-12345\"}}")
                .failure();

        assertFalse(failure.hiding("sk-12345").detail().contains("sk-12345"));
        assertEquals(failure.detail(), failure.hiding("").detail());
    }

    private static Failure.Kind kind(final int status, final String type, final String words) {
        return Failures.of(status, "{\"error\":{\"type\":\"" + type + "\",\"message\":\"" + words + "\"}}").failure()
                .kind();
    }
}
