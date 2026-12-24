/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.link.ComputerLink;
import dev.jstech.agents.net.DoWork;
import java.util.List;
import java.util.function.Consumer;

/** Picks a file of the computer, to go with what the player writes. */
final class FilePicker {

    private final ComputerLink link;
    private final Consumer<String> then;
    private String folder = "";
    private List<String> names = List.of();
    private boolean open;
    private int from;
    /* What the computer said of the last thing picked, and whether the folder is still being looked in. */
    private String said = "";
    private boolean looking;

    private static final int ROW = 14;

    FilePicker(final ComputerLink link, final Consumer<String> then) {
        this.link = link;
        this.then = then;
    }

    boolean isOpen() {
        return open;
    }

    /** Opens it at that folder. */
    void open(final String at) {
        open = true;
        go(at);
    }

    void close() {
        open = false;
    }

    void scroll(final int by) {
        from = Math.clamp((long) from + by, 0, Math.max(0, names.size() - 1));
    }

    void draw(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w, final int h) {
        pen.shadow(x, y, w, h, c);
        pen.box(x, y, w, h, c.field(), c.accent());
        pen.fill(x + 1, y + 1, w - 2, 16, c.tint());
        // A click in it that hits nothing of it means nothing to what is under it either.
        pen.spot(x, y, w, h, () -> { });
        pen.bold(pen.cutBold(AgentTexts.say(AgentTexts.PICK_FILE), w - 30), x + 8, y + 5, c.ink());
        Icon.CROSS.draw(pen, x + w - 12, y + 6, c.dim(), c.dim());
        pen.spot(x + w - 17, y + 1, 16, 15, this::close);
        pen.small(pen.cutStart(folder, w - 16), x + 8, y + 21, c.dim());
        pen.fill(x + 1, y + 30, w - 2, 1, c.edge());
        int at = y + 33;
        if (folder.lastIndexOf('/') >= 0 && !folder.equals("/") && !folder.endsWith(":/")) {
            at = row(pen, c, x, at, w, Icon.FOLDER, AgentTexts.say(AgentTexts.UP), this::up);
        }
        if (!said.isEmpty()) {
            pen.words(pen.cut(said, w - 22), x + 11, at + 3, c.troubleInk());
            at += ROW;
        } else if (names.isEmpty()) {
            pen.words(AgentTexts.say(looking ? AgentTexts.READING_FOLDER : AgentTexts.EMPTY_FOLDER), x + 11, at + 3,
                    c.dim());
        }
        for (int i = from; i < names.size() && at + ROW < y + h; i++) {
            final String name = names.get(i);
            at = row(pen, c, x, at, w, name.endsWith("/") ? Icon.FOLDER : Icon.FILE, name, () -> pick(name));
        }
    }

    private int row(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w,
                    final Icon icon, final String name, final Runnable does) {
        if (pen.over(x + 3, y, w - 6, ROW)) {
            pen.fill(x + 3, y, w - 6, ROW, c.sel());
        }
        icon.draw(pen, x + 9, y + (ROW - icon.height()) / 2, c.accentLow(), c.iconFill());
        pen.words(pen.cut(name, w - 32), x + 23, y + 3, c.ink());
        pen.spot(x + 3, y, w - 6, ROW, does);
        return y + ROW;
    }

    private void pick(final String name) {
        final String base = folder.endsWith("/") ? folder : folder + "/";
        if (name.endsWith("/")) {
            go(base + name.substring(0, name.length() - 1));
        } else {
            said = "";
            then.accept(base + name);
        }
    }

    /** Says why what was picked cannot be handed over; it stays open for another to be. */
    void says(final String why) {
        said = why;
    }

    private void up() {
        final int slash = folder.lastIndexOf('/');
        final String above = slash <= 0 ? "/" : folder.substring(0, slash);
        // The root of a drive keeps its slash: without it the path names whatever folder the drive stands in.
        go(above.endsWith(":") ? above + "/" : above);
    }

    private void go(final String to) {
        folder = to;
        names = List.of();
        from = 0;
        said = "";
        looking = true;
        link.work(DoWork.Kind.LIST, to, "", null, done -> {
            if (!folder.equals(to)) {
                return;
            }
            looking = false;
            if (done.ok()) {
                names = done.text().lines().toList();
            } else {
                said = done.text();
            }
        });
    }
}
