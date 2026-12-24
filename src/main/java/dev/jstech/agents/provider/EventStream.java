/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/** Reads server-sent events: lines of {@code event:} and {@code data:}, an empty line after each event. */
final class EventStream {

    private final Reader in;
    private final Runnable heard;
    private final char[] some = new char[BLOCK];
    private int from;
    private int to;
    private boolean ended;

    private static final int BLOCK = 8_192;
    /* A whole answer in one event is well under this; past it there is no telling where a line ends. */
    private static final int MOST_LINE = 8 * 1_024 * 1_024;
    private static final int MOST_OTHER = 65_536;

    /** Handed each event as it is whole. */
    @FunctionalInterface
    interface IEvent {

        /** @return whether to go on reading */
        boolean event(String name, String data) throws IOException;
    }

    private EventStream(final InputStream in, final Runnable heard) {
        this.in = new InputStreamReader(in, StandardCharsets.UTF_8);
        this.heard = heard;
    }

    /**
     * Reads {@code in} to its end, or until {@code to} has had enough; {@code heard} is told whenever something comes.
     *
     * @return what was there instead when there was no event in it at all, or empty
     */
    static String read(final InputStream in, final Runnable heard, final IEvent to) throws IOException {
        return new EventStream(in, heard).read(to);
    }

    private String read(final IEvent to) throws IOException {
        String name = "";
        boolean any = false;
        final StringBuilder data = new StringBuilder();
        final StringBuilder other = new StringBuilder();
        for (String line = line(); line != null; line = line()) {
            if (line.isEmpty()) {
                if (!data.isEmpty() && !to.event(name, data.toString())) {
                    return "";
                }
                name = "";
                data.setLength(0);
            } else if (line.startsWith("event:")) {
                name = value(line);
            } else if (line.startsWith("data:")) {
                any = true;
                if (!data.isEmpty()) {
                    data.append('\n');
                }
                data.append(value(line));
                if (data.length() > MOST_LINE) {
                    throw new IOException("an event with no end");
                }
            } else if (!any && other.length() < MOST_OTHER) {
                other.append(line, 0, Math.min(line.length(), MOST_OTHER)).append('\n');
            }
        }
        // A server that closes right after its last event may leave out the empty line.
        if (!data.isEmpty()) {
            to.event(name, data.toString());
        }
        return any ? "" : other.toString();
    }

    /* The next line without its end, or null when there is none. */
    private String line() throws IOException {
        final StringBuilder out = new StringBuilder();
        while (true) {
            if (from == to) {
                if (ended || (to = in.read(some)) < 0) {
                    ended = true;
                    from = to = 0;
                    return out.isEmpty() ? null : out.toString();
                }
                from = 0;
                heard.run();
            }
            final int start = from;
            while (from < to && some[from] != '\n') {
                from++;
            }
            out.append(some, start, from - start);
            if (out.length() > MOST_LINE) {
                throw new IOException("a line with no end");
            }
            if (from < to) {
                from++;
                final int last = out.length() - 1;
                if (last >= 0 && out.charAt(last) == '\r') {
                    out.setLength(last);
                }
                return out.toString();
            }
        }
    }

    /* What stands after the colon, one space after it left out. */
    private static String value(final String line) {
        final String after = line.substring(line.indexOf(':') + 1);
        return after.startsWith(" ") ? after.substring(1) : after;
    }
}
