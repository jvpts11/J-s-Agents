/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.book;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Which deployed agents a player's own provider answers for: the ones they said yes to on this machine, and no other. A
 * server names an agent and has a question asked with the player's key, so what it may name is written down here, out
 * of its reach, and so is how much it may ask.
 */
public final class Leaves {

    private final Path file;
    private final Set<UUID> given = new LinkedHashSet<>();
    private final Map<UUID, Deque<Long>> asked = new HashMap<>();

    /** The most questions an hour the player's provider is asked for one of them, each step of its work being one. */
    public static final int AN_HOUR = 400;
    private static final long HOUR = 3_600_000L;
    private static final String FILE = "jsagents-deployed.txt";
    private static final Logger LOGGER = LoggerFactory.getLogger("J's Agents");

    public Leaves(final Path folder) {
        this.file = folder.resolve(FILE);
    }

    /** Reads who was given leave before. */
    public synchronized void load() {
        given.clear();
        if (Files.notExists(file)) {
            return;
        }
        try {
            for (final String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                read(line.strip());
            }
        } catch (final IOException unread) {
            LOGGER.error("could not read {}: {}", FILE, unread.getClass().getSimpleName());
        }
    }

    /** The player said yes to that one. */
    public synchronized void give(final UUID duty) {
        if (!given.add(duty)) {
            return;
        }
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, duty + System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (final IOException unwritten) {
            LOGGER.error("could not write {}: {}", FILE, unwritten.getClass().getSimpleName());
        }
    }

    /** Whether the player's provider may be asked for that one again, {@code now} in milliseconds; if so, counted. */
    public synchronized boolean takes(final UUID duty, final long now) {
        if (!given.contains(duty)) {
            return false;
        }
        final Deque<Long> times = asked.computeIfAbsent(duty, any -> new ArrayDeque<>());
        while (!times.isEmpty() && now - times.peekFirst() >= HOUR) {
            times.removeFirst();
        }
        if (times.size() >= AN_HOUR) {
            return false;
        }
        times.addLast(now);
        return true;
    }

    private void read(final String line) {
        try {
            given.add(UUID.fromString(line));
        } catch (final IllegalArgumentException noId) {
            // A line somebody wrote by hand gives leave to nobody.
        }
    }
}
