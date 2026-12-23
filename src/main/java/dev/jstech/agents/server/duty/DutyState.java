/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.agents.duty.Duty;
import dev.jstech.computers.host.IHostAddress;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** One deployed agent as the world keeps it: what it is there for, whose it is, where, and how it is getting on. */
public final class DutyState {

    private final Duty duty;
    private final UUID owner;
    private final String ownerName;
    private final IHostAddress host;
    private final ResourceKey<Level> level;
    private boolean on = true;
    private long next;
    private long woke = -1L;
    private String last = "";
    private String trouble = "";
    private int failures;
    /* When it woke within the hour, in milliseconds; a server that starts again counts afresh. */
    private final Deque<Long> wakes = new ArrayDeque<>();

    private static final long HOUR = 3_600_000L;

    DutyState(final Duty duty, final UUID owner, final String ownerName, final IHostAddress host,
              final ResourceKey<Level> level, final long next) {
        this.duty = duty;
        this.owner = owner;
        this.ownerName = ownerName;
        this.host = host;
        this.level = level;
        this.next = next;
    }

    public Duty duty() {
        return duty;
    }

    /** The player who deployed it, whose provider answers for it. */
    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    public IHostAddress host() {
        return host;
    }

    public ResourceKey<Level> level() {
        return level;
    }

    /** Whether it wakes at all, rather than being paused. */
    public boolean on() {
        return on;
    }

    /** When it woke last, in the world's ticks; -1 for never yet. */
    public long woke() {
        return woke;
    }

    /** What it said last. */
    public String last() {
        return last;
    }

    /** Why it could not answer the last time, by the name of the failure; empty when it could. */
    public String trouble() {
        return trouble;
    }

    int failures() {
        return failures;
    }

    long next() {
        return next;
    }

    void on(final boolean fresh, final long now) {
        on = fresh;
        failures = 0;
        next = Math.min(next, now);
    }

    void next(final long at) {
        next = at;
    }

    /** Whether it may wake once more within the hour, {@code now} in milliseconds; when so, it is counted. */
    boolean wakes(final int anHour, final long now) {
        while (!wakes.isEmpty() && now - wakes.peekFirst() >= HOUR) {
            wakes.removeFirst();
        }
        if (wakes.size() >= anHour) {
            return false;
        }
        wakes.addLast(now);
        return true;
    }

    void began(final long now) {
        woke = now;
    }

    void ended(final String words, final String why) {
        last = words;
        trouble = why;
        failures = why.isEmpty() ? 0 : failures + 1;
    }

    CompoundTag save() {
        final CompoundTag out = new CompoundTag();
        out.putString("duty", duty.json().toString());
        out.putUUID("owner", owner);
        out.putString("owner_name", ownerName);
        out.putString("host", host.asText());
        out.putString("level", level.location().toString());
        out.putBoolean("on", on);
        out.putLong("next", next);
        out.putLong("woke", woke);
        out.putString("last", last);
        out.putString("trouble", trouble);
        return out;
    }

    static Optional<DutyState> load(final CompoundTag in) {
        final Optional<Duty> duty = Duty.read(in.getString("duty")).filter(each -> each.wrong().isEmpty());
        final Optional<IHostAddress> host = IHostAddress.parse(in.getString("host"));
        final ResourceLocation level = ResourceLocation.tryParse(in.getString("level"));
        if (duty.isEmpty() || host.isEmpty() || level == null || !in.hasUUID("owner")) {
            return Optional.empty();
        }
        final DutyState out = new DutyState(duty.get(), in.getUUID("owner"), in.getString("owner_name"), host.get(),
                ResourceKey.create(Registries.DIMENSION, level), in.getLong("next"));
        out.on = in.getBoolean("on");
        out.woke = in.getLong("woke");
        out.last = in.getString("last");
        out.trouble = in.getString("trouble");
        return Optional.of(out);
    }
}
