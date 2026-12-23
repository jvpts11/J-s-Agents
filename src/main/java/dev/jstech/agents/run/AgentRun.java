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
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.act.Permissions;
import dev.jstech.agents.act.Replacing;
import dev.jstech.agents.act.Tools;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.Role;
import dev.jstech.agents.talk.Tokens;
import dev.jstech.agents.talk.ToolSpec;
import dev.jstech.agents.talk.Window;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;

/**
 * An agent at work on one conversation: it asks its model, does what the model asks for, tells it what came of that,
 * and asks again, until the model has nothing more to ask for. The player is asked before anything is changed.
 *
 * <p>It belongs to the game's own thread, as everything it is told does.
 */
public final class AgentRun {

    private final Supplier<String> told;
    private final List<ToolSpec> tools;
    private final IBrain brain;
    private final IHands hands;
    private final Permissions permissions;
    private final Supplier<Budget> budgets;
    private final IColleagues colleagues;
    private final String helper;
    private final List<Message> messages = new ArrayList<>();
    private final List<Entry> entries = new ArrayList<>();
    private final Deque<Wanted> wanted;
    private final List<AgentRun> helpers = new ArrayList<>();
    /* What it is told of itself, fixed by the first question: it stays the same for as long as they talk. */
    @Nullable
    private String system;
    private State state = State.IDLE;
    private int before;
    private int steps;
    private boolean planning;
    /* Whether it was asked to speak already, in this answer, after it had said nothing. */
    private boolean prompted;
    /* What this answer may take, how often it was looked over already, and whether it changed anything since. */
    private Budget budget;
    private int reviewed;
    private boolean changed;
    private UUID about = UUID.randomUUID();
    /* Counts up at every stop, so what comes of a step already stopped finds it is of another time and is let go. */
    private int turn;
    @Nullable
    private Runnable stopping;
    @Nullable
    private Entry.Wrote writing;
    private Runnable onChange = () -> { };
    private Runnable onOver = () -> { };

    /** What the model is told of plan mode, beside the player's words: its own rules never change midway. */
    static final String PLAN_ON = "[Plan mode is on. Read what you need and change nothing; then show your plan with"
            + " present_plan and wait for the player to accept it.]";

    /* What a reviewer is called to whoever asks which helper wants something. */
    private static final String REVIEWER = "review";
    private static final int AROUND = 2;
    private static final String LAST = "This is the last step of this answer: use no tool, and tell the player what you"
            + " did, what is left and what you would do next.";
    private static final String SPEAK = "Tell the player in a sentence or two what came of it.";

    /** What it is doing now. */
    public enum State {
        IDLE,
        /** Waiting for a machine with room for it. */
        QUEUED,
        /** Waiting for the first words of an answer. */
        THINKING,
        WRITING,
        ACTING,
        /** Waiting for the player to answer. */
        ASKING
    }

    /** What stands beside the player's words: a file they attached. */
    public record Attached(String path, String content) {
    }

    /**
     * @param told       what the model is told of itself and of where it is, asked for as the conversation begins
     * @param budgets    what each answer may take, asked for as it begins
     * @param colleagues the other agents it may ask for something here
     */
    public AgentRun(final Supplier<String> told, final List<ToolSpec> tools, final IBrain brain, final IHands hands,
                    final Permissions permissions, final Supplier<Budget> budgets, final IColleagues colleagues) {
        this(told, tools, brain, hands, permissions, budgets, colleagues, "", new ArrayDeque<>());
    }

    private AgentRun(final Supplier<String> told, final List<ToolSpec> tools, final IBrain brain, final IHands hands,
                     final Permissions permissions, final Supplier<Budget> budgets, final IColleagues colleagues,
                     final String helper, final Deque<Wanted> wanted) {
        this.told = told;
        this.tools = List.copyOf(tools);
        this.brain = brain;
        this.hands = hands;
        this.permissions = permissions;
        this.budgets = budgets;
        this.budget = budgets.get();
        this.colleagues = colleagues;
        this.helper = helper;
        this.wanted = wanted;
    }

