/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import com.mojang.authlib.GameProfile;
import dev.jstech.agents.act.CommandWords;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.duty.Hears;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.run.IHands;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.agents.text.Plain;
import dev.jstech.computers.api.machine.ComputerFolder;
import dev.jstech.computers.api.machine.Computers;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.network.INetwork;
import dev.jstech.computers.api.network.Networks;
import dev.jstech.computers.eventlog.EventLevel;
import dev.jstech.computers.host.IHostAddress;
import dev.jstech.core.text.GameText;
import dev.jstech.core.text.Text;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.jetbrains.annotations.Nullable;

/**
 * The agents left at work on the computers of a world: wakes each when its time comes or a letter does, lets it do what
 * its player gave it leave for, and keeps what it says. One works while its computer is on with its agent's program for
 * the terminal running there, as any service of a computer does.
 *
 * <p>Who wrote a letter is what this desk knows, from handing it over itself, and never what the letter says.
 */
public final class DutyDesk {

    private final AgentsServer agents;
    private final OwnerDesk owners;
    private final LetterBox letters = new LetterBox();
    private final Mail mail = new Mail();
    /* The letters handed over and not come to where they go yet, by their ids. */
    private final Map<UUID, Posted> posted = new HashMap<>();
    private final Map<UUID, DutyRun> running = new HashMap<>();
    @Nullable
    private Duties duties;
    private int ticks;

    /** Ticks in a minute of the player's. */
    static final int MINUTE = 1_200;
    private static final String WOKE_TOO_OFTEN = "WOKE_TOO_OFTEN";
    /* What costs nobody anything and is no fault of the agent's: it waits for its next time and is not paused for it. */
    private static final Set<String> WAITS = Set.of(Failure.Kind.NO_PROVIDER.name(), Failure.Kind.NOT_SERVED.name(),
            Failure.Kind.MACHINE_TOO_SLOW.name(), Failure.Kind.LOST.name(), Failure.Kind.OUT_OF_QUESTIONS.name(), Failure.Kind.UNREACHABLE.name());
    /* Past this many troubles in a row it only spends its player's money. */
    private static final int MOST_FAILURES = 3;
    private static final int SWEEP = 600;
    private static final int LOOK = 20;
    /* How many one player may have at work at once, and awake at once by the clock. */
    private static final int MOST_EACH = 24;
    private static final int MOST_AWAKE = 3;
    /* A computer that is not ticked for this long has nobody near it: what was under way there is begun again later. */
    private static final int STILL = 200;
    private static final int OPERATOR = 2;
    private static final int MOST_TOLD = 300;
    private static final int MOST_NAME = 48;

    public DutyDesk(final AgentsServer agents) {
        this.agents = agents;
        this.owners = new OwnerDesk(agents.server());
    }

    /** A letter handed over here, and whether the one it came to is an agent of the same player's. */
    private static final class Posted {

        private final Letter letter;
        private final String name;
        private final String host;
        private final Optional<IComputer> from;
        private final long at;
        private boolean own;

        Posted(final Letter letter, final String name, final String host, final Optional<IComputer> from,
               final long at) {
            this.letter = letter;
            this.name = name;
            this.host = host;
            this.from = from;
            this.at = at;
        }

        /* Whether that is where it goes: anybody else who holds up its id holds up one they read on the way. */
        boolean goesTo(final IComputer computer, final String to) {
            final String called = computer.hostname().orElse("");
            return name.equalsIgnoreCase(to) && (host.equals("localhost")
                    ? from.flatMap(IComputer::node).equals(computer.node())
                    : called.equalsIgnoreCase(host) || called.regionMatches(true, 0, host + ".", 0, host.length() + 1));
        }
    }

    /** One tick of the ones that have that brand's program to work with on {@code computer}. */
    public void tick(final IComputer computer, final Brand brand) {
        for (final DutyState each : duties().on(computer)) {
            if (each.duty().runsOn().brand() == brand) {
                tick(computer, each);
            }
        }
    }

