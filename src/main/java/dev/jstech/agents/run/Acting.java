/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.CommandWords;
import dev.jstech.agents.act.Diff;
import dev.jstech.agents.act.Mode;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.act.Replacing;
import dev.jstech.agents.act.Tools;
import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Role;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

/** Does what one answer of an agent's asked for: its helpers at once, and the rest one after another. */
final class Acting {

    private final AgentRun run;
    private final List<Piece.Asks> asked;
    private final Piece.Came[] came;
    /* The ones somebody else was set to work for, or was refused: settled once, as the answer comes. */
    private final boolean[] elsewhere;
    private final List<Piece> seen = new ArrayList<>();
    private final int mine;
    private int left;
    private int at;
    private boolean going;
    private boolean waits;
    /* Whether what is told of the one under way is the mod's own word or the player's, and nothing it gave. */
    private boolean said = true;

    private static final String PLANS_ONLY = "Not while planning: plan mode is on, so nothing is changed and only"
            + " commands that look are run. The player said nothing against it. Show your plan with present_plan.";
    private static final int AROUND = 2;
    /* The most pictures a provider is paid for over one question. */
    private static final int MOST_PAINTED = 4;

    Acting(final AgentRun run, final List<Piece.Asks> asked) {
        this.run = run;
        this.asked = asked;
        this.came = new Piece.Came[asked.size()];
        this.elsewhere = new boolean[asked.size()];
        this.left = asked.size();
        this.mine = run.turn();
    }

    void begin() {
        final List<Entry.Helper> shown = new ArrayList<>();
        final List<Runnable> starts = new ArrayList<>();
        final List<Integer> many = new ArrayList<>();
        final List<Runnable> asks = new ArrayList<>();
        for (int place = 0; place < asked.size(); place++) {
            final Optional<Assistant> one = assistant(read(place));
            if (one.isEmpty()) {
                continue;
            }
            elsewhere[place] = true;
            if (starts.size() >= run.budget().helpers() || run.spentAll()) {
                many.add(place);
                continue;
            }
            final int its = place;
            if (run.permissions().asks(read(place))) {
                asks.add(() -> assisted(its, read(its), one.get()));
                continue;
            }
            shown.add(one.get().shown());
            starts.add(() -> run.assists(one.get().run(), one.get().shown(), one.get().task(),
                    (ok, text) -> came(its, ok, text, one.get().from())));
        }
        if (!shown.isEmpty()) {
            run.adds(new Entry.Helpers(shown));
            starts.forEach(Runnable::run);
        }
        asks.forEach(Runnable::run);
        run.tells();
        many.forEach(place -> came(place, false, run.budget().helpers() + " at once is the most you lead. Ask again"
                + " for this one now that the others are back.", ""));
        next();
    }

    /** What came of those of them that are over, or empty when none is. */
    Optional<Message> done() {
        final List<Piece> over = new ArrayList<>(Arrays.stream(came).filter(Objects::nonNull).toList());
        if (over.isEmpty() || left == 0) {
            return Optional.empty();
        }
        over.addAll(seen);
        return Optional.of(new Message(Role.PLAYER, over));
    }

    /*
     * Does the rest, each once the one before it is over. One that is over at once is followed here, in a loop: an
     * answer may ask for any number of them, and each done inside the last would run the game out of room.
     */
    private void next() {
        if (going) {
            return;
        }
        going = true;
        while (goesOn() && at < asked.size()) {
            final int place = at++;
            if (elsewhere[place]) {
                continue;
            }
            waits = true;
            final Act act = whole(read(place));
            one(place, act, outcome -> {
                if (goesOn()) {
                    outcome.picture().ifPresent(seen::add);
                    waits = false;
                    came(place, outcome.ok(), outcome.text(), said ? "" : Telling.source(act, run.hands().folder()));
                    said = true;
                    next();
                }
            });
            if (waits) {
                break;
            }
        }
        going = false;
    }

