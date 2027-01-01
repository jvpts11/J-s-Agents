/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.act.Mode;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.act.Permissions;
import dev.jstech.agents.act.Tools;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.model.Grade;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Goal;
import dev.jstech.agents.run.IBrain;
import dev.jstech.agents.run.IColleagues;
import dev.jstech.agents.run.Prompts;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Role;
import dev.jstech.computers.host.IHostAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * An agent open on a computer, in a window or in a terminal: the conversation it is on, the model that answers, the
 * folder it works in, and the shelf its conversations are kept on.
 */
public final class AgentSession {

    private final ComputerLink link;
    private final Brand brand;
    private final boolean terminal;
    private final ChatShelf shelf;
    private final DutyShelf duties;
    private final String opened;
    private AgentRun run;
    private String chat = "";
    /* What the machine that answers knows the conversation by, for as long as it lasts. */
    private UUID talk = UUID.randomUUID();
    private String title = "";
    private String project = "";
    private String folder;
    @Nullable
    private AgentModel picked;
    /* The one that answers the question under way, from its first step to its last. */
    @Nullable
    private AgentModel answering;
    @Nullable
    private Effort trying;
    private boolean sharing;
    private boolean loading;
    private boolean closed;
    /* Whether a conversation kept was opened and nothing was asked in it since. */
    private boolean resumed;
    /* Counts up with everything that ends what was begun, so that what comes late of it finds it is over. */
    private int turn;
    private boolean coming;
    /* When the conversation was last kept, in ticks of the player's game. */
    private int keptAt = -KEEPS_EVERY;
    private Runnable onChange = () -> { };

    private static final int TITLE = 40;
    private static final int KEEPS_EVERY = 300;

    /** @param folder the folder the agent was opened in, which it reads without asking; empty in a window */
    public AgentSession(final IHostAddress host, final Brand brand, final boolean terminal, final String folder) {
        this.link = Links.to(host);
        this.brand = brand;
        this.terminal = terminal;
        this.opened = folder;
        this.folder = folder;
        this.shelf = new ChatShelf(link, brand).telling(() -> note(Entry.Noted.Note.NOT_KEPT));
        this.duties = new DutyShelf(link);
        this.run = fresh(folder);
        Links.opened(this);
    }

    /** Called as often as it is drawn: keeps what it knows of the computer up to date. */
    public void tick() {
        link.watch();
        shelf.open();
    }

    /** Has {@code change} run whenever there is something new to show. */
    public void heardBy(final Runnable change) {
        onChange = change;
    }

    public Brand brand() {
        return brand;
    }

    public ComputerLink link() {
        return link;
    }

    public AgentRun run() {
        return run;
    }

    /** Whether something asked is under way, or a conversation kept is still being read. */
    public boolean busy() {
        return run.busy() || loading || coming;
    }

    public ChatShelf shelf() {
        return shelf;
    }

    /** The agents left at work that are seen from here. */
    public DutyShelf duties() {
        return duties;
    }

    /** Whether something more can be said now: at once, or to wait its turn while the agent is at work. */
    public boolean hears() {
        return !closed && !loading && !coming;
    }

    /** What the conversation is called, or empty for one just begun. */
    public String title() {
        return title;
    }

    /** The conversation open, by the name of its files, or empty for one just begun. */
    public String chat() {
        return chat;
    }

    /** The project it is in, if it is in one. */
    public Optional<ChatShelf.Project> project() {
        return shelf.project(project);
    }

    /** The folder it works in: the project's, the one it was opened in, or the person's own. */
    public String folder() {
        return folder.isEmpty() ? link.standing().map(Standing::home).orElse("/") : folder;
    }

    /**
     * The model that answers: the one the player picked. One picked the last time answers too while some machine has it
     * loaded; where none has, and where they never picked any, it is the one that would answer best now, and {@link
     * #missing} says whose place it takes. One picked in this conversation is never left for another by itself: another
     * may cost more, or go to somebody else.
     */
    public AgentModel model() {
        if (answering != null && run.busy()) {
            return answering;
        }
        if (picked != null) {
            return picked;
        }
        final Optional<AgentModel> kept = last();
        final Optional<AgentModel> there = kept.filter(model -> link.standing().isEmpty()
                || link.serving(model).isPresent());
        final List<AgentModel> all = brand.models().reversed();
        return there.or(() -> best(brand)).or(() -> kept).or(() -> all.stream().filter(model ->
                link.serving(model).isPresent()).findFirst()).orElse(all.get(all.size() / 2));
    }

