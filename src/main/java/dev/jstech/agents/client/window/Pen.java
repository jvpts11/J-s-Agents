/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import com.mojang.math.Axis;
import dev.jstech.agents.text.Plain;
import dev.jstech.agents.text.Wrap;
import dev.jstech.core.client.gui.component.Draw;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Writes and draws on a window, and remembers what was drawn where a click would mean something. */
final class Pen {

    private final List<Spot> spots = new ArrayList<>();
    private final List<Written> written = new ArrayList<>();
    private GuiGraphics graphics;
    private Font font;
    private int mouseX;
    private int mouseY;
    /* What is drawn is seen only in here, top and bottom: a click outside it means nothing of what is. */
    private int top = Integer.MIN_VALUE;
    private int bottom = Integer.MAX_VALUE;

    /** The height of a line of words. */
    static final int LINE = 10;
    /** The height of a line of small words. */
    static final int SMALL_LINE = 8;
    /** How tall a button is. */
    static final int BUTTON = 14;
    private static final float SMALL = 0.75F;
    /* How much of a button is seen that takes no clicks yet. */
    private static final float WAITING = 0.45F;
    private static final int BEAT = 280;
    private static final String DOTS = "..";

    private record Spot(int x, int y, int w, int h, Runnable then) {
    }

    /* Words of this frame, and the middle of where they are. */
    private record Written(String text, int x, int y) {
    }

    /** Begins a frame. */
    void begin(final GuiGraphics on, final Font with, final int atX, final int atY) {
        graphics = on;
        font = with;
        mouseX = atX;
        mouseY = atY;
        spots.clear();
        written.clear();
        top = Integer.MIN_VALUE;
        bottom = Integer.MAX_VALUE;
    }

    /** Does what stands under a click, the last drawn first; whether anything did. */
    boolean click(final double x, final double y) {
        for (final Spot spot : List.copyOf(spots).reversed()) {
            if (x >= spot.x && x < spot.x + spot.w && y >= spot.y && y < spot.y + spot.h) {
                spot.then.run();
                return true;
            }
        }
        return false;
    }

    /** Has a click there do that; only what of it is seen counts. */
    void spot(final int x, final int y, final int w, final int h, final Runnable then) {
        final int from = Math.max(y, top);
        final int to = Math.min(y + h, bottom);
        if (to > from) {
            spots.add(new Spot(x, from, w, to - from, then));
        }
    }

    /** Whether the pointer is there. */
    boolean over(final int x, final int y, final int w, final int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= Math.max(y, top) && mouseY < Math.min(y + h, bottom);
    }

    /** Where that is written in this frame, by itself or else among other words, or empty when it is not seen. */
    Optional<int[]> find(final String text) {
        return written.stream().filter(each -> each.text.equals(text)).findFirst()
                .or(() -> written.stream().filter(each -> each.text.contains(text)).findFirst())
                .map(each -> new int[] {each.x, each.y});
    }

    void words(final String text, final int x, final int y, final int ink) {
        see(text, x, y, width(text));
        graphics.drawString(font, Plain.visible(text), x, y, ink, false);
    }

    /** Words that end there. */
    void wordsTo(final String text, final int right, final int y, final int ink) {
        words(text, right - width(text), y, ink);
    }

    void centred(final String text, final int middle, final int y, final int ink) {
        words(text, middle - width(text) / 2, y, ink);
    }

    /** Words larger than the others. */
    void large(final String text, final int x, final int y, final int ink, final float scale) {
        scaled(Component.literal(Plain.visible(text)), x, y, ink, scale);
        see(text, x, y, (int) (width(text) * scale));
    }

    /** Words at three quarters of the others' size. */
    void small(final String text, final int x, final int y, final int ink) {
        scaled(Component.literal(Plain.visible(text)), x, y, ink, SMALL);
        see(text, x, y, smallWidth(text));
    }

    /** Small words that end there. */
    void smallTo(final String text, final int right, final int y, final int ink) {
        small(text, right - smallWidth(text), y, ink);
    }

    int smallWidth(final String text) {
        return (int) Math.ceil(width(text) * SMALL);
    }

    void bold(final String text, final int x, final int y, final int ink) {
        graphics.drawString(font, strong(text), x, y, ink, false);
        see(text, x, y, boldWidth(text));
    }

