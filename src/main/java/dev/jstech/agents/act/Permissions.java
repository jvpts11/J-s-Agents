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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;

/**
 * What the player let an agent do without asking again, for as long as one conversation is open: by the {@link Mode}
 * it works in, and by each leave given on the way. It begins with nothing but reading the folder the agent was opened
 * in; every change and every command is asked about until the player says otherwise, and nothing said here is ever kept.
 */
public final class Permissions {

    private final Set<String> commands = new HashSet<>();
    /* The commands the computer has, by which a word that is none of them is known to run a file; empty for unknown. */
    private final Set<String> known = new HashSet<>();
    private final Set<String> readable = new HashSet<>();
    private final Set<String> writable = new HashSet<>();
    private final Set<String> writesTo = new HashSet<>();
    /* The folder the agent works in, or empty for none. */
    private final String work;
    private Mode mode = Mode.ASK;
    private boolean edits;
    private boolean letters;
    private boolean screen;
    private boolean pictures;
    /* Which agents of this computer are answered by whoever answers this one: what they are told goes nowhere new. */
    private Predicate<String> near = name -> true;
    /* The leaves given since a stranger's words were read, the only ones that count then; null while none were. */
    @Nullable
    private Permissions since;

    /* What still goes without asking after a stranger's words, where there is leave for it: a look at the network. */
    private static final Set<String> LOOKING = Set.of("iql query");
    /* What the agents keep of their own talks, which one of them does not read of another's as it reads a folder. */
    private static final List<String> KEPT = List.of("/.brent", "/.gft", "/.orion");
    /*
     * Where a computer keeps its system, its services and who may reach it from afar. Leave to change files, or a
     * whole disk, is no leave to change these: only a folder of theirs given by its own name is.
     */
    private static final List<String> SYSTEM = List.of("/etc", "/usr", "/var", "/boot", "/bin", "/sbin", "/lib",
            "/library", "/system", "c:/programdata", "c:/frames", "c:/windows", "c:/program files", "c:/services",
            "c:/autoexec.bat", "c:/config.sys");

    /** @param folder the folder the agent works in, whose files it reads without asking; empty for none */
    public Permissions(final String folder) {
        work = folder.isBlank() ? "" : tidy(folder);
        if (!work.isEmpty()) {
            readable.add(work);
        }
    }

    /**
     * Whether the player has to be asked before that, its path whole. One set to go on by itself asks about nothing,
     * whatever it has read: its player chose that, and may be away.
     */
    public boolean asks(final Act act) {
        if (mode == Mode.AUTO) {
            return false;
        }
        return since != null && telling(act) && !atHome(act) ? since.wants(act) : wants(act);
    }

    /** How much it does before it asks. */
    public Mode mode() {
        return mode;
    }

    /** Sets how much it does before it asks; the leaves given on the way stand whatever it is. */
    public void mode(final Mode fresh) {
        mode = fresh;
    }

    private boolean wants(final Act act) {
        return switch (act) {
            case Act.ListFiles list -> !reads(list.path());
            case Act.ReadFile read -> !reads(read.path());
            case Act.SearchFiles search -> !reads(search.path());
            case Act.WriteFile write -> !writes(write.path());
            case Act.EditFile edit -> !writes(edit.path());
            case Act.MakeFolder make -> !writes(make.path());
            // A file deleted is not one changed: letting an agent edit does not let it do that.
            case Act.DeleteFile ignored -> true;
            // While it plans nothing but a look is let run at all, so one in its own folder needs no asking.
            case Act.RunCommand run -> !(mode == Mode.PLAN && CommandWords.onlyLooks(run.command())
                    && run.input().isEmpty() && inside(run)) && !types(words(run));
            case Act.SeeScreen ignored -> !screen;
            // What the windows there are called tells no more than the panel they stand on does.
            case Act.SeeWindow window -> !screen && !window.title().isEmpty();
            // The command was let run already; to look at it, wait for it or stop it adds nothing to that.
            case Act.CheckRun ignored -> false;
            case Act.MakePicture picture -> picture.paid() && !pictures;
            case Act.PresentPlan ignored -> true;
            // The agents of this computer are the player's as much as this one is; a deployed one is somebody else.
            case Act.AskAgent ask -> !letters && !(colleague(ask.to()) && near.test(ask.to()))
                    && !writesTo.contains(ask.to().toLowerCase(Locale.ROOT));
            case Act.Deploy ignored -> true;
            case Act.Retire ignored -> true;
            case Act.LookUp ignored -> false;
            case Act.Delegate ignored -> false;
            case Act.ListAgents ignored -> false;
            case Act.Report ignored -> false;
            case Act.Unreadable ignored -> false;
        };
    }