    /** Has {@code change} run whenever there is something new to show, and {@code over} whenever an answer is over. */
    public AgentRun heardBy(final Runnable change, final Runnable over) {
        this.onChange = change;
        this.onOver = over;
        return this;
    }

    /** Goes on from a conversation kept on a disk. */
    public void from(final List<Message> kept) {
        messages.clear();
        messages.addAll(Mending.whole(kept));
        entries.clear();
        entries.addAll(Retold.of(messages));
    }

    /** Asks it something. Nothing happens while it is still at the last. */
    public void ask(final String words, final List<Attached> attached, @Nullable final Piece.Picture screen) {
        if (busy() || words.isBlank() && attached.isEmpty()) {
            return;
        }
        final List<Piece> pieces = new ArrayList<>();
        pieces.add(new Piece.Words(words.isBlank() ? "Look at this." : words.strip()));
        for (final Attached file : attached) {
            pieces.add(new Piece.Words(Retold.FILE + file.path() + "]\n" + clipped(file.content())));
        }
        if (screen != null) {
            pieces.add(screen);
        }
        if (planning) {
            pieces.add(new Piece.Words(PLAN_ON));
        }
        messages.add(new Message(Role.PLAYER, pieces));
        entries.add(new Entry.Said(words.strip(), attached.stream().map(file -> Paths.name(file.path())).toList(),
                screen));
        about = UUID.randomUUID();
        begin();
    }

    /* A new answer, with all it may take before it. */
    private void begin() {
        budget = budgets.get();
        steps = 0;
        prompted = false;
        reviewed = 0;
        changed = false;
        step(messages);
    }

    /** Stops it where it is, and its helpers with it. What it did stays done. */
    public void stop() {
        if (!busy()) {
            return;
        }
        halt();
        entries.add(new Entry.Noted(Entry.Noted.Note.STOPPED));
        over();
    }

    /** What it shows, the oldest first. */
    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    /** The conversation as it stands, to be kept. */
    public List<Message> messages() {
        return List.copyOf(messages);
    }

    public State state() {
        return wanted.isEmpty() ? state : State.ASKING;
    }

    /** Whether it is at work on an answer. */
    public boolean busy() {
        return state != State.IDLE;
    }

    /** How many are ahead of it while it is {@link State#QUEUED}. */
    public int before() {
        return before;
    }

    /** What the player is asked about now, if anything. */
    public Optional<Wanted> wanted() {
        return Optional.ofNullable(wanted.peek());
    }

    public boolean planning() {
        return planning;
    }

    /** Turns plan mode on or off: with it on nothing is changed, whatever the model asks for. */
    public void planning(final boolean on) {
        planning = on;
        onChange.run();
    }

    /** What the player let it do. */
    public Permissions permissions() {
        return permissions;
    }

    /** About how much of the context window the conversation takes now, in tokens. */
    public long used() {
        final long all = Tokens.of(new Question(system == null ? told.get() : system, messages, tools,
                budget.answer(), budget.effort()));
        final long window = brain.window();
        return window <= 0L ? all : Math.min(all, window);
    }

    public long window() {
        return brain.window();
    }

    /** Another model answers from here on: what the last one thought is nothing to it, nor what that one was. */
    public void changedModel() {
        system = null;
        messages.replaceAll(Message::withoutThoughts);
        onChange.run();
    }

    private void step(final List<Message> asked) {
        if (++steps > budget.steps()) {
            entries.add(new Entry.Noted(Entry.Noted.Note.TOO_MANY_STEPS));
            over();
            return;
        }
        state = State.THINKING;
        writing = null;
        final int mine = turn;
        final long window = brain.window();
        if (system == null) {
            system = told.get();
        }
        final Question whole = new Question(system, steps < budget.steps() ? asked : warned(asked), tools,
                budget.answer(), budget.effort());
        stopping = brain.ask(about, window <= 0L ? whole : Window.fit(whole, window), new Hearing(mine));
        onChange.run();
    }

