/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.act.Mode;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Goal;
import dev.jstech.agents.talk.Tokens;
import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;

/** The sentences of an agent at work: how it is set to work, how long it has been at it, and what it forgot. */
@TextHolder
public final class WorkTexts {

    public static final TextKey CHANGES_MODE = TextKey.of("jsagents.mode.changes", "changes mode");
    private static final TextKey ASK = TextKey.of("jsagents.mode.ask", "Asks first");
    private static final TextKey EDITS = TextKey.of("jsagents.mode.edits", "Edits");
    private static final TextKey PLAN = TextKey.of("jsagents.mode.plan", "Plan");
    private static final TextKey AUTO = TextKey.of("jsagents.mode.auto", "Auto");
    public static final TextKey GOAL = TextKey.of("jsagents.mode.goal", "Goal");
    private static final TextKey ASK_SAYS = TextKey.of("jsagents.mode.ask.says",
            "shows you every change before it is made");
    private static final TextKey EDITS_SAYS = TextKey.of("jsagents.mode.edits.says", "changes files on its own");
    private static final TextKey PLAN_SAYS = TextKey.of("jsagents.mode.plan.says", "nothing changes until you accept");
    private static final TextKey AUTO_SAYS = TextKey.of("jsagents.mode.auto.says", "goes on by itself until it is done");
    public static final TextKey GOAL_SAYS = TextKey.of("jsagents.mode.goal.says", "goes round until all of it is true");
    public static final TextKey NO_AUTO = TextKey.of("jsagents.mode.no_auto",
            "This server does not let an agent go on by itself.");
    public static final TextKey NO_MODE = TextKey.of("jsagents.mode.none", "There is no mode %s here. There are: %s.");

    public static final TextKey STATUS = TextKey.of("jsagents.work.status", "%s, %s tokens written");
    public static final TextKey BRIEF = TextKey.of("jsagents.work.brief", "%s, %s tokens");
    public static final TextKey STATUS_ROUND = TextKey.of("jsagents.work.status_round", "%s in this round");
    public static final TextKey ESC_STOPS = TextKey.of("jsagents.work.esc_stops", "esc stops");
    private static final TextKey SECONDS = TextKey.of("jsagents.work.seconds", "%s s");
    private static final TextKey MINUTES = TextKey.of("jsagents.work.minutes", "%s min");
    private static final TextKey MINUTES_SECONDS = TextKey.of("jsagents.work.minutes_seconds", "%s min %s s");
    private static final TextKey HOURS = TextKey.of("jsagents.work.hours", "%s h %s min");
    private static final TextKey BRENT_TOOK = TextKey.of("jsagents.work.took.brent", "Versified for %s, %s tokens.");
    private static final TextKey GFT_TOOK = TextKey.of("jsagents.work.took.gft", "Delighted for %s, %s tokens.");
    private static final TextKey ORION_TOOK = TextKey.of("jsagents.work.took.orion", "Gazed for %s, %s tokens.");
    public static final TextKey WRITING = TextKey.of("jsagents.work.writing", "Writing %s");
    public static final TextKey WRITING_LINE = TextKey.of("jsagents.work.writing_line", "line %s");

    public static final TextKey WAITING = TextKey.of("jsagents.queue.title", "Waiting for their turn (%s)");
    public static final TextKey WAITING_UP = TextKey.of("jsagents.queue.up", "up brings the last one back");
    public static final TextKey WAITING_NEXT = TextKey.of("jsagents.queue.next", "next step");
    public static final TextKey WAITING_AFTER = TextKey.of("jsagents.queue.after", "after that");
    public static final TextKey WAITING_SOON = TextKey.of("jsagents.queue.soon", "next");
    public static final TextKey WAITING_THEN = TextKey.of("jsagents.queue.then", "then");
    public static final TextKey WAITING_END = TextKey.of("jsagents.queue.end", "once it is done");
    public static final TextKey WAITING_SAYS = TextKey.of("jsagents.queue.says",
            "It reads them between two steps. They stay if you stop it.");
    public static final TextKey WAITING_IDLE = TextKey.of("jsagents.queue.idle",
            "It is stopped. Enter on an empty line has it go on with them.");
    public static final TextKey WAITING_MORE = TextKey.of("jsagents.queue.more", "and %s more");
    public static final TextKey SAY_MORE = TextKey.of("jsagents.queue.say_more",
            "Say more, and it reads it between two steps");

