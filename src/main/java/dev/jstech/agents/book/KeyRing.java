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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A player's keys, and who they were told their words go to. Both are kept in the player's own folder and not in the
 * game's: a modpack is made of the game's folder, and whoever exports one, puts one on the internet or sends one for
 * help would hand their keys to everybody who has it, and their yes with them.
 *
 * <p>Each key is kept for the address it was typed for, and is given for no other: settings that came with a pack, or
 * an address half typed, get none.
 */
public final class KeyRing {

    private final PrivateFile file;
    private final Map<Slot, String> keys = new LinkedHashMap<>();
    private final Set<String> told = new LinkedHashSet<>();

    /** The file's name, in the player's own folder. */
    public static final String FILE = "keys.toml";
    private static final String KEYS = "key";
    private static final String TOLD = "told";
    private static final String ORIGIN = "for";
    private static final String SLOT = "of";
    private static final String KEY = "is";

    /** What a key is for: an address without its path, and the model or the agent it answers for. */
    private record Slot(String origin, String of) {
    }

    /** @param home the folder the player's keys are kept in */
    public KeyRing(final Path home) {
        this.file = new PrivateFile(home.resolve(FILE));
    }

    /** Reads it; there is none until a player types a key. */
    public synchronized void load() {
        keys.clear();
        told.clear();
        file.read().ifPresent(in -> {
            if (in.get(KEYS) instanceof List<?> all) {
                all.stream().filter(Config.class::isInstance).map(Config.class::cast).forEach(one -> {
                    if (one.get(ORIGIN) instanceof String origin && one.get(SLOT) instanceof String of
                            && one.get(KEY) instanceof String key) {
                        keys.put(new Slot(origin, of), key);
                    }
                });
            }
            if (in.get(TOLD) instanceof List<?> all) {
                all.stream().filter(String.class::isInstance).map(String.class::cast).forEach(told::add);
            }
        });
    }

    /** The key typed for that address and that model or agent; empty when there is none. */
    public synchronized String key(final String origin, final String of) {
        return keys.getOrDefault(new Slot(origin, of), "");
    }

    /** Keeps that key, or lets the one there go when it is empty. Whether that was written down. */
    public synchronized boolean key(final String origin, final String of, final String key) {
        readAgain();
        final String before = key.isEmpty() ? keys.remove(new Slot(origin, of)) : keys.put(new Slot(origin, of), key);
        return key.equals(before == null ? "" : before) || save();
    }

    /** Whether the player was told that their words go to {@code who}, and said yes to it. */
    public synchronized boolean told(final String who) {
        return told.contains(who);
    }

    /** They were told, and said yes. Whether that was written down. */
    public synchronized boolean tell(final String who) {
        readAgain();
        return !told.add(who) || save();
    }

    /** Whether what is there does not read, so the player sees no key of theirs. */
    public synchronized boolean spoiled() {
        return file.spoiled();
    }

    /* Another game of the same player's may have written it since: what it keeps stays. */
    private void readAgain() {
        if (file.changed() && file.exists()) {
            load();
        }
    }

    private boolean save() {
        final CommentedConfig out = CommentedConfig.of(LinkedHashMap::new, TomlFormat.instance());
        out.set(TOLD, new ArrayList<>(told));
        out.setComment(TOLD, " Your keys for J's Agents, for every game of yours on this machine. Give this file to"
                + " nobody.\n\n Who you were told your words go to, and said yes to.");
        final List<Config> all = new ArrayList<>();
        keys.forEach((slot, key) -> {
            final CommentedConfig one = CommentedConfig.of(LinkedHashMap::new, TomlFormat.instance());
            one.set(ORIGIN, slot.origin());
            one.set(SLOT, slot.of());
            one.set(KEY, key);
            all.add(one);
        });
        if (!all.isEmpty()) {
            out.set(KEYS, all);
        }
        return file.write(out);
    }
}
