/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.host.IHostAddress;
import dev.jstech.core.uuid.NodeUuid;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** One deployed agent as the world keeps it: what it is there for, whose it is, where, and how it is getting on. */
public final class DutyState {

    private Duty duty;
    private final UUID owner;
    private final String ownerName;
    private final boolean remote;
    private IHostAddress host;
    private ResourceKey<Level> level;
    /* Which computer it is, wherever it is put; null only for one of an older world, until that computer ticks. */
    @Nullable
    private NodeUuid node;
    private Rest rest = Rest.NONE;
    private long next;
    private long woke = -1L;
    private boolean midway;
    private String last = "";
    private String trouble = "";
    private String notes = "";
    private int failures;
    private long questions;
    private long tokens;
    /* When it woke within the hour, in milliseconds; a server that starts again counts afresh. */
    private final Deque<Long> clockWakes = new ArrayDeque<>();
    private final Deque<Long> letterWakes = new ArrayDeque<>();
    private final Map<UUID, Deque<Long>> letters = new HashMap<>();
    private long clockWoke = Long.MIN_VALUE;
    /* Whether its player told it to wake now, which no rest stands in the way of. */
    private boolean called;

    private static final long HOUR = 3_600_000L;
    private static final int MINUTES = 60;
    /* The most letters an hour from any one player's agents but its own player's; all those nobody vouches for count as one. */
    private static final int MOST_LETTERS = 6;
    private static final UUID NOBODY = new UUID(0L, 0L);
    private static final int MOST_KEPT = 4_000;

    /** Why it does not wake, when it does not. */
    public enum Rest {
        NONE,
        /** Its player paused it, or it paused itself after troubles. */
        PAUSED,
        /** Somebody at the computer it works on paused it: only somebody there has it go on. */
        HELD
    }

    /** @param remote whether it was left there from another computer, whose say it needs to stay */
    DutyState(final Duty duty, final UUID owner, final String ownerName, final IComputer computer,
              final boolean remote, final long next) {
        this(duty, owner, ownerName, computer.address(), computer.level().dimension(), remote, next);
        this.node = computer.node().orElse(null);
    }