    /** The model they picked the last time, when no machine has it loaded now and another answers in its place. */
    public Optional<AgentModel> missing() {
        return picked != null || link.standing().isEmpty() ? Optional.empty()
                : last().filter(model -> model != model() && link.serving(model).isEmpty());
    }

    /** The machine that model is loaded on, with the most room for one conversation more. */
    public Optional<Standing.Served> where(final AgentModel model) {
        return link.serving(model);
    }

    private Optional<AgentModel> last() {
        return AgentModels.of(shelf.model()).filter(model -> model.brand() == brand);
    }

    /* The largest model of that agent that would answer now. */
    private Optional<AgentModel> best(final Brand of) {
        return of.models().reversed().stream().filter(model -> ClientBrain.trouble(link, model).isEmpty())
                .findFirst();
    }

    /**
     * How hard it tries: as the player picked, held to what its model can and to what the server lets where it is the
     * one that answers, or as hard as such a model usually does.
     */
    public Effort effort() {
        final AgentModel model = model();
        final Grade grade = model.grade();
        final Effort wanted = trying != null ? trying : Effort.of(shelf.effort()).orElse(grade.usual());
        final Effort most = !byServer(model) ? Effort.MAX : link.standing()
                .flatMap(standing -> Effort.of(standing.rules().most())).orElse(Effort.MAX);
        return wanted.atMost(grade.most()).atMost(most);
    }

    public void effort(final Effort fresh) {
        trying = fresh;
        shelf.effort(fresh.id());
        onChange.run();
    }

    public void model(final AgentModel model) {
        if (model != model() && !run.busy()) {
            run.changedModel();
        }
        picked = model;
        shelf.model(model.id());
    }

    /** The ways it can be set to work here, the first the one it begins in. */
    public List<Mode> modes() {
        final List<Mode> out = new ArrayList<>(List.of(Mode.ASK, Mode.EDITS));
        if (brand == Brand.BRENT && terminal) {
            out.add(Mode.PLAN);
        }
        if (mayGoAlone()) {
            out.add(Mode.AUTO);
        }
        return List.copyOf(out);
    }

    /** How much it does before it asks. */
    public Mode mode() {
        return run.permissions().mode();
    }

    /** Sets that; whether it can be set so here. */
    public boolean mode(final Mode fresh) {
        final boolean can = modes().contains(fresh);
        if (can) {
            run.mode(fresh);
        }
        return can;
    }

    /** Whether a conversation kept was opened and nothing was asked in it since. */
    public boolean resumed() {
        return resumed;
    }

    /**
     * The conversations held in the folder it works in, the last gone on with first; one of which nobody said where it
     * was held is of no folder.
     */
    public List<ChatShelf.Chat> here() {
        final String at = Paths.tidy(folder());
        return shelf.chats().stream().filter(chat -> !chat.folder().isEmpty() && Paths.tidy(chat.folder()).equals(at))
                .toList();
    }

    /** How hard it tries by now: less than it was set to, once its conversation was pressed often enough. */
    public Effort tries() {
        return Budget.of(model(), effort()).duller(run.pressed()).effort();
    }

    /**
     * Whether the model that answers is known to see no pictures: it is told their names, and may ask Orion about them.
     * Of the server's provider nobody here knows.
     */
    public boolean isBlind() {
        return Links.providers().isBlind(Links.book().of(model()));
    }

    /** Whether the server lets an agent go on by itself here. */
    public boolean mayGoAlone() {
        return link.standing().map(standing -> standing.rules().auto()).orElse(true);
    }

    /** Whether the screen goes with every question, for the agent that sees it. */
    public boolean sharing() {
        return sharing;
    }

    public void sharing(final boolean on) {
        sharing = on;
        run.permissions().screen(on);
    }

    /**
     * Asks it that, with the screen when it is shared; while it is at work, it reads it when its turn comes.
     *
     * @return whether it was heard: nothing is while a conversation is still being read
     */
    public boolean ask(final String words, final List<AgentRun.Attached> attached) {
        if (!hears() || words.isBlank() && attached.isEmpty()) {
            return false;
        }
        resumed = false;
        named(words.isBlank() ? attached.getFirst().path() : words);
        if (!sharing) {
            run.ask(words, attached, null);
            return true;
        }
        final int mine = turn;
        coming = true;
        ClientHands.look(link, seen -> {
            if (mine == turn) {
                coming = false;
                run.ask(words, attached, seen.picture().orElse(null));
            }
        });
        return true;
    }

