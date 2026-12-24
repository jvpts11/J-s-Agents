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
import dev.jstech.agents.act.Permissions;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.act.Replacing;
import dev.jstech.agents.act.Tools;
import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.talk.Calls;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.Quoted;
import dev.jstech.agents.talk.Role;
import dev.jstech.agents.talk.Tokens;
import dev.jstech.agents.talk.ToolSpec;
import dev.jstech.agents.talk.Window;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.jetbrains.annotations.Nullable;

/**
 * An agent at work on one conversation: it asks its model, does what the model asks for, tells it what came of that,
 * and asks again, until the model has nothing more to ask for. The player is asked before anything is changed.
 *
 * <p>What it reads was written by anybody. All of it is told apart for the model from what its player and the mod say
 * ({@link Quoted}), at the one place every question goes out by, so no kind of agent goes without.
 *
 * <p>It belongs to the game's own thread, as everything it is told does.
 */
public final class AgentRun {

    private final Supplier<String> told;
    private final List<ToolSpec> tools;
    private final Set<String> offered;
    private final IBrain brain;
    private final IHands hands;
    private final Permissions permissions;
    private final Supplier<Budget> budgets;
    private final IColleagues colleagues;
    private final String helper;
    /* Whoever set this one to work, or null for the one the player talks to. */
    @Nullable
    private final AgentRun leader;
    private final Quoted quoted = new Quoted();
    private final Calls calls = new Calls();
    private final List<Message> messages = new ArrayList<>();
    private final List<Entry> entries = new ArrayList<>();
    private final Deque<Wanted> wanted;
    /* What was read since the player last spoke that others wrote, the newest first. */
    private final Deque<String> heard;
    private final List<AgentRun> helpers = new ArrayList<>();
    /* Whether every word of the conversation was said in this player's own game. */
    private boolean own = true;
    /* What it is told of itself, fixed by the first question: it stays the same for as long as they talk. */
    @Nullable
    private String system;
    /* What its player left it there for, when it works on its own. */
    private String job = "";
    private State state = State.IDLE;
    private int before;
    private int steps;
    private Steps all;
    /* Where the player's last question stands among the messages. */
    private int questionAt;
    private boolean planning;
    /* Whether this is the last step there is, and whether the question under way went out with something left out. */
    private boolean ending;
    private boolean cut;
    /* Whether it was asked to speak already, in this answer, after it had said nothing. */
    private boolean prompted;
    /* What this answer may take, how often it was looked over already, and whether it changed anything since. */
    private Budget budget;
    private int reviewed;
    private boolean changed;
    private int painted;
    private long asks;
    private long tokens;
    private UUID about = UUID.randomUUID();
    /* Counts up at every stop, so what comes of a step already stopped finds it is of another time and is let go. */
    private int turn;
    @Nullable
    private Runnable stopping;
    @Nullable
    private Entry.Wrote writing;
    @Nullable
    private Acting acting;
    private Runnable onChange = () -> { };
    private Runnable onOver = () -> { };

