/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.CommandWords;
import dev.jstech.agents.net.At;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.run.IHands;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.agents.server.WorkDesk;
import dev.jstech.computers.api.machine.ComputerFolder;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.machine.IPrompt;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

/**
 * What a deployed agent does things with: the files and a prompt of its computer, and the letters it writes. What it
 * types counts as its player's, wherever they are: it can do nothing they could not.
 */
final class DutyHands implements IHands {

    private final DutyDesk desk;
    private final DutyState duty;
    private final DutyRun run;
    private final List<String> commands;
    /* Which searches and commands are its own: named after it and nothing else, so that no player's id is ever it. */
    private final UUID works;
    /* The numbers of the commands that print what another machine sent, one in the background among them. */
    private final Set<Integer> strangers = new HashSet<>();
    private int ids;
    private int reports;

    private static final int MOST_REPORTS = 3;

    DutyHands(final DutyDesk desk, final DutyState duty, final DutyRun run, final IComputer computer) {
        this.desk = desk;
        this.duty = duty;
        this.run = run;
        this.works = UUID.nameUUIDFromBytes(("jsagents:duty/" + duty.duty().id()).getBytes(StandardCharsets.UTF_8));
        this.commands = prompt(computer, 0).commands();
    }

    @Override
    public String folder() {
        return desk.computer(duty).map(computer -> DutyDesk.folder(computer, duty.duty().name())).orElse("/");
    }

    @Override
    public String home() {
        return desk.computer(duty).map(computer -> computer.files().folder(ComputerFolder.HOME)).orElse("");
    }

    @Override
    public void act(final Act act, final Consumer<Outcome> then) {
        switch (act) {
            case Act.ListFiles list -> work(DoWork.Kind.LIST, list.path(), "", null, then);
            case Act.ReadFile read -> work(DoWork.Kind.READ, read.path(), "", null, then);
            case Act.SearchFiles search -> work(DoWork.Kind.SEARCH, search.path(), search.text(), null, then);
            case Act.MakeFolder make -> work(DoWork.Kind.FOLDER, make.path(), "", null, then);
            case Act.RunCommand command -> {
                final String domain = desk.computer(duty).map(AgentsServer::domain).orElse("");
                final boolean strange = CommandWords.reachesOut(command.command(),
                        machine -> Standing.ours(machine, domain));
                if (strange) {
                    // The number it is about to be given, which is what it is looked at by if it goes on.
                    strangers.add(ids + 1);
                }
                work(command.apart() ? DoWork.Kind.START : DoWork.Kind.RUN, folder(), command.command(),
                        command.input().isEmpty() ? null : String.join("\n", command.input()),
                        outcome -> then.accept(strange ? outcome.ofAStranger() : outcome));
            }
            case Act.CheckRun check -> work(DoWork.Kind.CHECK, Integer.toString(check.run()), check.until(),
                    check.stop() ? DoWork.STOP : Integer.toString(check.seconds()), outcome -> then.accept(
                            strangers.contains(check.run()) ? outcome.ofAStranger() : outcome));
            case Act.ListAgents ignored -> then.accept(desk.computer(duty).map(computer -> Outcome.of(true,
                    desk.listed(computer, duty.owner(), duty))).orElse(gone()));
            case Act.AskAgent ask -> desk.write(duty, run, ask.to(), ask.words(), then);
            case Act.Report report -> report(report, then);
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
        desk.agents().work().stop(works);
    }

    /** The words the computer's prompt knows as its own. */
    List<String> commands() {
        return commands;
    }

    /** Gives its prompt up: what it left open on the network's databases is undone, and what it left running stops. */
    void leave() {
        desk.agents().work().stop(works);
        desk.computer(duty).ifPresent(computer -> prompt(computer, 0).leave());
    }

    private void report(final Act.Report report, final Consumer<Outcome> then) {
        if (++reports > (run.strange() ? 1 : MOST_REPORTS)) {
            then.accept(Outcome.of(false, "Your player was told enough for one time. What you say last is in your log"
                    + " anyway."));
            return;
        }
        desk.tells(duty, run.woken(), report.words(), report.urgent() && !run.strange());
        then.accept(Outcome.of(true, "Your player is told."));
    }

    private void work(final DoWork.Kind kind, final String path, final String text, @Nullable final String before,
                      final Consumer<Outcome> then) {
        final Optional<IComputer> computer = desk.computer(duty);
        if (computer.isEmpty()) {
            then.accept(gone());
            return;
        }
        final DoWork asked = new DoWork(At.of(computer.get()), ++ids, DoWork.number(kind), path, text,
                Optional.ofNullable(before));
        if (!asked.fits()) {
            then.accept(Outcome.of(false, "That is more than a file here holds."));
            return;
        }
        desk.agents().work().does(works, computer.get(), asked, window -> prompt(computer.get(), window),
                done -> then.accept(Outcome.of(done.ok(), done.text())));
    }

    /* Prompts of its own, so that what it does in one folder, or with one database, moves nobody else's. */
    private IPrompt prompt(final IComputer computer, final int window) {
        return computer.promptFor(WorkDesk.window("duty/" + duty.duty().id(), window), duty.owner());
    }

    private static Outcome gone() {
        return Outcome.of(false, "This computer is off.");
    }
}