    int boldWidth(final String text) {
        return font.width(strong(text));
    }

    /** As much of it as fits in that width in bold words. */
    String cutBold(final String text, final int width) {
        String some = text;
        while (!some.isEmpty() && boldWidth(some.equals(text) ? some : some.stripTrailing() + DOTS) > width) {
            some = some.substring(0, some.length() - 1);
        }
        return some.equals(text) ? text : some.stripTrailing() + DOTS;
    }

    /** Words whose letters go from one end of the agent's fade to the other. */
    void glowing(final String text, final int x, final int y, final WindowLook.Colours c, final float scale,
                 final boolean strong) {
        final MutableComponent out = Component.empty();
        final int last = Math.max(1, text.length() - 1);
        for (int i = 0; i < text.length(); i++) {
            final int ink = glowAt(c, i / (float) last);
            out.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(style ->
                    style.withColor(ink & 0xFFFFFF).withBold(strong)));
        }
        scaled(out, x, y, 0xFF << 24 | 0xFFFFFF, scale);
        see(text, x, y, (int) (width(text) * scale));
    }

    /* As it is drawn: nothing on a window hides, so what a letter would do to the others is written out. */
    int width(final String text) {
        return font.width(Plain.visible(text));
    }

    /** As much of it as fits in that width in small words. */
    String cutSmall(final String text, final int width) {
        return cut(text, (int) (width / SMALL));
    }

    /** As much of it as fits in that width, two dots after what does not. */
    String cut(final String text, final int width) {
        if (width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(Plain.visible(text), Math.max(0, width - width(DOTS))).stripTrailing() + DOTS;
    }

    /** As much of a path's end as fits: the file's own name is what tells it from the others. */
    String cutStart(final String text, final int width) {
        return width(text) <= width ? text
                : DOTS + font.plainSubstrByWidth(Plain.visible(text), Math.max(0, width - width(DOTS)), true);
    }

    List<String> wrap(final String text, final int width) {
        return Wrap.lines(Plain.visible(text), width, font::width);
    }

    /** The first lines of it in small words, no more than {@code most}, two dots after what does not fit them. */
    List<String> wrapSmall(final String text, final int width, final int most) {
        final List<String> all = Wrap.lines(Plain.visible(text), (int) (width / SMALL), font::width);
        if (all.size() <= most) {
            return all;
        }
        final List<String> out = new ArrayList<>(all.subList(0, most));
        out.set(most - 1, cut(out.getLast() + DOTS, (int) (width / SMALL)));
        return out;
    }

    void fill(final int x, final int y, final int w, final int h, final int ink) {
        graphics.fill(x, y, x + w, y + h, ink);
    }

    /** A ground that goes from one colour at its top to another at its foot. */
    void fade(final int x, final int y, final int w, final int h, final int from, final int to) {
        if (from == to) {
            fill(x, y, w, h, from);
        } else {
            graphics.fillGradient(x, y, x + w, y + h, from, to);
        }
    }

    /** The agent's own fade, from the left to the right. */
    void glow(final int x, final int y, final int w, final int h, final WindowLook.Colours c) {
        final int third = w / 3;
        across(x, y, third, h, c.glow1(), c.glow2());
        across(x + third, y, third, h, c.glow2(), c.glow3());
        across(x + 2 * third, y, w - 2 * third, h, c.glow3(), c.glow4());
    }

    /** The first half of that fade, on which light words read. */
    void glowDeep(final int x, final int y, final int w, final int h, final WindowLook.Colours c) {
        across(x, y, w / 2, h, c.glow1(), c.glow2());
        across(x + w / 2, y, w - w / 2, h, c.glow2(), c.glow3());
    }

    /** A soft shadow round and under something that stands over the ground. */
    void shadow(final int x, final int y, final int w, final int h, final WindowLook.Colours c) {
        for (int out = 3; out > 0; out--) {
            fill(x - out, y - out + 2, w + 2 * out, h + 2 * out, c.shade());
        }
    }

    /** A ground with a line round it. */
    void box(final int x, final int y, final int w, final int h, final int ground, final int edge) {
        fill(x, y, w, h, edge);
        fill(x + 1, y + 1, w - 2, h - 2, ground);
    }

    /** A button as wide as its words want; how wide it came out. */
    int button(final String words, final int x, final int y, final WindowLook.Colours c, final boolean main,
               final Runnable then) {
        final int w = width(words) + 12;
        pressed(x, y, w, c, main, then);
        words(words, x + 6, y + 3, main ? c.onAccent() : c.ink());
        return w;
    }

    /** A button that answers a question; how wide it came out. Until it is {@code ready} it is dim and takes nothing. */
    int answer(final String words, final int x, final int y, final WindowLook.Colours c, final boolean main,
               final boolean ready, final Runnable then) {
        if (ready) {
            return button(words, x, y, c, main, then);
        }
        final int w = width(words) + 12;
        box(x, y, w, BUTTON, c.field(), c.fieldEdge());
        words(words, x + 6, y + 3, FastColor.ARGB32.lerp(WAITING, c.field(), c.ink()));
        return w;
    }

    /** A button of that width, with a picture before its words. */
    void button(final Icon icon, final String words, final int x, final int y, final int w,
                final WindowLook.Colours c, final boolean main, final Runnable then) {
        pressed(x, y, w, c, main, then);
        icon.draw(this, x + 6, y + (BUTTON - icon.height()) / 2, main ? c.onAccent() : c.ink(),
                main ? c.accentLow() : c.iconFill());
        words(cut(words, w - 23), x + 19, y + 3, main ? c.onAccent() : c.ink());
    }

    /** Three squares that light up one after the other while something goes on. */
    void beat(final int x, final int y, final WindowLook.Colours c) {
        final long now = Util.getMillis() / BEAT % 4;
        for (int i = 0; i < 3; i++) {
            fill(x + i * 5, y, 3, 3, i == now ? glowAt(c, i / 2.0F) : c.edge());
        }
    }

    /** Draws only what of {@code what} is between those heights. */
    void between(final int x, final int from, final int w, final int to, final Runnable what) {
        top = from;
        bottom = to;
        // Where the desktop is drawn on the glass, and at what size, is in the pose; what is cut has to be cut there.
        Draw.pushScissor(graphics, x, from, x + w, to);
        what.run();
        Draw.popScissor(graphics);
        top = Integer.MIN_VALUE;
        bottom = Integer.MAX_VALUE;
    }

    /** Draws {@code what} over everything drawn so far, which takes no clicks where it stands. */
    void above(final Runnable what) {
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 50.0F);
        what.run();
        graphics.pose().popPose();
    }

    GuiGraphics graphics() {
        return graphics;
    }

    private void pressed(final int x, final int y, final int w, final WindowLook.Colours c, final boolean main,
                         final Runnable then) {
        final boolean on = over(x, y, w, BUTTON);
        if (main) {
            fill(x, y, w, BUTTON, on ? c.accentLow() : c.accent());
            fill(x, y + BUTTON - 1, w, 1, c.accentLow());
        } else {
            box(x, y, w, BUTTON, on ? c.sel() : c.field(), c.fieldEdge());
        }
        spot(x, y, w, BUTTON, then);
    }

    private void scaled(final Component text, final int x, final int y, final int ink, final float scale) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, ink, false);
        graphics.pose().popPose();
    }

    /* The game only fades downwards, so a fade to the right is that, lying on its side. */
    void across(final int x, final int y, final int w, final int h, final int from, final int to) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + h, 0.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(-90.0F));
        graphics.fillGradient(0, 0, h, w, from, to);
        graphics.pose().popPose();
    }

    /* Words cut off at their middle are not there to be found: a click at that middle meets what cuts them off. */
    private void see(final String text, final int x, final int y, final int width) {
        final int middle = y + LINE / 2;
        if (middle >= top && middle < bottom) {
            written.add(new Written(text, x + width / 2, middle));
        }
    }

    private static Component strong(final String text) {
        return Component.literal(Plain.visible(text)).withStyle(ChatFormatting.BOLD);
    }

    /* The colour of the agent's fade that far along it. */
    private static int glowAt(final WindowLook.Colours c, final float along) {
        final int[] stops = {c.glow1(), c.glow2(), c.glow3(), c.glow4()};
        final float at = Mth.clamp(along, 0.0F, 1.0F) * (stops.length - 1);
        final int from = Math.min((int) at, stops.length - 2);
        return FastColor.ARGB32.lerp(at - from, stops[from], stops[from + 1]);
    }
}
