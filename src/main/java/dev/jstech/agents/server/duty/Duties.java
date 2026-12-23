/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.host.IHostAddress;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** Every deployed agent of a world, kept with it. */
public final class Duties extends SavedData {

    private final Map<UUID, DutyState> all = new LinkedHashMap<>();
    /* The same by the computer they work on, looked up every tick by each computer that has an agent's program. */
    private final Map<Place, List<DutyState>> byPlace = new LinkedHashMap<>();

    private static final String FILE = "jsagents_duties";
    private static final String LIST = "duties";

    /** A computer of a world: where it is, and in which of its levels. */
    private record Place(ResourceKey<Level> level, IHostAddress host) {
    }

    /** The ones of that server's world. */
    static Duties of(final MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Duties::new, Duties::load), FILE);
    }

    private static Duties load(final CompoundTag in, final HolderLookup.Provider registries) {
        final Duties out = new Duties();
        for (final Tag each : in.getList(LIST, Tag.TAG_COMPOUND)) {
            DutyState.load((CompoundTag) each).ifPresent(state -> out.all.put(state.duty().id(), state));
        }
        out.sort();
        return out;
    }

    @Override
    public CompoundTag save(final CompoundTag out, final HolderLookup.Provider registries) {
        final ListTag list = new ListTag();
        all.values().forEach(each -> list.add(each.save()));
        out.put(LIST, list);
        return out;
    }

    Collection<DutyState> all() {
        return List.copyOf(all.values());
    }

    Optional<DutyState> get(final UUID id) {
        return Optional.ofNullable(all.get(id));
    }

    /** The ones that work on that computer. */
    List<DutyState> on(final IComputer computer) {
        return byPlace.isEmpty() ? List.of()
                : byPlace.getOrDefault(new Place(computer.level().dimension(), computer.address()), List.of());
    }

    /** The one of that name on that computer. */
    Optional<DutyState> on(final IComputer computer, final String name) {
        return on(computer).stream().filter(each -> each.duty().name().equalsIgnoreCase(name)).findFirst();
    }

    void add(final DutyState state) {
        all.put(state.duty().id(), state);
        sort();
        setDirty();
    }

    void remove(final DutyState state) {
        all.remove(state.duty().id());
        sort();
        setDirty();
    }

    private void sort() {
        byPlace.clear();
        all.values().forEach(each -> byPlace.merge(new Place(each.level(), each.host()), List.of(each), (old, one) -> {
            final List<DutyState> more = new ArrayList<>(old);
            more.addAll(one);
            return List.copyOf(more);
        }));
    }
}
