/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.Locale;
import java.util.Set;

/** Reads what a provider says when it does not answer, whose shape both forms share: an {@code error} with words. */
final class Failures {

    /* What the providers call a limit of money rather than of time. */
    private static final Set<String> CREDIT = Set.of("insufficient_quota", "billing_error",
            "enforced_spend_limit_reached", "billing_hard_limit_reached");
    private static final int REQUEST_TOO_LARGE = 413;
    private static final int OVERLOADED = 529;

    private Failures() {
    }

    /** What an answer of that status and body says went wrong. */
    static Failure of(final int status, final String body) {
        final Told told = told(body);
        return new Failure(kind(status, told), told.words());
    }

    /** What an error in the middle of a stream says, when there is no status to go by. */
    static Failure inStream(final String body) {
        final Told told = told(body);
        final Failure.Kind kind = switch (told.type()) {
            case "authentication_error", "permission_error" -> Failure.Kind.KEY_REFUSED;
            case "not_found_error" -> Failure.Kind.NO_MODEL;
            case "rate_limit_error" -> Failure.Kind.TOO_MANY;
            case "overloaded_error" -> Failure.Kind.OVERLOADED;
            case "timeout_error" -> Failure.Kind.TOO_SLOW;
            case "invalid_request_error" -> tooLong(told) ? Failure.Kind.TOO_LONG : Failure.Kind.REFUSED;
            default -> Failure.Kind.BROKEN;
        };
        return new Failure(told.credit() ? Failure.Kind.NO_CREDIT : kind, told.words());
    }

    private static Failure.Kind kind(final int status, final Told told) {
        if (told.credit()) {
            return Failure.Kind.NO_CREDIT;
        }
        return switch (status) {
            case 401, 403 -> Failure.Kind.KEY_REFUSED;
            case 402 -> Failure.Kind.NO_CREDIT;
            case 404, 405 -> Failure.Kind.NO_MODEL;
            case 408, 504 -> Failure.Kind.TOO_SLOW;
            case REQUEST_TOO_LARGE -> Failure.Kind.TOO_LONG;
            case 429 -> Failure.Kind.TOO_MANY;
            case 503, OVERLOADED -> Failure.Kind.OVERLOADED;
            default -> status >= 500 ? Failure.Kind.BROKEN
                    : tooLong(told) ? Failure.Kind.TOO_LONG : Failure.Kind.REFUSED;
        };
    }

    /* The providers have no one code for a conversation too long, so their words are read for it. */
    private static boolean tooLong(final Told told) {
        final String words = told.words().toLowerCase(Locale.ROOT);
        return told.code().equals("context_length_exceeded") || words.contains("too long")
                || words.contains("context length") || words.contains("context window")
                || words.contains("maximum context");
    }

    private static Told told(final String body) {
        try {
            final JsonElement read = JsonParser.parseString(body);
            final JsonObject whole = read.isJsonObject() ? read.getAsJsonObject() : new JsonObject();
            final JsonElement error = whole.get("error");
            if (error != null && error.isJsonPrimitive()) {
                return new Told("", "", error.getAsString());
            }
            final JsonObject in = error != null && error.isJsonObject() ? error.getAsJsonObject() : whole;
            final JsonObject details = in.get("details") instanceof JsonObject more ? more : new JsonObject();
            final String code = text(in, "code");
            return new Told(text(in, "type"), code.isEmpty() ? text(details, "error_code") : code,
                    text(in, "message"));
        } catch (final JsonParseException | IllegalStateException notJson) {
            // A page of a proxy in between, most often: it says nothing a player could use.
            return new Told("", "", "");
        }
    }

    private static String text(final JsonObject in, final String key) {
        final JsonElement found = in.get(key);
        return found != null && found.isJsonPrimitive() ? found.getAsString() : "";
    }

    private record Told(String type, String code, String words) {

        boolean credit() {
            return CREDIT.contains(type) || CREDIT.contains(code);
        }
    }
}
