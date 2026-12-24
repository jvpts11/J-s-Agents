/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.fake;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * What both forms of question ask of a conversation: each action named once and by a name they take, asked for with an
 * object, and answered in the very next message; and nothing empty said.
 */
final class Rules {

    private static final Pattern NAME = Pattern.compile("[a-zA-Z0-9_-]{1,64}");

    private Rules() {
    }

    /** The rule the question breaks, in the words of a refusal; empty when it breaks none. */
    static String broken(final JsonObject question) {
        final Set<String> named = new HashSet<>();
        final List<String> open = new ArrayList<>();
        for (final JsonElement each : question.getAsJsonArray("messages")) {
            final JsonObject message = each.getAsJsonObject();
            final String role = message.get("role").getAsString();
            final List<String> answered = answered(message, role);
            if (!open.isEmpty() && answered.isEmpty()) {
                return "messages: actions with no answer right after them: " + open;
            }
            for (final String id : answered) {
                if (!open.remove(id)) {
                    return "messages: an answer to no action right before it: " + id;
                }
            }
            final String wrong = asks(message, named, open);
            if (!wrong.isEmpty()) {
                return wrong;
            }
            if (answered.isEmpty() && open.isEmpty() && empty(message)) {
                return "messages: content of a message of the " + role + " is empty";
            }
        }
        return open.isEmpty() ? "" : "messages: actions with no answer: " + open;
    }

    /* What a message answers: a tool's own message in the one form, and blocks of the player's in the other. */
    private static List<String> answered(final JsonObject message, final String role) {
        final List<String> out = new ArrayList<>();
        if (role.equals("tool")) {
            out.add(message.get("tool_call_id").getAsString());
        } else if (message.get("content") instanceof JsonArray parts) {
            for (final JsonElement part : parts) {
                if (part.getAsJsonObject().get("type").getAsString().equals("tool_result")) {
                    out.add(part.getAsJsonObject().get("tool_use_id").getAsString());
                }
            }
        }
        return out;
    }

    private static String asks(final JsonObject message, final Set<String> named, final List<String> open) {
        if (message.get("content") instanceof JsonArray parts) {
            for (final JsonElement part : parts) {
                final JsonObject one = part.getAsJsonObject();
                if (one.get("type").getAsString().equals("tool_use")) {
                    if (!(one.get("input") instanceof JsonObject)) {
                        return "tool_use.input: not an object";
                    }
                    final String wrong = asked(one.get("id").getAsString(), one.get("name").getAsString(), named, open);
                    if (!wrong.isEmpty()) {
                        return wrong;
                    }
                }
            }
        }
        if (message.get("tool_calls") instanceof JsonArray calls) {
            for (final JsonElement call : calls) {
                final JsonObject function = call.getAsJsonObject().getAsJsonObject("function");
                try {
                    if (!(JsonParser.parseString(function.get("arguments").getAsString()) instanceof JsonObject)) {
                        return "function.arguments: not an object";
                    }
                } catch (final JsonParseException garbled) {
                    return "function.arguments: not JSON";
                }
                final String wrong = asked(call.getAsJsonObject().get("id").getAsString(),
                        function.get("name").getAsString(), named, open);
                if (!wrong.isEmpty()) {
                    return wrong;
                }
            }
        }
        return "";
    }

    private static String asked(final String id, final String name, final Set<String> named, final List<String> open) {
        if (!NAME.matcher(id).matches() || !NAME.matcher(name).matches()) {
            return "tools: '" + name + "' with the id '" + id + "' does not match " + NAME;
        }
        if (!named.add(id)) {
            return "tools: ids must be unique: " + id;
        }
        open.add(id);
        return "";
    }

    private static boolean empty(final JsonObject message) {
        final JsonElement content = message.get("content");
        if (content == null || content.isJsonNull()) {
            return true;
        }
        if (content.isJsonPrimitive()) {
            return content.getAsString().isBlank();
        }
        for (final JsonElement part : content.getAsJsonArray()) {
            final JsonObject one = part.getAsJsonObject();
            if (!one.get("type").getAsString().equals("text") && !one.get("type").getAsString().equals("thinking")
                    || one.has("text") && !one.get("text").getAsString().isBlank()) {
                return false;
            }
        }
        return true;
    }
}