    /** One tick of what goes on between them; {@code runs} is whether the world's own time goes by. */
    public void tick(final boolean runs) {
        owners.tick();
        mail.tick();
        if (!runs) {
            return;
        }
        ticks++;
        if (ticks % SWEEP == 0) {
            letters.sweep(now());
            posted.values().removeIf(each -> now() - each.at > Mail.LONGEST);
        }
        // Of a computer that went off, or that nobody is near, nothing goes on.
        for (final Map.Entry<UUID, DutyRun> each : List.copyOf(running.entrySet())) {
            final Optional<DutyState> state = duties().get(each.getKey());
            final Optional<IComputer> computer = state.flatMap(this::computer);
            if (computer.isEmpty() || !computer.get().hasProgram(AgentsContent.terminal(state.get().duty().runsOn()
                    .brand())) || ticks - each.getValue().tickedAt() > STILL) {
                state.ifPresent(one -> again(one, each.getValue()));
                end(each.getKey(), "Its computer went off.");
            }
        }
    }

    /** Does what a player's game asks about them. */
    public void does(final ServerPlayer player, final IComputer computer, final DoWork asked,
                     final Consumer<WorkDone> to) {
        final Consumer<IHands.Outcome> then = outcome -> to.accept(new WorkDone(asked.id(), outcome.ok(),
                outcome.text(), outcome.strange()));
        switch (asked.known()) {
            case AGENTS -> then.accept(IHands.Outcome.of(true, listed(computer, player.getUUID(), null)));
            case LETTER -> post(() -> Computers.at(computer.level(), computer.address(), computer.node().orElseThrow()),
                    "agent" + at(computer), player.getUUID(), List.of(), asked.path(), asked.text(), then);
            case DEPLOY -> then.accept(Duty.read(asked.text()).map(duty -> deploy(player, computer, duty)).orElse(
                    IHands.Outcome.of(false, "That does not say what to deploy.")));
            case RETIRE -> then.accept(retire(player, computer, asked.path()));
            case DUTIES -> then.accept(IHands.Outcome.of(true, DutyList.of(this, player, computer)));
            case DUTY -> then.accept(order(player, computer, asked.path(), asked.text()));
            default -> then.accept(IHands.Outcome.of(false, "That cannot be done here."));
        }
    }

    /** That player left: what their game was asked is asked of nobody. */
    public void left(final UUID player) {
        owners.left(player);
    }

    /** Lets go of everything as the server goes; what was under way is begun again when the world is back. */
    public void close() {
        final List<DutyRun> all = List.copyOf(running.values());
        running.clear();
        owners.close();
        mail.close();
        all.forEach(DutyRun::stop);
    }

    /** How many of that brand's work on {@code computer}. */
    public int on(final IComputer computer, final Brand brand) {
        return (int) duties().on(computer).stream().filter(each -> each.on()
                && each.duty().runsOn().brand() == brand).count();
    }

    /** The one of that name on {@code computer}, or empty. */
    public Optional<DutyState> named(final IComputer computer, final String name) {
        return duties().on(computer, name);
    }

    /** Whether that one is awake now. */
    public boolean awake(final DutyState duty) {
        return running.containsKey(duty.duty().id());
    }

    /** What has the players' games answer for their own. */
    public OwnerDesk owners() {
        return owners;
    }

    /** The folder an agent of that name has for its own on {@code computer}. */
    public static String folder(final IComputer computer, final String name) {
        return computer.files().folder(ComputerFolder.HOME) + "/Agents/" + name;
    }

    /** What the world keeps of them now. */
    public CompoundTag saved(final HolderLookup.Provider registries) {
        return duties().save(new CompoundTag(), registries);
    }

    /** What a world's file of them comes to once this version has read it and written it again. */
    public static CompoundTag resaved(final CompoundTag file, final HolderLookup.Provider registries) {
        return Duties.load(file, registries).save(new CompoundTag(), registries);
    }

    /** Every one of them, for whoever runs the server: its address, its player, and how it stands, a line for each. */
    public List<String> lines() {
        return duties().all().stream().map(each -> address(each) + ", " + each.ownerName() + "'s, "
                + (each.duty().every() == 0 ? "for letters" : "every " + each.duty().every() + " min") + ", "
                + (awake(each) ? "awake" : each.on() ? "asleep" : "paused") + ", asked " + each.questions()
                + " times").toList();
    }

