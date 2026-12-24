/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.jstech.agents.duty.Hears;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.net.DoWork;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The agents left at work that a player sees from a computer: their own, and everybody's on it. */
public final class DutyShelf {

    private final ComputerLink link;
    private List<Seen> all = List.of();
    private String said = "";
    private int askedAt = -EVERY;

    private static final int EVERY = 40;

    DutyShelf(final ComputerLink link) {
        this.link = link;
    }

    /**
     * One of them, as it stood when it was last asked.
     *
     * @param id        what it goes by in an order; its own id for the player's, a name for this list for another's
     * @param computer  the computer it works on, by its name
     * @param host      the same computer by its name on the networks, which is no other's
     * @param owner     who left it there
     * @param mine      whether that is this player
     * @param here      whether it works on the computer the player is at
     * @param up        whether its computer is on
     * @param on        whether it is not paused
     * @param held      whether somebody at its computer paused it, so that it goes on only from there
     * @param awake     whether it is at it now
     * @param last      what it said last
     * @param trouble   why it could not answer the last time, by the name of the failure; empty when it could
     * @param ago       how many minutes ago it woke, -1 for never
     * @param questions how many times a provider was asked for it
     * @param tokens    how many tokens that took, as far as they said
     */
    public record Seen(String id, String name, String computer, String host, AgentModel model, Effort effort, int every,
                       Hears hears, String owner, boolean mine, boolean here, String does, boolean up, boolean on,
                       boolean held, boolean awake, String last, String trouble, long ago, long questions,
                       long tokens) {
    }

    /** Asks for them again, now and then, for as long as something calls this. */
    public void watch() {
        if (Links.now() - askedAt >= EVERY) {
            askedAt = Links.now();
            link.work(DoWork.Kind.DUTIES, "", "", null, done -> {
                if (done.ok()) {
                    all = read(done.text());
                }
            });
        }
    }

    public List<Seen> all() {
        return all;
    }

    /** What the computer said of the last order it would not take; empty when it took it. */
    public String said() {
        return said;
    }

    /** Has that one paused, resumed or woken. */
    public void order(final Seen one, final String order) {
        link.work(DoWork.Kind.DUTY, one.id(), order, null, done -> {
            said = done.ok() ? "" : done.text();
            again();
        });
    }

    /** Takes that one off its work, and the player's leave for it with it, whatever its server says of that. */
    public void retire(final Seen one) {
        if (one.mine()) {
            withdraw(one.id());
        }
        link.work(DoWork.Kind.RETIRE, one.id(), "", null, done -> {
            said = done.ok() ? "" : done.text();
            again();
        });
    }

    /** The player's provider answers for the one of that id no more. */
    static void withdraw(final String id) {
        try {
            Links.leaves().take(UUID.fromString(id));
        } catch (final IllegalArgumentException noId) {
            // Nothing was given to what has no id.
        }
    }

    private void again() {
        askedAt = Links.now() - EVERY;
    }

    private static List<Seen> read(final String text) {
        final List<Seen> out = new ArrayList<>();
        try {
            final JsonArray in = JsonParser.parseString(text).getAsJsonArray();
            for (final JsonElement each : in) {
                one(each.getAsJsonObject()).ifPresent(out::add);
            }
        } catch (final JsonParseException | IllegalStateException | UnsupportedOperationException
                       | NullPointerException garbled) {
            return List.of();
        }
        return List.copyOf(out);
    }

    private static Optional<Seen> one(final JsonObject in) {
        return AgentModels.of(text(in, "model")).map(model -> new Seen(text(in, "id"), text(in, "name"),
                text(in, "computer"), text(in, "host"), model, Effort.of(text(in, "effort")).orElse(Effort.MEDIUM),
                in.get("every").getAsInt(), Hears.of(text(in, "hears")).orElse(Hears.NOBODY), text(in, "owner"),
                flag(in, "mine"), flag(in, "here"), text(in, "does"), flag(in, "up"), flag(in, "on"),
                flag(in, "held"), flag(in, "awake"), text(in, "last"), text(in, "trouble"), in.get("ago").getAsLong(),
                in.get("questions").getAsLong(), in.get("tokens").getAsLong()));
    }

    private static String text(final JsonObject in, final String key) {
        return in.get(key).getAsString();
    }

    private static boolean flag(final JsonObject in, final String key) {
        return in.get(key).getAsBoolean();
    }
}
