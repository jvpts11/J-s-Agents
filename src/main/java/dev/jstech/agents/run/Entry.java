/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Diff;
import dev.jstech.agents.act.Drawing;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.talk.Piece;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import org.jetbrains.annotations.Nullable;

/** One thing a conversation shows, as it stands now: what is still going on in it changes as it goes. */
public abstract sealed class Entry {

    private Entry() {
    }

    /** The player's words, with the names of what they attached and the screen they showed. */
    public static final class Said extends Entry {

        private final String words;
        private final List<String> attached;
        @Nullable
        private final Piece.Picture screen;

        Said(final String words, final List<String> attached, @Nullable final Piece.Picture screen) {
            this.words = words;
            this.attached = List.copyOf(attached);
            this.screen = screen;
        }

        public String words() {
            return words;
        }

        public List<String> attached() {
            return attached;
        }

        /** The computer's screen as it was shown with these words, while the conversation it was shown in is open. */
        public Optional<Piece.Picture> screen() {
            return Optional.ofNullable(screen);
        }
    }

    /** The agent's words, growing while it writes. */
    public static final class Wrote extends Entry {

        private final StringBuilder words = new StringBuilder();

        Wrote(final String words) {
            this.words.append(words);
        }

        void more(final String some) {
            words.append(some);
        }

        public String words() {
            return words.toString();
        }
    }

    /** Something the agent did, or was about to. */
    public static final class Did extends Entry {

        private final Act act;
        @Nullable
        private Diff diff;
        private State state;
        private String outcome = "";
        /* Counted once, as it comes: it may be a whole file, and what shows it asks again at every frame. */
        private long lines;
        private long filled;
        private List<String> last = List.of();
        private long beganAt;
        private long took = NEVER;

        private static final int LAST = 12;
        private static final long NEVER = -1L;
        private static final long MILLION = 1_000_000L;

        /** How far it got. */
        public enum State {
            /** The player is asked about it, or it waits its turn. */
            WAITING,
            RUNNING,
            DONE,
            FAILED,
            /** The player said no. */
            DENIED,
            /** The player is still planning: it was not done, and nobody said it may not be done later. */
            NOT_NOW
        }

        Did(final Act act, final State state) {
            this.act = act;
            this.state = state;
        }

        void now(final State fresh) {
            if (fresh == State.RUNNING) {
                beganAt = System.nanoTime();
            }
            state = fresh;
        }

        void changes(final Diff fresh) {
            diff = fresh;
        }

        void came(final State fresh, final String what) {
            if (state == State.RUNNING && fresh != State.RUNNING) {
                took = System.nanoTime() - beganAt;
            }
            state = fresh;
            outcome = what;
            lines = what.lines().count();
            filled = what.lines().filter(line -> !line.isBlank()).count();
            last = what.lines().skip(Math.max(0L, lines - LAST)).toList();
        }

        public Act act() {
            return act;
        }

        public State state() {
            return state;
        }

        /** What it gave, or why it was not done; empty until it is over. */
        public String outcome() {
            return outcome;
        }

        /** How many lines that is. */
        public long lines() {
            return lines;
        }

        /** How many of them say anything. */
        public long filled() {
            return filled;
        }

        /** The last of them, no more than {@code most}: of a command they are the ones that say how it went. */
        public List<String> last(final int most) {
            return last.subList(Math.max(0, last.size() - most), last.size());
        }

        /** How long it took, in milliseconds; empty while it goes on, and in a conversation read from the disk. */
        public OptionalLong took() {
            return took == NEVER ? OptionalLong.empty() : OptionalLong.of(took / MILLION);
        }

        /** What it changes in its file; none for what changes no file, and in a conversation read from the disk. */
        public Optional<Diff> diff() {
            return Optional.ofNullable(diff);
        }
    }

    /** The plan the agent laid before the player. */
    public static final class Planned extends Entry {

        private final List<String> steps;
        private boolean taken;

        Planned(final List<String> steps, final boolean taken) {
            this.steps = List.copyOf(steps);
            this.taken = taken;
        }

        void take() {
            taken = true;
        }

        public List<String> steps() {
            return steps;
        }

        /** Whether the player took it. */
        public boolean taken() {
            return taken;
        }
    }

    /** The helpers the agent handed work to at once. */
    public static final class Helpers extends Entry {

        private final List<Helper> all;

        Helpers(final List<Helper> all) {
            this.all = all;
        }

        public List<Helper> all() {
            return List.copyOf(all);
        }
    }

    /** One helper: what it is called, what it was told to do, and how far it is. */
    public static final class Helper {

        private final Kind kind;
        private final String name;
        private final String task;
        private String doing;
        private Did.State state = Did.State.RUNNING;

        /** What it is to the agent it works for. */
        public enum Kind {
            /** One of its own, called what the agent called it. */
            HELPER,
            /** Another agent of the computer. */
            AGENT,
            /** Whoever looks over what it did; it has no name nor task of its own to show. */
            REVIEW,
            /** Whoever looks whether a goal is reached; it has none either. */
            CHECK
        }

        Helper(final Kind kind, final String name, final String task) {
            this.kind = kind;
            this.name = name;
            this.task = task;
            this.doing = task;
        }

        void does(final String what) {
            doing = what;
        }

        void over(final Did.State fresh) {
            state = fresh;
        }