    public static final TextKey GOAL_SETTING = TextKey.of("jsagents.goal.setting",
            "Working out how to tell that it is reached...");
    public static final TextKey GOAL_CHECKING = TextKey.of("jsagents.goal.checking", "Looking whether it is reached...");
    public static final TextKey GOAL_ROUND = TextKey.of("jsagents.goal.round", "round %s, %s, %s tokens");
    private static final TextKey GOAL_REACHED = TextKey.of("jsagents.goal.reached", "reached in round %s, %s, %s tokens");
    private static final TextKey GOAL_GIVEN_UP = TextKey.of("jsagents.goal.given_up",
            "given up in round %s, %s, %s tokens");
    private static final TextKey GOAL_PAUSED = TextKey.of("jsagents.goal.paused", "stopped in round %s, %s, %s tokens");
    public static final TextKey GOAL_STUCK = TextKey.of("jsagents.goal.stuck",
            "Nothing got any closer in the last rounds.");
    public static final TextKey GOAL_GO_ON = TextKey.of("jsagents.goal.go_on",
            "Enter on an empty line goes on with it; /goal clear lets go of it.");
    public static final TextKey GOAL_LAST = TextKey.of("jsagents.goal.last",
            "/goal  shows the last one\n/goal clear  lets go of it");
    public static final TextKey GOAL_NONE = TextKey.of("jsagents.goal.none",
            "No goal is set. /goal and what you want to be so sets one: it is worked at until it is.");
    public static final TextKey ROUND = TextKey.of("jsagents.goal.nth", "Round %s");
    public static final TextKey HOLDING = TextKey.of("jsagents.goal.holding", "%s of %s");
    public static final TextKey SET_GOAL = TextKey.of("jsagents.goal.set", "Set a goal");
    public static final TextKey GOAL_RESUME = TextKey.of("jsagents.goal.resume", "Go on with the goal");
    public static final TextKey GOAL_LET_GO = TextKey.of("jsagents.goal.let_go", "Let go of the goal");
    public static final TextKey GOAL_TRY = TextKey.of("jsagents.goal.try", "Try \"/goal the shop never runs out of rail\"");

    public static final TextKey COMPACTING = TextKey.of("jsagents.memory.compacting", "Compacting...");
    public static final TextKey COMPACTING_OF = TextKey.of("jsagents.memory.compacting_of", "%s of %s messages");
    public static final TextKey KEPT = TextKey.of("jsagents.memory.kept", "What it kept");
    public static final TextKey KEPT_FROM = TextKey.of("jsagents.memory.kept_from", "from %s messages");
    public static final TextKey KEPT_TOKENS = TextKey.of("jsagents.memory.kept_tokens", "%s tokens, where there were %s");
    private static final TextKey ONCE = TextKey.of("jsagents.memory.once", "Compacted for the first time.");
    private static final TextKey TWICE = TextKey.of("jsagents.memory.twice", "Compacted for the second time.");
    private static final TextKey THRICE = TextKey.of("jsagents.memory.thrice", "Compacted for the third time.");
    private static final TextKey MANY = TextKey.of("jsagents.memory.many", "Compacted %s times by now.");
    public static final TextKey DULLER = TextKey.of("jsagents.memory.duller",
            "Each time it forgets a little, and gets a little duller.");
    public static final TextKey TRIES_NOW = TextKey.of("jsagents.memory.tries_now", "Tries now");
    public static final TextKey HELPERS_NOW = TextKey.of("jsagents.memory.helpers_now", "Helpers");
    public static final TextKey WAS = TextKey.of("jsagents.memory.was", "was %s");
    public static final TextKey CLEAR = TextKey.of("jsagents.memory.clear",
            "starts again with a clear head, and forgets the rest.");
    public static final TextKey TIP_CLEAR = TextKey.of("jsagents.memory.tip_clear", "gives it its wits back");
    public static final TextKey TIP_LARGER = TextKey.of("jsagents.memory.tip_larger", "a larger one forgets less");
    public static final TextKey COMPACTED = TextKey.of("jsagents.memory.compacted", "compacted %s times");
    public static final TextKey COMPACTED_ONCE = TextKey.of("jsagents.memory.compacted_once", "compacted once");
    public static final TextKey TIMES = TextKey.of("jsagents.memory.times", "%s, %s times");
    public static final TextKey TIMES_ONCE = TextKey.of("jsagents.memory.times_once", "%s, once");
    public static final TextKey COMPACT = TextKey.of("jsagents.memory.compact", "Compact");
    public static final TextKey CLEAR_HEAD = TextKey.of("jsagents.memory.clear_head", "Clear its head");
    public static final TextKey NOTHING_TO_COMPACT = TextKey.of("jsagents.memory.nothing",
            "There is nothing to compact yet.");
    private static final TextKey BRENT_ONCE = TextKey.of("jsagents.memory.brent_once",
            "Compacted once. It forgets a little each time.");
    private static final TextKey BRENT_MANY = TextKey.of("jsagents.memory.brent_many",
            "Compacted %s times. It forgets a little each time.");
    private static final TextKey GFT_ONCE = TextKey.of("jsagents.memory.gft_once", "Memory updated once");
    private static final TextKey GFT_MANY = TextKey.of("jsagents.memory.gft_many", "Memory updated %s times");
    private static final TextKey ORION_ONCE = TextKey.of("jsagents.memory.orion_once",
            "Its sky was folded once: the faintest stars went out.");
    private static final TextKey ORION_MANY = TextKey.of("jsagents.memory.orion_many",
            "Its sky was folded %s times: only the brightest stars are left.");
    public static final TextKey CLEAR_BUTTON = TextKey.of("jsagents.memory.clear_button", "Clear");

