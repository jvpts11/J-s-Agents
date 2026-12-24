/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.act.Paths;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.ChatShelf;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.Standing;
import dev.jstech.computers.api.client.Desktops;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The project Brent works on: its files and what Brent keeps to in it, at the window's right, and the form it is
 * written in.
 */
final class ProjectPanel {

    private final AgentSession session;
    private final InputBox name = new InputBox(40, false);
    private final InputBox folder = new InputBox(200, false);
    private final InputBox instructions = new InputBox(ChatShelf.MOST_INSTRUCTIONS, true);
    private final List<String> files = new ArrayList<>();
    private InputBox writing = name;
    @Nullable
    private ChatShelf.Project old;
    private String listed = "";
    private int asked;

    private static final int MOST_FILES = 40;
    private static final int MOST_FOLDERS = 8;
    private static final int ROW = 14;

    ProjectPanel(final AgentSession session) {
        this.session = session;
    }

    /** The files may have changed: they are read again the next time they are shown. */
    void changed() {
        if (!session.busy()) {
            listed = "";
        }
    }

    /** Begins to write that project down, or a new one. */
    void write(@Nullable final ChatShelf.Project project) {
        old = project;
        name.editor().set(project == null ? "" : project.name());
        folder.editor().set(project == null ? session.folder() : project.folder());
        instructions.editor().set(project == null ? "" : project.instructions());
        writing = project == null ? name : instructions;
    }

    void panel(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w, final int h,
               final Runnable onWrite) {
        final Optional<ChatShelf.Project> project = session.project();
        if (project.isEmpty()) {
            return;
        }
        list(project.get().folder());
        pen.fade(x, y, w, h, c.side(), c.sideLow());
        pen.fill(x, y, 1, h, c.edge());
        Icon.FOLDER.draw(pen, x + 9, y + 11, c.accentLow(), c.iconFill());
        pen.bold(pen.cutBold(AgentTexts.say(AgentTexts.PROJECT_FILES), w - 28), x + 22, y + 10, c.ink());
        final List<String> words = pen.wrap(project.get().instructions().isBlank()
                ? AgentTexts.say(AgentTexts.NO_INSTRUCTIONS, session.brand().shown())
                : project.get().instructions(), w - 23);
        final int told = Math.min(words.size(), Math.max(3, h / 3 / Pen.LINE));
        final int half = y + h - told * Pen.LINE - 32;
        int at = y + 26;
        for (final String file : files) {
            if (at + ROW > half) {
                break;
            }
            final boolean on = pen.over(x + 5, at, w - 10, ROW - 1);
            if (on) {
                pen.fill(x + 5, at, w - 10, ROW - 1, c.sel());
            }
            Icon.FILE.draw(pen, x + 10, at + 2, on ? c.accent() : c.icon(), c.field());
            pen.words(pen.cutStart(file, w - 30), x + 22, at + 3, on ? c.ink() : c.soft());
            pen.spot(x + 5, at, w - 10, ROW - 1, () -> Desktops.openFile(session.link().host(),
                    Paths.in(project.get().folder(), file)));
            at += ROW;
        }
        final int under = Math.min(at + 8, half);
        final int tall = told * Pen.LINE + 22;
        pen.box(x + 6, under, w - 12, tall, pen.over(x + 6, under, w - 12, tall) ? c.sel() : c.field(), c.edge());
        Icon.PEN.draw(pen, x + 11, under + 4, c.accentLow(), c.tint());
        pen.words(pen.cut(AgentTexts.say(AgentTexts.INSTRUCTIONS), w - 36), x + 24, under + 5, c.ink());
        for (int i = 0; i < told; i++) {
            pen.words(words.get(i), x + 11, under + 17 + i * Pen.LINE, c.dim());
        }
        pen.spot(x + 6, under, w - 12, tall, () -> {
            write(project.get());
            onWrite.run();
        });
    }

    /** Whether that name is another project's already. */
    private boolean taken() {
        final String called = name.text().strip();
        return (old == null || !old.name().equals(called)) && session.shelf().project(called).isPresent();
    }

