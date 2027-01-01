/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Permissions;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.Recipient;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Telling;
import dev.jstech.agents.run.Wanted;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
            case Act.RunCommand run -> AgentTexts.say(run.apart() ? AgentTexts.RAN_APART : AgentTexts.RAN, what);
            case Act.CheckRun check -> AgentTexts.say(check.stop() ? AgentTexts.STOPPED_RUN : check.seconds() > 0
                    ? AgentTexts.WAITED_FOR_RUN : AgentTexts.LOOKED_AT_RUN, what);
            case Act.SeeScreen ignored -> AgentTexts.say(AgentTexts.LOOKED);
            case Act.SeeWindow ignored -> what.isEmpty() ? AgentTexts.say(AgentTexts.LOOKED_WHICH)
                    : AgentTexts.say(AgentTexts.LOOKED_AT_WINDOW, what);
            case Act.MakePicture ignored -> AgentTexts.say(AgentTexts.DREW, what);
            case Act.PresentPlan ignored -> "";
            case Act.Delegate ignored -> what;
            case Act.LookUp ignored -> AgentTexts.say(AgentTexts.LOOKED_UP, what);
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
        return switch (helper.kind()) {
            case REVIEW -> AgentTexts.say(AgentTexts.REVIEW);
            case CHECK -> AgentTexts.say(AgentTexts.CHECK);
            case HELPER, AGENT -> helper.name();
        };
    }

    /** What it was told to do. */
    public static String task(final Entry.Helper helper) {
        return switch (helper.kind()) {
            case REVIEW -> AgentTexts.say(AgentTexts.REVIEWS);
            case CHECK -> AgentTexts.say(AgentTexts.CHECKS);
            case HELPER, AGENT -> helper.task();
        };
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
        return switch (did.act()) {
            case Act.ReadFile ignored -> AgentTexts.say(AgentTexts.LINES, did.lines());
            case Act.ListFiles ignored -> AgentTexts.say(AgentTexts.INSIDE, did.filled());
            case Act.SearchFiles ignored -> AgentTexts.say(AgentTexts.FOUND, did.filled());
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
            case Act.SeeWindow ignored -> AgentTexts.say(AgentTexts.WANTS_WINDOW, who);
            case Act.MakePicture ignored -> AgentTexts.say(AgentTexts.WANTS_PAINT, who);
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
        final String leave = Permissions.leave(wanted.act());
        return switch (wanted.act()) {
            case Act.RunCommand ignored -> leave.isEmpty() ? Optional.empty()
                    : Optional.of(AgentTexts.say(AgentTexts.YES_RUN, leave));
            case Act.WriteFile ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_EDITS));
            case Act.EditFile ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_EDITS));
            case Act.MakeFolder ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_EDITS));
            case Act.SeeScreen ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_SCREEN));
            case Act.SeeWindow ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_SCREEN));
            case Act.MakePicture ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_SCREEN));
            case Act.AskAgent ignored -> Optional.of(AgentTexts.say(AgentTexts.YES_WRITE_TO, leave));
            // The folder is named: the one a search looks in may be the whole disk.
            default -> Optional.of(AgentTexts.say(AgentTexts.YES_READ, leave));
        };
    }

    /**
     * What there is to know besides, before saying yes: where what an agent is told or shown goes when that is somebody
     * else than answers this one, and what others wrote that it read since the player last spoke.
     */
    public static List<String> besides(final Wanted wanted, final AgentSession session) {
        final List<String> out = new ArrayList<>();
        if (wanted.act() instanceof Act.AskAgent ask) {
            session.goesTo(ask.to()).ifPresent(to -> out.add(to.server() ? AgentTexts.say(AgentTexts.GOES_TO_SERVER)
                    : AgentTexts.say(AgentTexts.GOES_TO, to.shown())));
        } else if (wanted.act() instanceof Act.SeeScreen || wanted.act() instanceof Act.SeeWindow
                || wanted.act() instanceof Act.MakePicture) {
            Recipient.of(session.link(), session.model()).ifPresent(to -> out.add(to.server()
                    ? AgentTexts.say(AgentTexts.GOES_TO_SERVER) : AgentTexts.say(AgentTexts.GOES_TO, to.shown())));
        }
        if (!wanted.after().isEmpty()) {
            out.add(AgentTexts.say(AgentTexts.READ_SINCE, String.join(", ", wanted.after())));
        }
        return out;
    }
}
