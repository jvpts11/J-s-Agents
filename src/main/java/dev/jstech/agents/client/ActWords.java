/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.CommandWords;
import dev.jstech.agents.act.Permissions;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.run.Wanted;
import java.util.Optional;
import java.util.stream.Collectors;

/** An agent's acts in the player's words: what it did, and what it wants to do. */
public final class ActWords {

    private ActWords() {
    }

    /** What it does, on one line; its path as it reads from {@code folder}. */
    public static String did(final Act act, final String folder) {
        final String what = Telling.brief(act, folder);
        return switch (act) {
            case Act.ReadFile ignored -> AgentTexts.say(AgentTexts.READ, what);
            case Act.ListFiles ignored -> AgentTexts.say(AgentTexts.LISTED, what);
            case Act.SearchFiles ignored -> AgentTexts.say(AgentTexts.SEARCHED, what);
            case Act.WriteFile ignored -> AgentTexts.say(AgentTexts.WROTE, what);
            case Act.EditFile ignored -> AgentTexts.say(AgentTexts.EDITED, what);
            case Act.DeleteFile ignored -> AgentTexts.say(AgentTexts.DELETED, what);
            case Act.MakeFolder ignored -> AgentTexts.say(AgentTexts.MADE_FOLDER, what);
            case Act.RunCommand ignored -> AgentTexts.say(AgentTexts.RAN, what);
            case Act.SeeScreen ignored -> AgentTexts.say(AgentTexts.LOOKED);
            case Act.MakePicture ignored -> AgentTexts.say(AgentTexts.DREW, what);
            case Act.PresentPlan ignored -> "";
            case Act.Delegate ignored -> what;
            case Act.ListAgents ignored -> AgentTexts.say(AgentTexts.ASKED_WHO);
            case Act.AskAgent ignored -> AgentTexts.say(AgentTexts.WROTE_TO, what);
            case Act.Deploy ignored -> AgentTexts.say(AgentTexts.DEPLOYED, what);
            case Act.Retire ignored -> AgentTexts.say(AgentTexts.RETIRED, what);
            case Act.Report ignored -> AgentTexts.say(AgentTexts.REPORTED, what);
            case Act.Unreadable ignored -> AgentTexts.say(AgentTexts.SLIPPED);
        };
    }

    /** What somebody who works for the agent is called: by its own name, or by what it does. */
    public static String name(final Entry.Helper helper) {
        return helper.kind() == Entry.Helper.Kind.REVIEW ? AgentTexts.say(AgentTexts.REVIEW) : helper.name();
    }

    /** What it was told to do. */
    public static String task(final Entry.Helper helper) {
        return helper.kind() == Entry.Helper.Kind.REVIEW ? AgentTexts.say(AgentTexts.REVIEWS) : helper.task();
    }

    /** What it is doing now, or was told to do while it has begun nothing. */
    public static String doing(final Entry.Helper helper) {
        return helper.doing().isEmpty() ? task(helper) : helper.doing();
    }

    /** How much something it did found, for what it looked through; empty for anything else, and until it is over. */
    public static String found(final Entry.Did did) {
        if (did.state() != Entry.Did.State.DONE) {
            return "";
        }
        final long lines = did.outcome().lines().filter(line -> !line.isBlank()).count();
        return switch (did.act()) {
            case Act.ReadFile ignored -> AgentTexts.say(AgentTexts.LINES, did.outcome().lines().count());
            case Act.ListFiles ignored -> AgentTexts.say(AgentTexts.INSIDE, lines);
            case Act.SearchFiles ignored -> AgentTexts.say(AgentTexts.FOUND, lines);
            default -> "";
        };
    }

    /** What the player is asked, the name of who wants it in it. */
    public static String asks(final Act act, final String who) {
        return switch (act) {
            case Act.RunCommand ignored -> AgentTexts.say(AgentTexts.WANTS_RUN, who);
            case Act.WriteFile ignored -> AgentTexts.say(AgentTexts.WANTS_WRITE, who);
            case Act.EditFile ignored -> AgentTexts.say(AgentTexts.WANTS_WRITE, who);
            case Act.DeleteFile ignored -> AgentTexts.say(AgentTexts.WANTS_DELETE, who);
            case Act.MakeFolder ignored -> AgentTexts.say(AgentTexts.WANTS_FOLDER, who);
            case Act.SeeScreen ignored -> AgentTexts.say(AgentTexts.WANTS_SCREEN, who);
            case Act.AskAgent ignored -> AgentTexts.say(AgentTexts.WANTS_WRITE_TO, who);
            case Act.Deploy ignored -> AgentTexts.say(AgentTexts.WANTS_DEPLOY, who);
            case Act.Retire ignored -> AgentTexts.say(AgentTexts.WANTS_RETIRE, who);
            default -> AgentTexts.say(AgentTexts.WANTS_READ, who);
        };
    }

    /** What saying yes for good to it says, or empty when nobody can. */
    public static Optional<String> forGood(final Wanted wanted) {
        if (!Permissions.canBeForGood(wanted.act())) {
            return Optional.empty();
        }
        return switch (wanted.act()) {
            case Act.RunCommand run -> {
                final String words = CommandWords.of(run.command()).stream()
                        .filter(word -> !word.equals(CommandWords.HIDDEN)).collect(Collectors.joining(", "));
                // A line that hides another command is asked about every time, whatever was said before.
                yield CommandWords.of(run.command()).contains(CommandWords.HIDDEN) || words.isEmpty()
                        ? Optional.empty() : Optional.of(AgentTexts.say(AgentTexts.YES_RUN, words));
            }
            case Act.WriteFile ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_EDITS));
            case Act.EditFile ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_EDITS));
            case Act.MakeFolder ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_EDITS));
            case Act.SeeScreen ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_SCREEN));
            case Act.AskAgent ask -> Optional.of(AgentTexts.say(AgentTexts.YES_WRITE_TO, ask.to()));
            default -> Optional.of(AgentTexts.say(AgentTexts.YES_READ));
        };
    }
}