    /* The conversation with a word at its end that nothing more can be done in this answer. */
    private static List<Message> warned(final List<Message> asked) {
        final List<Message> out = new ArrayList<>(asked);
        final List<Piece> pieces = new ArrayList<>(out.removeLast().pieces());
        pieces.add(new Piece.Words(LAST));
        out.add(new Message(Role.PLAYER, pieces));
        return out;
    }

    private void answered(final Answer answer) {
        stopping = null;
        writing = null;
        final Message message = answer.message();
        if (!message.pieces().isEmpty()) {
            messages.add(message);
        }
        if (!entries.isEmpty() && entries.getLast() instanceof Entry.Wrote wrote && wrote.words().isBlank()) {
            entries.removeLast();
        }
        switch (answer.end()) {
            case ACTS -> {
                state = State.ACTING;
                new Acting(message.asks()).begin();
            }
            case CUT -> {
                entries.add(new Entry.Noted(Entry.Noted.Note.CUT));
                over();
            }
            case DECLINED -> {
                entries.add(new Entry.Noted(Entry.Noted.Note.DECLINED));
                over();
            }
            case DONE -> {
                if (!message.words().isBlank()) {
                    if (changed && reviewed < budget.reviews()) {
                        review();
                    } else {
                        over();
                    }
                } else if (prompted) {
                    entries.add(new Entry.Noted(Entry.Noted.Note.SILENT));
                    over();
                } else {
                    // A small model may keep to its thoughts what it meant to say: it is asked for it once.
                    prompted = true;
                    final List<Message> more = new ArrayList<>(messages);
                    more.add(Message.said(SPEAK));
                    step(more);
                }
            }
        }
    }

    /* Has somebody who did none of it look over what was done, and goes on with what they find. */
    private void review() {
        reviewed++;
        changed = false;
        state = State.ACTING;
        final Entry.Helper shown = new Entry.Helper(Entry.Helper.Kind.REVIEW, "", "");
        final String task = Reviews.task(entries, hands.folder());
        entries.add(new Entry.Helpers(List.of(shown)));
        final int mine = turn;
        final AgentRun one = new AgentRun(() -> Prompts.reviewer(hands.folder()), Tools.ofHelper(false), brain, hands,
                permissions, budget::ofHelper, IColleagues.NONE, REVIEWER, wanted);
        assists(one, shown, task, words -> {
            if (mine != turn) {
                return;
            }
            if (shown.state() != Entry.Did.State.DONE || Reviews.fine(words)) {
                over();
                return;
            }
            messages.add(Message.said(Reviews.found(words)));
            step(messages);
        });
    }

    /* Sets another agent to work under this one: what it wants, the player is asked in the same place. */
    private void assists(final AgentRun one, final Entry.Helper shown, final String task,
                         final Consumer<String> then) {
        helpers.add(one);
        one.about = about;
        one.heardBy(() -> {
            one.entries.reversed().stream().filter(Entry.Did.class::isInstance).map(Entry.Did.class::cast)
                    .findFirst().ifPresent(did -> shown.does(Telling.brief(did.act(), hands.folder())));
            onChange.run();
        }, () -> {
            final Entry last = one.entries.getLast();
            final boolean ok = last instanceof Entry.Wrote;
            shown.over(ok ? Entry.Did.State.DONE : Entry.Did.State.FAILED);
            // What it drew is shown here: nobody sees the conversation it drew it in.
            one.entries.stream().filter(Entry.Drew.class::isInstance).forEach(entries::add);
            then.accept(ok ? ((Entry.Wrote) last).words() : "It came back with nothing.");
        });
        one.messages.add(Message.said(task));
        one.begin();
    }

    private void over() {
        state = State.IDLE;
        stopping = null;
        writing = null;
        onChange.run();
        onOver.run();
    }