        public Kind kind() {
            return kind;
        }

        public String name() {
            return name;
        }

        public String task() {
            return task;
        }

        /** What it is doing now, or did last. */
        public String doing() {
            return doing;
        }

        public Did.State state() {
            return state;
        }
    }

    /** A picture the agent made. */
    public static final class Drew extends Entry {

        private final String name;
        private final Drawing drawing;

        Drew(final String name, final Drawing drawing) {
            this.name = name;
            this.drawing = drawing;
        }

        /** Its file's name, with no ending. */
        public String name() {
            return name;
        }

        public Drawing drawing() {
            return drawing;
        }
    }

    /** The conversation was pressed into the agent's memory, or is being. */
    public static final class Compacted extends Entry {

        private final int times;
        private final int messages;
        private final long before;
        @Nullable
        private final Budget was;
        private final int expected;
        private final StringBuilder notes = new StringBuilder();
        private boolean over;
        private long after;
        @Nullable
        private Budget now;

        private static final int LETTERS = 4;

        /** @param before how many tokens of its own the agent held until then */
        Compacted(final int times, final int messages, final long before, final Budget was) {
            this.times = times;
            this.messages = messages;
            this.before = before;
            this.was = was;
            this.expected = Math.max(1, was.memory() * LETTERS / 2);
        }

        /** One of a conversation read from a disk, of which only the notes are known. */
        Compacted(final int times) {
            this.times = times;
            this.messages = 0;
            this.before = 0L;
            this.was = null;
            this.expected = 1;
        }

        void more(final String some) {
            notes.append(some);
        }

        void over(final String whole) {
            notes.setLength(0);
            notes.append(whole.strip());
            over = true;
        }

        void over(final String whole, final long left, final Budget fresh) {
            over(whole);
            after = left;
            now = fresh;
        }

        /** How many times it was done by now, this one among them. */
        public int times() {
            return times;
        }

        /** Out of how many messages; 0 where that is not known any more. */
        public int messages() {
            return messages;
        }

        /** How far it is, from 0 to 1: a guess until it is over, for nobody knows how long the notes will be. */
        public double done() {
            return over ? 1.0 : Math.min(0.97, notes.length() / (double) expected);
        }

        /** Whether it is over. */
        public boolean isOver() {
            return over;
        }

        /** What the agent wrote down, as far as it came. */
        public String notes() {
            return notes.toString();
        }

        /** How many tokens of its own it held before, and holds since; 0 where that is not known any more. */
        public long before() {
            return before;
        }

        public long after() {
            return after;
        }

        /** What it took on for one answer before, and does since; empty until it is over, and where nobody knows. */
        public Optional<Budget> was() {
            return Optional.ofNullable(was);
        }

        public Optional<Budget> now() {
            return Optional.ofNullable(now);
        }
    }

    /** A round of work at a goal, whose steps follow it. */
    public static final class Round extends Entry {

        private final int number;
        private String did = "";
        private String moved = "";
        private int holding;
        private int checks;
        private boolean over;

        Round(final int number) {
            this.number = number;
        }

        void over(final String what, final String how, final Goal goal) {
            did = what;
            moved = how;
            holding = goal.holding();
            checks = goal.checks().size();
            over = true;
        }

        public int number() {
            return number;
        }

        public boolean isOver() {
            return over;
        }

        /** What the agent did in it, in a sentence of its own. */
        public String did() {
            return did;
        }

        /** What that changed: what shows the check that came to hold, or the one that does not yet. */
        public String moved() {
            return moved;
        }

        /** How many of the goal's checks held at its end, and out of how many. */
        public int holding() {
            return holding;
        }

        public int checks() {
            return checks;
        }
    }

    /** There is no answer, and why. */
    public static final class Failed extends Entry {

        private final Failure failure;

        Failed(final Failure failure) {
            this.failure = failure;
        }

        public Failure failure() {
            return failure;
        }
    }

    /** Something to know about how an answer ended. */
    public static final class Noted extends Entry {

        private final Note note;

        /** What there is to know. */
        public enum Note {
            /** The player stopped it. */
            STOPPED,
            /** The game went while the agent was at work: what was done until then is in the conversation. */
            CUT_SHORT,
            /** It ran into the most an answer takes. */
            CUT,
            /** The provider would not let its model answer this. */
            DECLINED,
            /** It answered with nothing. */
            SILENT,
            /** It took as many steps as the server gives one question. */
            TOO_MANY_STEPS,
            /** It asked for the same thing again and again, to no end, and was stopped. */
            GOING_ROUND,
            /** Every check of its goal holds. */
            GOAL_REACHED,
            /** Its goal was given up: it cannot be reached, or nothing moved any more. */
            GOAL_GIVEN_UP,
            /** The computer did not take the conversation: it is tried again, its disk being full for one. */
            NOT_KEPT,
            /** Part of the conversation could not be read, so it goes on as another one beside what is there. */
            NOT_WHOLE,
            /** Somebody else may have changed the conversation, so it is given to the agent as a text and no more. */
            NOT_YOURS,
            /** Somebody else may have changed the project, so what it says is left out until the player saves it. */
            PROJECT_CHANGED
        }

        Noted(final Note note) {
            this.note = note;
        }

        public Note note() {
            return note;
        }
    }
}
