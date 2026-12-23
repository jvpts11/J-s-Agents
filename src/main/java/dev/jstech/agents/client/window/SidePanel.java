/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.ChatShelf;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.net.Standing;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.LocalPlayer;

/**
 * The left of an agent's window: its name, what a new conversation is begun with, Brent's projects, the conversations
 * kept, and at the foot who the player is and which machine serves them.
 */
final class SidePanel {

    private final AgentWindow window;
    private final AgentSession session;
    private final Brand brand;

    private static final int WIDE = WindowLayout.SIDE;
    private static final int ROW = 15;
    private static final int LIT = 14;
    private static final int LABEL = 10;
    private static final int WORDS = 25;
    private static final int FACE = 16;
    private static final long DAY = 86_400_000L;

    SidePanel(final AgentWindow window) {
        this.window = window;
        this.session = window.session();
        this.brand = session.brand();
    }

    void draw(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int height,
              final Page page) {
        pen.fade(x, y, WIDE, height, c.side(), c.sideLow());
        pen.fill(x + WIDE - 1, y, 1, height, c.edge());
        final int side = Marks.side(brand, false);
        Marks.picture(pen.graphics(), brand, false, x + 8, y + 14 - side / 2);
        if (brand == Brand.ORION) {
            pen.glowing(brand.shown(), x + 27, y + 10, c, 1.0F, true);
        } else {
            pen.bold(brand.shown(), x + 26, y + 10, c.ink());
        }
        int at = y + 27;
        at = brand == Brand.GFT ? sections(pen, c, x, at, page) : newChat(pen, c, x, at);
        if (brand != Brand.GFT) {
            at = atWork(pen, c, x, at - 4, page) + 5;
        }
        if (brand == Brand.BRENT) {
            at = projects(pen, c, x, at);
        }
        chats(pen, c, x, at, y + height - WindowLayout.FOOT - 2);
        foot(pen, c, x, y + height - WindowLayout.FOOT);
    }

    private int newChat(final Pen pen, final WindowLook.Colours c, final int x, final int y) {
        final int w = WIDE - 17;
        final boolean on = pen.over(x + 8, y, w, 16);
        pen.box(x + 8, y, w, 16, on ? c.sel() : c.field(), c.edge());
        if (brand == Brand.ORION) {
            pen.glow(x + 8, y + 15, w, 1, c);
            Icon.PLUS.draw(pen, x + 14, y + 4, c.accent(), c.accent());
        } else {
            pen.fill(x + 11, y + 3, 10, 10, c.accent());
            Icon.PLUS.draw(pen, x + 13, y + 5, c.onAccent(), c.onAccent());
        }
        pen.words(pen.cut(AgentTexts.say(AgentTexts.NEW_CHAT), w - 22), x + 26, y + 4, c.ink());
        pen.spot(x + 8, y, w, 16, () -> window.begin(null, Page.CHAT));
        return y + 24;
    }

    private int sections(final Pen pen, final WindowLook.Colours c, final int x, final int y, final Page page) {
        int at = row(pen, c, x, y, Icon.PEN, AgentTexts.say(AgentTexts.NEW_CHAT), false,
                () -> window.begin(null, Page.CHAT));
        at = row(pen, c, x, at, Icon.IMAGE, AgentTexts.say(AgentTexts.IMAGES), page == Page.IMAGES,
                () -> window.begin(null, Page.IMAGES));
        at = row(pen, c, x, at, Icon.GRID, AgentTexts.say(AgentTexts.LIBRARY), page == Page.LIBRARY,
                () -> window.show(Page.LIBRARY));
        return atWork(pen, c, x, at, page) + 6;
    }

    private int atWork(final Pen pen, final WindowLook.Colours c, final int x, final int y, final Page page) {
        return row(pen, c, x, y, Icon.CLOCK, AgentTexts.say(DutyTexts.AT_WORK), page == Page.DUTIES,
                () -> window.show(Page.DUTIES));
    }