    /** Whether the player may say not to be asked about such a thing again. */
    public static boolean canBeForGood(final Act act) {
        if (act instanceof Act.RunCommand run) {
            return words(run).stream().allMatch(each -> CommandWords.lasting(each) || CommandWords.makes(each));
        }
        final String changed = act instanceof Act.WriteFile write ? write.path() : act instanceof Act.EditFile edit
                ? edit.path() : act instanceof Act.MakeFolder make ? make.path() : "";
        return !(act instanceof Act.DeleteFile || act instanceof Act.PresentPlan || act instanceof Act.Deploy
                || act instanceof Act.Retire) && !system(tidy(changed));
    }

    /** The player said yes, and not to ask again for things like it. */
    public void forGood(final Act act) {
        if (since != null) {
            since.forGood(act);
        }
        switch (act) {
            case Act.ListFiles list -> readable.add(tidy(list.path()));
            case Act.ReadFile read -> readable.add(tidy(parent(read.path())));
            case Act.SearchFiles search -> readable.add(tidy(search.path()));
            case Act.WriteFile ignored -> edits = true;
            case Act.EditFile ignored -> edits = true;
            case Act.MakeFolder ignored -> edits = true;
            case Act.RunCommand run -> words(run).stream().filter(each ->
                    CommandWords.lasting(each) || CommandWords.makes(each)).forEach(commands::add);
            case Act.SeeScreen ignored -> screen = true;
            case Act.SeeWindow ignored -> screen = true;
            case Act.MakePicture ignored -> pictures = true;
            case Act.AskAgent ask -> writesTo.add(ask.to().toLowerCase(Locale.ROOT));
            default -> {
                // Asked about every time.
            }
        }
    }

