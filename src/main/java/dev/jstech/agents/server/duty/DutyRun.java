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
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.IColleagues;
import dev.jstech.agents.run.Prompts;
import dev.jstech.agents.run.Wanted;
import dev.jstech.computers.api.machine.IComputer;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/** One time a deployed agent woke: from what woke it to its last words. */
final class DutyRun {

    private final DutyBrain brain;
    private final AgentRun run;
    @Nullable
    private final Letter woken;
    private boolean over;

    private static final String NO_LEAVE = "You were not given leave for that, and nobody is there to ask. Do what you"
            + " can without it, and say in your last words what you would need.";

    DutyRun(final DutyDesk desk, final DutyState duty, final IComputer computer, @Nullable final Letter woken) {
        this.brain = new DutyBrain(desk, duty);
        this.woken = woken;
        final String folder = DutyDesk.folder(computer, duty.duty().name());
        final Permissions leave = new Permissions(folder);
        leave.folder(folder);
        duty.duty().folders().forEach(leave::folder);
        leave.commands(duty.duty().commands());
        leave.letters();
        final Prompts.Place place = new Prompts.Place(computer.name(), computer.system().map(system ->
                system.displayName()).orElse(""), List.of(), folder, "");
        this.run = new AgentRun(() -> Prompts.duty(duty.duty(), place, folder), Tools.ofDuty(), brain,
                new DutyHands(desk, duty, woken), leave, () -> Budget.of(duty.duty().runsOn(), duty.duty().effort()),
                IColleagues.NONE);
        this.run.heardBy(this::refuse, () -> over = true);
    }

    /** Begins, with what woke it. */
    void begin(final String words) {
        run.ask(words, List.of(), null);
    }

    void tick() {
        brain.tick();
    }

    /** Whether it said its last words, or never will. */
    boolean over() {
        return over;
    }

    void stop() {
        run.stop();
    }

    /** The letter that woke it, or null when the clock did. */
    @Nullable
    Letter woken() {
        return woken;
    }

    /** Its last words, or empty when it came to none. */
    String words() {
        return run.entries().getLast() instanceof Entry.Wrote wrote ? wrote.words().strip() : "";
    }

    /** Why it could not answer, by the name of the failure; empty when it could. */
    String trouble() {
        return run.entries().getLast() instanceof Entry.Failed failed ? failed.failure().kind().name() : "";
    }

    /** What it did, for its log. */
    List<Entry> entries() {
        return run.entries();
    }

    /* What it was given no leave for it is told so at once: there is no player to show it to. */
    private void refuse() {
        run.wanted().ifPresent(wanted -> wanted.answer(Wanted.Reply.NO, NO_LEAVE));
    }
}
