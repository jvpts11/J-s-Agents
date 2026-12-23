/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Reads server-sent events: lines of {@code event:} and {@code data:}, an empty line after each event. */
final class EventStream {

    /** Handed each event as it is whole. */
    @FunctionalInterface
    interface IEvent {

        /** @return whether to go on reading */
        boolean event(String name, String data) throws IOException;
    }

    private EventStream() {
    }

    /** Reads {@code in} to its end, or until {@code to} has had enough; {@code heard} is told of every line. */
    static void read(final InputStream in, final Runnable heard, final IEvent to) throws IOException {
        final BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String name = "";
        final StringBuilder data = new StringBuilder();
        for (String line = lines.readLine(); line != null; line = lines.readLine()) {
            heard.run();
            if (line.isEmpty()) {
                if (!data.isEmpty() && !to.event(name, data.toString())) {
                    return;
                }
                name = "";
                data.setLength(0);
            } else if (line.startsWith("event:")) {
                name = value(line);
            } else if (line.startsWith("data:")) {
                if (!data.isEmpty()) {
                    data.append('\n');
                }
                data.append(value(line));
            }
        }
        // A server that closes right after its last event may leave out the empty line.
        if (!data.isEmpty()) {
            to.event(name, data.toString());
        }
    }

    /* What stands after the colon, one space after it left out. */
    private static String value(final String line) {
        final String after = line.substring(line.indexOf(':') + 1);
        return after.startsWith(" ") ? after.substring(1) : after;
    }
}
