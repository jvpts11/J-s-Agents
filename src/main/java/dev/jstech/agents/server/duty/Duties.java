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
import dev.jstech.core.uuid.NodeUuid;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Every deployed agent of a world, kept with it. */
public final class Duties extends SavedData {

    private final Map<UUID, DutyState> all = new LinkedHashMap<>();
    /* The same by the computer they work on, looked up every tick by each computer that has an agent's program. */
    private final Map<NodeUuid, List<DutyState>> byNode = new HashMap<>();
    /* The ones of an older world, which kept only where their computer stood. */
    private final Map<Place, List<DutyState>> byPlace = new HashMap<>();
    /* What this version cannot read, as another one kept it: it goes back into the world's file untouched. */
    private final List<CompoundTag> unread = new ArrayList<>();

    private static final String FILE = "jsagents_duties";
    private static final String LIST = "duties";
    private static final String FORM = "form";
    private static final int VERSION = 1;
    private static final Logger LOGGER = LoggerFactory.getLogger("J's Agents");

    /** A computer of a world: where it is, and in which of its levels. */
    private record Place(ResourceKey<Level> level, IHostAddress host) {
    }

    /** The ones of that server's world. */
    static Duties of(final MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Duties::new, Duties::load), FILE);
    }

    static Duties load(final CompoundTag in, final HolderLookup.Provider registries) {
        final Duties out = new Duties();
        for (final Tag each : in.getList(LIST, Tag.TAG_COMPOUND)) {
            final CompoundTag one = (CompoundTag) each;
            DutyState.load(one).ifPresentOrElse(state -> out.all.put(state.duty().id(), state),
                    () -> out.unread.add(one));
        }
        if (!out.unread.isEmpty()) {
            LOGGER.warn("{} agents at work were kept by another version of the mod and do not work with this one; they"
                    + " are kept as they are", out.unread.size());
        }
        out.sort();
        return out;
    }

    @Override
    public CompoundTag save(final CompoundTag out, final HolderLookup.Provider registries) {
        final ListTag list = new ListTag();
        all.values().forEach(each -> list.add(each.save()));
        list.addAll(unread);
        out.put(LIST, list);
        out.putInt(FORM, VERSION);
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
        if (all.isEmpty()) {
            return List.of();
        }
        final List<DutyState> its = computer.node().map(node -> byNode.getOrDefault(node, List.of()))
                .orElse(List.of());
        if (byPlace.isEmpty()) {
            return its;
        }
        final List<DutyState> older = byPlace.get(new Place(computer.level().dimension(), computer.address()));
        return older == null ? its : joined(its, older);
    }

    /** The one of that name on that computer. */
    Optional<DutyState> on(final IComputer computer, final String name) {
        return on(computer).stream().filter(each -> each.duty().name().equalsIgnoreCase(name)).findFirst();
    }

    /** Has it be where that computer is now, when it is not already. */
    void follow(final DutyState state, final IComputer computer) {
        if (state.moved(computer)) {
            sort();
            setDirty();
        }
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
        byNode.clear();
        byPlace.clear();
        all.values().forEach(each -> each.node().ifPresentOrElse(
                node -> byNode.merge(node, List.of(each), Duties::joined),
                () -> byPlace.merge(new Place(each.level(), each.host()), List.of(each), Duties::joined)));
    }

    private static List<DutyState> joined(final List<DutyState> some, final List<DutyState> others) {
        final List<DutyState> out = new ArrayList<>(some);
        out.addAll(others);
        return List.copyOf(out);
    }
}
