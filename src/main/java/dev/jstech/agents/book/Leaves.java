/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.book;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlFormat;
import dev.jstech.agents.model.Effort;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Which deployed agents a player's own provider answers for: the ones they said yes to, each where they left it, on
 * the model they left it on and by the provider they had for it then, and no other. A server names an agent and has a
 * question asked with the player's key, so what it may name is written down here, out of its reach, and so is how much
 * it may ask.
 */
public final class Leaves {

    private final PrivateFile file;
    private final Map<UUID, Leave> given = new LinkedHashMap<>();
    private final Map<UUID, Deque<Long>> asked = new HashMap<>();
    private final Deque<Long> together = new ArrayDeque<>();

    /** The most questions an hour the player's provider is asked for one of them, each step of its work being one. */
    public static final int AN_HOUR = 400;
    /** The most for all of them together. */
    public static final int ALL_AN_HOUR = 1_200;
    private static final long HOUR = 3_600_000L;
    private static final String FILE = "left_at_work.toml";
    private static final String LIST = "agent";
    private static final String ID = "id";
    private static final String NAME = "name";
    private static final String PLACE = "where";
    private static final String MODEL = "model";
    private static final String EFFORT = "effort";
    private static final String WHO = "answered_by";

    /** @param home the folder the player's own things are kept in */
    public Leaves(final Path home) {
        this.file = new PrivateFile(home.resolve(FILE));
    }

    /**
     * What the player said yes to.
     *
     * @param id     the agent
     * @param name   what it is called, for the player to know it by
     * @param place  the server or the world it was left in
     * @param model  the model it runs on, by its id
     * @param effort how hard it tries at most
     * @param who    where its questions go: the address of the player's provider for that model as it was then
     */
    public record Leave(UUID id, String name, String place, String model, Effort effort, String who) {
    }

    /** Reads who was given leave before. */
    public synchronized void load() {
        given.clear();
        file.read().ifPresent(in -> {
            if (in.get(LIST) instanceof List<?> all) {
                all.stream().filter(Config.class::isInstance).map(Config.class::cast).forEach(this::read);
            }
        });
    }

    /** The player said yes to that one. Whether it was written down. */
    public synchronized boolean give(final Leave leave) {
        readAgain();
        given.put(leave.id(), leave);
        return save();
    }

    /** The player's provider answers for that one no more. */
    public synchronized void take(final UUID duty) {
        readAgain();
        if (given.remove(duty) != null) {
            save();
        }
    }

    /** Takes every one of them. */
    public synchronized void takeAll() {
        given.clear();
        save();
    }

    /** All there are, the oldest first. */
    public synchronized List<Leave> all() {
        return List.copyOf(given.values());
    }

    /** What the player said yes to for that one, where it was left; empty for one of any other place. */
    public synchronized Optional<Leave> of(final UUID duty, final String place) {
        return Optional.ofNullable(given.get(duty)).filter(leave -> leave.place().equals(place));
    }

    /** Whether the player's provider may be asked for that one again, {@code now} in milliseconds; if so, counted. */
    public synchronized boolean takes(final UUID duty, final long now) {
        final Deque<Long> times = asked.computeIfAbsent(duty, any -> new ArrayDeque<>());
        forget(times, now);
        forget(together, now);
        if (!given.containsKey(duty) || times.size() >= AN_HOUR || together.size() >= ALL_AN_HOUR) {
            return false;
        }
        times.addLast(now);
        together.addLast(now);
        return true;
    }

    private static void forget(final Deque<Long> times, final long now) {
        while (!times.isEmpty() && now - times.peekFirst() >= HOUR) {
            times.removeFirst();
        }
    }

    /* Another game of the same player's may have written it since: what it gave stands. */
    private void readAgain() {
        if (file.changed() && file.exists()) {
            load();
        }
    }

    private void read(final Config one) {
        try {
            final Leave leave = new Leave(UUID.fromString(text(one, ID)), text(one, NAME), text(one, PLACE),
                    text(one, MODEL), Effort.of(text(one, EFFORT)).orElse(Effort.LOW), text(one, WHO));
            given.put(leave.id(), leave);
        } catch (final IllegalArgumentException noId) {
            // An entry somebody wrote by hand gives leave to nobody.
        }
    }

    private boolean save() {
        final CommentedConfig out = CommentedConfig.of(LinkedHashMap::new, TomlFormat.instance());
        final List<Config> all = new ArrayList<>();
        given.values().forEach(leave -> {
            final CommentedConfig one = CommentedConfig.of(LinkedHashMap::new, TomlFormat.instance());
            one.set(ID, leave.id().toString());
            one.set(NAME, leave.name());
            one.set(PLACE, leave.place());
            one.set(MODEL, leave.model());
            one.set(EFFORT, leave.effort().id());
            one.set(WHO, leave.who());
            all.add(one);
        });
        out.set("form", 1);
        out.setComment("form", " The agents of J's Agents you left at work, which your own provider answers for while"
                + " you play. Take one out, or all, and nothing is asked for it again.");
        if (!all.isEmpty()) {
            out.set(LIST, all);
        }
        return file.write(out);
    }

    private static String text(final Config in, final String key) {
        return in.get(key) instanceof String found ? found : "";
    }
}