    /**
     * Pauses or takes off, for whoever runs the server, every one of that address, that name or that player.
     *
     * @return how many
     */
    public int operates(final String named, final boolean off) {
        final List<DutyState> meant = duties().all().stream().filter(each -> address(each).equalsIgnoreCase(named)
                || each.duty().name().equalsIgnoreCase(named) || each.ownerName().equalsIgnoreCase(named)).toList();
        meant.forEach(each -> {
            if (off) {
                remove(each);
            } else {
                pause(each, DutyState.Rest.HELD);
            }
        });
        return meant.size();
    }

    /**
     * Leaves an agent at work for {@code player}.
     *
     * @param from the computer it is asked for on
     */
    public IHands.Outcome deploy(final ServerPlayer player, final IComputer from, final Duty wanted) {
        final Optional<String> wrong = wanted.wrong();
        if (wrong.isPresent()) {
            return IHands.Outcome.of(false, wrong.get());
        }
        final List<IComputer> found = wanted.computer().isEmpty() ? List.of(from)
                : Networks.of(from).map(network -> called(network, wanted.computer())).orElse(List.of());
        if (found.size() > 1) {
            return IHands.Outcome.of(false, "More than one computer goes by " + wanted.computer() + ". Say which by its"
                    + " address: " + found.stream().map(each -> each.hostname().orElse(each.name()))
                    .collect(Collectors.joining(", ")) + ".");
        }
        if (found.isEmpty() || !found.getFirst().ready()) {
            return IHands.Outcome.of(false, "No computer of this network called " + wanted.computer() + " is on.");
        }
        final IComputer computer = found.getFirst();
        final boolean remote = !computer.node().equals(from.node());
        final Duty duty = placed(wanted, computer);
        final Optional<String> refused = refused(player, computer, duty, remote);
        if (refused.isPresent()) {
            return IHands.Outcome.of(false, refused.get());
        }
        final DutyState state = new DutyState(duty, player.getUUID(), player.getGameProfile().getName(), computer,
                remote, duty.every() == 0 ? Long.MAX_VALUE : now());
        // One of the same name may have been there before, and what it was told to remember is not for this one.
        final boolean older = DutyLog.putAway(computer, folder(computer, duty.name()));
        duties().add(state);
        Networks.of(computer).ifPresent(network -> network.log(EventLevel.INFO, computer,
                DutyTexts.DEPLOYED.with(state.ownerName(), duty.name())));
        if (remote) {
            computer.announce(Text.literal(duty.name()), DutyTexts.LEFT_HERE.text(),
                    DutyTexts.LEFT_BY.with(state.ownerName(), duty.name()),
                    AgentsContent.terminal(duty.runsOn().brand()));
        }
        return IHands.Outcome.of(true, address(state) + " is at work. " + (duty.every() == 0
                ? "It wakes when a letter comes." : "It wakes now and every " + duty.every() + " minutes.")
                + " It works while that computer is on and somebody or something keeps its place loaded. Do not wait for"
                + " it. What it does is in " + folder(computer, duty.name()) + "/log.txt, and under At work in the"
                + " player's window." + (older ? " The notes of the one that had this name before are put away as"
                + " notes.old.md." : ""));
    }

    /** The agents an agent of {@code asker} on {@code computer} may write to; {@code but} is the one that asks. */
    String listed(final IComputer computer, final UUID asker, @Nullable final DutyState but) {
        return DutyList.told(this, computer, asker, but);
    }

    /** Has {@code duty} write to another agent, with whoever waits for it kept in mind. */
    void write(final DutyState duty, final DutyRun run, final String to, final String words,
               final Consumer<IHands.Outcome> then) {
        final List<UUID> chain = new ArrayList<>(run.woken() == null ? List.of() : run.woken().chain());
        chain.add(duty.duty().id());
        post(() -> computer(duty), address(duty), duty.owner(), chain, to, words, outcome -> {
            run.awaits(null);
            then.accept(outcome);
        });
    }

    /**
     * The letter that came to {@code name} on {@code computer}, with who wrote it: as this desk handed it over, once
     * and to nobody else, or a stranger's when it did not.
     */
    Letter vouched(final IComputer computer, final String name, final Letter.Body body) {
        final Posted found = body.id().map(posted::get).orElse(null);
        if (found == null || !found.goesTo(computer, name)) {
            return Letter.ofAStranger(body.words());
        }
        posted.remove(found.letter.id());
        duties().on(computer, name).ifPresent(state -> found.own = found.letter.isOf(state.owner()));
        return found.letter;
    }