    /* Lets go of everything under way; an action asked for and not done is told to the model as stopped. */
    private void halt() {
        turn++;
        final Runnable now = stopping;
        stopping = null;
        if (now != null) {
            now.run();
        }
        hands.stop();
        helpers.forEach(each -> {
            each.halt();
            each.state = State.IDLE;
        });
        helpers.clear();
        if (helper.isEmpty()) {
            wanted.clear();
        }
        entries.forEach(entry -> {
            if (entry instanceof Entry.Did did && (did.state() == Entry.Did.State.WAITING
                    || did.state() == Entry.Did.State.RUNNING)) {
                did.now(Entry.Did.State.DENIED);
            } else if (entry instanceof Entry.Helpers them) {
                them.all().stream().filter(each -> each.state() == Entry.Did.State.RUNNING)
                        .forEach(each -> each.over(Entry.Did.State.DENIED));
            }
        });
        final List<Message> mended = Mending.whole(messages);
        messages.clear();
        messages.addAll(mended);
    }

    private String clipped(final String text) {
        final int most = budget.reads();
        return text.length() <= most ? text : text.substring(0, most) + "\n[the rest is left out: "
                + (text.length() - most) + " more characters]";
    }

    /** Hears one answer, as long as the step it is for is not stopped. */
    private final class Hearing implements IBrain.IHearing {

        private final int mine;

        Hearing(final int mine) {
            this.mine = mine;
        }

        @Override
        public void queued(final int ahead) {
            if (mine == turn) {
                state = State.QUEUED;
                before = ahead;
                onChange.run();
            }
        }

        @Override
        public void words(final String more) {
            if (mine == turn) {
                state = State.WRITING;
                if (writing == null) {
                    writing = new Entry.Wrote("");
                    entries.add(writing);
                }
                writing.more(more);
                onChange.run();
            }
        }

        @Override
        public void thinking() {
            if (mine == turn && state == State.QUEUED) {
                state = State.THINKING;
                onChange.run();
            }
        }

        @Override
        public void done(final Answer answer) {
            if (mine == turn) {
                answered(answer);
            }
        }

        @Override
        public void failed(final Failure failure) {
            if (mine == turn) {
                entries.add(new Entry.Failed(failure));
                over();
            }
        }
    }

    /** Does what one answer asked for: its helpers at once, and the rest one after another. */
    private final class Acting {

        private final List<Piece.Asks> asked;
        private final Piece.Came[] came;
        private final List<Piece> seen = new ArrayList<>();
        private final int mine = turn;
        private int left;

        Acting(final List<Piece.Asks> asked) {
            this.asked = asked;
            this.came = new Piece.Came[asked.size()];
            this.left = asked.size();
        }

        void begin() {
            final List<Entry.Helper> shown = new ArrayList<>();
            final List<Runnable> starts = new ArrayList<>();
            final List<Integer> many = new ArrayList<>();
            for (int at = 0; at < asked.size(); at++) {
                final Optional<Assistant> one = assistant(Tools.read(asked.get(at)));
                if (one.isEmpty()) {
                    continue;
                }
                final int place = at;
                if (starts.size() >= budget.helpers()) {
                    many.add(place);
                    continue;
                }
                shown.add(one.get().shown());
                starts.add(() -> assists(one.get().run(), one.get().shown(), one.get().task(),
                        text -> came(place, true, text)));
            }
            if (!shown.isEmpty()) {
                entries.add(new Entry.Helpers(shown));
                starts.forEach(Runnable::run);
            }
            onChange.run();
            many.forEach(place -> came(place, false, budget.helpers() + " at once is the most you lead. Ask again for"
                    + " this one now that the others are back."));
            next(0);
        }

        /* Does the first of the rest from that place on, and the ones after it once it is over. */
        private void next(final int from) {
            for (int at = from; at < asked.size(); at++) {
                final Act act = Tools.read(asked.get(at));
                if (!assisted(act)) {
                    final int place = at;
                    one(act, outcome -> {
                        if (mine == turn) {
                            outcome.picture().ifPresent(seen::add);
                            came(place, outcome.ok(), outcome.text());
                            next(place + 1);
                        }
                    });
                    return;
                }
            }
        }

