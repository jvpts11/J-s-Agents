/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.jstech.agents.talk.Nesting;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Something the player wants to be so, and how anybody can tell that it is: a few checks, each plainly true or not. An
 * agent works at it in rounds; after each, somebody who did none of it looks at every check, and it is over once all
 * of them hold or nothing moves any more.
 */
public final class Goal {

    private final String words;
    private final long beganAt;
    private final List<Check> checks = new ArrayList<>();
    private State state = State.SETTING;
    private String why = "";
    private int round;
    private long endedAt;
    private long tokens;
    /* Rounds in which no check came to hold, and in which nothing at all was any different. */
    private int unmoved;
    private int still;

    /** The most checks one has. */
    static final int MOST_CHECKS = 4;
    private static final int LONGEST_CHECK = 70;
    private static final int LONGEST_FIGURE = 40;
    private static final int LONGEST_WHY = 240;
    private static final int STILL = 3;
    private static final int UNMOVED = 6;
    /* What is looked at where nobody could say how a long goal is told to be reached. */
    private static final String ALL_OF_IT = "all of it is done, and was tried";
    private static final String WORDS = "words";
    private static final String CHECKS = "checks";
    private static final String HOLDS = "holds";
    private static final String FIGURE = "figure";
    private static final String STATE = "state";
    private static final String WHY = "why";
    private static final String ROUND = "round";
    private static final String LASTED = "lasted";
    private static final String TOKENS = "tokens";
    private static final Pattern LISTED = Pattern.compile("^\\s*(?:[-*\\u2022]|[0-9]{1,2}[.)])\\s+(.+)$");
    private static final Pattern VERDICT = Pattern.compile(
            "^\\W*([0-9]{1,2})\\W+(yes|no|true|false)\\b\\W*(.*)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern CANNOT = Pattern.compile("(?im)^\\W*cannot\\s*:\\s*(.+)$");

    /** How far it is. */
    public enum State {
        /** The checks are being thought of. */
        SETTING,
        /** A round is under way. */
        WORKING,
        /** Somebody is looking at the checks. */
        CHECKING,
        /** Every check holds. */
        REACHED,
        /** It was given up, and {@link Goal#why} says why. */
        GIVEN_UP,
        /** It stopped on the way, by the player or for want of an answer, and goes on when they say so. */
        PAUSED
    }

    /**
     * One thing that has to be so.
     *
     * @param holds  whether it was, when it was last looked at
     * @param figure what showed it, as {@code 340 ms}; empty until it was looked at
     */
    public record Check(String words, boolean holds, String figure) {
    }

    Goal(final String words, final long now) {
        this.words = words.strip();
        this.beganAt = now;
    }

    /**
     * The one such a text holds, as {@link #kept} wrote it; empty when it holds none. One that was under way when it
     * was written waits for the player to say it goes on.
     */
    public static Optional<Goal> read(final String text, final long now) {
        final JsonObject in = Nesting.object(text).orElse(null);
        if (in == null || said(in, WORDS).isBlank()) {
            return Optional.empty();
        }
        final Goal out = new Goal(said(in, WORDS), now - number(in, LASTED));
        if (in.get(CHECKS) instanceof JsonArray all) {
            for (final JsonElement each : all) {
                if (each instanceof JsonObject one && out.checks.size() < MOST_CHECKS) {
                    out.checks.add(new Check(cut(said(one, WORDS), LONGEST_CHECK), said(one, HOLDS).equals("true"),
                            cut(said(one, FIGURE), LONGEST_FIGURE)));
                }
            }
        }
        final String how = said(in, STATE);
        final boolean over = how.equals(State.REACHED.name()) || how.equals(State.GIVEN_UP.name());
        out.state = how.equals(State.REACHED.name()) ? State.REACHED : over ? State.GIVEN_UP : State.PAUSED;
        out.endedAt = over ? now : 0L;
        out.why = cut(said(in, WHY), LONGEST_WHY);
        out.round = (int) Math.clamp(number(in, ROUND), 0L, Integer.MAX_VALUE);
        out.tokens = Math.max(0L, number(in, TOKENS));
        return Optional.of(out);
    }

    /** It as a text, for {@link #read} to make it again: how far it is, and nothing of who is at it. */
    public String kept(final long now) {
        final JsonObject out = new JsonObject();
        out.addProperty(WORDS, words);
        final JsonArray all = new JsonArray();
        checks.forEach(each -> {
            final JsonObject one = new JsonObject();
            one.addProperty(WORDS, each.words());
            one.addProperty(HOLDS, each.holds());
            one.addProperty(FIGURE, each.figure());
            all.add(one);
        });
        out.add(CHECKS, all);
        out.addProperty(STATE, state.name());
        out.addProperty(WHY, why);
        out.addProperty(ROUND, round);
        out.addProperty(LASTED, lasted(now));
        out.addProperty(TOKENS, tokens);
        return out.toString();
    }

    /** What the player wants, in their words. */
    public String words() {
        return words;
    }

    public List<Check> checks() {
        return List.copyOf(checks);
    }

    /** How many of them hold. */
    public int holding() {
        return (int) checks.stream().filter(Check::holds).count();
    }

    public State state() {
        return state;
    }

    /** Whether an agent is at it, or will be once it goes on. */
    public boolean open() {
        return state != State.REACHED && state != State.GIVEN_UP;
    }

    /** Why it was given up; empty while it was not. */
    public String why() {
        return why;
    }

    /** Which round it is in, counted from 1; 0 before the first. */
    public int round() {
        return round;
    }

    /** How long it has been at it, in milliseconds, by that clock. */
    public long lasted(final long now) {
        return Math.max(0L, (endedAt == 0L ? now : endedAt) - beganAt);
    }

    /** How many tokens it wrote for it. */
    public long tokens() {
        return tokens;
    }

    void wrote(final long more) {
        tokens += more;
    }

    /** Whether an answer lists checks at all: one that does not is asked for again. */
    static boolean lists(final String answer) {
        return answer.lines().anyMatch(line -> LISTED.matcher(line).matches());
    }

    /**
     * Takes the checks an answer lists, or its few short lines as they are where it lists none. With nothing to take
     * there is one check: the player's own words when they are short enough for it, and otherwise that all of it is
     * done, for a goal cut in the middle says nothing anybody could look at.
     */
    void set(final String answer) {
        checks.clear();
        answer.lines().map(LISTED::matcher).filter(Matcher::matches).map(found -> cut(found.group(1), LONGEST_CHECK))
                .filter(each -> !each.isBlank()).limit(MOST_CHECKS)
                .forEach(each -> checks.add(new Check(each, false, "")));
        final List<String> plain = answer.lines().map(String::strip).filter(each -> !each.isEmpty()).toList();
        if (checks.isEmpty() && plain.size() <= MOST_CHECKS && plain.stream().allMatch(each ->
                each.length() <= LONGEST_CHECK)) {
            plain.forEach(each -> checks.add(new Check(cut(each, LONGEST_CHECK), false, "")));
        }
        if (checks.isEmpty()) {
            checks.add(new Check(words.length() <= LONGEST_CHECK ? cut(words, LONGEST_CHECK) : ALL_OF_IT, false, ""));
        }
        state = State.WORKING;
        round = 1;
    }

    void checking() {
        state = State.CHECKING;
    }

    void pause() {
        if (open()) {
            state = State.PAUSED;
        }
    }

    void resume() {
        if (state == State.PAUSED) {
            state = checks.isEmpty() ? State.SETTING : State.WORKING;
        }
    }

    /**
     * Takes what was found of each check, and says how it stands from there: reached, given up, or into another round.
     *
     * @param found what whoever looked said, a line for each check
     * @param said  the agent's own last words in the round, in which it may give up
     */
    void judged(final String found, final String said, final long now) {
        final List<Check> before = checks();
        found.lines().map(VERDICT::matcher).filter(Matcher::matches).forEach(verdict -> {
            final int at = Integer.parseInt(verdict.group(1)) - 1;
            if (at >= 0 && at < checks.size()) {
                final String word = verdict.group(2).toLowerCase();
                checks.set(at, new Check(checks.get(at).words(), word.equals("yes") || word.equals("true"),
                        cut(verdict.group(3), LONGEST_FIGURE)));
            }
        });
        still = before.equals(checks) ? still + 1 : 0;
        unmoved = holds(before).equals(holds(checks)) ? unmoved + 1 : 0;
        final String cannot = cannot(found).isEmpty() ? cannot(said) : cannot(found);
        if (holding() == checks.size()) {
            end(State.REACHED, "", now);
        } else if (!cannot.isEmpty()) {
            end(State.GIVEN_UP, cannot, now);
        } else if (still >= STILL || unmoved >= UNMOVED) {
            end(State.GIVEN_UP, "", now);
        } else {
            state = State.WORKING;
            round++;
        }
    }

    /** What moved the last time it was looked at, for the line of that round: the first check that came to hold. */
    static String moved(final List<Check> before, final List<Check> after) {
        for (int at = 0; at < Math.min(before.size(), after.size()); at++) {
            if (after.get(at).holds() && !before.get(at).holds()) {
                return figure(after.get(at));
            }
        }
        return after.stream().filter(each -> !each.holds()).findFirst().or(() -> after.stream().findFirst())
                .map(Goal::figure).orElse("");
    }

    private static String figure(final Check check) {
        return check.figure().isEmpty() ? check.words() : check.figure();
    }

    private void end(final State how, final String because, final long now) {
        state = how;
        why = because;
        endedAt = now;
    }

    private static List<Boolean> holds(final List<Check> of) {
        return of.stream().map(Check::holds).toList();
    }

    private static String cannot(final String words) {
        final Matcher found = CANNOT.matcher(words);
        return found.find() ? cut(found.group(1), LONGEST_WHY) : "";
    }

    private static String said(final JsonObject in, final String key) {
        return in.get(key) instanceof JsonPrimitive found ? found.getAsString() : "";
    }

    private static long number(final JsonObject in, final String key) {
        try {
            return in.get(key) instanceof JsonPrimitive found ? Math.max(0L, found.getAsLong()) : 0L;
        } catch (final NumberFormatException noNumber) {
            return 0L;
        }
    }

    /* The words as far as they fit, ending with a whole one. */
    private static String cut(final String words, final int most) {
        final String line = words.strip().replaceAll("[*_`]", "").replaceAll("\\s+", " ");
        if (line.length() <= most) {
            return line;
        }
        final int space = line.lastIndexOf(' ', most - 3);
        return line.substring(0, space > most / 2 ? space : most - 3) + "...";
    }
}
