/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Paths;

/** What came of an act in the words the model is told it, and an act in a few words for a line of its own. */
public final class Telling {

    private Telling() {
    }

    /** What the model is told: a file with its lines numbered, and the rest as it came. */
    static String of(final Act act, final IHands.Outcome outcome) {
        return act instanceof Act.ReadFile read && outcome.ok() ? numbered(outcome.text(), read.from(), read.lines())
                : outcome.text();
    }

    /**
     * Where what came of an act comes from, for it to be told apart as the words of whoever wrote them; empty for one
     * the mod itself tells the outcome of.
     */
    static String source(final Act act, final String folder) {
        return switch (act) {
            case Act.ReadFile read -> "file " + Paths.from(folder, read.path());
            case Act.ListFiles list -> "list of the folder " + orName(Paths.from(folder, list.path()), folder);
            case Act.SearchFiles search -> "search in the folder " + orName(Paths.from(folder, search.path()), folder);
            case Act.RunCommand run -> "what the command " + run.command() + " printed";
            case Act.CheckRun check -> "what the command in the background, number " + check.run() + ", printed";
            case Act.SeeWindow window -> window.title().isEmpty() ? "names of the windows open" : "a window open";
            case Act.LookUp ignored -> "the game's manuals";
            case Act.ListAgents ignored -> "list of the agents";
            case Act.AskAgent ask -> "answer of the agent " + ask.to();
            default -> "";
        };
    }

    /** What an act does, briefly, its path as it reads from {@code folder}: what it names is never translated. */
    public static String brief(final Act act, final String folder) {
        return switch (act) {
            case Act.ListFiles list -> orName(Paths.from(folder, list.path()), folder);
            case Act.ReadFile read -> Paths.from(folder, read.path());
            case Act.SearchFiles search -> "\"" + search.text() + "\" in "
                    + orName(Paths.from(folder, search.path()), folder);
            case Act.WriteFile write -> Paths.from(folder, write.path());
            case Act.EditFile edit -> Paths.from(folder, edit.path());
            case Act.DeleteFile delete -> Paths.from(folder, delete.path());
            case Act.MakeFolder make -> Paths.from(folder, make.path());
            case Act.RunCommand run -> run.command();
            case Act.CheckRun check -> Integer.toString(check.run());
            case Act.SeeWindow window -> window.title();
            case Act.MakePicture picture -> picture.name();
            case Act.Delegate delegate -> delegate.task();
            case Act.SeeScreen ignored -> "";
            case Act.LookUp look -> "\"" + look.words() + "\"";
            case Act.ListAgents ignored -> "";
            case Act.AskAgent ask -> ask.to();
            case Act.Deploy deploy -> deploy.duty().name();
            case Act.Retire retire -> retire.name();
            case Act.Report report -> report.words();
            case Act.PresentPlan ignored -> "";
            case Act.Unreadable wrong -> wrong.why();
        };
    }

    /* The path as it reads from the folder; the folder's own name where it is that one. */
    private static String orName(final String path, final String folder) {
        if (!path.isEmpty()) {
            return path;
        }
        final String name = Paths.name(folder);
        return name.isEmpty() ? folder : name;
    }

    private static String numbered(final String text, final int from, final int count) {
        if (text.isEmpty()) {
            return "(the file is empty)";
        }
        final String[] lines = text.split("\n", -1);
        final int all = text.endsWith("\n") ? lines.length - 1 : lines.length;
        final int first = Math.max(1, from);
        final int last = count <= 0 ? all : (int) Math.min(all, (long) first + count - 1L);
        if (first > all) {
            return "(the file has " + all + " lines)";
        }
        final StringBuilder out = new StringBuilder();
        for (int at = first; at <= last; at++) {
            out.append(String.format("%5d  ", at)).append(lines[at - 1]).append('\n');
        }
        return out.toString();
    }
}