        private void came(final int place, final boolean ok, final String text) {
            if (mine != turn) {
                return;
            }
            came[place] = new Piece.Came(asked.get(place).id(), clipped(text), !ok);
            if (--left == 0) {
                final List<Piece> all = new ArrayList<>(List.of(came));
                all.addAll(seen);
                messages.add(new Message(Role.PLAYER, all));
                step(messages);
            }
        }

        /* Whether that act sets somebody else to work beside this agent. */
        private boolean assisted(final Act act) {
            return helper.isEmpty() && (act instanceof Act.Delegate
                    || act instanceof Act.AskAgent ask && colleagues.called(ask.to()).isPresent());
        }

        /* Who is set to work for that act beside this agent, or empty when it is an act of its own. */
        private Optional<Assistant> assistant(final Act act) {
            if (!helper.isEmpty()) {
                return Optional.empty();
            }
            if (act instanceof Act.Delegate delegate) {
                return Optional.of(new Assistant(new Entry.Helper(Entry.Helper.Kind.HELPER, delegate.name(),
                        delegate.task()), delegate.task(), new AgentRun(() -> Prompts.helper(delegate.name(),
                        hands.folder()), Tools.ofHelper(delegate.runs()), brain, hands, permissions, budget::ofHelper,
                        IColleagues.NONE, delegate.name(), wanted)));
            }
            return act instanceof Act.AskAgent ask ? colleagues.called(ask.to()).map(one -> new Assistant(
                    new Entry.Helper(Entry.Helper.Kind.AGENT, one.shown(), ask.words()), ask.words(),
                    new AgentRun(one.told(), one.tools(), one.brain(), one.hands(), permissions, one::budget,
                            IColleagues.NONE, one.shown(), wanted))) : Optional.empty();
        }

        private void one(final Act wanting, final Consumer<IHands.Outcome> then) {
            final Act act = whole(wanting);
            switch (act) {
                case Act.Delegate ignored -> then.accept(IHands.Outcome.of(false, "A helper hands on no work."));
                case Act.Unreadable wrong -> then.accept(IHands.Outcome.of(false, wrong.why()));
                case Act.PresentPlan plan -> plan(plan, then);
                case Act.WriteFile write -> change(act, write.path(), old -> write.content(), then);
                case Act.EditFile edit -> change(act, edit.path(), old -> Replacing.in(old, edit.old(),
                        edit.fresh()), then);
                default -> {
                    final Entry.Did did = shown(act);
                    if (planning && act.changes()) {
                        denied(did, "Plan mode is on, so nothing is changed. Show your plan with present_plan.", then);
                    } else {
                        allowed(act, null, did, then, () -> hands.act(act, outcome -> did(did, act, outcome, then)));
                    }
                }
            }
        }

