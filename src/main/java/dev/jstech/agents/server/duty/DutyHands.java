/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.act.Act;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.run.IHands;
import dev.jstech.computers.api.machine.IComputer;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** What a deployed agent does things with: the files and a prompt of its computer, and the letters it writes. */
final class DutyHands implements IHands {

    private final DutyDesk desk;
    private final DutyState duty;
    /* The letter that woke it, whose senders wait for it; null when the clock did. */
    @Nullable
    private final Letter woken;
    private int ids;

    DutyHands(final DutyDesk desk, final DutyState duty, @Nullable final Letter woken) {
        this.desk = desk;
        this.duty = duty;
        this.woken = woken;
    }

    @Override
    public String folder() {
        return desk.computer(duty).map(computer -> DutyDesk.folder(computer, duty.duty().name())).orElse("/");
    }

    @Override
    public void act(final Act act, final Consumer<Outcome> then) {
        switch (act) {
            case Act.ListFiles list -> work(DoWork.Kind.LIST, list.path(), "", null, then);
            case Act.ReadFile read -> work(DoWork.Kind.READ, read.path(), "", null, then);
            case Act.SearchFiles search -> work(DoWork.Kind.SEARCH, search.path(), search.text(), null, then);
            case Act.MakeFolder make -> work(DoWork.Kind.FOLDER, make.path(), "", null, then);
            case Act.RunCommand run -> work(DoWork.Kind.RUN, folder(), run.command(), null, then);
            case Act.ListAgents ignored -> then.accept(desk.computer(duty).map(computer -> Outcome.of(true,
                    desk.listed(computer, duty))).orElse(gone()));
            case Act.AskAgent ask -> desk.write(duty, woken, ask.to(), ask.words(), then);
            case Act.Report report -> {
                desk.tells(duty, report.words(), report.urgent());
                then.accept(Outcome.of(true, "Your player is told."));
            }
            default -> then.accept(Outcome.of(false, "That cannot be done here."));
        }
    }

    @Override
    public void write(final String path, final String content, @Nullable final String before,
                      final Consumer<Outcome> then) {
        work(DoWork.Kind.WRITE, path, content, before, then);
    }

    @Override
    public void stop() {
        desk.work().stop(duty.duty().id());
    }

    private void work(final DoWork.Kind kind, final String path, final String text, @Nullable final String before,
                      final Consumer<Outcome> then) {
        final Optional<IComputer> computer = desk.computer(duty);
        final DoWork asked = new DoWork(duty.host(), ++ids, DoWork.number(kind), path, text,
                Optional.ofNullable(before));
        if (computer.isEmpty() || !asked.fits()) {
            then.accept(computer.isEmpty() ? gone() : Outcome.of(false, "That is more than a file here holds."));
            return;
        }
        desk.work().does(duty.duty().id(), computer.get(), asked, () -> computer.get().prompt(prompt(), null),
                done -> then.accept(outcome(done)));
    }

    /* A prompt of its own, so that what it does in one folder moves nobody else's. */
    private ResourceLocation prompt() {
        return JsAgents.id("duty/" + duty.duty().name());
    }

    private static Outcome outcome(final WorkDone done) {
        return Outcome.of(done.ok(), done.text());
    }

    private static Outcome gone() {
        return Outcome.of(false, "This computer is off.");
    }
}
