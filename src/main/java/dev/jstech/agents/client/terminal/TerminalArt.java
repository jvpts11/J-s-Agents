/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.JsAgents;
import dev.jstech.core.gui.TextScreen;
import dev.jstech.core.palette.Palette;
import dev.jstech.core.palette.PaletteHolder;
import dev.jstech.core.palette.Palettes;
import java.util.List;
import net.minecraft.util.FastColor;

/**
 * The pictures the terminal programs open with, drawn in characters: a character of the screen holds two dots, one over
 * the other. Brent Code has Blot, a drop of ink that writes with its own feather; Orion-CLI its star and its name.
 */
@PaletteHolder
final class TerminalArt {

    private static final Palette<Inks> BLOT = Palettes.declare(JsAgents.MODID, "terminal/blot",
            new Inks(0xFFE8A065, 0xFFC97A45, 0xFFFFFFFF, 0xFF1C1626, 0xFFFFF3DC, 0xFFFFD0A0, 0xFFA85A34, 0xFF26306A));

    private static final List<String> DROP = List.of(
            ".................vv",
            "...............vvVv",
            "..............vVVV.",
            ".....ooooo...vVwVV.",
            "...ooooooooovVwVV..",
            "..ooooooooooVwVV...",
            "..ooEeooEeoowV.....",
            "..ooEEooEEowo......",
            ".ooOooooooOooo.....",
            ".ooooooEEooooo.....",
            "..OooooooooOO......",
            "...OO.OOO.OO.......");
    private static final List<String> STAR = List.of(
            ".......#.......",
            ".......#.......",
            "......###......",
            "......###......",
            ".....#####.....",
            "...#########...",
            "###############",
            "...#########...",
            ".....#####.....",
            "......###......",
            "......###......",
            ".......#.......",
            ".......#.......");
    private static final List<String> NAME = List.of(
            ".####.  #####.  ####  .####.  ##...##",
            "##..##  ##..##  .##.  ##..##  ###..##",
            "##..##  ##..##  .##.  ##..##  ####.##",
            "##..##  #####.  .##.  ##..##  ##.####",
            "##..##  ##.##.  .##.  ##..##  ##..###",
            ".####.  ##..##  ####  .####.  ##...##");
    private static final List<String> SPARK = List.of("..#..", "..#..", "#####", "..#..", "..#..");
    static final int DROP_WIDE = DROP.getFirst().length();
    static final int DROP_TALL = rows(DROP.size());
    static final int STAR_WIDE = STAR.getFirst().length();
    static final int STAR_TALL = rows(STAR.size());
    /** The name with the shadow it throws, a dot to the right and a dot down. */
    static final int NAME_WIDE = NAME.getFirst().length() + 1;
    static final int NAME_TALL = rows(NAME.size() + 1);
    static final int SPARK_WIDE = SPARK.getFirst().length();
    static final int SPARK_TALL = rows(SPARK.size());
    private static final String OVER = "\u2580";
    private static final String UNDER = "\u2584";

    /**
     * @param body    the drop
     * @param shade   its foot and its cheeks
     * @param shine   the light in its eyes
     * @param eye     its eyes and its mouth
     * @param edge    the feather's lit edge
     * @param feather the feather
     * @param quill   its quill
     * @param shadow  the shadow of Orion's name
     */
    record Inks(int body, int shade, int shine, int eye, int edge, int feather, int quill, int shadow) {
    }

    /** The colour of the dot there, or nought for none. */
    @FunctionalInterface
    private interface IDots {
        int at(int x, int y);
    }

    private TerminalArt() {
    }

    static void drop(final TextScreen screen, final int x, final int y) {
        final Inks inks = BLOT.get();
        dots(screen, x, y, DROP_WIDE, DROP.size(), (dx, dy) -> switch (DROP.get(dy).charAt(dx)) {
            case 'o' -> inks.body();
            case 'O' -> inks.shade();
            case 'e' -> inks.shine();
            case 'E' -> inks.eye();
            case 'v' -> inks.edge();
            case 'V' -> inks.feather();
            case 'w' -> inks.quill();
            default -> 0;
        });
    }

    static void star(final TextScreen screen, final int x, final int y, final TerminalLook.Inks inks) {
        dots(screen, x, y, STAR_WIDE, STAR.size(), (dx, dy) -> {
            if (STAR.get(dy).charAt(dx) != '#') {
                return 0;
            }
            // Lit from the upper left, as something with four faces is.
            final int ink = TerminalLook.glow(inks, ((dx + dy) / (2.0 * STAR_WIDE - 2) - 0.2) / 0.6);
            return dx + dy < STAR_WIDE - 2 ? FastColor.ARGB32.lerp(0.35F, ink, inks.words()) : ink;
        });
    }

    static void name(final TextScreen screen, final int x, final int y, final TerminalLook.Inks inks) {
        dots(screen, x, y, NAME_WIDE, NAME.size() + 1, (dx, dy) -> {
            if (lit(NAME, dx, dy)) {
                final int ink = TerminalLook.glow(inks, dx / (double) NAME_WIDE);
                return FastColor.ARGB32.lerp(0.28F * (1.0F - dy / 5.0F), ink, inks.words());
            }
            return lit(NAME, dx - 1, dy - 1) ? BLOT.get().shadow() : 0;
        });
    }

    /** The small star beside what Orion says. */
    static void spark(final TextScreen screen, final int x, final int y, final TerminalLook.Inks inks) {
        dots(screen, x, y, SPARK_WIDE, SPARK.size(), (dx, dy) -> lit(SPARK, dx, dy)
                ? TerminalLook.glow(inks, (dx + dy) / 8.0) : 0);
    }

    private static boolean lit(final List<String> rows, final int x, final int y) {
        return y >= 0 && y < rows.size() && x >= 0 && x < rows.get(y).length() && rows.get(y).charAt(x) == '#';
    }

    private static int rows(final int dots) {
        return (dots + 1) / 2;
    }

    private static void dots(final TextScreen screen, final int x, final int y, final int wide, final int tall,
                             final IDots dots) {
        for (int row = 0; row < rows(tall); row++) {
            for (int column = 0; column < wide; column++) {
                final int over = dots.at(column, row * 2);
                final int under = row * 2 + 1 < tall ? dots.at(column, row * 2 + 1) : 0;
                if (over != 0 && under != 0) {
                    screen.put(x + column, y + row, OVER, over, under);
                } else if (over != 0 || under != 0) {
                    screen.put(x + column, y + row, over != 0 ? OVER : UNDER, over != 0 ? over : under);
                }
            }
        }
    }
}