    /** Puts a letter in the box of an agent of {@code computer}; an error comes back, or nothing when it is in. */
    Optional<String> receive(final IComputer computer, final String name, final Letter letter) {
        final Optional<DutyState> found = duties().on(computer, name);
        if (found.isEmpty()) {
            return Optional.of("No agent called " + name + " is at work there.");
        }
        final DutyState duty = found.get();
        final Optional<String> deaf = deaf(computer, duty, letter);
        if (deaf.isPresent()) {
            return deaf;
        }
        if (!answerable(duty)) {
            return Optional.of("Nobody can answer for " + name + " now: its player is away.");
        }
        if (!duty.hears(letter.sender())) {
            return Optional.of(name + " heard enough from you this hour.");
        }
        if (!letters.put(duty.duty().id(), letter, now())) {
            return Optional.of(name + " has more letters than it can answer. Write again later.");
        }
        if (!letter.chain().isEmpty()) {
            Optional.ofNullable(running.get(letter.chain().getLast())).ifPresent(run ->
                    run.awaits(duty.duty().id()));
        }
        return Optional.empty();
    }

    /** What came of a letter put in a box here. */
    Optional<LetterBox.Answer> answer(final UUID letter) {
        return letters.answer(letter);
    }

    /** Tells the player of {@code duty} something, where they are and in its log, with the letter that led to it. */
    void tells(final DutyState duty, @Nullable final Letter woken, final String words, final boolean urgent) {
        // The agent's own words may be a stranger's, copied: they are one line here, whatever they hold.
        final String one = Plain.visible(words).replace('\n', ' ').strip();
        final String plain = one.length() <= MOST_TOLD ? one : one.substring(0, MOST_TOLD) + "...";
        final Text said = woken == null || woken.isOf(duty.owner()) ? Text.literal(plain)
                : DutyTexts.AFTER_LETTER.with(plain, woken.from());
        computer(duty).ifPresent(computer -> {
            final Text title = Text.literal(duty.duty().name());
            DutyLog.add(computer, duty, (urgent ? "! " : "* ") + plain);
            computer.announce(title, DutyTexts.FROM.with(duty.duty().name(), computer.name()), said,
                    AgentsContent.terminal(duty.duty().runsOn().brand()));
            if (urgent) {
                Networks.of(computer).ifPresent(network -> network.alert(title, said));
            }
        });
        tellOwner(duty, said);
    }

    /** The computer {@code duty} works on, while it is up; a notebook, in whichever world it is carried. */
    Optional<IComputer> computer(final DutyState duty) {
        final ServerLevel level = server().getLevel(duty.level());
        final Optional<IComputer> there = level == null ? Optional.empty() : at(level, duty);
        return (there.isPresent() || !(duty.host() instanceof IHostAddress.Notebook) ? there
                : elsewhere(duty)).filter(IComputer::ready);
    }

    /** What every other agent writes to it by: its name, and its computer's on the networks. */
    String address(final DutyState duty) {
        return duty.duty().name() + (duty.duty().computer().isEmpty() ? "" : "@" + duty.duty().computer());
    }

    Duties duties() {
        if (duties == null) {
            duties = Duties.of(server());
        }
        return duties;
    }

    /** What it shares with the players' own: the server's keys, their limits, the turns and the work. */
    AgentsServer agents() {
        return agents;
    }

    long now() {
        return server().overworld().getGameTime();
    }

    private MinecraftServer server() {
        return agents.server();
    }

    private void tick(final IComputer computer, final DutyState duty) {
        final UUID id = duty.duty().id();
        if (duty.node().isEmpty() || !computer.address().equals(duty.host())
                || !computer.level().dimension().equals(duty.level()) || now() % MINUTE == 0L) {
            duties().follow(duty, computer);
        }
        final DutyRun run = running.get(id);
        if (run != null) {
            run.tick(ticks);
            if (run.over()) {
                running.remove(id);
                ended(computer, duty, run);
            }
            return;
        }
        if (!duty.on()) {
            return;
        }
        if (letters.any(id, now())) {
            final Letter letter = letters.take(id);
            if (!wake(computer, duty, letter)) {
                letters.answer(letter.id(), false, duty.duty().name() + " woke too often this hour.", now());
            }
        } else {
            clock(computer, duty);
        }
    }