        /* A change to a file: read first, so the player sees what it changes and nothing is written over unseen. */
        private void change(final Act act, final String path, final IChange change,
                            final Consumer<IHands.Outcome> then) {
            final Entry.Did did = shown(act);
            if (planning) {
                denied(did, "Plan mode is on, so nothing is changed. Show your plan with present_plan.", then);
                return;
            }
            hands.act(new Act.ReadFile(path, 0, 0), read -> {
                if (mine != turn) {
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
                allowed(act, diff, did, then, () -> hands.write(path, after, read.ok() ? read.text() : null,
                        outcome -> did(did, act, outcome, then)));
            });
        }

        private void plan(final Act.PresentPlan plan, final Consumer<IHands.Outcome> then) {
            final Entry.Planned shown = new Entry.Planned(plan.steps(), false);
            entries.add(shown);
            want(plan, null, (reply, words) -> {
                if (reply == Wanted.Reply.NO) {
                    // The player goes on planning, in their own words: the agent waits for them.
                    messages.add(new Message(Role.PLAYER, List.of(new Piece.Came(asked.get(place(plan)).id(),
                            "The player wants to keep planning.", true))));
                    halt();
                    over();
                    return;
                }
                shown.take();
                planning = false;
                permissions.edits(reply == Wanted.Reply.FOR_GOOD);
                then.accept(IHands.Outcome.of(true, "The player accepted the plan. Plan mode is off: carry it out."));
            });
        }

        private int place(final Act.PresentPlan plan) {
            for (int at = 0; at < asked.size(); at++) {
                if (plan.equals(Tools.read(asked.get(at)))) {
                    return at;
                }
            }
            return 0;
        }

        /* Goes on with it once the player lets it, now or before. */
        private void allowed(final Act act, @Nullable final Diff diff, final Entry.Did did,
                             final Consumer<IHands.Outcome> then, final Runnable go) {
            if (!permissions.asks(act)) {
                did.now(Entry.Did.State.RUNNING);
                go.run();
                return;
            }
            want(act, diff, (reply, words) -> {
                if (reply == Wanted.Reply.NO) {
                    denied(did, "The player said no." + (words.isBlank() ? "" : " They said: " + words), then);
                    return;
                }
                if (reply == Wanted.Reply.FOR_GOOD) {
                    permissions.forGood(act);
                }
                did.now(Entry.Did.State.RUNNING);
                onChange.run();
                go.run();
            });
        }

        /* Asks the player; an answer to something the player stopped meanwhile is no answer to anything. */
        private void want(final Act act, @Nullable final Diff diff,
                          final BiConsumer<Wanted.Reply, String> then) {
            final Wanted[] itself = new Wanted[1];
            itself[0] = new Wanted(act, diff, helper, (reply, words) -> {
                wanted.remove(itself[0]);
                if (mine == turn) {
                    then.accept(reply, words);
                }
            });
            wanted.add(itself[0]);
            onChange.run();
        }

        private void denied(final Entry.Did did, final String why, final Consumer<IHands.Outcome> then) {
            did.came(Entry.Did.State.DENIED, why);
            onChange.run();
            then.accept(IHands.Outcome.of(false, why));
        }

        private void did(final Entry.Did did, final Act act, final IHands.Outcome outcome,
                         final Consumer<IHands.Outcome> then) {
            if (mine != turn) {
                return;
            }
            did.came(outcome.ok() ? Entry.Did.State.DONE : Entry.Did.State.FAILED, outcome.text());
            changed |= outcome.ok() && act.changes();
            if (act instanceof Act.MakePicture picture) {
                outcome.drawing().ifPresent(drawing -> entries.add(new Entry.Drew(picture.name(), drawing)));
            }
            onChange.run();
            then.accept(new IHands.Outcome(outcome.ok(), Telling.of(act, outcome), outcome.picture(),
                    outcome.drawing()));
        }

        private Entry.Did shown(final Act act) {
            final Entry.Did did = new Entry.Did(act, Entry.Did.State.WAITING);
            entries.add(did);
            return did;
        }

        /* The same act with its path whole, from the folder the agent works in. */
        private Act whole(final Act act) {
            final String folder = hands.folder();
            return switch (act) {
                case Act.ListFiles list -> new Act.ListFiles(Paths.in(folder, list.path()));
                case Act.ReadFile read -> new Act.ReadFile(Paths.in(folder, read.path()), read.from(), read.lines());
                case Act.SearchFiles search -> new Act.SearchFiles(Paths.in(folder, search.path()), search.text());
                case Act.WriteFile write -> new Act.WriteFile(Paths.in(folder, write.path()), write.content());
                case Act.EditFile edit -> new Act.EditFile(Paths.in(folder, edit.path()), edit.old(), edit.fresh());
                case Act.DeleteFile delete -> new Act.DeleteFile(Paths.in(folder, delete.path()));
                case Act.MakeFolder make -> new Act.MakeFolder(Paths.in(folder, make.path()));
                default -> act;
            };
        }
    }

    /** Somebody set to work under this agent: how it is shown, what it is told to do, and who does it. */
    private record Assistant(Entry.Helper shown, String task, AgentRun run) {
    }

    /** What a file will hold, from what it holds; null for a file that is not there. */
    @FunctionalInterface
    private interface IChange {

        /** @throws IllegalArgumentException saying why it cannot be changed so */
        String of(@Nullable String before);
    }
}
