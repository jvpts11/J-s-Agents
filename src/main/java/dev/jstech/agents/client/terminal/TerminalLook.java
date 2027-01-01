/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.model.Brand;
import dev.jstech.core.gui.TextScreen;
import dev.jstech.core.palette.Palette;
import dev.jstech.core.palette.PaletteHolder;
import dev.jstech.core.palette.Palettes;
import java.util.Map;
import net.minecraft.util.FastColor;

/** The inks of the agents' terminal programs, and the few things drawn with them on a screen of characters. */
@PaletteHolder
final class TerminalLook {

    /** How many columns are left empty at each side, as a terminal leaves a little room round its words. */
    static final int MARGIN = 1;
    private static final String FULL = "\u2588";
    private static final String EMPTY = "\u2591";
    private static final int STOPS = 4;
    private static final double NEARLY_FULL = 0.85;

    /**
     * @param ground        what everything stands on
     * @param words         the words
     * @param dim           words that matter less
     * @param accent        the agent's own
     * @param good          what went well
     * @param bad           what did not
     * @param going         what goes on now
     * @param edge          the frames that matter less
     * @param row           the ground of what the player said
     * @param pick          the ground of the answer the menu is at
     * @param hint          what a line says while nothing is written on it
     * @param off           the part of a meter that is not full
     * @param bar           the ground of the line at the foot
     * @param added         a line added
     * @param addedOn       the ground it stands on
     * @param addedGutter   the ground of its number
     * @param removed       a line taken away
     * @param removedOn     the ground it stands on
     * @param removedGutter the ground of its number
     * @param number        the number of a line
     * @param markup        a word of a program's own, and a page's markup
     * @param script        what a program says, and a page's program
     * @param plan          the agent while it only plans
     * @param planRow       the ground of the answer picked then
     * @param glow1         where its fade begins
     * @param glow2         its second colour
     * @param glow3         its third
     * @param glow4         where it ends
     */
    record Inks(int ground, int words, int dim, int accent, int good, int bad, int going, int edge, int row, int pick,
                int hint, int off, int bar, int added, int addedOn, int addedGutter, int removed, int removedOn,
                int removedGutter, int number, int markup, int script, int plan, int planRow, int glow1, int glow2,
                int glow3, int glow4) {
    }

    private static final Palette<Inks> BRENT = Palettes.declare(JsAgents.MODID, "terminal/brent_code",
            new Inks(0xFF16131F, 0xFFE4E0EA, 0xFF8D879C, 0xFFE8A065, 0xFF8AE28A, 0xFFFF7B72, 0xFFFFD479, 0xFF6B4A3A,
                    0xFF262033, 0xFF3A2A2C, 0xFF7A7389, 0xFF453D55, 0xFF1C1828, 0xFFD9F2DE, 0xFF15301F, 0xFF1D4229,
                    0xFFFBD5D2, 0xFF3A1A20, 0xFF4D2229, 0xFF7FBE90, 0xFFFFB8A0, 0xFFC9A6FF, 0xFF8FB8FF, 0xFF1C2740,
                    0xFFFFD479, 0xFFE8A065, 0xFFFF9D8A, 0xFFFF8A6B));
    private static final Palette<Inks> TOME = Palettes.declare(JsAgents.MODID, "terminal/tome",
            new Inks(0xFF0C0C0C, 0xFFF2F2F2, 0xFF8A8A8A, 0xFFCCCCCC, 0xFF5FE07A, 0xFFFF8A80, 0xFFF0B23A, 0xFF3A3A3A,
                    0xFF1A1A1A, 0xFF2A2A2A, 0xFF7A7A7A, 0xFF3A3A3A, 0xFF2E2E2E, 0xFFD7F5DF, 0xFF10261A, 0xFF173A26,
                    0xFFFBD5D2, 0xFF341518, 0xFF471D21, 0xFF6FAE84, 0xFF8FC7FF, 0xFFFFD08A, 0xFFCCCCCC, 0xFF2A2A2A,
                    0xFFF2F2F2, 0xFFF2F2F2, 0xFFF2F2F2, 0xFFF2F2F2));
    private static final Palette<Inks> ORION = Palettes.declare(JsAgents.MODID, "terminal/orion_cli",
            new Inks(0xFF0C1020, 0xFFE3E8F7, 0xFF8490B0, 0xFF5AA2FF, 0xFF7FE0A8, 0xFFFF9DB0, 0xFFFFD479, 0xFF2A3560,
                    0xFF16204A, 0xFF1B2756, 0xFF6F7BA3, 0xFF2C3768, 0xFF111733, 0xFFD5F2E6, 0xFF12302A, 0xFF1A4338,
                    0xFFFFD3DE, 0xFF3A1830, 0xFF4D2140, 0xFF7FBEAA, 0xFF8AB4F8, 0xFFC99BFB, 0xFF8B7BFF, 0xFF1B2756,
                    0xFF5AA2FF, 0xFF8B7BFF, 0xFFCF72EA, 0xFFFF86BD));
    private static final Map<Brand, Palette<Inks>> ALL = Map.of(Brand.BRENT, BRENT, Brand.GFT, TOME, Brand.ORION,
            ORION);

