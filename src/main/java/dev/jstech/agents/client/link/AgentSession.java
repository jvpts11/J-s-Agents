/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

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
import dev.jstech.agents.run.IColleagues;
import dev.jstech.agents.run.Prompts;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Role;
import dev.jstech.computers.host.IHostAddress;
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
    private String title = "";
    private String project = "";
    private String folder;
    @Nullable
    private AgentModel picked;
    @Nullable
    private Effort trying;
    private boolean sharing;
    private Runnable onChange = () -> { };

    private static final int TITLE = 40;

    /** @param folder the folder the agent was opened in, which it reads without asking; empty in a window */
    public AgentSession(final IHostAddress host, final Brand brand, final boolean terminal, final String folder) {
        this.link = Links.to(host);
        this.brand = brand;
        this.terminal = terminal;
        this.opened = folder;
        this.folder = folder;
        this.shelf = new ChatShelf(link, brand);
        this.duties = new DutyShelf(link);
        this.run = fresh();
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

    public ChatShelf shelf() {
        return shelf;
    }

    /** The agents left at work that are seen from here. */
    public DutyShelf duties() {
        return duties;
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

    /** The model that answers: the one picked, or the one that would answer best now. */
    public AgentModel model() {
        if (picked != null) {
            return picked;
        }
        final Optional<AgentModel> kept = AgentModels.of(shelf.model()).filter(model -> model.brand() == brand);
        if (kept.isPresent() && link.serving(kept.get()).isPresent()) {
            return kept.get();
        }
        final List<AgentModel> all = brand.models().reversed();
        return best(brand).or(() -> all.stream().filter(model -> link.serving(model).isPresent()).findFirst())
                .or(() -> kept).orElse(all.get(all.size() / 2));
    }

    /* The largest model of that agent that would answer now. */
    private Optional<AgentModel> best(final Brand of) {
        return of.models().reversed().stream().filter(model -> ClientBrain.trouble(link, model).isEmpty())
                .findFirst();
    }

    /** How hard it tries: as the player picked, held to what its model can, or as hard as such a model usually does. */
    public Effort effort() {
        final Grade grade = model().grade();
        final Effort wanted = trying != null ? trying : Effort.of(shelf.effort()).orElse(grade.usual());
        return wanted.atMost(grade.most());
    }

    public void effort(final Effort fresh) {
        trying = fresh;
        shelf.effort(fresh.id());
        onChange.run();
    }

    public void model(final AgentModel model) {
        if (model != model()) {
            run.changedModel();
        }
        picked = model;
        shelf.model(model.id());
    }

    /** Whether the screen goes with every question, for the agent that sees it. */
    public boolean sharing() {
        return sharing;
    }

    public void sharing(final boolean on) {
        sharing = on;
        run.permissions().screen(on);
    }

    /** Asks it that, with the screen when it is shared. */
    public void ask(final String words, final List<AgentRun.Attached> attached) {
        if (run.busy() || words.isBlank() && attached.isEmpty()) {
            return;
        }
        if (title.isEmpty()) {
            title = titled(words.isBlank() ? attached.getFirst().path() : words);
        }
        if (sharing) {
            final AgentRun asked = run;
            ClientHands.look(link, seen -> asked.ask(words, attached, seen.picture().orElse(null)));
        } else {
            run.ask(words, attached, null);
        }
    }

    /** Begins a conversation, in that project or in none. */
    public void begin(@Nullable final ChatShelf.Project in) {
        run.stop();
        chat = "";
        title = "";
        project = in == null ? "" : in.name();
        folder = in == null ? opened : in.folder();
        run = fresh();
        onChange.run();
    }

    /** Goes on with a conversation kept. */
    public void open(final ChatShelf.Chat kept) {
        begin(shelf.project(kept.project()).orElse(null));
        chat = kept.id();
        title = kept.title();
        final AgentRun opening = run;
        shelf.read(kept, messages -> {
            // The player may have opened another one meanwhile.
            if (opening == run && !run.busy() && run.entries().isEmpty()) {
                run.from(messages);
                onChange.run();
            }
        });
    }

    /** Deletes a conversation kept, and begins another when it is the one open. */
    public void delete(final ChatShelf.Chat kept) {
        if (kept.id().equals(chat)) {
            begin(project().orElse(null));
        }
        shelf.delete(kept);
    }

    /** Its program is closing: whatever it is at stops. */
    public void close() {
        run.stop();
        onChange = () -> { };
    }

    private AgentRun fresh() {
        final AgentRun[] itself = new AgentRun[1];
        itself[0] = new AgentRun(() -> Prompts.of(model(), terminal, place()), Tools.of(brand, terminal),
                new ClientBrain(link, this::model), new ClientHands(link, this::folder, this::model, this::effort),
                new Permissions(folder), () -> Budget.of(model(), effort()), this::colleague)
                .heardBy(() -> onChange.run(), () -> keep(itself[0]));
        itself[0].permissions().screen(sharing);
        return itself[0];
    }

    /* Another agent of this computer, on the largest of its models within reach, with hands that do what its own do. */
    private Optional<IColleagues.Colleague> colleague(final String name) {
        final Optional<Brand> other = Arrays.stream(Brand.values()).filter(each -> each != brand
                && each.id().equalsIgnoreCase(name.strip())).findFirst();
        return other.flatMap(this::best).map(model -> new IColleagues.Colleague(model.brand().shown(),
                () -> Prompts.colleague(model, place(), terminal ? brand.terminal() : brand.shown()),
                Tools.ofColleague(model.brand()), new ClientBrain(link, () -> model),
                new ClientHands(link, this::folder, () -> model, model.grade()::usual),
                Budget.of(model, model.grade().usual()).ofHelper()));
    }

    private Prompts.Place place() {
        final Optional<Standing> standing = link.standing();
        return new Prompts.Place(standing.map(Standing::computer).orElse("a computer"),
                standing.map(Standing::system).orElse("a system of the game"),
                standing.map(Standing::programs).orElse(List.of()), folder(),
                project().map(ChatShelf.Project::instructions).orElse(""));
    }

    private void keep(final AgentRun over) {
        final List<Message> messages = over.messages();
        // A question nobody answered is not worth a file.
        if (over != run || messages.stream().allMatch(message -> message.role() != Role.AGENT)) {
            return;
        }
        if (chat.isEmpty()) {
            chat = UUID.randomUUID().toString();
        }
        shelf.keep(chat, title, project, System.currentTimeMillis(), messages);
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
                .flatMap(said -> said.screen().stream()).findFirst();
    }
}
