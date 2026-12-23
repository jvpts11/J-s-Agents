/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.agents.book.ProviderBook;
import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.run.IHands;
import dev.jstech.agents.server.QuestionLimit;
import dev.jstech.agents.server.WorkDesk;
import dev.jstech.computers.api.machine.ComputerFolder;
import dev.jstech.computers.api.machine.Computers;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.network.INetwork;
import dev.jstech.computers.api.network.Networks;
import dev.jstech.computers.eventlog.EventLevel;
import dev.jstech.core.text.Text;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * The agents left at work on the computers of a world: wakes each when its time comes or a letter does, lets it do what
 * its player gave it leave for, and keeps what it says. One works while its computer is on with its agent's program for
 * the terminal running there, as any service of a computer does.
 */
public final class DutyDesk {

    private final MinecraftServer server;
    private final ProviderBook book;
    private final QuestionLimit limit;
    private final ProviderClient client;
    private final WorkDesk work;
    private final OwnerDesk owners;
    private final LetterBox letters = new LetterBox();
    private final Mail mail = new Mail();
    private final Map<UUID, DutyRun> running = new HashMap<>();
    @Nullable
    private Duties duties;

    /** Ticks in a minute of the player's. */
    static final int MINUTE = 1_200;
    private static final long NANOS = 1_000_000L;
    /* Past this many troubles in a row it only spends its player's money. */
    private static final int MOST_FAILURES = 3;
    private static final int SWEEP = 600;
    /* How many one player may have at work at once. */
    private static final int MOST_EACH = 24;

    public DutyDesk(final MinecraftServer server, final ProviderBook book, final QuestionLimit limit,
                    final ProviderClient client, final WorkDesk work) {
        this.server = server;
        this.book = book;
        this.limit = limit;
        this.client = client;
        this.work = work;
        this.owners = new OwnerDesk(server);
    }

    /** One tick of the ones that have that brand's program to work with on {@code computer}. */
    public void tick(final IComputer computer, final Brand brand) {
        for (final DutyState each : duties().on(computer)) {
            if (each.duty().runsOn().brand() == brand) {
                tick(computer, each);
            }
        }
    }

    /** One tick of what goes on between them. */
    public void tick() {
        owners.tick();
        mail.tick();
        if (now() % SWEEP == 0) {
            letters.sweep(now());
        }
        // Of a computer that went off, nothing goes on.
        running.entrySet().removeIf(each -> {
            final Optional<DutyState> state = duties().get(each.getKey());
            final boolean gone = state.isEmpty() || computer(state.get()).isEmpty();
            if (gone) {
                each.getValue().stop();
                answered(each.getValue(), false, "Its computer went off.");
            }
            return gone;
        });
    }