    private DutyState(final Duty duty, final UUID owner, final String ownerName, final IHostAddress host,
                      final ResourceKey<Level> level, final boolean remote, final long next) {
        this.duty = duty;
        this.owner = owner;
        this.ownerName = ownerName;
        this.host = host;
        this.level = level;
        this.remote = remote;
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

    /** Which computer it works on; empty for one of an older world whose computer was not seen since. */
    public Optional<NodeUuid> node() {
        return Optional.ofNullable(node);
    }

    boolean remote() {
        return remote;
    }

    /** Whether it wakes at all, rather than being paused. */
    public boolean on() {
        return rest == Rest.NONE;
    }

    Rest rest() {
        return rest;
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

    /** How many times a provider was asked for it since it was deployed. */
    public long questions() {
        return questions;
    }

    /** How many tokens that took, as far as its providers said. */
    public long tokens() {
        return tokens;
    }

    /** What its notes were as it left them, for telling whether somebody else wrote in them since. */
    String notes() {
        return notes;
    }

    void notes(final String kept) {
        notes = kept;
    }

    int failures() {
        return failures;
    }

    long next() {
        return next;
    }

    /** Whether it woke by the clock and has not come to its end. */
    boolean midway() {
        return midway;
    }

    void took(final long spent) {
        questions++;
        tokens += Math.max(0L, spent);
    }

    /** It is on that computer now: put elsewhere, carried to another world, or called something else. */
    boolean moved(final IComputer computer) {
        final String called = computer.hostname().orElse(duty.computer());
        if (computer.node().map(each -> each.equals(node)).orElse(node == null) && computer.address().equals(host)
                && computer.level().dimension().equals(level) && called.equals(duty.computer())) {
            return false;
        }
        node = computer.node().orElse(null);
        host = computer.address();
        level = computer.level().dimension();
        duty = duty.at(called);
        return true;
    }

    void rest(final Rest how) {
        rest = how;
        midway = false;
    }

    /** It goes on, waking at {@code at}. */
    void resume(final long at) {
        rest = Rest.NONE;
        failures = 0;
        next = at;
        called = at != Long.MAX_VALUE;
    }

    void next(final long at) {
        next = at;
    }

    /** Has it wake at once, as its player says. */
    void call(final long now) {
        called = true;
        next = now;
    }

    /**
     * Whether it may wake once more within the hour, for the clock or for a letter; when so, it is counted. The two
     * are counted apart: letters, which anybody may send, never take the wakes its own work is for. One its player
     * calls for is none of the clock's either.
     */
    boolean wakes(final int anHour, final boolean clock) {
        final long now = AgentsServer.clock();
        final int own = duty.every() == 0 ? 0 : Math.min(anHour, (MINUTES + duty.every() - 1) / duty.every());
        final boolean its = clock && !called;
        if (!counts(its ? clockWakes : letterWakes, its ? own : Math.max(1, anHour - own), now)) {
            return false;
        }
        clockWoke = clock ? now : clockWoke;
        return true;
    }

    /** Whether nearly as much time went by for its player as between one wake and the next, whatever the world's does. */
    boolean rested() {
        return called || clockWoke == Long.MIN_VALUE
                || AgentsServer.clock() - clockWoke >= duty.every() * HOUR / MINUTES * 9L / 10L;
    }

    /** Whether it takes one more letter of that player's agents this hour; when so, it is counted. */
    boolean hears(@Nullable final UUID from) {
        return owner.equals(from) || counts(letters.computeIfAbsent(from == null ? NOBODY : from,
                any -> new ArrayDeque<>()), MOST_LETTERS, AgentsServer.clock());
    }

    void began(final long now, final boolean clock) {
        woke = now;
        midway = clock;
        called &= !clock;
    }

    void ended(final String words, final String why) {
        midway = false;
        last = words.length() <= MOST_KEPT ? words : words.substring(0, MOST_KEPT);
        trouble = why;
        failures = why.isEmpty() ? 0 : failures + 1;
    }

    /** It could not answer, which is no fault of its own nor cost anybody anything. */
    void waits(final String why) {
        midway = false;
        trouble = why;
    }

    CompoundTag save() {
        final CompoundTag out = new CompoundTag();
        out.putString("duty", duty.json().toString());
        out.putUUID("owner", owner);
        out.putString("owner_name", ownerName);
        out.putBoolean("remote", remote);
        out.putString("host", host.asText());
        out.putString("level", level.location().toString());
        if (node != null) {
            out.putUUID("node", node.value());
        }
        out.putString("rest", rest.name());
        out.putLong("next", next);
        out.putLong("woke", woke);
        out.putBoolean("midway", midway);
        out.putString("last", last);
        out.putString("trouble", trouble);
        out.putString("notes", notes);
        out.putInt("failures", failures);
        out.putLong("questions", questions);
        out.putLong("tokens", tokens);
        return out;
    }

    /** The one kept so, or empty when this version cannot have it work: the world keeps it as it is all the same. */
    static Optional<DutyState> load(final CompoundTag in) {
        final Optional<Duty> duty = Duty.read(in.getString("duty")).filter(Duty::known);
        final Optional<IHostAddress> host = IHostAddress.parse(in.getString("host"));
        final ResourceLocation level = ResourceLocation.tryParse(in.getString("level"));
        if (duty.isEmpty() || host.isEmpty() || level == null || !in.hasUUID("owner")) {
            return Optional.empty();
        }
        final DutyState out = new DutyState(duty.get(), in.getUUID("owner"), in.getString("owner_name"), host.get(),
                ResourceKey.create(Registries.DIMENSION, level), in.getBoolean("remote"), in.getLong("next"));
        out.node = in.hasUUID("node") ? new NodeUuid(in.getUUID("node")) : null;
        out.rest = rest(in.getString("rest"));
        out.woke = in.getLong("woke");
        // The world went away in the middle of it: what it was at is begun again.
        out.next = in.getBoolean("midway") ? 0L : out.next;
        out.last = in.getString("last");
        out.trouble = in.getString("trouble");
        out.notes = in.getString("notes");
        out.failures = in.getInt("failures");
        out.questions = in.getLong("questions");
        out.tokens = in.getLong("tokens");
        return Optional.of(out);
    }

    private static boolean counts(final Deque<Long> times, final int most, final long now) {
        while (!times.isEmpty() && now - times.peekFirst() >= HOUR) {
            times.removeFirst();
        }
        if (times.size() >= most) {
            return false;
        }
        times.addLast(now);
        return true;
    }

    private static Rest rest(final String name) {
        for (final Rest each : Rest.values()) {
            if (each.name().equals(name)) {
                return each;
            }
        }
        return Rest.NONE;
    }
}
