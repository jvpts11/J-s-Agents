/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.act.Mode;
import dev.jstech.agents.act.Tools;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps an agent at a {@link Goal} of its player's: has the checks thought of, sends the agent into round after round,
 * and has somebody else look at the checks between them.
 */
final class GoalKeeper {

    private final AgentRun run;
    @Nullable
    private Goal goal;
    @Nullable
    private Entry.Round round;
    /* Where the round's entries begin, and how the player had the agent ask before the goal was set. */
    private int from;
    private Mode before = Mode.ASK;

    private static final String NOTE = "[This is a goal, and it is reached when all of these are so:";
    private static final String GOES_ON = "\nWork until they are, however many rounds it takes. When you end your answer,"
            + " somebody who did none of it looks at each of them, and you go on with what they find. If it cannot be"
            + " reached here at all, end with a line that begins with CANNOT: and says why.]";
    private static final String ROUND = "[Another round. Somebody looked at the checks, and what they found stands below."
            + " Go on until every one of them holds, and do not do again what did not help.]";
    private static final String BY = "whoever looked at the checks";
    private static final String NOT_LISTED = "[That is the goal, and nothing is to be done about it yet. Answer with"
            + " its checks alone: one to four lines, each beginning with a hyphen, nine words at most.]";
    private static final int TRIES = 3;
    /* What a model thinks before it answers is counted in it. */
    private static final int MOST_ANSWER = 8_192;
    private static final int LONGEST_DID = 62;
    private static final String CHECKER = "check";

    GoalKeeper(final AgentRun run) {
        this.run = run;
    }

    /** Whether those are words of its own beside the player's, which nobody is shown. */
    static boolean isNote(final String words) {
        return words.startsWith(NOTE) || words.equals(ROUND);
    }

    Optional<Goal> goal() {
        return Optional.ofNullable(goal);
    }

    /** Whether the agent is in a round of one now. */
    boolean works() {
        return goal != null && goal.state() == Goal.State.WORKING;
    }

    boolean isPaused() {
        return goal != null && goal.state() == Goal.State.PAUSED;
    }

    /** What the agent is told of the goal it works at; empty while it works at none. */
    String note() {
        return works() ? NOTE + "\n" + listed() + GOES_ON : "";
    }

    /** Begins one: the checks first, and then the first round. */
    void begin(final String words) {
        clear();
        goal = new Goal(words, System.currentTimeMillis());
        run.adds(new Entry.Said("/goal " + goal.words(), List.of(), null));
        frees();
        set();
    }

    /** Takes up one kept with its conversation, as far as it was: the player says when it goes on. */
    void kept(final Goal was) {
        goal = was;
        round = null;
    }

    /** Goes on with one that stopped on the way. */
    void resume() {
        if (goal == null || !isPaused()) {
            return;
        }
        goal.resume();
        frees();
        if (goal.state() == Goal.State.SETTING) {
            set();
        } else {
            rounds();
        }
    }

    /** Goes on with one that stopped, by way of something the player says; what the agent is told of it then. */
    String joins() {
        if (goal == null || !isPaused() || goal.checks().isEmpty()) {
            return "";
        }
        goal.resume();
        frees();
        rounds(goal.round());
        return note();
    }

    /** The agent stopped, or could not go on. */
    void pause() {
        if (goal != null && goal.open()) {
            goal.pause();
            holds();
        }
    }

    /** Lets go of it. */
    void clear() {
        pause();
        goal = null;
        round = null;
    }

    void wrote(final long tokens) {
        if (goal != null && goal.open()) {
            goal.wrote(tokens);
        }
    }

    /** The round is over as far as the agent goes: has the checks looked at, and goes on with what is found. */
    void ended() {
        final Goal at = goal;
        if (at == null) {
            return;
        }
        at.checking();
        final Entry.Helper shown = new Entry.Helper(Entry.Helper.Kind.CHECK, "", "");
        run.adds(new Entry.Helpers(List.of(shown)));
        final AgentRun one = run.under(() -> Prompts.checker(run.hands().folder()), Tools.ofHelper(true), CHECKER);
        run.assists(one, shown, Message.said("The goal, in the player's words:\n" + at.words() + "\n\nThe checks:\n"
                + listed()), (ok, found) -> judged(at, ok ? found : ""));
    }

    private void judged(final Goal at, final String found) {
        final String said = run.lastWords(from);
        final List<Goal.Check> were = at.checks();
        at.judged(found, said, System.currentTimeMillis());
        if (round != null) {
            round.over(first(said), Goal.moved(were, at.checks()), at);
        }
        if (!at.open()) {
            holds();
            run.adds(new Entry.Noted(at.state() == Goal.State.REACHED ? Entry.Noted.Note.GOAL_REACHED
                    : Entry.Noted.Note.GOAL_GIVEN_UP));
            run.finish();
            return;
        }
        rounds(at.round());
        run.goesOn(Message.aside(new Piece.Words(ROUND), new Piece.Words(found.isBlank()
                ? "(nobody could tell; look at the checks yourself)" : found.strip(), BY)));
    }

    /* The checks are the model's own: it is asked for them, with no tool, before it does anything. */
    private void set() {
        set(TRIES);
    }

    /* Asked again, a few times, where its answer lists none: a goal with one check for all of it is hard to judge. */
    private void set(final int tries) {
        final Goal at = goal;
        final StringBuilder answer = new StringBuilder();
        final Message asked = tries == TRIES ? Message.said(at.words())
                : Message.said(at.words()).with(new Piece.Words(NOT_LISTED));
        run.plain(new Question(Prompts.goal(), List.of(asked), List.of(), MOST_ANSWER, Effort.LOW), answer::append,
                whole -> {
                    if (tries > 1 && !Goal.lists(whole.message().words())) {
                        set(tries - 1);
                        return;
                    }
                    at.set(whole.message().words());
                    rounds(1);
                    run.begin(Message.said(at.words()).with(new Piece.Words(note())));
                });
    }

    private void rounds() {
        rounds(goal.round());
        run.begin(Message.aside(new Piece.Words("Go on with the goal: " + goal.words()), new Piece.Words(note())));
    }

    private void rounds(final int number) {
        round = new Entry.Round(number);
        from = run.entries().size();
        run.adds(round);
    }

    /* A goal is worked at with nobody asked on the way, where the server lets that be. */
    private void frees() {
        before = run.permissions().mode();
        if (run.mayGoAlone()) {
            run.permissions().mode(Mode.AUTO);
        }
    }

    private void holds() {
        if (run.permissions().mode() == Mode.AUTO) {
            run.permissions().mode(before);
        }
    }

    private String listed() {
        final StringBuilder out = new StringBuilder();
        for (int at = 0; at < goal.checks().size(); at++) {
            out.append(at + 1).append(". ").append(goal.checks().get(at).words()).append('\n');
        }
        return out.toString().stripTrailing();
    }

    /* What the agent says it did, in its first sentence. */
    private static String first(final String words) {
        final String line = words.lines().filter(each -> !each.isBlank() && !each.startsWith("```"))
                .collect(Collectors.joining(" ")).strip();
        final int stop = line.indexOf(". ");
        final String one = stop > 0 ? line.substring(0, stop) : line.endsWith(".") ? line.substring(0,
                line.length() - 1) : line;
        if (one.length() <= LONGEST_DID) {
            return one;
        }
        final int space = one.lastIndexOf(' ', LONGEST_DID - 3);
        return one.substring(0, space > LONGEST_DID / 2 ? space : LONGEST_DID - 3) + "...";
    }
}
