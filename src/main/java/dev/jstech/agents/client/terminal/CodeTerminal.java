/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.client.ActWords;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.ChatShelf;
import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.client.window.FirstRunScreen;
import dev.jstech.agents.client.window.ProvidersScreen;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Wanted;
import dev.jstech.agents.text.LineEditor;
import dev.jstech.computers.api.client.ITerminal;
import dev.jstech.computers.api.client.TerminalProgram;
import dev.jstech.core.gui.TextScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * An agent that stays in the terminal: Brent Code, with its plan mode and its helpers, and Orion-CLI, which sees the
 * screen the terminal is on. What it does scrolls by over the line the player writes on.
 */
public final class CodeTerminal extends TerminalProgram {

    private final Brand brand;
    private final LineEditor line = new LineEditor(4_000);
    private final List<String> history = new ArrayList<>();
    private AgentSession session;
    private String folder = "";
    private String waiting = "";
    private List<String> aside = List.of();
    @Nullable
    private Menu menu;
    /* What the player said no to, while they write what to do instead. */
    @Nullable
    private Wanted instead;
    private CodeView view;
    private int recalled;
    private boolean leaving;

    private static final int MOST_MENU = 9;

    public CodeTerminal(final Brand brand) {
        this.brand = brand;
    }

    @Override
    public void opened(final ITerminal terminal) {
        final Opening told = Opening.of(terminal.argument());
        folder = told.folder();
        waiting = told.request();
        session = new AgentSession(terminal.computer(), brand, true, folder);
        told.effort().ifPresent(session::effort);
        view = new CodeView(session);
        session.sharing(brand == Brand.ORION);
        if (!Links.book().accepted()) {
            Minecraft.getInstance().execute(() -> FirstRunScreen.open(brand, session.link()));
        }
    }

