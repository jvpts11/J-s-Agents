/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.StartTexts;
import dev.jstech.agents.model.Brand;
import java.time.LocalTime;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * The page a window opens on, before anything was asked: the agent's picture, a greeting, the box to write in and three
 * things one may begin with, each of which only puts words in the box.
 */
final class Home {

    private final AgentWindow window;
    private final Brand brand;

    private static final int CARD = 34;
    private static final int CHIP = 20;
    private static final int GAP = 6;
    /** The least a card is wide, with its picture and a few words. */
    private static final int LEAST_CARD = 96;
    private static final int NOON = 12;
    private static final int DUSK = 18;

    Home(final AgentWindow window, final Brand brand) {
        this.window = window;
        this.brand = brand;
    }

    /** Draws it in that room, the box to write in drawn by {@code box} where it is told. */
    void draw(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w, final int h,
              final int boxHeight, final IBox box) {
        final int wide = Math.min(WindowLayout.HOME, w);
        final int left = x + (w - wide) / 2;
        final int middle = x + w / 2;
        final int side = Marks.side(brand, true);
        final int cards = wide / 3 - GAP >= LEAST_CARD ? brand == Brand.GFT ? CHIP : CARD : 0;
        // What there is no room for goes: the cards first, then the picture.
        final int words = 32;
        final int least = words + boxHeight;
        final boolean begins = cards > 0 && h >= least + cards + 12;
        final boolean pictured = h >= least + (begins ? cards + 12 : 0) + side + 8;
        final int tall = least + (begins ? cards + 12 : 0) + (pictured ? side + 8 : 0);
        int at = y + Math.max(0, (h - tall) / 2);
        if (pictured) {
            Marks.picture(pen.graphics(), brand, true, middle - side / 2, at);
            at += side + 8;
        }
        greet(pen, c, middle, at, w);
        at += words;
        box.draw(left, at, wide);
        if (begins) {
            cards(pen, c, left, at + boxHeight + 12, wide, cards);
        }
    }

    private void greet(final Pen pen, final WindowLook.Colours c, final int middle, final int y, final int w) {
        final int hour = LocalTime.now().getHour();
        final String hello = AgentTexts.say(hour < NOON ? AgentTexts.MORNING : hour < DUSK ? AgentTexts.AFTERNOON
                : AgentTexts.EVENING, Minecraft.getInstance().getUser().getName());
        final int scale = pen.width(hello) * 2 > w ? 1 : 2;
        final int left = middle - pen.width(hello) * scale / 2;
        if (brand == Brand.ORION) {
            pen.glowing(hello, left, y, c, scale, false);
        } else {
            pen.large(hello, left, y, c.ink(), scale);
        }
        pen.centred(pen.cut(AgentTexts.say(StartTexts.of(brand).under()), w), middle, y + 19, c.dim());
    }

    private void cards(final Pen pen, final WindowLook.Colours c, final int x, final int y, final int w,
                       final int h) {
        final int wide = (w - 2 * GAP) / 3;
        int at = x;
        final int[] tiles = {c.tile1(), c.tile2(), c.tile3()};
        final int[] inks = {c.picture1(), c.picture2(), c.picture3()};
        final List<StartTexts.Start> starts = StartTexts.of(brand).starts();
        for (int i = 0; i < starts.size(); i++) {
            final StartTexts.Start start = starts.get(i);
            final boolean on = pen.over(at, y, wide, h);
            pen.box(at, y, wide, h, on ? c.sel() : brand == Brand.GFT ? c.main() : c.field(), c.edge());
            pen.fill(at + 1, y + h - 2, wide - 2, 1, c.tint());
            final Icon icon = Icon.valueOf(start.picture());
            final String title = AgentTexts.say(start.title());
            if (brand == Brand.GFT) {
                icon.draw(pen, at + 7, y + (h - icon.height()) / 2, inks[i], tiles[i]);
                pen.words(pen.cut(title, wide - 26), at + 21, y + 6, c.soft());
            } else {
                pen.fill(at + 5, y + 6, 16, 16, tiles[i]);
                icon.draw(pen, at + 13 - icon.width() / 2, y + 14 - icon.height() / 2, inks[i], c.field());
                pen.words(pen.cut(title, wide - 28), at + 25, y + 7, c.ink());
                pen.small(pen.cutSmall(AgentTexts.say(start.detail()), wide - 28), at + 25, y + 19, c.dim());
            }
            pen.spot(at, y, wide, h, () -> window.starts(start));
            at += wide + GAP;
        }
    }

    /** Draws the box to write in, at that place. */
    @FunctionalInterface
    interface IBox {
        void draw(int x, int y, int w);
    }
}