    /*
     * Wakes it when its time has come. The time of the next one keeps its place in the hour, so that agents deployed at
     * different moments never fall into step; where many are late together, they wake a few at a time.
     */
    private void clock(final IComputer computer, final DutyState duty) {
        final long every = (long) duty.duty().every() * MINUTE;
        if (every > 0L && duty.next() - now() > every) {
            // The world's time went back since it was set.
            duty.next(now() + every);
        }
        if (now() < duty.next() || now() % LOOK != 0L || !duty.rested() || awake(duty.owner()) >= MOST_AWAKE) {
            return;
        }
        if (!answerable(duty)) {
            if (!duty.trouble().equals(Failure.Kind.NO_PROVIDER.name())) {
                duty.waits(Failure.Kind.NO_PROVIDER.name());
                duties().setDirty();
            }
            return;
        }
        final long before = duty.next();
        duty.next(every == 0L ? Long.MAX_VALUE : before + ((now() - before) / every + 1L) * every);
        if (!wake(computer, duty, null) && duty.on()) {
            // Tried again soon, rather than a whole time later: a day may pass between two of them.
            duty.next(Math.min(duty.next(), now() + MINUTE));
            if (!duty.trouble().equals(WOKE_TOO_OFTEN)) {
                duty.waits(WOKE_TOO_OFTEN);
                DutyLog.add(computer, duty, "woke as often as this server lets it this hour, and waits");
            }
        }
        duties().setDirty();
    }

    private long awake(final UUID owner) {
        return running.keySet().stream().flatMap(id -> duties().get(id).stream())
                .filter(each -> each.owner().equals(owner)).count();
    }

    /* Whether there is anybody to answer for it: its player's own game, or the server where they said it may. */
    private boolean answerable(final DutyState duty) {
        return owners.there(duty.owner()) || duty.duty().byServer()
                && agents.book().of(duty.duty().runsOn()).ready();
    }

    private boolean wake(final IComputer computer, final DutyState duty, @Nullable final Letter letter) {
        final Optional<Text> unwelcome = unwelcome(computer, duty);
        if (unwelcome.isPresent()) {
            pause(duty, DutyState.Rest.HELD);
            Networks.of(computer).ifPresent(network -> network.log(EventLevel.WARN, computer, unwelcome.get()));
            tellOwner(duty, unwelcome.get());
            return false;
        }
        if (!duty.wakes(agents.book().wakesAnHour(), letter == null)) {
            return false;
        }
        duties().follow(duty, computer);
        duty.began(now(), letter == null);
        duties().setDirty();
        // Its commands are typed in its own folder, which has to be there before the first of them.
        DutyLog.make(computer.files(), folder(computer, duty.duty().name()));
        final DutyRun run = new DutyRun(this, duty, computer, letter, letter != null && !letter.isOf(duty.owner()));
        running.put(duty.duty().id(), run);
        run.tick(ticks);
        run.begin(computer, duty);
        return true;
    }

    /* Why it may not work there any more, when it may not: asked each time it wakes, since it changes after it is left. */
    private Optional<Text> unwelcome(final IComputer computer, final DutyState duty) {
        final PlayerList players = server().getPlayerList();
        final GameProfile owner = new GameProfile(duty.owner(), duty.ownerName());
        if (players.getBans().isBanned(owner) || !players.isWhiteListed(owner)) {
            return Optional.of(DutyTexts.NOT_WELCOME.with(duty.duty().name()));
        }
        return duty.remote() && !computer.remoteAllowed()
                ? Optional.of(DutyTexts.SHUT_OUT.with(duty.duty().name())) : Optional.empty();
    }

    private void ended(final IComputer computer, final DutyState duty, final DutyRun run) {
        final String trouble = run.trouble();
        if (WAITS.contains(trouble)) {
            duty.waits(trouble);
        } else {
            duty.ended(trouble.isEmpty() ? run.words() : duty.last(), trouble);
        }
        run.leave();
        duty.notes(DutyLog.marked(computer, duty));
        duties().setDirty();
        DutyLog.ended(computer, duty, run);
        answered(run, trouble.isEmpty(), trouble.isEmpty() ? run.words() : "It could not answer now.");
        if (duty.failures() >= MOST_FAILURES) {
            pause(duty, DutyState.Rest.PAUSED);
            final Text why = DutyTexts.PAUSED.with(duty.duty().name());
            Networks.of(computer).ifPresent(network -> network.log(EventLevel.WARN, computer, why));
            tellOwner(duty, why);
        }
    }