    private void came(final int place, final boolean ok, final String text, final String from) {
        if (!goesOn()) {
            return;
        }
        final Piece.Asks asks = asked.get(place);
        final boolean stuck = run.repeats(asks, ok, text);
        came[place] = new Piece.Came(asks.id(), run.clipped(text) + run.warning(asks, text), !ok, from);
        if (!from.isEmpty()) {
            run.hear(from);
        }
        if (stuck) {
            run.goesRound();
        }
        if (--left == 0) {
            final List<Piece> every = new ArrayList<>(List.of(came));
            every.addAll(seen);
            run.acted(new Message(Role.PLAYER, every));
        }
    }

    /* Whether nothing stopped it since. */
    private boolean goesOn() {
        return mine == run.turn();
    }

    /* What was asked for there; a tool this agent was never told of is none, whatever other agents have. */
    private Act read(final int place) {
        final Piece.Asks asks = asked.get(place);
        return run.offers(asks.tool()) ? Tools.read(asks)
                : new Act.Unreadable("There is no tool called " + asks.tool() + ".");
    }

    /* Sets somebody to work once the player says yes to it: what it is told goes to another provider than theirs. */
    private void assisted(final int place, final Act act, final Assistant one) {
        want(act, null, (reply, words) -> {
            if (reply == Wanted.Reply.NO) {
                came(place, false, "The player said no." + (words.isBlank() ? "" : " They said: " + words), "");
                return;
            }
            if (reply == Wanted.Reply.FOR_GOOD) {
                run.permissions().forGood(act);
            }
            run.adds(new Entry.Helpers(List.of(one.shown())));
            run.assists(one.run(), one.shown(), one.task(), (ok, text) -> came(place, ok, text, one.from()));
            run.tells();
        });
    }

    /* Who is set to work for that act beside this agent, or empty when it is an act of its own. */
    private Optional<Assistant> assistant(final Act act) {
        if (run.helps()) {
            return Optional.empty();
        }
        if (act instanceof Act.Delegate delegate) {
            return Optional.of(new Assistant(new Entry.Helper(Entry.Helper.Kind.HELPER, delegate.name(),
                    delegate.task()), Message.said(delegate.task()), run.under(() -> Prompts.helper(delegate.name(),
                    run.hands().folder()), Tools.ofHelper(delegate.runs()), delegate.name()),
                    "the account of the helper " + delegate.name()));
        }
        return act instanceof Act.AskAgent ask ? run.colleagues().called(ask.to()).map(one -> new Assistant(
                new Entry.Helper(Entry.Helper.Kind.AGENT, one.shown(), ask.words()),
                asked(run.quoted().unmarked(ask.words()), one), new AgentRun(one.told(), one.tools(), one.brain(),
                one.hands(), run.permissions(), one::budget, IColleagues.NONE, one.shown(), run),
                "the answer of " + one.shown() + ", another agent")) : Optional.empty();
    }

    /* What another agent is asked; the one that sees is given the pictures the player gave this one, which may not. */
    private Message asked(final String words, final IColleagues.Colleague of) {
        final List<Piece> pieces = new ArrayList<>(List.of(new Piece.Words(words)));
        if (of.sees()) {
            pieces.addAll(run.given());
        }
        return new Message(Role.PLAYER, pieces);
    }

    private void one(final int place, final Act act, final Consumer<IHands.Outcome> then) {
        switch (act) {
            case Act.Delegate ignored -> then.accept(IHands.Outcome.of(false, "A helper hands on no work."));
            case Act.Unreadable wrong -> then.accept(IHands.Outcome.of(false, wrong.why()));
            case Act.PresentPlan plan -> plan(place, plan, then);
            case Act.WriteFile write -> change(act, write.path(), old -> write.content(), then);
            case Act.EditFile edit -> change(act, edit.path(), old -> Replacing.in(old, edit.old(), edit.fresh()),
                    then);
            case Act.MakePicture picture when picture.paid() && run.painted() >= MOST_PAINTED ->
                    then.accept(IHands.Outcome.of(false, MOST_PAINTED + " pictures are as many as one answer"
                            + " makes. Tell the player, and make more when they ask for them."));
            default -> {
                final Entry.Did did = shown(act);
                if (run.planning() && act.changes()
                        && !(act instanceof Act.RunCommand looks && looks.input().isEmpty()
                        && CommandWords.onlyLooks(looks.command()))) {
                    denied(did, Entry.Did.State.NOT_NOW, PLANS_ONLY, then);
                } else {
                    allowed(act, null, did, then, () -> run.hands().act(act, outcome -> did(did, act, outcome, then)));
                }
            }
        }
    }

