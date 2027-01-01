/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.jstech.agents.talk.Nesting;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Reads what a provider says when it does not answer, whose shape both forms share: an {@code error} with words. */
final class Failures {

    /* What the providers call a limit of money rather than of time. */
    private static final Set<String> CREDIT = Set.of("insufficient_quota", "billing_error",
            "enforced_spend_limit_reached", "billing_hard_limit_reached");
    /* The providers have no one code for a conversation too long, so their words are read for it. */
    private static final List<String> TOO_LONG = List.of("too long", "context length", "context window",
            "maximum context", "context size", "context limit", "maximum number of tokens", "prompt is too large");
    private static final Set<String> TOO_LONG_CODES = Set.of("context_length_exceeded", "exceed_context_size_error");
    /* A model it has none of is said to be so with one code by some, and only in words by others. */
    private static final Pattern NO_SUCH_MODEL = Pattern.compile("model.{0,80}(not found|not exist|unknown|invalid|not"
            + " supported|not available)|(no such|unknown|invalid|unsupported) model");
    private static final int REQUEST_TOO_LARGE = 413;
    private static final int OVERLOADED = 529;
    private static final int LEAST_ERROR = 400;
    private static final int MOST_ERROR = 600;

    private Failures() {
    }

    /** What an answer of that status and body says went wrong. */
    static Refusal of(final int status, final String body) {
        final Told told = told(body);
        return new Refusal(new Failure(kind(status, told), told.words()), told.param(), told.words());
    }

    /** What an error in the middle of a stream says, when there is no status to go by but perhaps its code. */
    static Refusal inStream(final String body) {
        final Told told = told(body);
        final Failure.Kind kind = switch (told.type()) {
            case "authentication_error", "permission_error" -> Failure.Kind.KEY_REFUSED;
            case "not_found_error" -> Failure.Kind.NO_MODEL;
            case "rate_limit_error" -> Failure.Kind.TOO_MANY;
            case "overloaded_error" -> Failure.Kind.OVERLOADED;
            case "timeout_error" -> Failure.Kind.TOO_SLOW;
            case "invalid_request_error" -> tooLong(told) ? Failure.Kind.TOO_LONG : noSuchModel(told)
                    ? Failure.Kind.NO_MODEL : Failure.Kind.REFUSED;
            default -> status(told) > 0 ? kind(status(told), told) : tooLong(told) ? Failure.Kind.TOO_LONG
                    : Failure.Kind.BROKEN;
        };
        return new Refusal(new Failure(told.credit() ? Failure.Kind.NO_CREDIT : kind, told.words()), told.param(),
                told.words());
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
            default -> tooLong(told) ? Failure.Kind.TOO_LONG
                    : status < 500 && noSuchModel(told) ? Failure.Kind.NO_MODEL
                    : status >= 500 ? Failure.Kind.BROKEN : Failure.Kind.REFUSED;
        };
    }

    private static boolean tooLong(final Told told) {
        final String words = told.words().toLowerCase(Locale.ROOT);
        return TOO_LONG_CODES.contains(told.code()) || TOO_LONG_CODES.contains(told.type())
                || TOO_LONG.stream().anyMatch(words::contains);
    }

    private static boolean noSuchModel(final Told told) {
        return told.param().equals("model") || told.code().equals("model_not_found")
                || NO_SUCH_MODEL.matcher(told.words().toLowerCase(Locale.ROOT)).find();
    }

    /* The status an error's own code says, or 0 when it says none. */
    private static int status(final Told told) {
        try {
            final int read = Integer.parseInt(told.code());
            return read >= LEAST_ERROR && read < MOST_ERROR ? read : 0;
        } catch (final NumberFormatException noNumber) {
            return 0;
        }
    }

    private static Told told(final String body) {
        try {
            JsonElement read = Nesting.isDeep(body) ? new JsonObject() : JsonParser.parseString(body);
            // Some put their one error in a list.
            while (read instanceof JsonArray many && !many.isEmpty()) {
                read = many.get(0);
            }
            final JsonObject whole = read instanceof JsonObject object ? object : new JsonObject();
            final JsonElement error = whole.get("error");
            if (error != null && error.isJsonPrimitive()) {
                return new Told("", "", "", error.getAsString());
            }
            final JsonObject in = error instanceof JsonObject object ? object : whole;
            final JsonObject details = in.get("details") instanceof JsonObject more ? more : new JsonObject();
            final String code = text(in, "code");
            return new Told(text(in, "type"), code.isEmpty() ? text(details, "error_code") : code,
                    text(in, "param"), words(in));
        } catch (final JsonParseException | IllegalStateException notJson) {
            // A page of a proxy in between, most often: it says nothing a player could use.
            return new Told("", "", "", "");
        }
    }

    /* Its message; or, where that is a list of what is wrong or stands under another name, all of that as it came. */
    private static String words(final JsonObject in) {
        for (final String key : List.of("message", "detail")) {
            final JsonElement found = in.get(key);
            if (found != null && !found.isJsonNull()) {
                return found.isJsonPrimitive() ? found.getAsString() : found.toString();
            }
        }
        return "";
    }

    private static String text(final JsonObject in, final String key) {
        final JsonElement found = in.get(key);
        return found != null && found.isJsonPrimitive() ? found.getAsString() : "";
    }

    private record Told(String type, String code, String param, String words) {

        boolean credit() {
            return CREDIT.contains(type) || CREDIT.contains(code);
        }
    }
}