    private static final long MILLIS = 1_000L;
    private static final long MINUTE = 60L;

    private WorkTexts() {
    }

    /** What a mode is called. */
    public static String name(final Mode mode) {
        return AgentTexts.say(switch (mode) {
            case ASK -> ASK;
            case EDITS -> EDITS;
            case PLAN -> PLAN;
            case AUTO -> AUTO;
        });
    }

    /** What an agent does in it, in a few words. */
    public static String says(final Mode mode) {
        return AgentTexts.say(switch (mode) {
            case ASK -> ASK_SAYS;
            case EDITS -> EDITS_SAYS;
            case PLAN -> PLAN_SAYS;
            case AUTO -> AUTO_SAYS;
        });
    }

    /** A time as short as it can be said: {@code 14 s}, {@code 2 min 5 s}, {@code 1 h 12 min}. */
    public static String lasted(final long millis) {
        final long seconds = millis / MILLIS;
        final long minutes = seconds / MINUTE;
        if (minutes == 0L) {
            return AgentTexts.say(SECONDS, seconds);
        }
        if (minutes >= MINUTE) {
            return AgentTexts.say(HOURS, minutes / MINUTE, minutes % MINUTE);
        }
        return seconds % MINUTE == 0L ? AgentTexts.say(MINUTES, minutes)
                : AgentTexts.say(MINUTES_SECONDS, minutes, seconds % MINUTE);
    }

    /** The same to a tenth of a second, for what takes no longer than a few: {@code 0.4 s}. */
    public static String precisely(final long millis) {
        return millis >= MINUTE * MILLIS ? lasted(millis) : AgentTexts.say(SECONDS, millis / MILLIS + "."
                + millis % MILLIS / (MILLIS / 10L));
    }

    /** The same without the seconds, once there are minutes. */
    public static String roughly(final long millis) {
        final long minutes = millis / MILLIS / MINUTE;
        return minutes == 0L || minutes >= MINUTE ? lasted(millis) : AgentTexts.say(MINUTES, minutes);
    }

    /** What an answer took, once it is over, as that agent says it. */
    public static String took(final Brand brand, final long millis, final long tokens) {
        return AgentTexts.say(switch (brand) {
            case BRENT -> BRENT_TOOK;
            case GFT -> GFT_TOOK;
            case ORION -> ORION_TOOK;
        }, lasted(millis), Tokens.written(tokens));
    }

    /** How a goal stands, in a line: its round, how long it has been worked at and what that took. */
    public static String stands(final Goal goal) {
        return AgentTexts.say(switch (goal.state()) {
            case REACHED -> GOAL_REACHED;
            case GIVEN_UP -> GOAL_GIVEN_UP;
            case PAUSED -> GOAL_PAUSED;
            case SETTING, WORKING, CHECKING -> GOAL_ROUND;
        }, Math.max(1, goal.round()), roughly(goal.lasted(System.currentTimeMillis())), Tokens.written(goal.tokens()));
    }

    /** That the conversation was pressed, and for which time. */
    public static String pressed(final Entry.Compacted entry) {
        return switch (entry.times()) {
            case 1 -> AgentTexts.say(ONCE);
            case 2 -> AgentTexts.say(TWICE);
            case 3 -> AgentTexts.say(THRICE);
            default -> AgentTexts.say(MANY, entry.times());
        };
    }

    /** What a window says of a conversation pressed that many times, as its agent's house would. */
    public static String forgets(final Brand brand, final int times) {
        return times == 1 ? AgentTexts.say(switch (brand) {
            case BRENT -> BRENT_ONCE;
            case GFT -> GFT_ONCE;
            case ORION -> ORION_ONCE;
        }) : AgentTexts.say(switch (brand) {
            case BRENT -> BRENT_MANY;
            case GFT -> GFT_MANY;
            case ORION -> ORION_MANY;
        }, times);
    }
}