    /* Has what it was at begun again once its computer is back, when it was its own work. */
    private void again(final DutyState duty, final DutyRun run) {
        if (run.woken() == null && duty.on()) {
            duty.waits(duty.trouble());
            duty.next(now());
            duties().setDirty();
        }
    }

    /* Ends whatever that one is at, whoever waits for it told why. */
    private void end(final UUID id, final String why) {
        final DutyRun run = running.remove(id);
        if (run != null) {
            run.stop();
            answered(run, false, why);
        }
    }

    private void answered(final DutyRun run, final boolean ok, final String words) {
        if (run.woken() != null) {
            letters.answer(run.woken().id(), ok, words.isEmpty() ? "It is done." : words, now());
        }
    }

    private void tellOwner(final DutyState duty, final Text words) {
        final ServerPlayer owner = server().getPlayerList().getPlayer(duty.owner());
        if (owner != null) {
            owner.sendSystemMessage(Component.literal("[" + duty.duty().name() + "] ").append(GameText.component(
                    words)));
        }
    }

    /* Why that letter is not for it, when it is not. */
    private Optional<String> deaf(final IComputer computer, final DutyState duty, final Letter letter) {
        final String name = duty.duty().name();
        final boolean own = letter.isOf(duty.owner());
        final Hears hears = duty.duty().hears();
        if (hears == Hears.NOBODY) {
            return Optional.of(name + " takes no letters.");
        }
        final boolean near = letter.network() != null && Networks.of(computer).map(INetwork::id)
                .filter(letter.network()::equals).isPresent();
        if (!own && (hears == Hears.MINE || hears == Hears.NETWORK && !near)) {
            return Optional.of(name + " takes no letters of yours.");
        }
        if (!duty.on()) {
            return Optional.of(name + " is paused.");
        }
        return letter.chain().contains(duty.duty().id()) || letter.chain().size() > Letter.MOST_CHAIN
                || !letter.chain().isEmpty() && awaits(duty.duty().id(), letter.chain().getLast())
                ? Optional.of(name + " waits for this very answer already. Answer with what you know.")
                : Optional.empty();
    }

    /* Whether that one waits, itself or through whom it wrote to, for {@code other}: each would then wait for both. */
    private boolean awaits(final UUID one, final UUID other) {
        UUID at = one;
        for (int i = 0; i <= running.size() && at != null; i++) {
            if (at.equals(other)) {
                return true;
            }
            final DutyRun run = running.get(at);
            at = run == null ? null : run.awaits();
        }
        return false;
    }

    /* To an agent of the same computer the letter is handed over; to any other it goes over the network. */
    private void post(final Supplier<Optional<IComputer>> from, final String called, final UUID sender,
                      final List<UUID> chain, final String to, final String words,
                      final Consumer<IHands.Outcome> then) {
        if (words.length() > Letter.MOST_WORDS) {
            then.accept(IHands.Outcome.of(false, "A letter holds " + Letter.MOST_WORDS + " characters at most."));
            return;
        }
        final int sign = to.indexOf('@');
        final String name = sign < 0 ? to : to.substring(0, sign);
        if (sign < 0 && Arrays.stream(Brand.values()).anyMatch(each -> each.id().equalsIgnoreCase(name))) {
            then.accept(IHands.Outcome.of(false, "Nobody called " + name + " can answer here now: none of its models is"
                    + " within reach."));
            return;
        }
        final Optional<IComputer> computer = from.get();
        final String host = sign < 0 ? "localhost" : to.substring(sign + 1);
        final Letter letter = new Letter(UUID.randomUUID(), called, sender, computer.flatMap(Networks::of)
                .map(INetwork::id).orElse(null), chain, words);
        final Posted one = new Posted(letter, name, host, computer, now());
        posted.put(letter.id(), one);
        mail.send(from, name, host, letter, outcome -> {
            posted.remove(letter.id());
            then.accept(one.own ? IHands.Outcome.of(outcome.ok(), outcome.text()) : outcome);
        });
    }