    /**
     * Says which agents of this computer, by their names, are answered by the same provider as this one. Any other's
     * is somebody the player was not asked about, so what it is told is asked about first.
     */
    public void near(final Predicate<String> which) {
        near = which;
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
                !each.equals(CommandWords.HIDDEN) && !CommandWords.tooWide(each)).forEach(commands::add);
    }

    /**
     * Tells it which commands the computer has. A word that is none of them runs a file of that name, which the agent
     * may have written, so leave for it says nothing: only a file named whole, with its ending, can be let run.
     */
    public void known(final Collection<String> words) {
        known.clear();
        words.forEach(each -> known.add(each.toLowerCase(Locale.ROOT)));
    }

    /** Lets it edit files without asking, or has it ask again. */
    public void edits(final boolean free) {
        edits = free;
    }

    /**
     * Has it asked again about everything that changes something or tells somebody something, whatever leave there is:
     * it has read what a stranger wrote, and what it wants now may be what the stranger wants. False once its player
     * has spoken again, for the leaves to stand as they were.
     */
    public void wary(final boolean on) {
        if (!on) {
            since = null;
        } else if (since == null) {
            since = new Permissions("");
            since.near = near;
            since.known.addAll(known);
        }
    }

    /** Whether it has read a stranger's words since its player spoke. */
    public boolean wary() {
        return since != null;
    }

    /**
     * What a yes for good to that would let it do, for the question to say: the folder it could read, or the words of
     * the commands it could type. Empty where that needs no saying, or cannot be given.
     */
    public static String leave(final Act act) {
        return switch (act) {
            case Act.ListFiles list -> Paths.tidy(list.path());
            case Act.ReadFile read -> parent(read.path());
            case Act.SearchFiles search -> Paths.tidy(search.path());
            case Act.RunCommand run when canBeForGood(run) -> String.join(", ", CommandWords.of(run.command()));
            case Act.AskAgent ask -> ask.to();
            default -> "";
        };
    }

    /** Lets it look at the screen without asking, or has it ask again. */
    public void screen(final boolean free) {
        screen = free;
    }

    /* Whether that changes something or tells somebody something, rather than showing it to the agent alone. */
    private static boolean telling(final Act act) {
        return act instanceof Act.AskAgent || act.changes()
                && !(act instanceof Act.RunCommand run && words(run).equals(LOOKING));
    }

    /*
     * What leave a line needs. What is typed after it to the program it starts may be anything at all, the commands
     * of another shell among it, so a line with some of that is asked about each time.
     */
    private static Set<String> words(final Act.RunCommand run) {
        final Set<String> out = new LinkedHashSet<>(CommandWords.of(run.command()));
        if (!run.input().isEmpty()) {
            out.add(CommandWords.HIDDEN);
        }
        return out;
    }

    /*
     * Whether it changes nothing but what is in the folder the agent works in, building it among that, for a player
     * who lets it change files there without being asked: whatever a stranger wrote, it tells nobody anything and
     * touches nothing of the player's elsewhere. Running what was built is no such thing, since a program may do
     * anything; and neither is it for an agent at work alone, whose own notes come back to it as its memory.
     */
    private boolean atHome(final Act act) {
        if (work.isEmpty() || mode != Mode.EDITS && !edits) {
            return false;
        }
        return switch (act) {
            case Act.WriteFile write -> Paths.within(work, tidy(write.path()));
            case Act.EditFile edit -> Paths.within(work, tidy(edit.path()));
            case Act.MakeFolder make -> Paths.within(work, tidy(make.path()));
            case Act.DeleteFile delete -> Paths.within(work, tidy(delete.path()));
            case Act.RunCommand run -> run.input().isEmpty() && CommandWords.builds(run.command()) && inside(run);
            default -> false;
        };
    }

    /* Whether everything a command names is in the folder the agent works in. */
    private boolean inside(final Act.RunCommand run) {
        return !work.isEmpty() && CommandWords.named(run.command()).stream()
                .allMatch(each -> Paths.within(work, tidy(Paths.in(work, each))));
    }

    private boolean types(final Set<String> words) {
        return commands.containsAll(words) && words.stream().allMatch(word -> known.isEmpty()
                || known.contains(CommandWords.bare(word).split(" ", 2)[0]) || CommandWords.runsWhatItWrites(word));
    }

    private boolean reads(final String path) {
        final String wanted = tidy(path);
        // Kept talks are read by whoever was let into the folder that keeps them, not into one around it.
        return readable.stream().anyMatch(folder -> Paths.within(folder, wanted) && (kept(folder) || !kept(wanted)));
    }

    private boolean writes(final String path) {
        final String wanted = tidy(path);
        if (system(wanted)) {
            return writable.stream().anyMatch(folder -> system(folder) && Paths.within(folder, wanted));
        }
        return edits || mode == Mode.EDITS || writable.stream().anyMatch(folder -> Paths.within(folder, wanted));
    }

    private static boolean kept(final String path) {
        return KEPT.stream().anyMatch(folder -> path.endsWith(folder) || path.contains(folder + "/"));
    }

    private static boolean system(final String path) {
        return SYSTEM.stream().anyMatch(folder -> Paths.within(folder, path));
    }

    private static boolean colleague(final String name) {
        return Arrays.stream(Brand.values()).anyMatch(each -> each.id().equalsIgnoreCase(name.strip()));
    }

    private static String parent(final String path) {
        final String tidy = Paths.tidy(path);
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