    /** Sets it a goal, which it works at until every check of it holds; whether it was heard. */
    public boolean goal(final String words) {
        if (!hears() || words.isBlank()) {
            return false;
        }
        resumed = false;
        named(words);
        run.goal(words);
        return true;
    }

    /** Begins afresh in the same project: the agent forgets the conversation, and has its wits back. */
    public void clear() {
        run.forget();
        begin(project().orElse(null));
    }

    /** Stops whatever it is at, a question still on its way to be asked among it. */
    public void stop() {
        turn++;
        coming = false;
        run.stop();
    }

    /** Begins a conversation, in that project or in none. */
    public void begin(@Nullable final ChatShelf.Project in) {
        stop();
        run.letGo();
        keptAt = Links.now() - KEEPS_EVERY;
        loading = false;
        chat = "";
        title = "";
        talk = UUID.randomUUID();
        resumed = false;
        project = in == null ? "" : in.name();
        folder = in == null ? opened : in.folder();
        // The folder of a project somebody else may have written is where they say it is: it is asked about first.
        final Mode so = in == null || in.own() ? mode() : Mode.ASK;
        run = fresh(in == null || in.own() ? folder : "");
        run.permissions().mode(so);
        if (in != null && !in.own()) {
            note(Entry.Noted.Note.PROJECT_CHANGED);
        }
        onChange.run();
    }

    /** Goes on with a conversation kept. */
    public void open(final ChatShelf.Chat kept) {
        begin(shelf.project(kept.project()).orElse(null));
        chat = kept.id();
        talk = named(kept);
        resumed = true;
        title = kept.title();
        loading = true;
        final int mine = turn;
        shelf.read(kept, read -> {
            // The player may have opened another one meanwhile.
            if (mine != turn) {
                return;
            }
            loading = false;
            run.from(read.messages(), read.own(), Goal.read(read.goal(), System.currentTimeMillis()).orElse(null));
            if (!read.whole()) {
                // What is there and could not be read stays there: this goes on beside it.
                chat = "";
                talk = UUID.randomUUID();
                note(Entry.Noted.Note.NOT_WHOLE);
            } else if (!read.own()) {
                chat = "";
                talk = UUID.randomUUID();
                note(Entry.Noted.Note.NOT_YOURS);
            }
            onChange.run();
        });
    }

    /** Deletes a conversation kept, and begins another when it is the one open. */
    public void delete(final ChatShelf.Chat kept) {
        if (kept.id().equals(chat)) {
            // Emptied first: what is still said as it stops is kept nowhere.
            chat = "";
            run = fresh(run);
            begin(project().orElse(null));
        }
        new ClientBrain(link, this::model).over(named(kept));
        shelf.delete(kept);
    }

    /** Its program is closing: whatever it is at stops. */
    public void close() {
        closed = true;
        stop();
        run.letGo();
        onChange = () -> { };
        Links.closed(this);
    }

    /** Who the agent {@code name} of this computer would be answered by, where that is not who answers this one. */
    public Optional<Recipient> goesTo(final String name) {
        final Optional<Recipient> theirs = other(name).flatMap(this::best).flatMap(model -> Recipient.of(link, model));
        return theirs.filter(each -> Recipient.of(link, model()).filter(each::equals).isEmpty());
    }

    private void note(final Entry.Noted.Note what) {
        run.note(what);
        onChange.run();
    }

    /* Stops that one with nobody told, and begins one as it was given leave for. */
    private AgentRun fresh(final AgentRun was) {
        was.heardBy(() -> { }, () -> { });
        was.stop();
        was.letGo();
        return fresh("");
    }

    private AgentRun fresh(final String readable) {
        final AgentRun[] itself = new AgentRun[1];
        itself[0] = new AgentRun(() -> Prompts.of(model(), terminal, place()), Tools.of(brand, terminal),
                new ClientBrain(link, this::model), new ClientHands(link, this::folder, this::model, this::effort,
                terminal),
                new Permissions(readable), () -> budget(itself[0]), this::colleague)
                .talking(() -> new IBrain.Talk(talk, title)).alone(this::mayGoAlone)
                .heardBy(() -> onChange.run(), () -> keep(itself[0]))
                .steppingBy(() -> keepOnTheWay(itself[0]));
        final Permissions leave = itself[0].permissions();
        leave.screen(sharing);
        leave.near(name -> goesTo(name).isEmpty());
        leave.known(link.standing().map(Standing::commands).orElse(List.of()));
        return itself[0];
    }

