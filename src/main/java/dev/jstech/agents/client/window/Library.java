/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.computers.api.client.Desktops;
import java.util.List;

/** The pictures the player saved, side by side, each with what is done with it over its foot while pointed at. */
final class Library {

    private final AgentSession session;
    private final PictureShelf pictures;
    /* The row of pictures the page begins with, turned with the wheel. */
    private int from;

    private static final int WIDE = 98;
    private static final int TALL = 55;
    private static final int GAP = 8;
    private static final int STEP = TALL + 29;
    private static final int BAR = 13;

    Library(final AgentSession session, final PictureShelf pictures) {
        this.session = session;
        this.pictures = pictures;
    }

    void scroll(final int by) {
        from = Math.max(0, from + by);
    }

    /** How many there are and where they are kept, for the head of the page. */
    String told() {
        return AgentTexts.say(AgentTexts.LIBRARY_HOLDS, Math.max(pictures.library().size(), pictures.held()));
    }

    void draw(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w, final int h) {
        final List<PictureShelf.Saved> all = pictures.library();
        if (all.isEmpty()) {
            Icon.IMAGE.draw(pen, x + w / 2 - 4, y + h / 2 - 18, c.dim(), c.iconFill());
            pen.centred(pen.cut(AgentTexts.say(AgentTexts.NO_LIBRARY), w), x + w / 2, y + h / 2 - 4, c.dim());
            return;
        }
        final int across = Math.max(1, (w + GAP) / (WIDE + GAP));
        final int rows = (all.size() + across - 1) / across;
        from = Math.clamp(from, 0, Math.max(0, rows - Math.max(1, h / STEP)));
        for (int i = from * across; i < all.size(); i++) {
            final int top = y + (i / across - from) * STEP;
            if (top + STEP > y + h) {
                return;
            }
            one(all.get(i), pen, c, x + 1 + i % across * (WIDE + GAP), top);
        }
        // The last read is on the page: the ones after it are wanted.
        pictures.more();
    }

    private void one(final PictureShelf.Saved saved, final Pen pen, final WindowLook.Colours c, final int x,
                     final int y) {
        final PictureShelf.Shown shown = saved.picture();
        final boolean on = pen.over(x - 1, y, WIDE + 2, TALL + 2);
        pen.box(x - 1, y, WIDE + 2, TALL + 2, c.code(), on ? c.accent() : c.fieldEdge());
        // The whole picture, as large as its frame takes it.
        final float scale = Math.min(WIDE / (float) shown.width(), TALL / (float) shown.height());
        final int w = Math.round(shown.width() * scale);
        final int h = Math.round(shown.height() * scale);
        shown.draw(pen.graphics(), x + (WIDE - w) / 2, y + 1 + (TALL - h) / 2, w, h);
        final Runnable open = () -> Desktops.openFile(session.link().host(), saved.path());
        pen.spot(x - 1, y, WIDE + 2, TALL + 2, open);
        final String file = Asking.name(saved.path());
        pen.words(pen.cut(file.substring(0, Math.max(1, file.lastIndexOf('.'))), WIDE), x, y + TALL + 5,
                on ? c.ink() : c.soft());
        pen.small(shown.width() + " x " + shown.height(), x, y + TALL + 15, c.dim());
        if (on) {
            final int foot = y + 1 + TALL - BAR;
            pen.fill(x, foot, WIDE, BAR, c.side());
            Icon.FRAME.draw(pen, x + 6, foot + 2, c.ink(), c.iconFill());
            pen.spot(x + 2, foot, 17, BAR, () -> pictures.hang(saved));
            pen.wordsTo(AgentTexts.say(AgentTexts.OPEN), x + WIDE - 5, foot + 3, c.ink());
        }
    }
}