    private IHands.Outcome retire(final ServerPlayer player, final IComputer computer, final String named) {
        final List<DutyState> found = found(player, computer, named);
        if (found.size() != 1) {
            return IHands.Outcome.of(false, found.isEmpty()
                    ? "No agent called that is at work where you may take it off." : severally(found));
        }
        final DutyState duty = found.getFirst();
        if (!commands(player, duty)) {
            return IHands.Outcome.of(false, "It is " + duty.ownerName() + "'s, who alone takes it off. You can pause it.");
        }
        // Said where it worked, which is where somebody may count on it, and not where it was taken off from.
        final IComputer where = computer(duty).orElse(computer);
        Networks.of(where).ifPresent(network -> network.log(EventLevel.INFO, where,
                DutyTexts.RETIRED.with(player.getGameProfile().getName(), duty.duty().name())));
        remove(duty);
        return IHands.Outcome.of(true, duty.duty().name() + " is off its work. What it wrote is still in its folder.");
    }

    private void remove(final DutyState duty) {
        end(duty.duty().id(), "It was taken off its work.");
        letters.close(duty.duty().id(), "It was taken off its work.", now());
        duties().remove(duty);
    }

    private void pause(final DutyState duty, final DutyState.Rest how) {
        duty.rest(how);
        end(duty.duty().id(), "It was paused.");
        letters.close(duty.duty().id(), "It was paused.", now());
        duties().setDirty();
    }

    private IHands.Outcome order(final ServerPlayer player, final IComputer computer, final String named,
                                 final String order) {
        final List<DutyState> found = found(player, computer, named);
        if (found.size() != 1) {
            return IHands.Outcome.of(false, found.isEmpty() ? "No agent called that is at work here."
                    : severally(found));
        }
        final DutyState duty = found.getFirst();
        final boolean here = duties().on(computer).contains(duty);
        if (order.equals("pause")) {
            /*
             * Whoever sits at a computer may hold off what works on it, and only somebody there has it go on: whose
             * agent it is says nothing of whose computer it is.
             */
            final boolean guest = here && !duty.owner().equals(player.getUUID());
            pause(duty, guest || duty.rest() == DutyState.Rest.HELD ? DutyState.Rest.HELD : DutyState.Rest.PAUSED);
            computer(duty).ifPresent(where -> Networks.of(where).ifPresent(network -> network.log(EventLevel.INFO,
                    where, DutyTexts.HELD.with(player.getGameProfile().getName(), duty.duty().name()))));
            return IHands.Outcome.of(true, "");
        }
        if (!commands(player, duty)) {
            return IHands.Outcome.of(false, "It is " + duty.ownerName() + "'s, whose provider answers for it: they alone"
                    + " have it go on.");
        }
        if (duty.rest() == DutyState.Rest.HELD && !here) {
            return IHands.Outcome.of(false, "It was paused at the computer it works on, and goes on only from there.");
        }
        switch (order) {
            case "resume" -> duty.resume(duty.duty().every() == 0 ? Long.MAX_VALUE : now());
            case "wake" -> {
                if (!duty.on()) {
                    duty.resume(now());
                }
                duty.call(now());
            }
            default -> {
                return IHands.Outcome.of(false, "It cannot be told that.");
            }
        }
        duties().setDirty();
        return IHands.Outcome.of(true, "");
    }

    /* Whether that player says what it does: its own, or whoever runs the server. */
    private static boolean commands(final ServerPlayer player, final DutyState duty) {
        return duty.owner().equals(player.getUUID()) || player.hasPermissions(OPERATOR);
    }

    /* By its id, its name or its address: the one on the computer they sit at first, and then the player's own. */
    private List<DutyState> found(final ServerPlayer player, final IComputer computer, final String named) {
        final Collection<DutyState> there = duties().on(computer);
        final List<DutyState> here = there.stream().filter(each -> each.duty().name().equalsIgnoreCase(named)
                || DutyList.handle(each).equals(named)).toList();
        if (!here.isEmpty()) {
            return here;
        }
        final List<DutyState> all = duties().all().stream().filter(each -> each.owner().equals(player.getUUID())
                ? each.duty().id().toString().equals(named) || address(each).equalsIgnoreCase(named)
                || each.duty().name().equalsIgnoreCase(named)
                : there.contains(each) && address(each).equalsIgnoreCase(named)).toList();
        // A computer that is off may have left its old name to another: the one that is up is the one meant.
        final List<DutyState> up = all.stream().filter(each -> computer(each).isPresent()).toList();
        return up.size() == 1 ? up : all;
    }

