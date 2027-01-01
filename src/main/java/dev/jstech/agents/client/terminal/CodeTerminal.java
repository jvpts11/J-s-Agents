/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Mode;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.client.ActWords;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.WorkTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.ChatShelf;
import dev.jstech.agents.client.link.GivenPictures;
import dev.jstech.agents.client.window.FirstRunScreen;
import dev.jstech.agents.client.window.ProvidersScreen;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.Goal;
import dev.jstech.agents.run.Waiting;
import dev.jstech.agents.run.Wanted;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.text.LineEditor;
import dev.jstech.computers.api.client.ITerminal;
import dev.jstech.computers.api.client.TerminalProgram;
import dev.jstech.computers.program.cli.CliLine;
import dev.jstech.computers.program.cli.CliStyle;
import dev.jstech.core.gui.TextScreen;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * An agent that stays in the terminal: Brent Code, with its plan mode and its helpers, and Orion-CLI, which sees the
 * screen the terminal is on. What it does scrolls by over the line the player writes on, who may write more while it
 * works, set how much it does before it asks, or give it a goal.
 */
public final class CodeTerminal extends TerminalProgram {

    private final Brand brand;
    private final LineEditor line = new LineEditor(4_000);
    private final List<String> history = new ArrayList<>();
    private AgentSession session;
    private String folder = "";
    private String waiting = "";
    private Opening.How how = Opening.How.USUAL;
    /* Whether what it was opened with has begun, and whether the prompt was given back once it was over. */
    private boolean begun;
    private boolean left;
    private List<String> aside = List.of();
    @Nullable
    private Menu menu;
    /* What the player said no to, while they write what to do instead. */
    @Nullable
    private Wanted instead;
    private CodeView view;
    private int recalled;
    /* What was being written when a question or an older line took its place. */
    private String draft = "";
    /* The pictures the player gave, by the word each stands on the line as, and how many there were. */
    private final Map<String, AgentRun.Attached> given = new LinkedHashMap<>();
    private int images;
    /* When Ctrl+C was last heard, held down among it, and when it was pressed with nothing left to stop. */
    private long interruptedAt;
    private long leavingAt;

    private static final int MOST_MENU = 9;
    /* The most pictures kept for a line that names them, one brought back to be said again among them. */
    private static final int MOST_GIVEN = 20;
    /* A file named with an @ at the head of a word, in quotes where its name has spaces. */
    private static final Pattern NAMED = Pattern.compile("(?<!\\S)@(?:\"([^\"]+)\"|([^\\s\"]\\S*))");
    /* A key held repeats faster than this, and a second press later than that is a first one again. */
    private static final long HELD = 150L;
    private static final long TWICE = 2_000L;

    public CodeTerminal(final Brand brand) {
        this.brand = brand;
    }

    @Override
    public void opened(final ITerminal terminal) {
        final Opening told = Opening.of(terminal);
        folder = told.folder();
        if (told.typed()) {
            waiting = told.request();
        } else {
            // Not the words the player typed: they stand on the line, and only a key of theirs asks them.
            line.set(told.request().replace('\n', ' '));
        }
        session = new AgentSession(terminal.computer(), brand, true, folder);
        how = told.how();
        how.effort().ifPresent(session::effort);
        how.mode().ifPresent(mode -> aside = session.mode(mode) ? List.of()
                : List.of(AgentTexts.say(WorkTexts.NO_AUTO)));
        view = new CodeView(session);
        FirstRunScreen.before(brand, session);
    }

    @Override
    public TextScreen draw(final ITerminal terminal, final int columns, final int rows) {
        session.tick();
        session.duties().watch();
        begin();
        request();
        ask();
        giveBack(terminal);
        return view.draw(new CodeView.Foot(line, menu, instead != null, aside), columns, rows);
    }