    /* A change to a file: read first, so the player sees what it changes and nothing is written over unseen. */
    private void change(final Act act, final String path, final IChange change, final Consumer<IHands.Outcome> then) {
        final Entry.Did did = shown(act);
        if (run.planning()) {
            denied(did, Entry.Did.State.NOT_NOW, PLANS_ONLY, then);
            return;
        }
        run.hands().act(new Act.ReadFile(path, 0, 0), read -> {
            if (!goesOn()) {
                return;
            }
            if (!read.ok() && !read.text().equals(IHands.NO_FILE)) {
                // It is there, or may be, and cannot be read: nothing is written over what nobody saw.
                did(did, act, IHands.Outcome.of(false, read.text()), then);
                return;
            }
            final String after;
            try {
                after = change.of(read.ok() ? read.text() : null);
            } catch (final IllegalArgumentException cannot) {
                did(did, act, IHands.Outcome.of(false, cannot.getMessage()), then);
                return;
            }
            final Diff diff = Diff.of(read.ok() ? read.text() : "", after, AROUND);
            did.changes(diff);
            allowed(act, diff, did, then, () -> run.hands().write(path, after, read.ok() ? read.text() : null,
                    outcome -> did(did, act, outcome, then)));
        });
    }

    private void plan(final int place, final Act.PresentPlan plan, final Consumer<IHands.Outcome> then) {
        final Entry.Planned shown = new Entry.Planned(plan.steps(), false);
        run.adds(shown);
        if (!run.permissions().asks(plan)) {
            // One that goes on by itself shows its plan and carries it out: its player may be away.
            shown.take();
            then.accept(IHands.Outcome.of(true, "Auto mode is on, so nobody is asked: carry the plan out."));
            return;
        }
        want(plan, null, (reply, words) -> {
            if (reply == Wanted.Reply.NO) {
                // The player goes on planning, in their own words: the agent waits for them.
                came[place] = new Piece.Came(asked.get(place).id(), "The player wants to keep planning.", true);
                run.waitsForWords();
                return;
            }
            shown.take();
            run.permissions().mode(reply == Wanted.Reply.FOR_GOOD ? Mode.EDITS : Mode.ASK);
            then.accept(IHands.Outcome.of(true, "The player accepted the plan. Plan mode is off: carry it out."));
        });
    }

    /* Goes on with it once the player lets it, now or before. */
    private void allowed(final Act act, @Nullable final Diff diff, final Entry.Did did,
                         final Consumer<IHands.Outcome> then, final Runnable go) {
        if (!run.permissions().asks(act)) {
            go(act, did, go);
            return;
        }
        want(act, diff, (reply, words) -> {
            if (reply == Wanted.Reply.NO) {
                denied(did, Entry.Did.State.DENIED, "The player said no." + (words.isBlank() ? ""
                        : " They said: " + words), then);
                return;
            }
            if (reply == Wanted.Reply.FOR_GOOD) {
                run.permissions().forGood(act);
            }
            go(act, did, go);
        });
    }

    private void go(final Act act, final Entry.Did did, final Runnable go) {
        did.now(Entry.Did.State.RUNNING);
        run.tells();
        if (act instanceof Act.MakePicture picture && picture.paid()) {
            run.paints();
        }
        go.run();
    }