    /** What the model is told of plan mode, beside the player's words: its own rules never change midway. */
    static final String PLAN_ON = "[Plan mode is on. Read what you need and change nothing; then show your plan with"
            + " present_plan and wait for the player to accept it.]";
    /* What a reviewer is called to whoever asks which helper wants something. */
    private static final String REVIEWER = "review";
    private static final int AROUND = 2;
    /** The most actions one answer asks for: past it there is no plan behind them, only a model that repeats itself. */
    static final int MOST_ASKS = 64;
    /* The most pictures a provider is paid for over one question. */
    private static final int MOST_PAINTED = 4;
    private static final int MOST_HEARD = 8;
    static final String LAST = "This is the last step of this answer: use no tool, and tell the player what you"
            + " did, what is left and what you would do next.";
    static final String SPEAK = "Tell the player in a sentence or two what came of it.";
    private static final String PLANS_ONLY =
            "Plan mode is on, so nothing is changed. Show your plan with present_plan.";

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
        this(told, tools, brain, hands, permissions, budgets, colleagues, "", null);
    }

    private AgentRun(final Supplier<String> told, final List<ToolSpec> tools, final IBrain brain, final IHands hands,
                     final Permissions permissions, final Supplier<Budget> budgets, final IColleagues colleagues,
                     final String helper, @Nullable final AgentRun leader) {
        this.told = told;
        this.tools = List.copyOf(tools);
        this.offered = tools.stream().map(ToolSpec::name).collect(Collectors.toUnmodifiableSet());
        this.brain = brain;
        this.hands = hands;
        this.permissions = permissions;
        this.budgets = budgets;
        this.budget = budgets.get();
        this.all = new Steps(budget);
        this.colleagues = colleagues;
        this.helper = helper;
        this.leader = leader;
        this.wanted = leader == null ? new ArrayDeque<>() : leader.wanted;
        this.heard = leader == null ? new ArrayDeque<>() : leader.heard;
    }

    /** Has {@code change} run whenever there is something new to show, and {@code over} whenever an answer is over. */
    public AgentRun heardBy(final Runnable change, final Runnable over) {
        this.onChange = change;
        this.onOver = over;
        return this;
    }

    /** Says what its player left it there for: what looks over its work holds it to that, and not to a letter. */
    public AgentRun workingOn(final String instructions) {
        this.job = instructions;
        return this;
    }

    /**
     * Goes on from a conversation kept on a disk.
     *
     * @param its whether it is as this player's own game left it. One that is not is shown all the same, and is given
     *            to the model as a text somebody else may have written, never as what the two of them said
     */
    public void from(final List<Message> kept, final boolean its) {
        final List<Message> sound = calls.named(Mending.whole(kept));
        messages.clear();
        entries.clear();
        entries.addAll(Retold.of(sound));
        own = its || sound.isEmpty();
        if (own) {
            messages.addAll(sound);
        } else {
            messages.add(Message.aside(new Piece.Words(Retold.BEFORE),
                    new Piece.Words(clipped(Retold.told(sound)), Retold.CHANGED)));
        }
    }

    /** Whether every word of it was said in this player's own game. */
    public boolean own() {
        return own;
    }

    /** Asks it something. Nothing happens while it is still at the last. */
    public void ask(final String words, final List<Attached> attached, @Nullable final Piece.Picture screen) {
        if (busy() || words.isBlank() && attached.isEmpty()) {
            return;
        }
        final List<Piece> pieces = new ArrayList<>();
        if (messages.size() == 1 && messages.getFirst().aside()) {
            // What was talked of before goes with the first question about it: nobody answered it on its own.
            pieces.addAll(messages.removeFirst().pieces());
        }
        pieces.add(new Piece.Words(words.isBlank() ? "Look at this." : words.strip()));
        for (final Attached file : attached) {
            pieces.add(new Piece.Words(clipped(file.content()), Retold.FILE + file.path()));
        }
        if (screen != null) {
            pieces.add(screen);
        }
        if (planning) {
            pieces.add(new Piece.Words(PLAN_ON));
        }
        // The player speaks: what a stranger said before is behind them, and they know what they ask for now.
        permissions.wary(false);
        heard.clear();
        attached.forEach(file -> hear(Retold.FILE + Paths.name(file.path())));
        entries.add(new Entry.Said(words.strip(), attached.stream().map(file -> Paths.name(file.path())).toList(),
                screen));
        begin(new Message(Role.PLAYER, pieces));
    }

    /**
     * Wakes it with something the player did not say, for one that works on its own.
     *
     * @param shown   what the log and the window call it
     * @param strange whether a stranger's words are among it, so that no leave counts from the start
     */
    public void wake(final Message asked, final String shown, final boolean strange) {
        permissions.wary(strange);
        heard.clear();
        entries.add(new Entry.Said(shown, List.of(), null));
        begin(asked);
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

    /** Shows something there is to know, told to nobody but the player; the same thing twice in a row, once. */
    public void note(final Entry.Noted.Note what) {
        if (entries.isEmpty() || !(entries.getLast() instanceof Entry.Noted last) || last.note() != what) {
            entries.add(new Entry.Noted(what));
            onChange.run();
        }
    }

    /** What it shows, the oldest first. */
    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    /**
     * The conversation as it stands, to be kept. What others may have changed of it stays told apart in it: kept as if
     * the player had said it, it would pass for theirs the next time.
     */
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

    /** Whether nothing may be changed now; whoever helps an agent is held by its plan mode too. */
    public boolean planning() {
        return planning || leader != null && leader.planning();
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

    /** What a conversation took so far, its helpers and whoever looked over it among it. */
    public record Spent(long asks, long tokens) {
    }

    /** How often a provider was asked over it, and how many tokens that took as far as they said. */
    public Spent spent() {
        return new Spent(asks, tokens);
    }

    private void spends(final Answer answer) {
        asks++;
        tokens += answer.read() + answer.written();
        if (leader != null) {
            leader.spends(answer);
        }
    }

    /** About how much of the context window the conversation takes now, in tokens. */
    public long used() {
        final long taken = Tokens.of(new Question(system == null ? told.get() : system, messages, tools,
                budget.answer(), budget.effort()));
        final long window = brain.window();
        return window <= 0L ? taken : Math.min(taken, window);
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

    /** Whether that is something the mod itself says to a model beside a player's words, which nobody is shown. */
    static boolean isNote(final String words) {
        return words.equals(PLAN_ON) || words.equals(LAST) || words.equals(SPEAK);
    }

    /* A new answer, with all it may take before it. */
    private void begin(final Message asked) {
        budget = budgets.get();
        all = leader == null ? new Steps(budget) : leader.all;
        about = leader == null ? UUID.randomUUID() : leader.about;
        steps = 0;
        ending = false;
        prompted = false;
        reviewed = 0;
        changed = false;
        painted = 0;
        questionAt = messages.size();
        messages.add(asked);
        step();
    }

    private void step() {
        if (ending || leader != null && all.spent()) {
            entries.add(new Entry.Noted(Entry.Noted.Note.TOO_MANY_STEPS));
            over();
            return;
        }
        steps++;
        all.take();
        ending = steps >= budget.steps() || leader == null && all.spent();
        if (ending) {
            // Kept as it was sent: what a model thinks holds only behind exactly what it was asked.
            messages.add(messages.removeLast().with(new Piece.Words(LAST)));
        }
        state = State.THINKING;
        writing = null;
        acting = null;
        final int mine = turn;
        if (system == null) {
            system = told.get() + "\n" + Prompts.given(quoted.mark());
        }
        final Window.Fitted fitted = Window.fit(new Question(system, messages.stream().map(quoted::of).toList(), tools,
                budget.answer(), budget.effort()), brain.window());
        cut = fitted.cut();
        stopping = brain.ask(about, fitted.question(), new Hearing(mine));
        onChange.run();
    }

    private void answered(final Answer answer) {
        spends(answer);
        stopping = null;
        writing = null;
        if (!entries.isEmpty() && entries.getLast() instanceof Entry.Wrote wrote && wrote.words().isBlank()) {
            entries.removeLast();
        }
        if (answer.end() == Answer.End.DECLINED) {
            // What set it off would go out again with every question after, and be declined again.
            messages.subList(Math.min(questionAt, messages.size()), messages.size()).clear();
            entries.add(new Entry.Noted(Entry.Noted.Note.DECLINED));
            over();
            return;
        }
        final Message message = taken(answer.message());
        if (!message.pieces().isEmpty()) {
            messages.add(message);
        }
        if (answer.end() == Answer.End.CUT) {
            entries.add(new Entry.Noted(Entry.Noted.Note.CUT));
            over();
        } else if (!message.asks().isEmpty()) {
            state = State.ACTING;
            acting = new Acting(message.asks());
            acting.begin();
        } else if (!message.words().isBlank()) {
            if (changed && reviewed < budget.reviews() && !ending) {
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
            messages.add(Message.aside(new Piece.Words(SPEAK)));
            step();
        }
    }

    /* The answer as it is kept: its actions named so that any provider takes them, and no more of them than one means. */
    private Message taken(final Message message) {
        final List<Piece> pieces = new ArrayList<>();
        int asks = 0;
        for (final Piece piece : message.pieces()) {
            if (!(piece instanceof Piece.Asks) || ++asks <= MOST_ASKS) {
                pieces.add(piece);
            }
        }
        final Message named = calls.named(new Message(message.role(), pieces));
        return cut ? named.withoutBound() : named;
    }

    /* Has somebody who did none of it look over what was done, and goes on with what they find. */
    private void review() {
        reviewed++;
        changed = false;
        state = State.ACTING;
        final Entry.Helper shown = new Entry.Helper(Entry.Helper.Kind.REVIEW, "", "");
        final Message task = Reviews.task(entries, hands.folder(), job);
        entries.add(new Entry.Helpers(List.of(shown)));
        final int mine = turn;
        final AgentRun one = new AgentRun(() -> Prompts.reviewer(hands.folder()), Tools.ofHelper(false), brain, hands,
                permissions, budget::ofHelper, IColleagues.NONE, REVIEWER, this);
        assists(one, shown, task, (ok, words) -> {
            if (mine != turn) {
                return;
            }
            if (!ok || Reviews.fine(words)) {
                over();
                return;
            }
            messages.add(Reviews.found(words));
            step();
        });
    }

    /* Sets another agent to work under this one: what it wants, the player is asked in the same place. */
    private void assists(final AgentRun one, final Entry.Helper shown, final Message task,
                         final BiConsumer<Boolean, String> then) {
        helpers.add(one);
        one.heardBy(() -> {
            one.entries.reversed().stream().filter(Entry.Did.class::isInstance).map(Entry.Did.class::cast)
                    .findFirst().ifPresent(did -> shown.does(Telling.brief(did.act(), hands.folder())));
            onChange.run();
        }, () -> {
            final String words = one.entries.reversed().stream().filter(Entry.Wrote.class::isInstance)
                    .map(each -> ((Entry.Wrote) each).words()).findFirst().orElse("");
            final String why = switch (one.entries.isEmpty() ? null : one.entries.getLast()) {
                case Entry.Failed failed -> "It could not go on: " + failed.failure().kind() + ".";
                case Entry.Noted noted -> "It did not come to its end: " + noted.note() + ".";
                case null, default -> "";
            };
            final boolean ok = !words.isBlank() && !(one.entries.getLast() instanceof Entry.Failed);
            shown.over(ok ? Entry.Did.State.DONE : Entry.Did.State.FAILED);
            // What it drew is shown here: nobody sees the conversation it drew it in.
            one.entries.stream().filter(Entry.Drew.class::isInstance).forEach(entries::add);
            final String all = words.isBlank() ? "It came back with nothing." : words;
            then.accept(ok, why.isEmpty() ? all : all + "\n(" + why + ")");
        });
        one.begin(task);
    }

    private void over() {
        state = State.IDLE;
        stopping = null;
        writing = null;
        acting = null;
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
        if (leader == null) {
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
        if (acting != null) {
            // What was done of the answer stays done, and is told as such: told it was stopped, it would do it again.
            acting.done().ifPresent(messages::add);
            acting = null;
        }
        final List<Message> mended = Mending.whole(messages);
        messages.clear();
        messages.addAll(mended);
    }

    private void hear(final String source) {
        heard.remove(source);
        heard.addFirst(source);
        while (heard.size() > MOST_HEARD) {
            heard.removeLast();
        }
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
        /* The ones somebody else was set to work for, or was refused: settled once, as the answer comes. */
        private final boolean[] elsewhere;
        private final List<Piece> seen = new ArrayList<>();
        private final int mine = turn;
        private int left;
        private int at;
        private boolean going;
        private boolean waits;
        /* Whether what is told of the one under way is the mod's own word or the player's, and nothing it gave. */
        private boolean said = true;

        Acting(final List<Piece.Asks> asked) {
            this.asked = asked;
            this.came = new Piece.Came[asked.size()];
            this.elsewhere = new boolean[asked.size()];
            this.left = asked.size();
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
                if (starts.size() >= budget.helpers() || all.spent()) {
                    many.add(place);
                    continue;
                }
                final int its = place;
                if (permissions.asks(read(place))) {
                    asks.add(() -> assisted(its, read(its), one.get()));
                    continue;
                }
                shown.add(one.get().shown());
                starts.add(() -> assists(one.get().run(), one.get().shown(), one.get().task(),
                        (ok, text) -> came(its, ok, text, one.get().from())));
            }
            if (!shown.isEmpty()) {
                entries.add(new Entry.Helpers(shown));
                starts.forEach(Runnable::run);
            }
            asks.forEach(Runnable::run);
            onChange.run();
            many.forEach(place -> came(place, false, budget.helpers() + " at once is the most you lead. Ask again for"
                    + " this one now that the others are back.", ""));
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
            while (mine == turn && at < asked.size()) {
                final int place = at++;
                if (elsewhere[place]) {
                    continue;
                }
                waits = true;
                final Act act = whole(read(place));
                one(place, act, outcome -> {
                    if (mine == turn) {
                        outcome.picture().ifPresent(seen::add);
                        waits = false;
                        came(place, outcome.ok(), outcome.text(), said ? "" : Telling.source(act, hands.folder()));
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
            if (mine != turn) {
                return;
            }
            came[place] = new Piece.Came(asked.get(place).id(), clipped(text), !ok, from);
            if (!from.isEmpty()) {
                hear(from);
            }
            if (--left == 0) {
                final List<Piece> every = new ArrayList<>(List.of(came));
                every.addAll(seen);
                messages.add(new Message(Role.PLAYER, every));
                step();
            }
        }

        /* What was asked for there; a tool this agent was never told of is none, whatever other agents have. */
        private Act read(final int place) {
            final Piece.Asks asks = asked.get(place);
            return offered.contains(asks.tool()) ? Tools.read(asks)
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
                    permissions.forGood(act);
                }
                entries.add(new Entry.Helpers(List.of(one.shown())));
                assists(one.run(), one.shown(), one.task(), (ok, text) -> came(place, ok, text, one.from()));
                onChange.run();
            });
        }

        /* Who is set to work for that act beside this agent, or empty when it is an act of its own. */
        private Optional<Assistant> assistant(final Act act) {
            if (leader != null) {
                return Optional.empty();
            }
            if (act instanceof Act.Delegate delegate) {
                return Optional.of(new Assistant(new Entry.Helper(Entry.Helper.Kind.HELPER, delegate.name(),
                        delegate.task()), Message.said(delegate.task()), new AgentRun(() -> Prompts.helper(
                        delegate.name(), hands.folder()), Tools.ofHelper(delegate.runs()), brain, hands, permissions,
                        budget::ofHelper, IColleagues.NONE, delegate.name(), AgentRun.this),
                        "the account of the helper " + delegate.name()));
            }
            return act instanceof Act.AskAgent ask ? colleagues.called(ask.to()).map(one -> new Assistant(
                    new Entry.Helper(Entry.Helper.Kind.AGENT, one.shown(), ask.words()),
                    Message.said(quoted.unmarked(ask.words())), new AgentRun(one.told(), one.tools(), one.brain(),
                    one.hands(), permissions, one::budget, IColleagues.NONE, one.shown(), AgentRun.this),
                    "the answer of " + one.shown() + ", another agent")) : Optional.empty();
        }

        private void one(final int place, final Act act, final Consumer<IHands.Outcome> then) {
            switch (act) {
                case Act.Delegate ignored -> then.accept(IHands.Outcome.of(false, "A helper hands on no work."));
                case Act.Unreadable wrong -> then.accept(IHands.Outcome.of(false, wrong.why()));
                case Act.PresentPlan plan -> plan(place, plan, then);
                case Act.WriteFile write -> change(act, write.path(), old -> write.content(), then);
                case Act.EditFile edit -> change(act, edit.path(), old -> Replacing.in(old, edit.old(),
                        edit.fresh()), then);
                case Act.MakePicture picture when picture.paid() && painted >= MOST_PAINTED ->
                        then.accept(IHands.Outcome.of(false, MOST_PAINTED + " pictures are as many as one answer"
                                + " makes. Tell the player, and make more when they ask for them."));
                default -> {
                    final Entry.Did did = shown(act);
                    if (planning() && act.changes()) {
                        denied(did, PLANS_ONLY, then);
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
            if (planning()) {
                denied(did, PLANS_ONLY, then);
                return;
            }
            hands.act(new Act.ReadFile(path, 0, 0), read -> {
                if (mine != turn) {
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
                allowed(act, diff, did, then, () -> hands.write(path, after, read.ok() ? read.text() : null,
                        outcome -> did(did, act, outcome, then)));
            });
        }

        private void plan(final int place, final Act.PresentPlan plan, final Consumer<IHands.Outcome> then) {
            final Entry.Planned shown = new Entry.Planned(plan.steps(), false);
            entries.add(shown);
            want(plan, null, (reply, words) -> {
                if (reply == Wanted.Reply.NO) {
                    // The player goes on planning, in their own words: the agent waits for them.
                    came[place] = new Piece.Came(asked.get(place).id(), "The player wants to keep planning.", true);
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

        /* Goes on with it once the player lets it, now or before. */
        private void allowed(final Act act, @Nullable final Diff diff, final Entry.Did did,
                             final Consumer<IHands.Outcome> then, final Runnable go) {
            if (!permissions.asks(act)) {
                did.now(Entry.Did.State.RUNNING);
                go(act, go);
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
                go(act, go);
            });
        }

        private void go(final Act act, final Runnable go) {
            painted += act instanceof Act.MakePicture picture && picture.paid() ? 1 : 0;
            go.run();
        }

        /* Asks the player; an answer to something the player stopped meanwhile is no answer to anything. */
        private void want(final Act act, @Nullable final Diff diff,
                          final BiConsumer<Wanted.Reply, String> then) {
            final Wanted[] itself = new Wanted[1];
            itself[0] = new Wanted(act, diff, helper, List.copyOf(heard), (reply, words) -> {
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
            changed |= outcome.ok() && act.changes()
                    && !(act instanceof Act.RunCommand run && CommandWords.onlyLooks(run.command()));
            said = false;
            if (outcome.strange()) {
                permissions.wary(true);
            }
            if (act instanceof Act.MakePicture picture) {
                outcome.drawing().ifPresent(drawing -> entries.add(new Entry.Drew(picture.name(), drawing)));
            }
            onChange.run();
            then.accept(new IHands.Outcome(outcome.ok(), Telling.of(act, outcome), outcome.picture(),
                    outcome.drawing(), outcome.strange()));
        }

        private Entry.Did shown(final Act act) {
            final Entry.Did did = new Entry.Did(act, Entry.Did.State.WAITING);
            entries.add(did);
            return did;
        }

        /* The same act with its paths whole, from the folder the agent works in, so that what is shown is what is done. */
        private Act whole(final Act act) {
            return switch (act) {
                case Act.ListFiles list -> new Act.ListFiles(path(list.path()));
                case Act.ReadFile read -> new Act.ReadFile(path(read.path()), read.from(), read.lines());
                case Act.SearchFiles search -> new Act.SearchFiles(path(search.path()), search.text());
                case Act.WriteFile write -> new Act.WriteFile(path(write.path()), quoted.unmarked(write.content()));
                case Act.EditFile edit -> new Act.EditFile(path(edit.path()), quoted.unmarked(edit.old()),
                        quoted.unmarked(edit.fresh()));
                case Act.DeleteFile delete -> new Act.DeleteFile(path(delete.path()));
                case Act.MakeFolder make -> new Act.MakeFolder(path(make.path()));
                case Act.AskAgent ask -> new Act.AskAgent(ask.to(), quoted.unmarked(ask.words()));
                case Act.MakePicture picture -> new Act.MakePicture(picture.name(), picture.words(), picture.wide(),
                        picture.drawing(), hands.paints());
                case Act.Deploy deploy -> new Act.Deploy(whole(deploy.duty()));
                default -> act;
            };
        }

        private Duty whole(final Duty duty) {
            return new Duty(duty.id(), duty.name(), duty.instructions(), duty.every(), duty.hears(), duty.commands(),
                    // Those of another computer are read there, from its own person's folder.
                    duty.folders().stream().map(each -> duty.computer().isEmpty() ? path(each) : Paths.tidy(each))
                            .distinct().toList(), duty.model(), duty.effort(),
                    duty.computer(), duty.byServer());
        }

        private String path(final String path) {
            return Paths.in(hands.folder(), path, hands.home());
        }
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