    /* What the answer about to begin may take, by the model that is picked for it as it begins. */
    private Budget budget(@Nullable final AgentRun of) {
        final AgentModel now = model();
        if (of != null) {
            if (answering != null && answering != now) {
                // What the last one thought is nothing to this one.
                of.changedModel();
            }
            answering = now;
        }
        final Budget whole = Budget.of(now, effort());
        final int most = link.standing().map(standing -> standing.rules().steps()).orElse(0);
        return most > 0 && byServer(now) ? whole.within(most) : whole;
    }

    private boolean byServer(final AgentModel model) {
        return Recipient.of(link, model).filter(Recipient::server).isPresent();
    }

    private Optional<Brand> other(final String name) {
        return Arrays.stream(Brand.values()).filter(each -> each != brand && each.id().equalsIgnoreCase(name.strip()))
                .findFirst();
    }

    /* Another agent of this computer, on the largest of its models within reach, with hands that do what its own do. */
    private Optional<IColleagues.Colleague> colleague(final String name) {
        return other(name).flatMap(this::best).map(model -> new IColleagues.Colleague(model.brand().shown(),
                () -> Prompts.colleague(model, place(), terminal ? brand.terminal() : brand.shown()),
                Tools.ofColleague(model.brand()), new ClientBrain(link, () -> model),
                new ClientHands(link, this::folder, () -> model, model.grade()::usual, terminal),
                Budget.of(model, model.grade().usual()).ofHelper(), model.brand() == Brand.ORION));
    }

    private Prompts.Place place() {
        final Optional<Standing> standing = link.standing();
        return new Prompts.Place(standing.map(Standing::computer).orElse("a computer"),
                standing.map(Standing::system).orElse("a system of the game"),
                standing.map(Standing::programs).orElse(List.of()), folder(),
                project().filter(ChatShelf.Project::own).map(ChatShelf.Project::instructions).orElse(""));
    }

    /* A long answer is kept as it goes on, for the game may go before it ends; not at every step, which take moments. */
    private void keepOnTheWay(final AgentRun of) {
        if (Links.now() - keptAt >= KEEPS_EVERY) {
            keep(of);
        }
    }

    private void keep(final AgentRun over) {
        final List<Message> messages = over.messages();
        final Optional<Goal> goal = over.goal().filter(Goal::open);
        // A question nobody answered is not worth a file.
        if (over != run || closed && chat.isEmpty() && messages.isEmpty()
                || over.pressed() == 0 && messages.stream().allMatch(message -> message.role() != Role.AGENT)) {
            return;
        }
        keptAt = Links.now();
        if (chat.isEmpty()) {
            chat = talk.toString();
        }
        final String under = chat;
        final long now = System.currentTimeMillis();
        shelf.keep(chat, now, new ChatShelf.Held(title, project, folder(), over.pressed(), over.busy()
                || goal.isPresent(), goal.map(each -> each.kept(now)).orElse("")), messages, moved -> {
                    if (chat.equals(under)) {
                        chat = moved;
                    }
                });
    }

    private void named(final String words) {
        if (title.isEmpty()) {
            title = titled(words);
        }
    }

    /* A conversation kept is the same one to a machine that still has the thread of it. */
    private static UUID named(final ChatShelf.Chat kept) {
        try {
            return UUID.fromString(kept.id());
        } catch (final IllegalArgumentException other) {
            return UUID.randomUUID();
        }
    }

    private static String titled(final String words) {
        final String line = words.strip().lines().findFirst().orElse("").strip();
        if (line.length() <= TITLE) {
            return line;
        }
        final int space = line.lastIndexOf(' ', TITLE);
        return line.substring(0, space > TITLE / 2 ? space : TITLE).replaceAll("[\\s,;:.]+$", "") + "...";
    }

    /** What the player sees of the conversation. */
    public List<Entry> entries() {
        return run.entries();
    }

    /** The picture of the screen last shown to the agent, if it still is in the conversation open. */
    public Optional<Piece.Picture> screen() {
        return run.entries().reversed().stream().filter(Entry.Said.class::isInstance).map(Entry.Said.class::cast)
                .flatMap(said -> said.screen().stream()).filter(each -> each.name().equals(Piece.Picture.SCREEN))
                .findFirst();
    }
}
