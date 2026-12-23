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
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.net.DoWork;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The agents left at work that a player sees from a computer: their own, and everybody's on it. */
public final class DutyShelf {

    private final ComputerLink link;
    private List<Seen> all = List.of();
    private int askedAt = -EVERY;

    private static final int EVERY = 40;

    DutyShelf(final ComputerLink link) {
        this.link = link;
    }

    /**
     * One of them, as it stood when it was last asked.
     *
     * @param computer the computer it works on, by its name
     * @param owner    who left it there
     * @param up       whether its computer is on
     * @param on       whether it is not paused
     * @param awake    whether it is at it now
     * @param last     what it said last
     * @param trouble  why it could not answer the last time, by the name of the failure; empty when it could
     * @param ago      how many minutes ago it woke, -1 for never
     */
    public record Seen(String id, String name, String computer, AgentModel model, Effort effort, int every,
                       boolean letters, String owner, String does, boolean up, boolean on, boolean awake, String last,
                       String trouble, long ago) {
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

    /** Has that one paused, resumed or woken. */
    public void order(final Seen one, final String order) {
        link.work(DoWork.Kind.DUTY, one.id(), order, null, done -> again());
    }

    /** Takes that one off its work. */
    public void retire(final Seen one) {
        link.work(DoWork.Kind.RETIRE, one.id(), "", null, done -> again());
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
                text(in, "computer"), model, Effort.of(text(in, "effort")).orElse(Effort.MEDIUM),
                in.get("every").getAsInt(), in.get("letters").getAsBoolean(), text(in, "owner"), text(in, "does"),
                in.get("up").getAsBoolean(), in.get("on").getAsBoolean(), in.get("awake").getAsBoolean(),
                text(in, "last"), text(in, "trouble"), in.get("ago").getAsLong()));
    }

    private static String text(final JsonObject in, final String key) {
        return in.get(key).getAsString();
    }
}
