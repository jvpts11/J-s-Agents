/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.client.link.DutyShelf;
import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.duty.Hears;
import dev.jstech.agents.model.Effort;
import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;
import java.util.Map;

/** What the windows and the terminals say of how hard an agent tries, and of those left at work. */
@TextHolder
public final class DutyTexts {

    public static final TextKey EFFORT = TextKey.of("jsagents.effort", "Effort");
    private static final TextKey LOW = TextKey.of("jsagents.effort.low", "Low");
    private static final TextKey MEDIUM = TextKey.of("jsagents.effort.medium", "Medium");
    private static final TextKey HIGH = TextKey.of("jsagents.effort.high", "High");
    private static final TextKey EXTRA = TextKey.of("jsagents.effort.extra", "Extra");
    private static final TextKey MAX = TextKey.of("jsagents.effort.max", "Max");

    public static final TextKey AT_WORK = TextKey.of("jsagents.work.title", "At work");
    public static final TextKey NONE = TextKey.of("jsagents.work.none", "Nobody is at work on their own.");
    public static final TextKey NONE_HOW = TextKey.of("jsagents.work.none_how",
            "Ask for it in a chat: it proposes, you say yes, and it goes on after you leave.");
    public static final TextKey BEGIN = TextKey.of("jsagents.work.begin", "Leave one at work");
    public static final TextKey BEGIN_WORDS = TextKey.of("jsagents.work.begin_words",
            "Leave an agent at work on this computer that ");
    public static final TextKey COUNT = TextKey.of("jsagents.work.count", "Yours and this computer's: %s");
    public static final TextKey ON = TextKey.of("jsagents.work.on", "on %s");
    public static final TextKey HERE = TextKey.of("jsagents.work.here", "on this computer");
    public static final TextKey EVERY = TextKey.of("jsagents.work.every", "every %s min");
    public static final TextKey LETTERS = TextKey.of("jsagents.work.letters", "for letters");
    public static final TextKey HEARS = TextKey.of("jsagents.work.hears", "Answers");
    private static final TextKey HEARS_NOBODY = TextKey.of("jsagents.work.hears.nobody", "nobody");
    private static final TextKey HEARS_MINE = TextKey.of("jsagents.work.hears.mine", "your own agents");
    private static final TextKey HEARS_NETWORK = TextKey.of("jsagents.work.hears.network",
            "agents of this network; to other players' it only tells what the stock shows");
    private static final TextKey HEARS_ANYBODY = TextKey.of("jsagents.work.hears.anybody",
            "anybody who reaches it; to strangers it only tells what the stock shows");
    public static final TextKey AWAY = TextKey.of("jsagents.work.away", "Without you");
    private static final TextKey AWAY_SERVER = TextKey.of("jsagents.work.away.server",
            "this server's provider answers for it");
    private static final TextKey AWAY_WAITS = TextKey.of("jsagents.work.away.waits", "it waits for you to be back");
    public static final TextKey HELD = TextKey.of("jsagents.work.held", "paused at its computer");
    public static final TextKey ASKED = TextKey.of("jsagents.work.asked", "questions: %s, tokens: about %s");
    public static final TextKey WITHDRAW = TextKey.of("jsagents.work.withdraw", "Take back all your leaves (%s)");
    public static final TextKey WAKES = TextKey.of("jsagents.work.wakes", "Wakes");
    public static final TextKey MAY = TextKey.of("jsagents.work.may", "May type");
    public static final TextKey MAY_NOTHING = TextKey.of("jsagents.work.may_nothing", "no commands");
    public static final TextKey WRITES = TextKey.of("jsagents.work.writes", "Reads, writes");
    public static final TextKey OWN_FOLDER = TextKey.of("jsagents.work.own_folder", "its own folder");
    public static final TextKey AWAKE = TextKey.of("jsagents.work.awake", "at it now");
    public static final TextKey PAUSED = TextKey.of("jsagents.work.paused", "paused");
    public static final TextKey OFF = TextKey.of("jsagents.work.off", "its computer is off");
    public static final TextKey NOT_YET = TextKey.of("jsagents.work.not_yet", "has not woken yet");
    public static final TextKey JUST_NOW = TextKey.of("jsagents.work.just_now", "just now");
    public static final TextKey AGO = TextKey.of("jsagents.work.ago", "%s min ago");
    public static final TextKey PAUSE = TextKey.of("jsagents.work.pause", "Pause");
    public static final TextKey RESUME = TextKey.of("jsagents.work.resume", "Resume");
    public static final TextKey WAKE = TextKey.of("jsagents.work.wake", "Wake now");
    public static final TextKey RETIRE = TextKey.of("jsagents.work.retire", "Take off");
    public static final TextKey SURE = TextKey.of("jsagents.work.sure", "Sure?");
    public static final TextKey BACK = TextKey.of("jsagents.work.back", "Back");

    private static final Map<Effort, TextKey> EFFORTS = Map.of(Effort.LOW, LOW, Effort.MEDIUM, MEDIUM, Effort.HIGH,
            HIGH, Effort.EXTRA, EXTRA, Effort.MAX, MAX);

    private DutyTexts() {
    }

    /** That effort's name. */
    public static String effort(final Effort effort) {
        return AgentTexts.say(EFFORTS.get(effort));
    }

    /** What wakes it: a number of minutes, letters, or both. */
    public static String wakes(final int every, final Hears hears) {
        final String clock = every == 0 ? "" : AgentTexts.say(EVERY, every);
        return clock.isEmpty() ? AgentTexts.say(LETTERS) : hears == Hears.NOBODY ? clock
                : clock + ", " + AgentTexts.say(LETTERS);
    }

    /** Whom it answers. */
    public static String hears(final Hears hears) {
        return AgentTexts.say(switch (hears) {
            case NOBODY -> HEARS_NOBODY;
            case MINE -> HEARS_MINE;
            case NETWORK -> HEARS_NETWORK;
            case ANYBODY -> HEARS_ANYBODY;
        });
    }

    /** Who answers for it while its player is not there. */
    public static String away(final boolean byServer) {
        return AgentTexts.say(byServer ? AWAY_SERVER : AWAY_WAITS);
    }

    /** How it stands now, in a few words. */
    public static String stands(final DutyShelf.Seen duty) {
        return !duty.up() ? AgentTexts.say(OFF) : duty.awake() ? AgentTexts.say(AWAKE)
                : duty.held() ? AgentTexts.say(HELD) : !duty.on() ? AgentTexts.say(PAUSED)
                : wakes(duty.every(), duty.hears());
    }

    /** What it may type, or that it may type nothing. */
    public static String may(final Duty duty) {
        return duty.commands().isEmpty() ? AgentTexts.say(MAY_NOTHING) : String.join(", ", duty.commands());
    }

    /** Where it may write. */
    public static String writes(final Duty duty) {
        return AgentTexts.say(OWN_FOLDER) + (duty.folders().isEmpty() ? "" : ", " + String.join(", ", duty.folders()));
    }
}