    private String severally(final List<DutyState> found) {
        return "More than one goes by that: " + found.stream().map(each -> address(each) + " on "
                + computer(each).map(IComputer::name).map(name -> Plain.name(name, MOST_NAME)).orElse("a computer"
                + " that is off")).collect(Collectors.joining(", ")) + ".";
    }

    /* The same with its folders as that computer has them, from the folder of whoever it is. */
    private static Duty placed(final Duty wanted, final IComputer computer) {
        final String home = computer.files().folder(ComputerFolder.HOME);
        return new Duty(wanted.id(), wanted.name(), wanted.instructions(), wanted.every(), wanted.hears(),
                wanted.commands(), wanted.folders().stream().map(each -> Paths.in(home, each, home)).distinct().toList(),
                wanted.model(), wanted.effort(), computer.hostname().orElse(""), wanted.byServer());
    }

    private Optional<String> refused(final ServerPlayer player, final IComputer computer, final Duty duty,
                                     final boolean remote) {
        if (agents.book().wakesAnHour() == 0) {
            return Optional.of("This server lets no agent work on its own.");
        }
        final Brand brand = duty.runsOn().brand();
        if (!computer.hasProgram(AgentsContent.terminal(brand))) {
            return Optional.of(brand.terminal() + " is not installed on " + computer.name() + ", and it is what "
                    + "keeps an agent of " + brand.shown() + "'s at work.");
        }
        if (remote && !computer.remoteAllowed()) {
            return Optional.of(computer.name() + " takes no work from other computers: whoever has it turned that off"
                    + " in its settings.");
        }
        final String home = computer.files().folder(ComputerFolder.HOME) + "/";
        if (duty.folders().stream().anyMatch(each -> home.regionMatches(true, 0, each + "/", 0, each.length() + 1))) {
            return Optional.of("The whole home folder is too much to leave it. Name the folders its work is in.");
        }
        final List<String> known = computer.promptFor(AgentsContent.terminal(brand), player.getUUID()).commands();
        final Optional<String> unknown = duty.commands().stream().filter(each -> !CommandWords.runsWhatItWrites(each))
                .map(each -> CommandWords.bare(each).split(" ", 2)[0]).filter(each -> !known.contains(each))
                .findFirst();
        if (unknown.isPresent()) {
            return Optional.of("\"" + unknown.get() + "\" is no command of " + computer.name() + ". help lists them.");
        }
        if (duties().on(computer, duty.name()).isPresent()) {
            return Optional.of("One called " + duty.name() + " is at work there already. Take it off first, or pick "
                    + "another name.");
        }
        final long theirs = duties().all().stream().filter(each -> each.owner().equals(player.getUUID())).count();
        return theirs >= MOST_EACH ? Optional.of("You have " + MOST_EACH + " agents at work, which is the most.")
                : duties().get(duty.id()).isPresent() ? Optional.of("It is at work already.") : Optional.empty();
    }

    /*
     * The computers that go by {@code name}: the one whose whole address it is, or every one that has it for the short
     * of its address or for the name somebody gave it. More than one is nobody's to guess between: anybody may call
     * their computer as somebody else's is called.
     */
    private static List<IComputer> called(final INetwork network, final String name) {
        final List<IComputer> all = network.computers();
        final List<IComputer> whole = all.stream().filter(each -> each.hostname().filter(name::equalsIgnoreCase)
                .isPresent()).toList();
        return !whole.isEmpty() ? whole : all.stream().filter(each -> each.name().equalsIgnoreCase(name)
                || each.hostname().filter(host -> host.regionMatches(true, 0, name + ".", 0, name.length() + 1))
                .isPresent()).toList();
    }

    private Optional<IComputer> elsewhere(final DutyState duty) {
        for (final ServerLevel level : server().getAllLevels()) {
            final Optional<IComputer> found = at(level, duty);
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    private static Optional<IComputer> at(final ServerLevel level, final DutyState duty) {
        return duty.node().isPresent() ? Computers.at(level, duty.host(), duty.node().get())
                : Computers.at(level, duty.host());
    }

    private static String at(final IComputer computer) {
        return computer.hostname().map(host -> "@" + host).orElse("");
    }
}
