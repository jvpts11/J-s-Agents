/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.run.IHands;
import dev.jstech.agents.talk.Nesting;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.web.IWebReply;
import dev.jstech.computers.api.web.WebAnswer;
import dev.jstech.core.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Writes to deployed agents and waits for what they answer. A letter to another computer is a request to its site, so
 * it finds its way by the names of the networks and is stopped by what stops any request: a firewall, a line that is
 * down, a network that lets nobody call. The answer is asked for again and again, as nothing may be let back in.
 */
final class Mail {

    private final List<Sent> sent = new ArrayList<>();

    /** The port the agents of a computer are written to at. */
    static final int PORT = 7_070;
    static final String LETTERS = "/letters/";
    static final String ANSWERS = "/answers/";
    /** Six minutes, in ticks: an agent at work asks its model many times over. */
    static final int LONGEST = 7_200;
    /* A computer's name and nothing more: no port, no path and no question, or a letter would reach any site at all. */
    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9](?:[A-Za-z0-9.-]{0,253}[A-Za-z0-9])?");
    private static final List<String> JSON = List.of("Content-Type: application/json");
    private static final int EVERY = 20;
    private static final int TAKEN = 202;
    private static final int OK = 200;
    private static final String NOBODY = "No agent answers there.";

    /** A letter on its way, or whose answer is waited for. */
    private static final class Sent {

        private final Supplier<Optional<IComputer>> from;
        private final Consumer<IHands.Outcome> then;
        private final String host;
        private String id = "";
        private int waited;
        private boolean asking;
        private boolean over;

        Sent(final Supplier<Optional<IComputer>> from, final String host, final Consumer<IHands.Outcome> then) {
            this.from = from;
            this.host = host;
            this.then = then;
        }

        void over(final boolean ok, final String words) {
            if (!over) {
                over = true;
                then.accept(IHands.Outcome.of(ok, words));
            }
        }

        /* With the words of whatever answers at that port, which may be anything. */
        void told(final boolean ok, final String words) {
            if (!over) {
                over = true;
                then.accept(IHands.Outcome.of(ok, words).ofAStranger());
            }
        }
    }

    /**
     * Sends {@code letter} to the agent {@code name} of the computer {@code host}, for {@code then} to be told what it
     * answered, once; as a stranger's words, since the server knows of nothing but its own whose they are.
     *
     * @param from the computer it is sent from, looked up each time: it may be gone before the answer comes
     */
    void send(final Supplier<Optional<IComputer>> from, final String name, final String host, final Letter letter,
              final Consumer<IHands.Outcome> then) {
        final Sent one = new Sent(from, host, then);
        final Optional<IComputer> computer = from.get();
        if (computer.isEmpty()) {
            one.over(false, "This computer is off.");
            return;
        }
        if (!Duty.NAME.matcher(name).matches() || !HOST.matcher(host).matches()) {
            one.over(false, "That is no address of an agent. list_agents gives them.");
            return;
        }
        sent.add(one);
        one.asking = true;
        computer.get().ask("POST", url(host) + LETTERS + name, JSON, letter.json(), hearing(one, answer -> {
            if (answer.status() == TAKEN) {
                one.id = said(answer, "id");
            } else {
                one.told(false, said(answer, "error"));
            }
        }));
    }

    void tick() {
        // One that is over may have been the last thing its sender waited for, which then sends another.
        for (final Sent each : List.copyOf(sent)) {
            if (++each.waited > LONGEST) {
                each.over(false, "It has not answered in six minutes.");
            } else if (!each.over && !each.asking && each.waited % EVERY == 0) {
                look(each);
            }
        }
        sent.removeIf(each -> each.over);
    }

    void close() {
        sent.clear();
    }

    private static void look(final Sent one) {
        final Optional<IComputer> computer = one.from.get();
        if (computer.isEmpty()) {
            one.over(false, "This computer went off.");
            return;
        }
        one.asking = true;
        computer.get().ask("GET", url(one.host) + ANSWERS + one.id, List.of(), "", hearing(one, answer -> {
            if (answer.status() == OK) {
                one.told(true, said(answer, "text"));
            } else if (answer.status() != TAKEN) {
                one.told(false, said(answer, "error"));
            }
        }));
    }

    private static IWebReply hearing(final Sent one, final Consumer<WebAnswer> then) {
        return new IWebReply() {
            @Override
            public void answered(final WebAnswer answer) {
                one.asking = false;
                then.accept(answer);
            }

            @Override
            public void refused(final Text why) {
                one.over(false, "It cannot be reached: " + why.english());
            }
        };
    }

    private static String url(final String host) {
        return "http://" + host + ":" + PORT;
    }

    /* What a site says under that key; anything may answer at a port, so what is no answer of an agent's says so. */
    private static String said(final WebAnswer answer, final String key) {
        final String text = Nesting.object(answer.body()).map(in -> text(in, key)).orElse("");
        return text.isEmpty() ? NOBODY : text.substring(0, Math.min(text.length(), Letter.MOST_WORDS));
    }

    /** The text under that key, or empty when there is none. */
    static String text(final JsonObject in, final String key) {
        return in.get(key) instanceof JsonPrimitive found ? found.getAsString() : "";
    }

    /** The id in the last part of a path, or empty when it is none. */
    static Optional<UUID> id(final String path) {
        try {
            return Optional.of(UUID.fromString(path.substring(path.lastIndexOf('/') + 1)));
        } catch (final IllegalArgumentException none) {
            return Optional.empty();
        }
    }
}