    /**
     * What tells one way of working from the next: the colour of its name, and of the rules the player writes between.
     *
     * @param edits     while it changes files without asking
     * @param editsRule its rules
     * @param auto      while it goes on by itself
     * @param autoRule  its rules
     * @param goal      while it works at a goal, and whatever its memory is told of in
     * @param goalRule  its rules, and the frames of both
     * @param pressing  how far the pressing of a conversation is
     * @param pressed   the rest of that line
     */
    record Modes(int edits, int editsRule, int auto, int autoRule, int goal, int goalRule, int pressing,
                 int pressed) {
    }

    private static final Palette<Modes> MODES = Palettes.declare(JsAgents.MODID, "terminal/modes",
            new Modes(0xFF8AE28A, 0xFF3F6A48, 0xFFFFB84A, 0xFF8A5A24, 0xFFC79AFF, 0xFF6A4F86, 0xFFA884E8, 0xFF3A3350));

    private TerminalLook() {
    }

    static Modes modes() {
        return MODES.get();
    }

    static Inks of(final Brand brand) {
        return ALL.get(brand).get();
    }

    /** The colour of the agent's fade that far along it, from 0 to 1. */
    static int glow(final Inks inks, final double along) {
        final int[] stops = {inks.glow1(), inks.glow2(), inks.glow3(), inks.glow4()};
        final double at = Math.clamp(along, 0.0, 1.0) * (STOPS - 1);
        final int from = Math.min((int) at, STOPS - 2);
        return FastColor.ARGB32.lerp((float) (at - from), stops[from], stops[from + 1]);
    }

    /** The same fade going round and round, its end run into its beginning. */
    static int round(final Inks inks, final double along) {
        final double at = (along - Math.floor(along)) * STOPS;
        final int[] stops = {inks.glow1(), inks.glow2(), inks.glow3(), inks.glow4(), inks.glow1()};
        final int from = Math.min((int) at, STOPS - 1);
        return FastColor.ARGB32.lerp((float) (at - from), stops[from], stops[from + 1]);
    }

    /** A meter that many characters long, so much of it full. */
    static void meter(final TextScreen screen, final int x, final int y, final int wide, final double full,
                      final Inks inks, final boolean glowing) {
        final int lit = full <= 0.0 ? 0 : Math.clamp(Math.round(full * wide), 1, wide);
        for (int i = 0; i < wide; i++) {
            screen.put(x + i, y, i < lit ? FULL : EMPTY, i >= lit ? inks.off() : glowing
                    ? glow(inks, i / (double) (wide - 1)) : full >= NEARLY_FULL ? inks.bad() : inks.accent());
        }
    }
}