    /** Does what a player's game asks about them. */
    public void does(final ServerPlayer player, final IComputer computer, final DoWork asked,
                     final Consumer<WorkDone> to) {
        final Consumer<IHands.Outcome> then = outcome -> to.accept(new WorkDone(asked.id(), outcome.ok(),
                outcome.text()));
        switch (asked.known()) {
            case AGENTS -> then.accept(IHands.Outcome.of(true, listed(computer, null)));
            case LETTER -> post(() -> Computers.at(computer.level(), computer.address()), List.of(
                    player.getGameProfile().getName() + "'s agent" + at(computer)), asked.path(), asked.text(), then);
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

    /** Lets go of everything as the server goes. */
    public void close() {
        running.values().forEach(DutyRun::stop);
        running.clear();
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

    /**
     * Leaves an agent at work for {@code player}.
     *
     * @param from the computer it is asked for on
     */
    public IHands.Outcome deploy(final ServerPlayer player, final IComputer from, final Duty wanted) {
        final Optional<IComputer> found = wanted.computer().isEmpty() ? Optional.of(from)
                : Networks.of(from).flatMap(network -> named(network, wanted.computer()));
        final Optional<String> wrong = wanted.wrong().or(() -> refused(player, found, wanted));
        if (wrong.isPresent()) {
            return IHands.Outcome.of(false, wrong.get());
        }
        final IComputer computer = found.get();
        final Duty duty = wanted.at(computer.hostname().orElse(""));
        final DutyState state = new DutyState(duty, player.getUUID(), player.getGameProfile().getName(),
                computer.address(), computer.level().dimension(), duty.every() == 0 ? Long.MAX_VALUE : now());
        duties().add(state);
        Networks.of(computer).ifPresent(network -> network.log(EventLevel.INFO, computer,
                DutyTexts.DEPLOYED.with(state.ownerName(), duty.name())));
        return IHands.Outcome.of(true, address(state) + " is at work. " + (duty.every() == 0
                ? "It wakes when a letter comes." : "It wakes now and every " + duty.every() + " minutes.")
                + " Do not wait for it. What it does is in " + folder(computer, duty.name())
                + "/log.txt, and under At work in the player's window.");
    }

    /** The agents an agent on {@code computer} may write to, a line for each; {@code but} is the one that asks. */
    String listed(final IComputer computer, @Nullable final DutyState but) {
        return DutyList.told(this, computer, but);
    }

    /** Has {@code duty} write to another agent, with whoever waits for it kept in mind. */
    void write(final DutyState duty, @Nullable final Letter woken, final String to, final String words,
               final Consumer<IHands.Outcome> then) {
        final List<String> via = new ArrayList<>(woken == null ? List.of() : woken.via());
        via.add(address(duty));
        post(() -> computer(duty), via, to, words, then);
    }

    /** Puts a letter in the box of an agent of {@code computer}; an error comes back, or nothing when it is in. */
    Optional<String> receive(final IComputer computer, final String name, final Letter letter) {
        final Optional<DutyState> found = duties().on(computer, name);
        if (found.isEmpty()) {
            return Optional.of("No agent called " + name + " is at work there.");
        }
        final DutyState duty = found.get();
        if (!duty.duty().letters() || !duty.on()) {
            return Optional.of(name + (duty.on() ? " takes no letters." : " is paused."));
        }
        if (letter.via().contains(address(duty)) || letter.via().size() > Letter.MOST_VIA) {
            return Optional.of(name + " waits for this very answer already. Answer with what you know.");
        }
        return letters.put(duty.duty().id(), letter, now()) ? Optional.empty()
                : Optional.of(name + " has more letters than it can answer. Write again later.");
    }

    /** What came of a letter put in a box here. */
    Optional<LetterBox.Answer> answer(final UUID letter) {
        return letters.answer(letter);
    }

    /** Tells the player of {@code duty} something, where they are and in its log. */
    void tells(final DutyState duty, final String words, final boolean urgent) {
        computer(duty).ifPresent(computer -> {
            final Text title = Text.literal(duty.duty().name());
            DutyLog.add(computer, duty, (urgent ? "! " : "* ") + words, server);
            computer.announce(title, DutyTexts.FROM.with(duty.duty().name(), computer.name()), Text.literal(words),
                    AgentsContent.terminal(duty.duty().runsOn().brand()));
            if (urgent) {
                Networks.of(computer).ifPresent(network -> network.alert(title, Text.literal(words)));
            }
        });
        final ServerPlayer owner = server.getPlayerList().getPlayer(duty.owner());
        if (owner != null) {
            owner.sendSystemMessage(Component.literal("[" + duty.duty().name() + "] " + words));
        }
    }

    /** The computer {@code duty} works on, while it is up. */
    Optional<IComputer> computer(final DutyState duty) {
        final ServerLevel level = server.getLevel(duty.level());
        return level == null ? Optional.empty() : Computers.at(level, duty.host()).filter(IComputer::ready);
    }

    /** What every other agent writes to it by: its name, and its computer's on the networks. */
    String address(final DutyState duty) {
        return duty.duty().name() + computer(duty).map(DutyDesk::at).orElse(duty.duty().computer().isEmpty() ? ""
                : "@" + duty.duty().computer());
    }

    Duties duties() {
        if (duties == null) {
            duties = Duties.of(server);
        }
        return duties;
    }

    MinecraftServer server() {
        return server;
    }

    ProviderBook book() {
        return book;
    }

    ProviderClient client() {
        return client;
    }

    WorkDesk work() {
        return work;
    }

    long now() {
        return server.overworld().getGameTime();
    }

    /** Whether that player may ask this of the server's keys; when so, it is counted. */
    boolean takes(final UUID player, final UUID question) {
        return limit.take(player, question, System.nanoTime() / NANOS);
    }

    private void tick(final IComputer computer, final DutyState duty) {
        final UUID id = duty.duty().id();
        final DutyRun run = running.get(id);
        if (run != null) {
            run.tick();
            if (run.over()) {
                running.remove(id);
                ended(computer, duty, run);
            }
            return;
        }
        if (!duty.on()) {
            return;
        }
        if (letters.any(id)) {
            final Letter letter = letters.take(id);
            if (!wake(computer, duty, letter)) {
                letters.answer(letter.id(), false, duty.duty().name() + " woke too often this hour.", now());
            }
        } else if (now() >= duty.next()) {
            duty.next(now() + (long) duty.duty().every() * MINUTE);
            duties().setDirty();
            wake(computer, duty, null);
        }
    }

    private boolean wake(final IComputer computer, final DutyState duty, @Nullable final Letter letter) {
        if (!duty.wakes(book.wakesAnHour(), System.nanoTime() / NANOS)) {
            return false;
        }
        duty.began(now());
        // Its commands are typed in its own folder, which has to be there before the first of them.
        DutyLog.make(computer.files(), folder(computer, duty.duty().name()));
        final DutyRun run = new DutyRun(this, duty, computer, letter);
        running.put(duty.duty().id(), run);
        run.begin(DutyLog.waking(computer, duty, letter));
        return true;
    }

    private void ended(final IComputer computer, final DutyState duty, final DutyRun run) {
        final String trouble = run.trouble();
        duty.ended(trouble.isEmpty() ? run.words() : duty.last(), trouble);
        duties().setDirty();
        DutyLog.ended(computer, duty, run, server);
        answered(run, trouble.isEmpty(), trouble.isEmpty() ? run.words() : "It could not answer now.");
        if (duty.failures() >= MOST_FAILURES) {
            duty.on(false, now());
            Networks.of(computer).ifPresent(network -> network.log(EventLevel.WARN, computer,
                    DutyTexts.PAUSED.with(duty.duty().name())));
        }
    }

    private void answered(final DutyRun run, final boolean ok, final String words) {
        if (run.woken() != null) {
            letters.answer(run.woken().id(), ok, words.isEmpty() ? "It is done." : words, now());
        }
    }

    /* To an agent of the same computer the letter is handed over; to any other it goes over the network. */
    private void post(final Supplier<Optional<IComputer>> from, final List<String> via,
                      final String to, final String words, final Consumer<IHands.Outcome> then) {
        final Letter letter = new Letter(UUID.randomUUID(), via, words);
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
        final String host = sign < 0 ? "localhost" : to.substring(sign + 1);
        mail.send(from, name, host, letter, then);
    }

    private IHands.Outcome retire(final ServerPlayer player, final IComputer computer, final String named) {
        final Optional<DutyState> found = found(player, computer, named);
        if (found.isEmpty()) {
            return IHands.Outcome.of(false, "No agent called that is at work where you may take it off.");
        }
        final DutyState duty = found.get();
        final DutyRun run = running.remove(duty.duty().id());
        if (run != null) {
            run.stop();
            answered(run, false, "It was taken off its work.");
        }
        letters.close(duty.duty().id(), now());
        duties().remove(duty);
        Networks.of(computer).ifPresent(network -> network.log(EventLevel.INFO, computer,
                DutyTexts.RETIRED.with(player.getGameProfile().getName(), duty.duty().name())));
        return IHands.Outcome.of(true, duty.duty().name() + " is off its work. What it wrote is still in its folder.");
    }

    private IHands.Outcome order(final ServerPlayer player, final IComputer computer, final String named,
                                 final String order) {
        final Optional<DutyState> found = found(player, computer, named);
        if (found.isEmpty()) {
            return IHands.Outcome.of(false, "No agent called that is at work here.");
        }
        switch (order) {
            case "pause" -> found.get().on(false, now());
            case "resume" -> found.get().on(true, found.get().duty().every() == 0 ? Long.MAX_VALUE : now());
            case "wake" -> found.get().next(now());
            default -> {
                return IHands.Outcome.of(false, "It cannot be told that.");
            }
        }
        duties().setDirty();
        return IHands.Outcome.of(true, "");
    }

    /* By its id, its address or its name: one of the player's own, or anybody's on the computer they sit at. */
    private Optional<DutyState> found(final ServerPlayer player, final IComputer computer, final String named) {
        return duties().on(computer, named).or(() -> duties().all().stream().filter(each ->
                each.owner().equals(player.getUUID()) || each.host().equals(computer.address())).filter(each ->
                each.duty().id().toString().equals(named) || address(each).equalsIgnoreCase(named)).findFirst());
    }

    private Optional<String> refused(final ServerPlayer player, final Optional<IComputer> computer, final Duty duty) {
        if (book.wakesAnHour() == 0) {
            return Optional.of("This server lets no agent work on its own.");
        }
        if (computer.isEmpty() || !computer.get().ready()) {
            return Optional.of("No computer of this network called " + duty.computer() + " is on.");
        }
        final Brand brand = duty.runsOn().brand();
        if (!computer.get().hasProgram(AgentsContent.terminal(brand))) {
            return Optional.of(brand.terminal() + " is not installed on " + computer.get().name() + ", and it is what "
                    + "keeps an agent of " + brand.shown() + "'s at work.");
        }
        if (duties().on(computer.get(), duty.name()).isPresent()) {
            return Optional.of("One called " + duty.name() + " is at work there already. Take it off first, or pick "
                    + "another name.");
        }
        final long theirs = duties().all().stream().filter(each -> each.owner().equals(player.getUUID())).count();
        return theirs >= MOST_EACH ? Optional.of("You have " + MOST_EACH + " agents at work, which is the most.")
                : duties().get(duty.id()).isPresent() ? Optional.of("It is at work already.") : Optional.empty();
    }

    private static Optional<IComputer> named(final INetwork network, final String name) {
        return network.computer(name).or(() -> network.computers().stream().filter(each -> each.hostname()
                .filter(name::equalsIgnoreCase).isPresent() || each.name().equalsIgnoreCase(name)).findFirst());
    }

    private static String at(final IComputer computer) {
        return computer.hostname().map(host -> "@" + host).orElse("");
    }
}
