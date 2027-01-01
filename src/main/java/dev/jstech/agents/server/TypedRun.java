/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import dev.jstech.computers.api.machine.IPrompt;
import dev.jstech.computers.api.machine.ITypedLine;
import dev.jstech.computers.api.machine.WalletSecrets;
import dev.jstech.computers.program.cli.CliLine;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/**
 * A line typed at a window of a computer's prompt, for as long as what it started goes on: what is typed to it as it
 * asks for a line, and what it printed since somebody last looked.
 */
final class TypedRun {

    private final IntFunction<IPrompt> prompts;
    private final int window;
    private final ITypedLine typed;
    private final Deque<String> input;
    private String note = "";
    /* What it had printed when it was last told, by which what is new is known. */
    private List<CliLine> told = List.of();
    /* The ticks before it is looked at again whether it asks for more, once it was given a line. */
    private int rests;

    /* The most letters of what a line printed that are told at once. */
    private static final int MOST_PRINTED = 16_000;
    private static final int REST = 5;

    /**
     * @param prompts the computer's prompt in each of its windows, asked for as something is typed; null when it may
     *                not be typed at now
     * @param window  the window it was typed at
     * @param typed   the line, followed to its end
     * @param input   what to type to what it started, a line each time it asks for one
     */
    TypedRun(final IntFunction<IPrompt> prompts, final int window, final ITypedLine typed, final List<String> input) {
        this.prompts = prompts;
        this.window = window;
        this.typed = typed;
        this.input = new ArrayDeque<>(input);
    }

    int window() {
        return window;
    }

    /**
     * Goes on a tick, whether there is another: it is given what it asks for, and one that asks and has nothing left
     * to be given is stopped, since nobody is there to answer it.
     */
    boolean goesOn() {
        if (typed.end() != ITypedLine.End.GOING) {
            return false;
        }
        if (rests > 0) {
            rests--;
            return true;
        }
        if (!typed.asking()) {
            return true;
        }
        final IPrompt at = input.isEmpty() ? null : prompts.apply(window);
        if (at == null) {
            typed.stop();
            note = "(it asked something and waited for an answer, so it was stopped)";
            return false;
        }
        at.type(input.poll());
        rests = REST;
        return true;
    }

    /** Stops what it started, which is then said to have been. */
    void stop() {
        if (typed.end() == ITypedLine.End.GOING) {
            typed.stop();
        }
    }

    /** Stops it for that reason. */
    void stop(final String why) {
        stop();
        note = why;
    }

    /** Whether it came to its own end, and nothing went wrong. */
    boolean well() {
        return typed.end() == ITypedLine.End.DONE;
    }

    /** What there is to say of how it ended, where its own words do not; empty for nothing. */
    String note() {
        return !note.isEmpty() ? note : typed.end() == ITypedLine.End.STOPPED ? "(it was stopped before it finished)"
                : "";
    }

    /** All it printed so far. */
    List<CliLine> printed() {
        return typed.printed();
    }

    /** Whether it printed that since it was last told, whatever its case. */
    boolean says(final String words) {
        return words(fresh()).toLowerCase(Locale.ROOT).contains(words.toLowerCase(Locale.ROOT));
    }

    /** What it printed since this was last asked, the end of it when that is much; it counts as told from now on. */
    String tell() {
        final String printed = WalletSecrets.hidden(words(fresh()));
        told = typed.printed();
        return printed.length() <= MOST_PRINTED ? printed
                : "(the beginning is left out)\n" + printed.substring(printed.length() - MOST_PRINTED);
    }

    /* A line drawn over its last one is new again; where the first lines were let go, all there is may be. */
    private List<CliLine> fresh() {
        final List<CliLine> now = typed.printed();
        final int before = told.size() - 1;
        if (before < 0 || now.size() < told.size() || !now.subList(0, before).equals(told.subList(0, before))) {
            return now;
        }
        return now.subList(now.get(before).equals(told.getLast()) ? before + 1 : before, now.size());
    }

    private static String words(final List<CliLine> lines) {
        return lines.stream().map(CliLine::text).map(each -> each + "\n").collect(Collectors.joining());
    }
}
