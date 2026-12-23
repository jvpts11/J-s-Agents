/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import dev.jstech.agents.model.Brand;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * What the player let an agent do without asking again, for as long as one conversation is open. It begins with
 * nothing but reading the folder the agent was opened in; every change and every command is asked about until the
 * player says otherwise, and nothing said here is ever kept.
 */
public final class Permissions {

    private final Set<String> commands = new HashSet<>();
    private final Set<String> readable = new HashSet<>();
    private final Set<String> writable = new HashSet<>();
    private final Set<String> writesTo = new HashSet<>();
    private boolean edits;
    private boolean letters;
    private boolean screen;

    /** @param folder the folder the agent works in, whose files it reads without asking; empty for none */
    public Permissions(final String folder) {
        if (!folder.isBlank()) {
            readable.add(tidy(folder));
        }
    }

    /** Whether the player has to be asked before that, its path whole. */
    public boolean asks(final Act act) {
        return switch (act) {
            case Act.ListFiles list -> !reads(list.path());
            case Act.ReadFile read -> !reads(read.path());
            case Act.SearchFiles search -> !reads(search.path());
            case Act.WriteFile write -> !edits && !within(writable, write.path());
            case Act.EditFile edit -> !edits && !within(writable, edit.path());
            case Act.MakeFolder make -> !edits && !within(writable, make.path());
            // A file deleted is not one changed: letting an agent edit does not let it do that.
            case Act.DeleteFile ignored -> true;
            case Act.RunCommand run -> !commands.containsAll(CommandWords.of(run.command()));
            case Act.SeeScreen ignored -> !screen;
            case Act.MakePicture ignored -> false;
            case Act.PresentPlan ignored -> true;
            case Act.Delegate ignored -> false;
            case Act.ListAgents ignored -> false;
            // The agents of this computer are the player's as much as this one is; a deployed one is somebody else.
            case Act.AskAgent ask -> !letters && !colleague(ask.to())
                    && !writesTo.contains(ask.to().toLowerCase(Locale.ROOT));
            case Act.Deploy ignored -> true;
            case Act.Retire ignored -> true;
            case Act.Report ignored -> false;
            case Act.Unreadable ignored -> false;
        };
    }

    /** Whether the player may say not to be asked about such a thing again. */
    public static boolean canBeForGood(final Act act) {
        return !(act instanceof Act.DeleteFile || act instanceof Act.PresentPlan || act instanceof Act.Deploy
                || act instanceof Act.Retire);
    }

    /** The player said yes, and not to ask again for things like it. */
    public void forGood(final Act act) {
        switch (act) {
            case Act.ListFiles list -> readable.add(tidy(list.path()));
            case Act.ReadFile read -> readable.add(tidy(parent(read.path())));
            case Act.SearchFiles search -> readable.add(tidy(search.path()));
            case Act.WriteFile ignored -> edits = true;
            case Act.EditFile ignored -> edits = true;
            case Act.MakeFolder ignored -> edits = true;
            case Act.RunCommand run -> {
                commands.addAll(CommandWords.of(run.command()));
                commands.remove(CommandWords.HIDDEN);
            }
            case Act.SeeScreen ignored -> screen = true;
            case Act.AskAgent ask -> writesTo.add(ask.to().toLowerCase(Locale.ROOT));
            default -> {
                // Asked about every time.
            }
        }
    }

    /** Lets it write to any other agent without asking. */
    public void letters() {
        letters = true;
    }

    /** Lets it read and write in that folder and the ones in it without asking. */
    public void folder(final String path) {
        readable.add(tidy(path));
        writable.add(tidy(path));
    }

    /** Lets it type those commands without asking, by the words {@link CommandWords} knows them by. */
    public void commands(final Collection<String> words) {
        words.stream().map(each -> each.strip().toLowerCase(Locale.ROOT)).filter(each ->
                !each.equals(CommandWords.HIDDEN)).forEach(commands::add);
    }

    /** Lets it edit files without asking, or has it ask again. */
    public void edits(final boolean free) {
        edits = free;
    }

    /** Lets it look at the screen without asking, or has it ask again. */
    public void screen(final boolean free) {
        screen = free;
    }

    private boolean reads(final String path) {
        return within(readable, path);
    }

    private static boolean colleague(final String name) {
        return Arrays.stream(Brand.values()).anyMatch(each -> each.id().equalsIgnoreCase(name.strip()));
    }

    private static boolean within(final Set<String> folders, final String path) {
        final String wanted = tidy(path);
        return folders.stream().anyMatch(folder -> wanted.equals(folder)
                || wanted.startsWith(folder.endsWith("/") ? folder : folder + "/"));
    }

    private static String parent(final String path) {
        final String tidy = path.replace('\\', '/');
        final int slash = tidy.lastIndexOf('/');
        return slash <= 0 ? tidy.substring(0, slash + 1) : tidy.substring(0, slash);
    }

    /*
     * One way of writing a path, with what steps back in it worked out: a file named through the folder allowed and
     * back out of it ("notes/../../etc") is where it is, not where it begins.
     */
    private static String tidy(final String path) {
        return Paths.tidy(path).toLowerCase(Locale.ROOT);
    }
}