    private int projects(final Pen pen, final WindowLook.Colours c, final int x, final int y) {
        pen.small(AgentTexts.say(AgentTexts.PROJECTS), x + 9, y, c.dim());
        if (session.shelf().takesProjects()) {
            final int plus = x + WIDE - 17;
            final boolean on = pen.over(plus - 4, y - 4, 15, 14);
            pen.words("+", plus, y - 1, on ? c.accent() : c.dim());
            pen.spot(plus - 4, y - 4, 15, 14, () -> window.write(null));
        }
        int at = y + LABEL;
        for (final ChatShelf.Project project : session.shelf().projects()) {
            at = row(pen, c, x, at, Icon.FOLDER, project.name(),
                    session.project().filter(project::equals).isPresent(), () -> window.begin(project, Page.CHAT));
        }
        return at + 6;
    }

    /* The chats kept, GFT's told by how long ago they were. */
    private void chats(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int end) {
        final List<ChatShelf.Chat> all = session.shelf().chats();
        if (all.isEmpty()) {
            return;
        }
        final long day = System.currentTimeMillis() - DAY;
        int at = y;
        boolean earlier = false;
        if (brand != Brand.GFT) {
            pen.small(AgentTexts.say(AgentTexts.RECENT), x + 9, at, c.dim());
            at += LABEL;
        }
        for (final ChatShelf.Chat chat : all) {
            if (brand == Brand.GFT && (at == y || !earlier && chat.when() < day)) {
                earlier = chat.when() < day;
                pen.small(AgentTexts.say(earlier ? AgentTexts.EARLIER : AgentTexts.TODAY), x + 10, at, c.dim());
                at += LABEL;
            }
            if (at + LIT > end) {
                return;
            }
            final int here = at;
            at = row(pen, c, x, at, Icon.CHAT, chat.title(), chat.id().equals(session.chat()),
                    () -> window.open(chat));
            if (pen.over(x + 5, here, WIDE - 11, LIT)) {
                final int cross = x + WIDE - 15;
                pen.fill(cross - 3, here + 1, 11, LIT - 2, c.sel());
                Icon.CROSS.draw(pen, cross, here + 5, c.dim(), c.dim());
                pen.spot(cross - 4, here, 13, LIT, () -> window.delete(chat));
            }
        }
    }

    private int row(final Pen pen, final WindowLook.Colours c, final int x, final int y, final Icon icon,
                    final String words, final boolean picked, final Runnable then) {
        final int w = WIDE - 11;
        final boolean on = pen.over(x + 5, y, w, LIT);
        if (picked || on) {
            pen.fill(x + 5, y, w, LIT, c.sel());
        }
        if (picked) {
            pen.fade(x + 5, y, 2, LIT, c.glow1(), c.glow3());
        }
        icon.draw(pen, x + 11, y + (LIT - icon.height()) / 2, picked ? c.accent() : c.icon(), c.iconFill());
        pen.words(pen.cut(words, w - WORDS + 3), x + WORDS, y + 3, picked || on ? c.ink() : c.soft());
        pen.spot(x + 5, y, w, LIT, then);
        return y + ROW;
    }

    private void foot(final Pen pen, final WindowLook.Colours c, final int x, final int y) {
        final AgentModel model = session.model();
        final Optional<Standing.Served> served = session.link().serving(model);
        final boolean on = pen.over(x, y, WIDE - 1, WindowLayout.FOOT);
        if (on) {
            pen.fill(x, y, WIDE - 1, WindowLayout.FOOT, c.sel());
        }
        pen.fill(x + 8, y, WIDE - 17, 1, c.edge());
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            PlayerFaceRenderer.draw(pen.graphics(), player.getSkin(), x + 9, y + 8, FACE);
        }
        final String name = Minecraft.getInstance().getUser().getName();
        if (pen.boldWidth(name) <= WIDE - 38) {
            pen.bold(name, x + 30, y + 8, c.ink());
        } else {
            pen.words(pen.cut(name, WIDE - 38), x + 30, y + 8, c.ink());
        }
        pen.fill(x + 30, y + 20, 4, 4, served.isPresent() ? c.online() : c.troubleInk());
        final String words = on ? AgentTexts.say(AgentTexts.PROVIDERS)
                : served.map(each -> AgentTexts.say(AgentTexts.SERVED_ON, model.brief(), each.host()))
                .orElseGet(() -> AgentTexts.say(AgentTexts.NOT_SERVED));
        pen.small(pen.cutSmall(words, WIDE - 45), x + 37, y + 19, c.dim());
        pen.spot(x, y, WIDE - 1, WindowLayout.FOOT, window::providers);
    }
}