    @Override
    public boolean keyPressed(final ITerminal terminal, final int key, final int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            return escape();
        }
        if (Keys.control(key, modifiers, GLFW.GLFW_KEY_C)) {
            interrupt(terminal);
            return true;
        }
        if (Keys.modifies(key)) {
            return true;
        }
        leavingAt = 0L;
        if (Keys.control(key, modifiers, GLFW.GLFW_KEY_D) && line.isEmpty()) {
            leave(terminal);
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB) {
            if ((modifiers & GLFW.GLFW_MOD_SHIFT) != 0) {
                session.mode(session.mode().next(session.modes()));
            }
            return true;
        }
        if (Keys.control(key, modifiers, GLFW.GLFW_KEY_O)) {
            view.unfold();
            return true;
        }
        if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            view.page(key == GLFW.GLFW_KEY_PAGE_UP ? 1 : -1);
            return true;
        }
        if (menu != null) {
            return picks(key);
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            entered(terminal);
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            recall(key == GLFW.GLFW_KEY_UP ? 1 : -1);
            return true;
        }
        if (Keys.control(key, modifiers, GLFW.GLFW_KEY_V) && GivenPictures.paste(session.link(), this::shows,
                this::names)) {
            return true;
        }
        return Keys.edit(line, key, modifiers, out -> aside = out == 0 ? List.of()
                : List.of(AgentTexts.say(TerminalTexts.LEFT_OUT, out)));
    }

    /** Pictures of the player's own machine, let go over the terminal, stand on the line as pasted ones do. */
    @Override
    public void filesDropped(final ITerminal terminal, final List<Path> files) {
        GivenPictures.dropped(files, this::shows, name -> aside = List.of(AgentTexts.say(AgentTexts.NO_PICTURE,
                name)));
    }

    @Override
    public boolean charTyped(final ITerminal terminal, final char typed) {
        if (menu != null) {
            if (typed >= '1' && typed <= '9' && counts()) {
                menu.pick(typed - '0');
            } else {
                stir();
            }
            return true;
        }
        if (typed >= ' ' && typed != 127) {
            line.write(String.valueOf(typed));
        }
        return true;
    }

    @Override
    public boolean scrolled(final ITerminal terminal, final double delta) {
        view.turn(delta > 0 ? 3 : -3);
        return true;
    }

    @Override
    public void closed() {
        session.close();
    }

    /** What it is open on, for a test. */
    public AgentSession session() {
        return session;
    }

    /*
     * What the command was given to do begins once the computer has said how it stands, and, to go on with a
     * conversation, once it has said which it keeps.
     */
    private void begin() {
        if (begun || session.link().standing().isEmpty() || FirstRunScreen.stands()
                || (how.goesOn() || how.picks()) && !session.shelf().ready()) {
            // Held while the player reads what leaves the game, or sets up who answers: it is asked once they are back.
            return;
        }
        begun = true;
        if (how.picks()) {
            pickChat();
        } else if (how.goesOn()) {
            session.here().stream().findFirst().ifPresentOrElse(session::open,
                    () -> aside = List.of(AgentTexts.say(session.shelf().chats().isEmpty() ? TerminalTexts.NO_CHATS
                            : TerminalTexts.NO_CHATS_HERE)));
        }
    }

    /* What was typed with the command is asked once nothing stands before it: a conversation read, or picked. */
    private void request() {
        if (begun && !waiting.isEmpty() && menu == null && session.hears()) {
            final String request = waiting;
            waiting = "";
            if (how.goal()) {
                view.toEnd();
                session.goal(request);
            } else {
                say(request);
            }
        }
    }

    /* Asked for one thing alone, it gives the prompt back with its answer once that is over. */
    private void giveBack(final ITerminal terminal) {
        final AgentRun run = session.run();
        if (!how.prints() || left || !begun || !waiting.isEmpty() || session.entries().isEmpty() || run.busy()
                || !run.waiting().isEmpty()) {
            return;
        }
        left = true;
        final Entry last = session.entries().getLast();
        final String words = last instanceof Entry.Wrote wrote ? wrote.words() : last instanceof Entry.Failed failed
                ? AgentTexts.title(failed.failure().kind(), session.model()) + " "
                        + AgentTexts.why(failed.failure().kind(), session.model())
                : last instanceof Entry.Noted noted ? AgentTexts.say(noted.note(), session.model()) : "";
        final List<CliLine> lines = words.lines().map(line -> new CliLine(line, last instanceof Entry.Failed
                ? CliStyle.ERROR : CliStyle.PLAIN)).toList();
        Minecraft.getInstance().execute(() -> terminal.close(lines));
    }

    /* The menu for what the agent wants to do now; one that is about something settled meanwhile is put away. */
    private void ask() {
        final Wanted wanted = session.run().wanted().orElse(null);
        if (instead != null && instead != wanted) {
            instead = null;
            goBack();
        }
        if (wanted == null) {
            if (menu != null && menu.about() instanceof Wanted) {
                menu = null;
                // It was turned to where the question began: what comes after it is seen from its end again.
                view.toEnd();
            }
            return;
        }
        if (instead == null && (menu == null || menu.about() != wanted)) {
            menu = wanted.act() instanceof Act.PresentPlan ? new Menu(wanted, List.of(
                    AgentTexts.say(TerminalTexts.ACCEPT_FREE), AgentTexts.say(TerminalTexts.ACCEPT_ASKING),
                    AgentTexts.say(TerminalTexts.KEEP_PLANNING)), at -> answer(wanted, at == 0
                    ? Wanted.Reply.FOR_GOOD : at == 1 ? Wanted.Reply.YES : Wanted.Reply.NO)) : asking(wanted);
            view.toEnd();
            view.toQuestion();
        }
    }

    private Menu asking(final Wanted wanted) {
        final List<String> options = new ArrayList<>(List.of(AgentTexts.say(AgentTexts.YES)));
        final Optional<String> good = ActWords.forGood(wanted);
        good.ifPresent(options::add);
        options.add(AgentTexts.say(AgentTexts.NO_INSTEAD, brand.shown()));
        return new Menu(wanted, options, at -> {
            if (at == 0) {
                answer(wanted, Wanted.Reply.YES);
            } else if (at == 1 && good.isPresent()) {
                answer(wanted, Wanted.Reply.FOR_GOOD);
            } else {
                menu = null;
                view.toEnd();
                instead = wanted;
                draft = line.take();
            }
        });
    }

    private void answer(final Wanted wanted, final Wanted.Reply reply) {
        menu = null;
        view.toEnd();
        wanted.answer(reply, "", Util.getNanos());
    }

    /* Whether a key says something to the menu: to a question, not before it stood there for a moment. */
    private boolean counts() {
        return !(menu.about() instanceof Wanted wanted) || wanted.ready(Util.getNanos());
    }

    /* A key that came too soon was meant for what was being written, and so are the ones right after it. */
    private void stir() {
        if (menu.about() instanceof Wanted wanted) {
            wanted.stirred(Util.getNanos());
        }
    }

    /* Puts back what was being written before a question took the line. */
    private void goBack() {
        line.set(draft);
        draft = "";
    }

    private boolean picks(final int key) {
        if (!counts()) {
            stir();
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_UP -> menu.move(-1);
            case GLFW.GLFW_KEY_DOWN -> menu.move(1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> menu.pick();
            default -> {
                // Its numbers are typed, and nothing else means anything to it.
            }
        }
        return true;
    }

    private boolean escape() {
        if (menu != null && !(menu.about() instanceof Wanted)) {
            menu = null;
        } else if (session.busy()) {
            menu = null;
            if (instead != null) {
                instead = null;
                goBack();
            }
            session.stop();
        } else if (!line.isEmpty()) {
            line.set("");
        } else {
            return false;
        }
        return true;
    }

    /* Stops what goes on; with nothing going on, a second time leaves. */
    private void interrupt(final ITerminal terminal) {
        final long now = Util.getMillis();
        final boolean held = now - interruptedAt < HELD;
        interruptedAt = now;
        if (held) {
            return;
        }
        if (session.busy()) {
            escape();
        } else if (now - leavingAt < TWICE) {
            leave(terminal);
        } else {
            line.set("");
            leavingAt = now;
            aside = List.of(AgentTexts.say(TerminalTexts.AGAIN_TO_LEAVE));
        }
    }

    private void leave(final ITerminal terminal) {
        terminal.close();
    }

    private void entered(final ITerminal terminal) {
        final String said = line.take().strip();
        recalled = 0;
        if (instead != null) {
            final Wanted wanted = instead;
            instead = null;
            goBack();
            wanted.answer(Wanted.Reply.NO, said, Util.getNanos());
        } else if (said.startsWith("/")) {
            command(terminal, said);
        } else if (said.isEmpty()) {
            // Nothing more to say: it goes on with its goal, or with what waits its turn.
            view.toEnd();
            session.run().goOn();
        } else if (session.hears()) {
            history.remove(said);
            history.addFirst(said);
            say(said);
        } else {
            line.set(said);
        }
    }

    private void recall(final int by) {
        if (by > 0 && recalled == 0 && line.isEmpty()) {
            // What was said last and waits its turn comes back first, to be put another way.
            final Optional<Waiting> last = session.run().recall();
            if (last.isPresent()) {
                line.set((last.get().goal() ? "/goal " : "") + last.get().words().replace('\n', ' '));
                return;
            }
        }
        if (history.isEmpty()) {
            return;
        }
        if (recalled == 0) {
            draft = line.text();
        }
        recalled = Math.clamp(recalled + by, 0, history.size());
        line.set(recalled == 0 ? draft : history.get(recalled - 1));
    }

    /* A picture the player gave stands on the line as a word of its own, which taken off the line takes it away. */
    private void shows(final byte[] png) {
        if (png.length == 0) {
            return;
        }
        final String name = "Image #" + ++images;
        given.put("[" + name + "]", new AgentRun.Attached(name, "", new Piece.Picture(name, png)));
        if (given.size() > MOST_GIVEN) {
            given.remove(given.keySet().iterator().next());
        }
        line.write("[" + name + "] ");
        aside = session.isBlind() ? List.of(AgentTexts.say(AgentTexts.SEES_NONE, brand.shown())) : List.of();
    }

    /* A file copied on the computer is named as one is by hand; its picture, if it is one, is shown as it is asked. */
    private void names(final String path) {
        final String from = Paths.from(session.folder(), path);
        line.write(from.indexOf(' ') < 0 ? "@" + from + " " : "@\"" + from + "\" ");
    }

    /* Asks the agent, the files named with an @ read first and handed over with the words, and the pictures on it. */
    private void say(final String words) {
        aside = List.of();
        view.toEnd();
        final List<String> named = new ArrayList<>();
        final Matcher files = NAMED.matcher(words);
        while (files.find()) {
            named.add(files.group(1) != null ? files.group(1) : files.group(2));
        }
        final List<AgentRun.Attached> with = new ArrayList<>();
        given.forEach((tag, picture) -> {
            if (words.contains(tag)) {
                with.add(picture);
            }
        });
        attach(words, named, with);
    }

    private void attach(final String words, final List<String> named, final List<AgentRun.Attached> so) {
        if (named.isEmpty()) {
            session.ask(words, so);
            return;
        }
        final String path = Paths.in(session.folder(), named.removeFirst());
        GivenPictures.read(session.link(), path, file -> {
            so.add(file);
            attach(words, named, so);
        }, why -> {
            aside = List.of(AgentTexts.say(TerminalTexts.NO_FILE, Paths.from(session.folder(), path)));
            attach(words, named, so);
        });
    }

    private void command(final ITerminal terminal, final String said) {
        final String[] words = said.substring(1).split("\\s+", 2);
        aside = List.of();
        // What it answers with is written at the end, wherever the player had turned to.
        view.toEnd();
        switch (words[0].toLowerCase(Locale.ROOT)) {
            case "help" -> {
                final List<String> all = new ArrayList<>(AgentTexts.say(TerminalTexts.HELP).lines().toList());
                if (brand == Brand.ORION) {
                    all.add(AgentTexts.say(TerminalTexts.HELP_SHARE));
                    all.removeIf(each -> each.startsWith("/plan"));
                }
                if (!session.mayGoAlone()) {
                    all.removeIf(each -> each.startsWith("/auto"));
                }
                aside = all;
            }
            case "model" -> pickModel(words.length > 1 ? words[1] : "");
            case "effort" -> pickEffort(words.length > 1 ? words[1] : "");
            case "agents" -> lookAfter();
            case "plan" -> mode(session.mode() == Mode.PLAN ? Mode.ASK : Mode.PLAN);
            case "auto" -> mode(session.mode() == Mode.AUTO ? Mode.ASK : Mode.AUTO);
            case "mode" -> pickMode(words.length > 1 ? words[1] : "");
            case "goal" -> goal(words.length > 1 ? words[1].strip() : "");
            case "compact" -> {
                if (!session.run().compact()) {
                    aside = List.of(AgentTexts.say(WorkTexts.NOTHING_TO_COMPACT));
                }
            }
            case "share" -> session.sharing(brand == Brand.ORION && !session.sharing());
            case "clear", "new" -> session.clear();
            case "resume" -> pickChat();
            case "providers" -> Minecraft.getInstance().execute(() -> ProvidersScreen.open(session.model(),
                    session.link()));
            case "exit", "quit" -> leave(terminal);
            default -> aside = List.of(AgentTexts.say(TerminalTexts.UNKNOWN, "/" + words[0]));
        }
    }

    private void mode(final Mode fresh) {
        if (!session.mode(fresh)) {
            aside = List.of(fresh == Mode.AUTO ? AgentTexts.say(WorkTexts.NO_AUTO) : AgentTexts.say(
                    WorkTexts.NO_MODE, fresh.id(), session.modes().stream().map(Mode::id)
                            .collect(Collectors.joining(", "))));
        }
    }

    private void pickMode(final String named) {
        final List<Mode> all = session.modes();
        if (!named.isBlank()) {
            Mode.of(named).ifPresentOrElse(this::mode, () -> aside = List.of(AgentTexts.say(WorkTexts.NO_MODE, named,
                    all.stream().map(Mode::id).collect(Collectors.joining(", ")))));
            return;
        }
        menu = new Menu(TerminalTexts.PICK_MODE, all.stream().map(mode -> WorkTexts.name(mode) + "  "
                + WorkTexts.says(mode) + now(mode == session.mode())).toList(), at -> {
                    session.mode(all.get(at));
                    menu = null;
                }).from(all.indexOf(session.mode()));
    }

    /* Sets a goal, lets go of the one there is, or tells how that stands. */
    private void goal(final String said) {
        final Optional<Goal> goal = session.run().goal();
        if (said.equalsIgnoreCase("clear")) {
            session.run().forgetGoal();
        } else if (!said.isEmpty()) {
            session.goal(said);
        } else if (goal.isEmpty()) {
            aside = List.of(AgentTexts.say(WorkTexts.GOAL_NONE));
        } else {
            aside = AgentTexts.say(WorkTexts.GOAL_LAST).lines().toList();
        }
    }

    private void pickModel(final String named) {
        final List<AgentModel> all = brand.models();
        final Optional<AgentModel> known = all.stream().filter(model -> model.shown().equalsIgnoreCase(named)
                || model.id().equalsIgnoreCase(named)).findFirst();
        if (known.isPresent()) {
            session.model(known.get());
            return;
        }
        menu = new Menu(TerminalTexts.PICK_MODEL, all.stream().map(model -> model.shown() + "  "
                + session.where(model).map(served -> AgentTexts.say(AgentTexts.SERVED_BY, AgentTexts.host(served)))
                .orElseGet(() -> AgentTexts.say(AgentTexts.NOT_LOADED)) + now(model == session.model())).toList(),
                at -> {
                    session.model(all.get(at));
                    menu = null;
                }).from(all.indexOf(session.model()));
    }

    /* What stands beside the one of a menu that is in use. */
    private static String now(final boolean current) {
        return current ? "  " + AgentTexts.say(TerminalTexts.IN_USE) : "";
    }

    private void pickEffort(final String named) {
        final List<Effort> all = Effort.upTo(session.model().grade().most());
        final Optional<Effort> known = Effort.of(named);
        if (known.isPresent()) {
            session.effort(known.get());
            if (!all.contains(known.get())) {
                aside = List.of(AgentTexts.say(TerminalTexts.NO_HARDER, session.model().shown(),
                        DutyTexts.effort(session.effort())));
            }
            return;
        }
        menu = new Menu(TerminalTexts.PICK_EFFORT, all.stream().map(effort -> DutyTexts.effort(effort)
                + now(effort == session.effort())).toList(), at -> {
                    session.effort(all.get(at));
                    menu = null;
                }).from(all.indexOf(session.effort()));
    }

    private void lookAfter() {
        if (session.duties().all().isEmpty()) {
            aside = List.of(AgentTexts.say(DutyTexts.NONE), AgentTexts.say(DutyTexts.NONE_HOW));
            return;
        }
        menu = Duties.all(session, next -> menu = next);
    }

    private void pickChat() {
        // Those held in this folder first.
        final List<ChatShelf.Chat> here = session.here();
        final List<ChatShelf.Chat> all = Stream.concat(here.stream(), session.shelf().chats().stream()
                .filter(chat -> !here.contains(chat))).limit(MOST_MENU).toList();
        if (all.isEmpty()) {
            aside = List.of(AgentTexts.say(TerminalTexts.NO_CHATS));
            return;
        }
        menu = new Menu(TerminalTexts.PICK_CHAT, all.stream().map(chat -> chat.title() + (here.contains(chat)
                || chat.folder().isEmpty() ? "" : "  (" + view.shown(chat.folder()) + ")")).toList(), at -> {
            session.open(all.get(at));
            menu = null;
        });
    }
}
