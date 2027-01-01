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
import dev.jstech.agents.act.Mode;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.act.Permissions;
import dev.jstech.agents.act.Tools;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.talk.Calls;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.Quoted;
import dev.jstech.agents.talk.Role;
import dev.jstech.agents.talk.ToolSpec;
import dev.jstech.agents.talk.Window;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.jetbrains.annotations.Nullable;

/**
 * An agent at work on one conversation: it asks its model, does what the model asks for, tells it what came of that,
 * and asks again, until the model has nothing more to ask for. How much it does before it asks the player is theirs to
 * say ({@link Mode}). What they say meanwhile waits its turn, and a conversation that grew longer than the model holds is
 * pressed into its {@link Memory}.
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
    /* What the player said while it was at work, the first to be read first. */
    private final Deque<Waiting> waiting = new ArrayDeque<>();
    private final List<AgentRun> helpers = new ArrayList<>();
    private final GoalKeeper keeper = new GoalKeeper(this);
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
    private Again again = new Again();
    /* Where the player's last question stands among the messages, and what it shows among the entries. */
    private int questionAt;
    private int shownAt;
    /* Whether this is the last step there is, and whether the question under way went out with something left out. */
    private boolean ending;
    private boolean cut;
    /* Whether it asked for the same in vain too often, so that its next words are its last. */
    private boolean stuck;
    /* Whether it was asked to speak already, in this answer, after it had said nothing. */
    private boolean prompted;
    /* How often running an answer of its was cut off by its provider, and the words the next one goes on from. */
    private int cuts;
    @Nullable
    private Entry.Wrote halfSaid;
    private int saidBefore;
    /* How often the conversation was pressed, how long it was after, and whether a provider found it too long. */
    private int pressed;
    private int pressedAt;
    private boolean tight;
    /* What this answer may take, how often it was looked over already, and what it did since to be looked over. */
    private Budget budget;
    private int reviewed;
    private final SecondLook look = new SecondLook();
    private int painted;
    private long asks;
    private long tokens;
    /* What it wrote in all, and had written when this answer began; when that was, and how long the last one took. */
    private long written;
    private long writtenAt;
    private long beganAt;
    private long lasted;
    private UUID about = UUID.randomUUID();
    private Supplier<IBrain.Talk> talk;
    private BooleanSupplier alone = () -> true;
    /* Counts up at every stop, so what comes of a step already stopped finds it is of another time and is let go. */
    private int turn;
    @Nullable
    private Runnable stopping;
    @Nullable
    private Entry.Wrote writing;
    @Nullable
    private Making making;
    @Nullable
    private Acting acting;
    private Runnable onChange = () -> { };
    private Runnable onOver = () -> { };
    private Runnable onStep = () -> { };

    /** What the model is told of plan mode, beside the player's words: its own rules never change midway. */
    static final String PLAN_ON = "[Plan mode is on. Read what you need and change nothing; commands that only look"
            + " run, and no other. Then show your plan with present_plan and wait for the player to accept it.]";
    /** The same of the mode in which it goes on by itself. */
    static final String AUTO_ON = "[Auto mode is on: the player is not asked before what you do, and may be away. Go on"
            + " until all of it is done and tried, decide the small things yourself, and tell them at the end what you"
            + " did.]";
    static final String LAST = "This is the last step of this answer: use no tool, and tell the player what you"
            + " did, what is left and what you would do next.";
    static final String STUCK = "[You asked for the same thing over and over and it failed the same way each time, so"
            + " this is where it ends. Use no tool now: tell the player what you were after, what stands in the way,"
            + " and what you would try next.]";
    static final String SPEAK = "Tell the player in a sentence or two what came of it.";
    static final String GO_ON = "[Your answer was cut off there, being as long as your provider lets one be. Go on from"
            + " exactly where it ends, in the middle of the word if need be, and say nothing twice.]";
    static final String TOO_MUCH = "[Your answer was cut off while you were writing what a tool is given, being as long"
            + " as your provider lets one be, so nothing of it was done. Do it in parts: the first part of a file with"
            + " write_file, and each part after it with edit_file.]";
    static final String TOO_DEEP = "[You thought for as long as your provider lets an answer be, and nothing of it was"
            + " said or done. Think less, and begin with the first step.]";
    private static final Set<String> NOTES = Set.of(PLAN_ON, AUTO_ON, LAST, STUCK, SPEAK, GO_ON, TOO_MUCH, TOO_DEEP);
    /* What a reviewer is called to whoever asks which helper wants something. */
    private static final String REVIEWER = "review";
    /** The most actions one answer asks for: past it there is no plan behind them, only a model that repeats itself. */
    static final int MOST_ASKS = 64;
    /* The most running answers that may be cut off: past it a model writes without end. */
    private static final int MOST_CUTS = 8;
    private static final int MOST_HEARD = 8;
    /* How much of its window a conversation fills before it is pressed. */
    private static final double FULL = 0.92;
    private static final long MILLION = 1_000_000L;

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
        ASKING,
        /** Pressing the conversation into its memory. */
        COMPACTING
    }

    /**
     * What stands beside the player's words: a file they attached, or a picture.
     *
     * @param path    the file, whole, or what a picture that is of no file is called
     * @param content what the file holds; empty for a picture
     * @param picture the picture; null for a file of words
     */
    public record Attached(String path, String content, @Nullable Piece.Picture picture) {

        public Attached(final String path, final String content) {
            this(path, content, null);
        }
    }

    /** What a conversation took so far, its helpers and whoever looked over it among it. */
    public record Spent(long asks, long tokens) {
    }

    /** How long an answer has been going on, in milliseconds, and how many tokens were written in it. */
    public record Progress(long millis, long tokens) {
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

    AgentRun(final Supplier<String> told, final List<ToolSpec> tools, final IBrain brain, final IHands hands,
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
        final IBrain.Talk mine = new IBrain.Talk(UUID.randomUUID(), helper);
        this.talk = () -> mine;
    }

    /** Has {@code change} run whenever there is something new to show, and {@code over} whenever an answer is over. */
    public AgentRun heardBy(final Runnable change, final Runnable over) {
        this.onChange = change;
        this.onOver = over;
        return this;
    }

    /**
     * Has {@code step} run before every question to the model, with all that came of the last one in the conversation:
     * whoever keeps it on a disk keeps it on the way too, and not only once a long answer is over.
     */
    public AgentRun steppingBy(final Runnable step) {
        this.onStep = step;
        return this;
    }

    /** Says what its player left it there for: what looks over its work holds it to that, and not to a letter. */
    public AgentRun workingOn(final String instructions) {
        this.job = instructions;
        return this;
    }

    /** Says which conversation it is, for the machine that answers to keep the thread of it. */
    public AgentRun talking(final Supplier<IBrain.Talk> which) {
        this.talk = which;
        return this;
    }

    /** Says whether it may be let go on by itself here, which the server may forbid. */
    public AgentRun alone(final BooleanSupplier may) {
        this.alone = may;
        return this;
    }

    /**
     * Goes on from a conversation kept on a disk.
     *
     * @param its whether it is as this player's own game left it. One that is not is shown all the same, and is given
     *            to the model as a text somebody else may have written, never as what the two of them said
     */
    public void from(final List<Message> kept, final boolean its) {
        from(kept, its, null);
    }

    /**
     * The same, with the goal that was kept with it, which then waits for the player to say it goes on.
     *
     * @param goal null for none, and taken up only with a conversation that is this player's own
     */
    public void from(final List<Message> kept, final boolean its, @Nullable final Goal goal) {
        final List<Message> sound = calls.named(Mending.whole(kept));
        messages.clear();
        entries.clear();
        entries.addAll(Retold.of(sound));
        if (!sound.isEmpty() && sound.getLast().answersActions()) {
            // It ends in the middle of an answer: the game went while the agent was at it.
            entries.add(new Entry.Noted(Entry.Noted.Note.CUT_SHORT));
        }
        if (goal != null && its) {
            keeper.kept(goal);
        }
        own = its || sound.isEmpty();
        pressed = sound.stream().mapToInt(Memory::times).max().orElse(0);
        if (own) {
            messages.addAll(sound);
        } else {
            messages.add(Message.aside(new Piece.Words(Retold.BEFORE),
                    new Piece.Words(clipped(Retold.told(sound)), Retold.CHANGED)));
        }
        pressedAt = messages.size();
    }

    /** Whether every word of it was said in this player's own game. */
    public boolean own() {
        return own;
    }

    /** Asks it something. While it is still at the last, that waits its turn; with nothing to ask, it goes on. */
    public void ask(final String words, final List<Attached> attached, @Nullable final Piece.Picture screen) {
        sent(new Waiting(words, attached, screen, false));
    }

    /** Sets it a goal, which it works at in rounds until every check of it holds. */
    public void goal(final String words) {
        if (!words.isBlank()) {
            sent(new Waiting(words, List.of(), null, true));
        }
    }

    /** The goal it works at, or worked at last. */
    public Optional<Goal> goal() {
        return keeper.goal();
    }

    /** Lets go of its goal, one it works at stopped first. */
    public void forgetGoal() {
        if (busy() && keeper.goal().filter(Goal::open).isPresent()) {
            stop();
        }
        keeper.clear();
        onChange.run();
    }

    /** What waits to be read, the first to be read first. */
    public List<Waiting> waiting() {
        return List.copyOf(waiting);
    }

    /** Takes the last that waits back, for the player to change it. */
    public Optional<Waiting> recall() {
        final Optional<Waiting> last = Optional.ofNullable(waiting.pollLast());
        if (last.isPresent()) {
            onChange.run();
        }
        return last;
    }

    /** Lets go of one that waits. */
    public void drop(final Waiting which) {
        if (waiting.remove(which)) {
            onChange.run();
        }
    }

    /**
     * Goes on where it stopped: with its goal, or with the first that waits.
     *
     * @return whether there was anything to go on with
     */
    public boolean goOn() {
        if (busy()) {
            return false;
        }
        if (keeper.isPaused()) {
            keeper.resume();
            return true;
        }
        final Waiting next = waiting.poll();
        if (next != null) {
            begins(next);
        }
        return next != null;
    }

    /** Presses the conversation into its memory now; whether there is anything to press. */
    public boolean compact() {
        if (busy() || messages.size() <= pressedAt || messages.stream().noneMatch(each -> each.role() == Role.AGENT)) {
            return false;
        }
        budget = budgets.get().duller(pressed);
        starts();
        press(Memory.MOST_TOLD, this::finish);
        return true;
    }

    /** How many times the conversation was pressed: each time it knows less of it, and is a little duller. */
    public int pressed() {
        return pressed;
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

    /** Stops it where it is, and its helpers with it. What it did stays done, and what waits its turn still waits. */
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

    /** What it is writing into a file or a command now, as far as it came. */
    public Optional<Making> making() {
        return Optional.ofNullable(making);
    }

    /** How long the answer under way has been going on and what was written in it; of the last one, once it is over. */
    public Progress progress() {
        final long live = writing == null ? 0L : (writing.words().length() - saidBefore) / 4L;
        return busy() ? new Progress((System.nanoTime() - beganAt) / MILLION,
                written - writtenAt + live + (making == null ? 0L : making.tokens()))
                : new Progress(lasted, written - writtenAt);
    }

    /** What the player is asked about now, if anything. */
    public Optional<Wanted> wanted() {
        return Optional.ofNullable(wanted.peek());
    }

    /** Whether nothing may be changed now; whoever helps an agent is held by its plan mode too. */
    public boolean planning() {
        return permissions.mode() == Mode.PLAN;
    }

    /** Sets how much it does before it asks. */
    public void mode(final Mode fresh) {
        permissions.mode(fresh);
        onChange.run();
    }

    /** What the player let it do. */
    public Permissions permissions() {
        return permissions;
    }

    /** How often a provider was asked over it, and how many tokens that took as far as they said. */
    public Spent spent() {
        return new Spent(asks, tokens);
    }

    /** About how much of the context window the conversation takes now, in tokens: what the agent itself wrote. */
    public long used() {
        final long taken = Memory.tokens(messages);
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

    /** The conversation is over for good: the machine that keeps the thread of it is told. */
    public void forget() {
        brain.over(talk.get().id());
    }

    /** Nobody is there to go on with it: what it left running in the background is stopped. */
    public void letGo() {
        hands.letGo();
    }

    /** Whether that is something the mod itself says to a model beside a player's words, which nobody is shown. */
    static boolean isNote(final String words) {
        return NOTES.contains(words) || Memory.isHead(words) || GoalKeeper.isNote(words);
    }

    /** Shows that after all the rest. */
    void adds(final Entry entry) {
        entries.add(entry);
    }

    IHands hands() {
        return hands;
    }

    IColleagues colleagues() {
        return colleagues;
    }

    Quoted quoted() {
        return quoted;
    }

    Budget budget() {
        return budget;
    }

    String helper() {
        return helper;
    }

    boolean helps() {
        return leader != null;
    }

    boolean mayGoAlone() {
        return alone.getAsBoolean();
    }

    int turn() {
        return turn;
    }

    /** Whether as many steps were taken as whoever pays lets all of them take together. */
    boolean spentAll() {
        return all.spent();
    }

    boolean offers(final String tool) {
        return offered.contains(tool);
    }

    void tells() {
        onChange.run();
    }

    /** Has the player asked that, or has them asked no more. */
    void wants(final Wanted what) {
        wanted.add(what);
        onChange.run();
    }

    void wantsNoMore(final Wanted what) {
        wanted.remove(what);
    }

    List<String> heard() {
        return List.copyOf(heard);
    }

    void hear(final String source) {
        heard.remove(source);
        heard.addFirst(source);
        while (heard.size() > MOST_HEARD) {
            heard.removeLast();
        }
    }

    /** It did that, {@code diff} what changed in a file by it: enough of such and it is looked over before it is done. */
    void did(final Act act, final Optional<Diff> diff) {
        look.did(act, diff);
    }

    int painted() {
        return painted;
    }

    void paints() {
        painted++;
    }

    String clipped(final String text) {
        final int most = budget.reads();
        return text.length() <= most ? text : text.substring(0, most) + "\n[the rest is left out: "
                + (text.length() - most) + " more characters]";
    }

    /** What the agent said last since that entry, or empty when it said nothing. */
    String lastWords(final int since) {
        for (int at = entries.size() - 1; at >= Math.min(since, entries.size()); at--) {
            if (entries.get(at) instanceof Entry.Wrote wrote && !wrote.words().isBlank()) {
                return wrote.words();
            }
        }
        return "";
    }

    /** The pictures it was given last, by the player or as it looked at a window, for another agent it asks about. */
    List<Piece> given() {
        return messages.reversed().stream().map(each -> each.pieces().stream().filter(Piece.Picture.class::isInstance)
                .toList()).filter(each -> !each.isEmpty()).findFirst().orElse(List.of());
    }

    /** An agent under this one, with this one's hands and leaves. */
    AgentRun under(final Supplier<String> toldOf, final List<ToolSpec> with, final String called) {
        return new AgentRun(toldOf, with, brain, hands, permissions, () -> budget.ofHelper(), IColleagues.NONE, called,
                this);
    }

    /** Sets another agent to work under this one: what it wants, the player is asked in the same place. */
    void assists(final AgentRun one, final Entry.Helper shown, final Message task,
                 final BiConsumer<Boolean, String> then) {
        final int mine = turn;
        helpers.add(one);
        one.heardBy(() -> {
            one.entries.reversed().stream().filter(Entry.Did.class::isInstance).map(Entry.Did.class::cast)
                    .findFirst().ifPresent(did -> shown.does(Telling.brief(did.act(), hands.folder())));
            onChange.run();
        }, () -> {
            one.forget();
            final String words = one.lastWords(0);
            final String why = switch (one.entries.isEmpty() ? null : one.entries.getLast()) {
                case Entry.Failed failed -> "It could not go on: " + failed.failure().kind() + ".";
                case Entry.Noted noted -> "It did not come to its end: " + noted.note() + ".";
                case null, default -> "";
            };
            final boolean ok = !words.isBlank() && !(one.entries.getLast() instanceof Entry.Failed);
            shown.over(ok ? Entry.Did.State.DONE : Entry.Did.State.FAILED);
            // What it drew is shown here: nobody sees the conversation it drew it in.
            one.entries.stream().filter(Entry.Drew.class::isInstance).forEach(entries::add);
            final String whole = words.isBlank() ? "It came back with nothing." : words;
            if (mine == turn) {
                then.accept(ok, why.isEmpty() ? whole : whole + "\n(" + why + ")");
            }
        });
        one.begin(task);
    }

    /** Asks the model something beside the conversation, with no tool; the agent stops where it fails. */
    void plain(final Question question, final Consumer<String> more, final Consumer<Answer> then) {
        plain(State.THINKING, question, more, then, this::failed);
    }

    /** A new answer, with all it may take before it. */
    void begin(final Message asked) {
        budget = budgets.get().duller(pressed);
        all = leader == null ? new Steps(budget) : leader.all;
        about = leader == null ? UUID.randomUUID() : leader.about;
        steps = 0;
        ending = false;
        reviewed = 0;
        look.begins();
        painted = 0;
        tight = false;
        questionAt = messages.size();
        shownAt = Math.max(0, entries.size() - 1);
        starts();
        goesOn(asked);
    }

    /** Goes on with the same answer from something more it is told. */
    void goesOn(final Message more) {
        messages.add(more);
        again = new Again();
        ending = false;
        stuck = false;
        prompted = false;
        cuts = 0;
        step();
    }

    /** What came of every action asked for: the next step, with the next word of the player's when there is one. */
    void acted(final Message came) {
        messages.add(came);
        acting = null;
        final Waiting next = waiting.peek();
        if (next != null && !next.goal() && !ending) {
            waiting.poll();
            spoken(next);
            for (final Piece piece : pieces(next)) {
                messages.add(messages.removeLast().with(piece));
            }
        }
        step();
    }

    /** Takes what came of one of them; whether the same came of the same too often by now. */
    boolean repeats(final Piece.Asks which, final boolean ok, final String text) {
        return again.stuck(which, ok, text) && !stuck;
    }

    /** What it is told of having asked for the same in vain before; empty for nothing. */
    String warning(final Piece.Asks which, final String text) {
        return again.warning(which, text);
    }

    /** One of them came to nothing the same way so often that the agent is going round in circles. */
    void goesRound() {
        stuck = true;
        entries.add(new Entry.Noted(Entry.Noted.Note.GOING_ROUND));
    }

    /** Stops what is under way for the player to say more first: the agent waits for them. */
    void waitsForWords() {
        halt();
        over();
    }

    /** The answer is over and there is nothing left of it to do; what waits its turn is next. */
    void finish() {
        over();
        if (leader == null && !busy()) {
            final Waiting next = waiting.poll();
            if (next != null) {
                begins(next);
            }
        }
    }

    private void sent(final Waiting what) {
        if (what.empty()) {
            goOn();
        } else if (busy()) {
            waiting.add(what);
            onChange.run();
        } else {
            begins(what);
        }
    }

    private void begins(final Waiting what) {
        if (what.goal()) {
            starts();
            keeper.begin(what.words());
            return;
        }
        final List<Piece> all = new ArrayList<>();
        if (messages.size() == 1 && messages.getFirst().aside() && !Memory.is(messages.getFirst())) {
            // What was talked of before goes with the first question about it: nobody answered it on its own.
            all.addAll(messages.removeFirst().pieces());
        }
        spoken(what);
        all.addAll(pieces(what));
        // They have something to say on the way to a goal, and it goes on from there.
        all.add(new Piece.Words(keeper.joins()));
        all.removeIf(piece -> piece instanceof Piece.Words words && words.text().isEmpty());
        begin(new Message(Role.PLAYER, all));
    }

    /* The player speaks: what a stranger said before is behind them, and they know what they ask for now. */
    private void spoken(final Waiting what) {
        permissions.wary(false);
        heard.clear();
        what.attached().forEach(file -> hear(Retold.FILE + Paths.name(file.path())));
        // The first picture they gave stands over their words, where the screen would if they showed that.
        final Piece.Picture shown = what.screen() != null ? what.screen() : what.attached().stream()
                .map(Attached::picture).filter(Objects::nonNull).findFirst().orElse(null);
        entries.add(new Entry.Said(what.words(), what.attached().stream().map(file -> Paths.name(file.path()))
                .toList(), shown));
    }

    private List<Piece> pieces(final Waiting what) {
        final List<Piece> pieces = new ArrayList<>();
        pieces.add(new Piece.Words(what.words().isBlank() ? "Look at this." : what.words()));
        for (final Attached file : what.attached()) {
            pieces.add(file.picture() != null ? file.picture() : new Piece.Words(clipped(file.content()),
                    Retold.FILE + file.path()));
        }
        if (what.screen() != null) {
            pieces.add(what.screen());
        }
        mode().forEach(words -> pieces.add(new Piece.Words(words)));
        return pieces;
    }

    /* What the model is told of how it works now, beside what the player says. */
    private List<String> mode() {
        return switch (permissions.mode()) {
            case PLAN -> List.of(PLAN_ON);
            case AUTO -> keeper.works() ? List.of() : List.of(AUTO_ON);
            case ASK, EDITS -> List.of();
        };
    }

    private void starts() {
        beganAt = System.nanoTime();
        writtenAt = written;
    }

    private void step() {
        if (ending || leader != null && all.spent()) {
            entries.add(new Entry.Noted(Entry.Noted.Note.TOO_MANY_STEPS));
            stopped();
            return;
        }
        if (isFull()) {
            press(Memory.MOST_TOLD, this::step);
            return;
        }
        onStep.run();
        steps++;
        again.next();
        all.take();
        ending = stuck || budget.steps() > 0 && steps >= budget.steps() || leader == null && all.spent();
        if (ending) {
            // Kept as it was sent: what a model thinks holds only behind exactly what it was asked.
            messages.add(messages.removeLast().with(new Piece.Words(stuck ? STUCK : LAST)));
        }
        asks();
    }

    private void asks() {
        state = State.THINKING;
        writing = halfSaid;
        saidBefore = halfSaid == null ? 0 : halfSaid.words().length();
        halfSaid = null;
        making = null;
        acting = null;
        final int mine = turn;
        if (system == null) {
            system = told.get() + "\n" + Prompts.given(quoted.mark());
        }
        final Window.Fitted fitted = Window.fit(new Question(system, messages.stream().map(quoted::of).toList(), tools,
                budget.answer(), budget.effort()));
        cut = fitted.cut();
        stopping = brain.ask(about, talk.get(), fitted.question(), new Hearing(mine));
        onChange.run();
    }

    private void answered(final Answer answer) {
        final Making unfinished = making;
        final Entry.Wrote said = writing;
        spends(answer);
        stopping = null;
        writing = null;
        making = null;
        if (!entries.isEmpty() && entries.getLast() instanceof Entry.Wrote wrote && wrote.words().isBlank()) {
            entries.removeLast();
        }
        if (answer.end() == Answer.End.DECLINED) {
            // What set it off would go out again with every question after, and be declined again.
            messages.subList(Math.min(questionAt, messages.size()), messages.size()).clear();
            entries.add(new Entry.Noted(Entry.Noted.Note.DECLINED));
            stopped();
            return;
        }
        final Message message = taken(answer.message());
        if (answer.end() == Answer.End.CUT) {
            cutOff(message, unfinished != null, said);
            return;
        }
        if (!message.pieces().isEmpty()) {
            messages.add(message);
        }
        cuts = 0;
        if (!message.asks().isEmpty()) {
            state = State.ACTING;
            acting = new Acting(this, message.asks());
            acting.begin();
        } else if (!message.words().isBlank()) {
            said();
        } else if (prompted) {
            entries.add(new Entry.Noted(Entry.Noted.Note.SILENT));
            stopped();
        } else {
            // A small model may keep to its thoughts what it meant to say: it is asked for it once.
            prompted = true;
            messages.add(Message.aside(new Piece.Words(SPEAK)));
            step();
        }
    }

    /* It said all it had to: somebody looks at the goal it works at, or over the much it changed, or it is over. */
    private void said() {
        if (keeper.works() && ending && !stuck) {
            entries.add(new Entry.Noted(Entry.Noted.Note.TOO_MANY_STEPS));
            stopped();
        } else if (keeper.works()) {
            state = State.ACTING;
            keeper.ended();
            onChange.run();
        } else if (look.worth() && reviewed < budget.reviews() && !ending) {
            review();
        } else {
            finish();
        }
    }

    /*
     * Its provider ends an answer after so many tokens, wherever it is. That is no end of the agent's own: it goes on
     * from there, as often as it takes and no more than a model takes that means to end at all.
     */
    private void cutOff(final Message message, final boolean asking, @Nullable final Entry.Wrote said) {
        final boolean spoke = !message.words().isBlank();
        if (spoke) {
            messages.add(message);
        }
        if (++cuts > MOST_CUTS || ending) {
            entries.add(new Entry.Noted(Entry.Noted.Note.CUT));
            stopped();
            return;
        }
        halfSaid = spoke && !asking ? said : null;
        messages.add(Message.aside(new Piece.Words(asking ? TOO_MUCH : spoke ? GO_ON : TOO_DEEP)));
        step();
    }

    /* The answer as it is kept: its actions named so that any provider takes them, and no more of them than one means. */
    private Message taken(final Message message) {
        final List<Piece> pieces = new ArrayList<>();
        int many = 0;
        for (final Piece piece : message.pieces()) {
            if (!(piece instanceof Piece.Asks) || ++many <= MOST_ASKS) {
                pieces.add(piece);
            }
        }
        final Message named = calls.named(new Message(message.role(), pieces));
        return cut ? named.withoutBound() : named;
    }

    /* Has somebody who did none of it look over what was done, and goes on with what they find. */
    private void review() {
        reviewed++;
        look.begins();
        state = State.ACTING;
        final Entry.Helper shown = new Entry.Helper(Entry.Helper.Kind.REVIEW, "", "");
        final Message task = Reviews.task(entries.subList(Math.min(shownAt, entries.size()), entries.size()),
                hands.folder(), job);
        entries.add(new Entry.Helpers(List.of(shown)));
        assists(under(() -> Prompts.reviewer(hands.folder()), Tools.ofHelper(false), REVIEWER), shown, task,
                (ok, words) -> {
                    if (!ok || Reviews.fine(words)) {
                        finish();
                        return;
                    }
                    messages.add(Reviews.found(words));
                    step();
                });
    }

    /*
     * Whether it holds as much of its own as the window takes. One just pressed is let go on first: a window smaller
     * than what is kept would have it pressed for ever.
     */
    private boolean isFull() {
        final long window = brain.window();
        return window > 0L && messages.size() > pressedAt + 1 && Memory.tokens(messages) >= window * FULL;
    }

    /* Has the agent write down what it needs of the conversation, and lets go of the rest. */
    private void press(final int letters, final Runnable then) {
        final Entry.Compacted shown = new Entry.Compacted(pressed + 1, messages.size(), used(), budget);
        entries.add(shown);
        press(shown, letters, then);
    }

    private void press(final Entry.Compacted shown, final int letters, final Runnable then) {
        plain(State.COMPACTING, Memory.question(messages, budget, letters), shown::more, answer -> {
            final List<Message> end = Memory.tail(messages, tight);
            final List<Message> rest = messages.subList(0, messages.size() - end.size());
            final List<String> more = new ArrayList<>(mode());
            if (keeper.works()) {
                more.add(keeper.note());
            }
            pressed++;
            budget = budgets.get().duller(pressed);
            final String notes = answer.message().words();
            final Message page = Memory.of(rest, notes, pressed, budget, more);
            messages.clear();
            messages.add(page);
            messages.addAll(end);
            pressedAt = messages.size();
            questionAt = Math.min(1, messages.size());
            shown.over(notes, used(), budget);
            then.run();
        }, failure -> {
            final int fewer = Math.min(letters, Memory.told(messages).length()) / 3;
            if (failure.kind() == Failure.Kind.TOO_LONG && fewer >= Memory.LEAST_TOLD) {
                press(shown, fewer, then);
            } else {
                entries.remove(shown);
                failed(failure);
            }
        });
    }

    private void plain(final State as, final Question question, final Consumer<String> more,
                       final Consumer<Answer> then, final Consumer<Failure> refused) {
        final int mine = turn;
        state = as;
        all.take();
        stopping = brain.ask(about, talk.get(), question.over(question.messages().stream().map(quoted::of).toList()),
                new IBrain.IHearing() {
                    @Override
                    public void queued(final int ahead) {
                        before = ahead;
                    }

                    @Override
                    public void words(final String some) {
                        if (mine == turn) {
                            more.accept(some);
                            onChange.run();
                        }
                    }

                    @Override
                    public void done(final Answer answer) {
                        if (mine == turn) {
                            spends(answer);
                            stopping = null;
                            then.accept(answer);
                        }
                    }

                    @Override
                    public void failed(final Failure failure) {
                        if (mine == turn) {
                            stopping = null;
                            refused.accept(failure);
                        }
                    }
                });
        onChange.run();
    }

    private void failed(final Failure failure) {
        entries.add(new Entry.Failed(failure));
        stopped();
    }

    private void spends(final Answer answer) {
        final long wrote = answer.written() > 0L ? answer.written() : answer.message().words().length() / 4L;
        asks++;
        tokens += answer.read() + answer.written();
        written += wrote;
        keeper.wrote(wrote);
        if (leader != null) {
            leader.spends(answer);
        }
    }

    /* It ended for a reason that is not its own: a goal waits for the player, and so does what waits its turn. */
    private void stopped() {
        keeper.pause();
        over();
    }

    private void over() {
        lasted = (System.nanoTime() - beganAt) / MILLION;
        state = State.IDLE;
        stopping = null;
        writing = null;
        halfSaid = null;
        making = null;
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
            each.forget();
        });
        helpers.clear();
        if (leader == null) {
            wanted.clear();
        }
        keeper.pause();
        entries.removeIf(entry -> entry instanceof Entry.Compacted half && !half.isOver());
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
        public void asking(final String tool) {
            if (mine == turn) {
                making = new Making(tool);
                onChange.run();
            }
        }

        @Override
        public void giving(final String more) {
            if (mine == turn && making != null) {
                making.more(more);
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
            if (mine != turn) {
                return;
            }
            making = null;
            if (failure.kind() == Failure.Kind.TOO_LONG && !tight) {
                // Longer than the real model takes, however much room there is in the game: it goes on from its notes.
                tight = true;
                press(Memory.MOST_TOLD / 3, AgentRun.this::step);
            } else {
                AgentRun.this.failed(failure);
            }
        }
    }
}