    /* Asks the player; an answer to something the player stopped meanwhile is no answer to anything. */
    private void want(final Act act, @Nullable final Diff diff, final BiConsumer<Wanted.Reply, String> then) {
        final Wanted[] itself = new Wanted[1];
        itself[0] = new Wanted(act, diff, run.helper(), run.heard(), (reply, words) -> {
            run.wantsNoMore(itself[0]);
            if (goesOn()) {
                then.accept(reply, words);
            }
        });
        run.wants(itself[0]);
    }

    private void denied(final Entry.Did did, final Entry.Did.State how, final String why,
                        final Consumer<IHands.Outcome> then) {
        did.came(how, why);
        run.tells();
        then.accept(IHands.Outcome.of(false, why));
    }

    private void did(final Entry.Did did, final Act act, final IHands.Outcome outcome,
                     final Consumer<IHands.Outcome> then) {
        if (!goesOn()) {
            return;
        }
        did.came(outcome.ok() ? Entry.Did.State.DONE : Entry.Did.State.FAILED, outcome.text());
        if (outcome.ok()) {
            run.did(act, did.diff());
        }
        said = false;
        if (outcome.strange()) {
            run.permissions().wary(true);
        }
        if (act instanceof Act.MakePicture picture) {
            outcome.drawing().ifPresent(drawing -> run.adds(new Entry.Drew(picture.name(), drawing)));
        }
        run.tells();
        then.accept(new IHands.Outcome(outcome.ok(), Telling.of(act, outcome), outcome.picture(), outcome.drawing(),
                outcome.strange()));
    }

    private Entry.Did shown(final Act act) {
        final Entry.Did did = new Entry.Did(act, Entry.Did.State.WAITING);
        run.adds(did);
        return did;
    }

    /* The same act with its paths whole, from the folder the agent works in, so that what is shown is what is done. */
    private Act whole(final Act act) {
        return switch (act) {
            case Act.ListFiles list -> new Act.ListFiles(path(list.path()));
            case Act.ReadFile read -> new Act.ReadFile(path(read.path()), read.from(), read.lines());
            case Act.SearchFiles search -> new Act.SearchFiles(path(search.path()), search.text());
            case Act.WriteFile write -> new Act.WriteFile(path(write.path()), run.quoted().unmarked(write.content()));
            case Act.EditFile edit -> new Act.EditFile(path(edit.path()), run.quoted().unmarked(edit.old()),
                    run.quoted().unmarked(edit.fresh()));
            case Act.DeleteFile delete -> new Act.DeleteFile(path(delete.path()));
            case Act.MakeFolder make -> new Act.MakeFolder(path(make.path()));
            case Act.AskAgent ask -> new Act.AskAgent(ask.to(), run.quoted().unmarked(ask.words()));
            case Act.MakePicture picture -> new Act.MakePicture(picture.name(), picture.words(), picture.wide(),
                    picture.drawing(), run.hands().paints());
            case Act.Deploy deploy -> new Act.Deploy(whole(deploy.duty()));
            default -> act;
        };
    }

    private Duty whole(final Duty duty) {
        return new Duty(duty.id(), duty.name(), duty.instructions(), duty.every(), duty.hears(), duty.commands(),
                // Those of another computer are read there, from its own person's folder.
                duty.folders().stream().map(each -> duty.computer().isEmpty() ? path(each) : Paths.tidy(each))
                        .distinct().toList(), duty.model(), duty.effort(), duty.computer(), duty.byServer());
    }

    private String path(final String path) {
        return Paths.in(run.hands().folder(), path, run.hands().home());
    }

    /**
     * Somebody set to work under this agent: how it is shown, what it is told to do, who does it, and what its answer
     * is told apart as.
     */
    private record Assistant(Entry.Helper shown, Message task, AgentRun run, String from) {
    }

    /** What a file will hold, from what it holds; null for a file that is not there. */
    @FunctionalInterface
    private interface IChange {

        /** @throws IllegalArgumentException saying why it cannot be changed so */
        String of(@Nullable String before);
    }
}