    void form(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w, final int h,
              final Runnable onDone) {
        int at = field(pen, c, x, y, w, 1, AgentTexts.say(AgentTexts.NAME), name);
        at = field(pen, c, x, at, w, 1, AgentTexts.say(AgentTexts.FOLDER), folder);
        final int lines = Math.max(2, (y + h - at - 40) / Pen.LINE);
        at = field(pen, c, x, at, w, lines, AgentTexts.say(AgentTexts.INSTRUCTIONS), instructions);
        if (taken()) {
            pen.smallTo(AgentTexts.say(AgentTexts.NAME_TAKEN), x + w, y, c.troubleInk());
        }
        int along = x;
        along += pen.button(AgentTexts.say(AgentTexts.SAVE), along, at, c, true, () -> {
            if (save()) {
                onDone.run();
            }
        }) + 5;
        along += pen.button(AgentTexts.say(AgentTexts.CANCEL), along, at, c, false, onDone) + 5;
        if (old != null) {
            pen.button(AgentTexts.say(AgentTexts.REMOVE), along, at, c, false, () -> {
                session.shelf().forget(old);
                session.begin(null);
                onDone.run();
            });
        }
    }

    boolean key(final int key, final int modifiers) {
        if (key == GLFW.GLFW_KEY_TAB) {
            final List<InputBox> all = List.of(name, folder, instructions);
            writing = all.get((all.indexOf(writing) + 1) % all.size());
            return true;
        }
        return writing.key(key, modifiers);
    }

    void typed(final char c) {
        writing.typed(c);
    }

    private int field(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w,
                      final int lines, final String label, final InputBox box) {
        pen.small(label, x, y, c.dim());
        final int h = lines * Pen.LINE + 8;
        pen.box(x, y + 9, w, h, c.field(), box == writing ? c.accent() : c.fieldEdge());
        box.draw(pen, x + 6, y + 14, w - 12, lines, "", c.ink(), c.hint(), box == writing);
        pen.spot(x, y + 9, w, h, () -> writing = box);
        return y + h + 16;
    }

    private boolean save() {
        final String called = name.text().strip();
        if (called.isEmpty() || folder.text().isBlank() || taken()) {
            writing = called.isEmpty() || taken() ? name : folder;
            return false;
        }
        final ChatShelf.Project fresh = new ChatShelf.Project(called, Paths.in(session.folder(), folder.text(),
                session.link().standing().map(Standing::home).orElse("")), instructions.text().strip());
        session.shelf().keep(fresh, old == null ? "" : old.name());
        // The folder may be a new one, for a project that begins from nothing.
        session.link().work(DoWork.Kind.FOLDER, fresh.folder(), "", null, done -> Desktops.filesChanged());
        session.begin(fresh);
        listed = "";
        return true;
    }

    /* The project's files, those in its folders under their folder's name. */
    private void list(final String root) {
        if (listed.equals(root)) {
            return;
        }
        listed = root;
        final int mine = ++asked;
        session.link().work(DoWork.Kind.LIST, root, "", null, done -> {
            if (mine != asked) {
                return;
            }
            files.clear();
            final List<String> names = done.ok() ? done.text().lines().toList() : List.of();
            names.stream().filter(each -> !each.endsWith("/")).limit(MOST_FILES).forEach(files::add);
            names.stream().filter(each -> each.endsWith("/") && !each.startsWith(".")).limit(MOST_FOLDERS)
                    .forEach(each -> inside(root, each, mine));
        });
    }

    private void inside(final String root, final String in, final int mine) {
        session.link().work(DoWork.Kind.LIST, Paths.in(root, in), "", null, done -> {
            if (mine == asked && done.ok()) {
                done.text().lines().filter(each -> !each.endsWith("/")).limit(MOST_FILES - files.size() > 0
                        ? MOST_FILES - files.size() : 0).forEach(each -> files.add(in + each));
                files.sort(Comparator.comparing((String each) -> !each.contains("/"))
                        .thenComparing(String.CASE_INSENSITIVE_ORDER));
            }
        });
    }
}
