/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.agents.act.Permissions;
import dev.jstech.agents.act.Tools;
import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.IColleagues;
import dev.jstech.agents.run.Prompts;
import dev.jstech.agents.run.Wanted;
import dev.jstech.computers.api.machine.IComputer;
import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/** One time a deployed agent woke: from what woke it to its last words. */
final class DutyRun {

    private final DutyBrain brain;
    private final DutyHands hands;
    private final AgentRun run;
    @Nullable
    private final Letter woken;
    private final boolean strange;
    /* The agent it wrote to and waits for, by its id; null while it waits for none. */
    @Nullable
    private UUID awaits;
    private int tickedAt;
    private boolean over;

    private static final String NO_LEAVE = "You were not given leave for that, and nobody is there to ask. Do what you"
            + " can without it, and say in your last words what you would need.";
    private static final String STRANGE = "You read what a stranger wrote, so until you wake again you can only look."
            + " Do what you can without it, and say in your last words what is left.";
    private static final int MOST_STEPS = 120;
    /* All it may type for somebody its player did not name. */
    private static final List<String> LOOKS = List.of("iql query");

    /**
     * @param strange whether it answers somebody it does not work with: it then has nothing of what it was given but
     *                the eyes to look at the stock
     */
    DutyRun(final DutyDesk desk, final DutyState state, final IComputer computer, @Nullable final Letter woken,
            final boolean strange) {
        final Duty duty = state.duty();
        final String folder = DutyDesk.folder(computer, duty.name());
        this.brain = new DutyBrain(desk, state, woken == null || woken.sender() == null ? state.owner()
                : woken.sender());
        this.hands = new DutyHands(desk, state, this, computer);
        this.woken = woken;
        this.strange = strange;
        final Permissions leave = new Permissions(strange ? "" : folder);
        leave.known(hands.commands());
        leave.commands(strange ? LOOKS : duty.commands());
        if (!strange) {
            leave.folder(folder);
            duty.folders().forEach(leave::folder);
            leave.letters();
        }
        final Prompts.Place place = new Prompts.Place(computer.name(), computer.system().map(system ->
                system.displayName()).orElse(""), List.of(), folder, "");
        this.run = new AgentRun(() -> strange ? Prompts.stranger(duty, place) : Prompts.duty(duty, place, folder),
                strange ? Tools.ofStranger() : Tools.ofDuty(), brain, hands, leave, () -> budget(duty),
                IColleagues.NONE).workingOn(duty.instructions());
        this.run.heardBy(this::refuse, () -> over = true);
    }

    /** Begins, with what woke it. */
    void begin(final IComputer computer, final DutyState duty) {
        run.wake(DutyLog.waking(computer, duty, woken, strange),
                woken == null ? "its work" : "a letter from " + woken.from(), strange);
    }

    void tick(final int now) {
        tickedAt = now;
        brain.tick();
    }

    /** When it was last ticked, in the server's own ticks: its computer may stop without going off. */
    int tickedAt() {
        return tickedAt;
    }

    /** Whether it said its last words, or never will. */
    boolean over() {
        return over;
    }

    void stop() {
        run.stop();
        hands.leave();
    }

    /** Lets its prompt go, once it is over. */
    void leave() {
        hands.leave();
    }

    /** The letter that woke it, or null when the clock did. */
    @Nullable
    Letter woken() {
        return woken;
    }

    /** Whether it answers somebody it does not work with. */
    boolean strange() {
        return strange;
    }

    @Nullable
    UUID awaits() {
        return awaits;
    }

    void awaits(@Nullable final UUID other) {
        awaits = other;
    }

    /** Its last words, or empty when it came to none; what it wrote on the way to them is not among them. */
    String words() {
        return run.entries().reversed().stream().filter(Entry.Wrote.class::isInstance)
                .map(each -> ((Entry.Wrote) each).words().strip()).findFirst().orElse("");
    }

    /** Why it did not come to its end, by the name of the failure or of what stopped it; empty when it did. */
    String trouble() {
        return switch (run.entries().isEmpty() ? null : run.entries().getLast()) {
            case Entry.Failed failed -> failed.failure().kind().name();
            case Entry.Noted noted -> noted.note().name();
            case null, default -> "";
        };
    }

    /** What it did, for its log. */
    List<Entry> entries() {
        return run.entries();
    }

    /* Looked over only when it writes files: one that types a statement every ten minutes would pay twice for each. */
    private static Budget budget(final Duty duty) {
        // With nobody there to stop it, it is held to a number of steps no honest work comes near.
        final Budget whole = Budget.of(duty.runsOn(), duty.effort()).within(MOST_STEPS);
        return duty.folders().isEmpty() ? whole.unseen() : whole;
    }

    /* What it was given no leave for it is told so at once: there is no player to show it to. */
    private void refuse() {
        run.wanted().ifPresent(wanted -> wanted.answer(Wanted.Reply.NO, run.permissions().wary() ? STRANGE : NO_LEAVE,
                0L));
    }
}