    @Override
    public TextScreen draw(final ITerminal terminal, final int columns, final int rows) {
        session.tick();
        session.duties().watch();
        begin();
        ask();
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
        leaving = false;
        if (Keys.control(key, modifiers, GLFW.GLFW_KEY_D) && line.isEmpty()) {
            leave(terminal);
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB) {
            if (brand == Brand.BRENT && (modifiers & GLFW.GLFW_MOD_SHIFT) != 0) {
                session.run().planning(!session.run().planning());
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            view.turn(key == GLFW.GLFW_KEY_PAGE_UP ? terminal.rows() / 2 : -terminal.rows() / 2);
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
        return Keys.edit(line, key, modifiers);
    }

    @Override
    public boolean charTyped(final ITerminal terminal, final char typed) {
        if (menu != null) {
            if (typed >= '1' && typed <= '9') {
                menu.pick(typed - '0');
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

    /* What the command was given to do begins once the computer has said how it stands. */
    private void begin() {
        if (!waiting.isEmpty() && session.link().standing().isPresent()) {
            final String request = waiting;
            waiting = "";
            say(request);
        }
    }

    /* The menu for what the agent wants to do now; one that is about something settled meanwhile is put away. */
    private void ask() {
        final Wanted wanted = session.run().wanted().orElse(null);
        if (instead != null && instead != wanted) {
            instead = null;
        }
        if (wanted == null) {
            if (menu != null && menu.about() instanceof Wanted) {
                menu = null;
            }
            return;
        }
        if (instead == null && (menu == null || menu.about() != wanted)) {
            menu = wanted.act() instanceof Act.PresentPlan ? new Menu(wanted, List.of(
                    AgentTexts.say(TerminalTexts.ACCEPT_FREE), AgentTexts.say(TerminalTexts.ACCEPT_ASKING),
                    AgentTexts.say(TerminalTexts.KEEP_PLANNING)), at -> answer(wanted, at == 0
                    ? Wanted.Reply.FOR_GOOD : at == 1 ? Wanted.Reply.YES : Wanted.Reply.NO)) : asking(wanted);
            view.toEnd();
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
                instead = wanted;
                line.set("");
            }
        });
    }

    private void answer(final Wanted wanted, final Wanted.Reply reply) {
        menu = null;
        wanted.answer(reply, "");
    }

    private boolean picks(final int key) {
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
        } else if (session.run().busy()) {
            menu = null;
            instead = null;
            session.run().stop();
        } else if (!line.isEmpty()) {
            line.set("");
        } else {
            return false;
        }
        return true;
    }

    /* Stops what goes on; with nothing going on, a second time leaves. */
    private void interrupt(final ITerminal terminal) {
        if (session.run().busy()) {
            escape();
        } else if (leaving) {
            leave(terminal);
        } else {
            line.set("");
            leaving = true;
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
            wanted.answer(Wanted.Reply.NO, said);
        } else if (said.startsWith("/")) {
            command(terminal, said);
        } else if (!said.isEmpty() && !session.run().busy()) {
            history.remove(said);
            history.addFirst(said);
            say(said);
        } else if (!said.isEmpty()) {
            line.set(said);
        }
    }

    private void recall(final int by) {
        if (history.isEmpty()) {
            return;
        }
        recalled = Math.clamp(recalled + by, 0, history.size());
        line.set(recalled == 0 ? "" : history.get(recalled - 1));
    }

    /* Asks the agent, the files named with an @ read first and handed over with the words. */
    private void say(final String words) {
        aside = List.of();
        view.toEnd();
        final List<String> named = new ArrayList<>();
        for (final String word : words.split("\\s+")) {
            if (word.length() > 1 && word.startsWith("@")) {
                named.add(word.substring(1));
            }
        }
        attach(words, named, new ArrayList<>());
    }

    private void attach(final String words, final List<String> named, final List<AgentRun.Attached> so) {
        if (named.isEmpty()) {
            session.ask(words, so);
            return;
        }
        final String path = Paths.in(session.folder(), named.removeFirst());
        session.link().work(DoWork.Kind.READ, path, "", null, done -> {
            if (done.ok()) {
                so.add(new AgentRun.Attached(path, done.text()));
            } else {
                aside = List.of(AgentTexts.say(TerminalTexts.NO_FILE, Paths.from(session.folder(), path)));
            }
            attach(words, named, so);
        });
    }

    private void command(final ITerminal terminal, final String said) {
        final String[] words = said.substring(1).split("\\s+", 2);
        aside = List.of();
        switch (words[0].toLowerCase(Locale.ROOT)) {
            case "help" -> {
                final List<String> all = new ArrayList<>(AgentTexts.say(TerminalTexts.HELP).lines().toList());
                if (brand == Brand.ORION) {
                    all.add(AgentTexts.say(TerminalTexts.HELP_SHARE));
                    all.removeIf(each -> each.startsWith("/plan"));
                }
                aside = all;
            }
            case "model" -> pickModel(words.length > 1 ? words[1] : "");
            case "effort" -> pickEffort(words.length > 1 ? words[1] : "");
            case "agents" -> lookAfter();
            case "plan" -> session.run().planning(brand == Brand.BRENT && !session.run().planning());
            case "share" -> session.sharing(brand == Brand.ORION && !session.sharing());
            case "clear", "new" -> session.begin(null);
            case "resume" -> pickChat();
            case "providers" -> Minecraft.getInstance().execute(() -> ProvidersScreen.open(session.model(),
                    session.link()));
            case "exit", "quit" -> leave(terminal);
            default -> aside = List.of(AgentTexts.say(TerminalTexts.UNKNOWN, "/" + words[0]));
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
                + session.link().serving(model).map(served -> AgentTexts.say(AgentTexts.SERVED_BY, served.host()))
                .orElseGet(() -> AgentTexts.say(AgentTexts.NOT_LOADED))).toList(), at -> {
                    session.model(all.get(at));
                    menu = null;
                });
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
        menu = new Menu(TerminalTexts.PICK_EFFORT, all.stream().map(DutyTexts::effort).toList(), at -> {
            session.effort(all.get(at));
            menu = null;
        });
    }

    private void lookAfter() {
        if (session.duties().all().isEmpty()) {
            aside = List.of(AgentTexts.say(DutyTexts.NONE), AgentTexts.say(DutyTexts.NONE_HOW));
            return;
        }
        menu = Duties.all(session, next -> menu = next);
    }

    private void pickChat() {
        final List<ChatShelf.Chat> all = session.shelf().chats().stream().limit(MOST_MENU).toList();
        if (all.isEmpty()) {
            aside = List.of(AgentTexts.say(TerminalTexts.NO_CHATS));
            return;
        }
        menu = new Menu(TerminalTexts.PICK_CHAT, all.stream().map(ChatShelf.Chat::title).toList(), at -> {
            session.open(all.get(at));
            menu = null;
        });
    }
}
