/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.client.Wear;
import dev.jstech.core.gui.TextScreen;
import dev.jstech.core.palette.Palette;
import dev.jstech.core.palette.PaletteHolder;
import dev.jstech.core.palette.Palettes;
import java.util.List;
import java.util.Map;
import net.minecraft.util.FastColor;

/**
 * The pictures of the terminal programs, drawn in characters: a character of the screen holds two dots, one over the
 * other. Brent Code has Blot, a drop of ink that writes with its own feather, and is the worse for wear once its
 * conversation was pressed; Orion-CLI its star and its name.
 */
@PaletteHolder
final class TerminalArt {

    private static final Palette<Inks> BLOT = Palettes.declare(JsAgents.MODID, "terminal/blot",
            new Inks(0xFFE8A065, 0xFFC97A45, 0xFFFFFFFF, 0xFF1C1626, 0xFFFFF3DC, 0xFFFFD0A0, 0xFFA85A34, 0xFF26306A,
                    0xFFFF7A92, 0xFFFFD479));

    private static final List<String> BODY = List.of("...............", "...............", "...............",
            ".....ooooo.....", "...ooooooooo...", "..ooooooooooo..", "..ooEeooEeooo..", "..ooEEooEEooo..",
            ".ooOooooooOooo.", ".ooooooEEooooo.", "..OooooooooOO..", "...OO.OOO.OO...");
    private static final String NOTHING = "...............";
    /* What is other than usual about each of its faces, by the row. */
    private static final Map<Face, Map<Integer, String>> FACES = Map.of(
            Face.FRESH, Map.of(),
            Face.SLEEPY, Map.of(6, "..ooOOooOOooo..", 7, "..ooEeooEeooo.."),
            Face.APART, Map.of(6, "..ooeEooEeooo..", 7, "..ooEEooEEooo..", 9, ".oooooEoEooooo."),
            Face.TONGUE, Map.of(6, "..ooeEooEeooo..", 7, "..ooEEooEEooo..", 9, ".oooooEEEooooo.",
                    10, "..OooooppooOO..", 11, "...OO.OppO.O..."),
            Face.DIZZY, Map.of(5, "..oEoEooEoEoo..", 6, "..ooEooooEooo..", 7, "..oEoEooEoEoo..",
                    8, ".ooOooooooOooo.", 9, ".oooooEEEooooo."),
            Face.GONE, Map.of(3, NOTHING, 4, NOTHING, 5, ".....ooooo.....", 6, "..oeeEooooooo..",
                    7, "..oeEEooEeoooo.", 8, ".ooEEEooEEooooo", 9, "ooooooooooooooo", 10, "oooEEEEEoooppoo",
                    11, "OOoOOoOOOoOppOO"),
            Face.FLAT, Map.of(3, NOTHING, 4, NOTHING, 5, NOTHING, 6, NOTHING, 7, NOTHING, 8, NOTHING,
                    9, "..ooooooooooo..", 10, "oooEEooooEEoooo", 11, "OOOOoOOOOoOOOOO"));
    private static final Map<Quill, Held> QUILLS = Map.of(
            Quill.UP, new Held(10, 0, List.of(".......vv", ".....vvVv", "....vVVV.", "...vVwVV.", "..vVwVV..",
                    "..VwVV...", "..wV.....", ".w.......")),
            Quill.DROOPS, new Held(11, 4, List.of(".vvv.....", "wVVVvv...", "..wVVVv..", "....wVVv.", "......Vv.",
                    ".......v.")),
            Quill.BENT, new Held(10, 1, List.of("....vvv..", "...vVVVv.", "...Vw.VV.", "..vVw..v.", "..VwV....",
                    "..wV.....", ".w.......")),
            Quill.STUCK, new Held(3, 0, List.of(".........", "....v....", "...vVv...", "...VwV...", "...vwV...")),
            Quill.FALLEN, new Held(10, 9, List.of("........", "wwVVVvv.", "..vvVVVv")));
    /* Small Blot as it writes, a picture after another; in the last its eyes are shut. */
    private static final List<List<String>> LITTLE = List.of(
            List.of("........vv..", "...ooo..Vv..", "..ooooovV...", ".oEooEowV...", ".ooooooo....", ".oOoooOo....",
                    "..O.O.O.....", "............"),
            List.of(".......vv...", "...ooo.vV...", "..ooooovV...", ".oEooEow....", ".ooooooo....", ".oOoooOo....",
                    "..O.O.O.....", "............"),
            List.of("......vv....", "...ooo.Vv...", "..ooooovV...", ".oooooow....", ".ooooooo....", ".oOoooOo....",
                    "..O.O.O.....", "............"));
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
    /** How wide Blot is with its feather up, and with it wherever it may be. */
    static final int DROP_WIDE = 19;
    static final int BLOT_WIDE = 21;
    static final int DROP_TALL = rows(BODY.size());
    static final int LITTLE_WIDE = LITTLE.getFirst().getFirst().length();
    static final int LITTLE_TALL = rows(LITTLE.getFirst().size());
    static final int STAR_WIDE = STAR.getFirst().length();
    static final int STAR_TALL = rows(STAR.size());
    /** The name with the shadow it throws, a dot to the right and a dot down. */
    static final int NAME_WIDE = NAME.getFirst().length() + 1;
    static final int NAME_TALL = rows(NAME.size() + 1);
    static final int SPARK_WIDE = SPARK.getFirst().length();
    static final int SPARK_TALL = rows(SPARK.size());
    private static final String OVER = "\u2580";
    private static final String UNDER = "\u2584";
    /* The stars round a dizzy head: how far apart, how high each, and how many dots there are for them to go. */
    private static final int[] STARS_AT = {3, 9, 14};
    private static final int[] STARS_UP = {1, 0, 2};
    private static final int STARS_ROUND = 17;

    /**
     * @param body    the drop
     * @param shade   its foot and its cheeks
     * @param shine   the light in its eyes
     * @param eye     its eyes and its mouth
     * @param edge    the feather's lit edge
     * @param feather the feather
     * @param quill   its quill
     * @param shadow  the shadow of Orion's name
     * @param tongue  its tongue, once it hangs out
     * @param star    the stars it sees when it is dizzy
     */
    record Inks(int body, int shade, int shine, int eye, int edge, int feather, int quill, int shadow, int tongue,
                int star) {
    }

    /** What Blot looks like. */
    enum Face {
        FRESH, SLEEPY, APART, TONGUE, DIZZY, GONE,
        /** While the conversation is pressed, and Blot with it. */
        FLAT
    }

    /** Where its feather is. */
    enum Quill {
        UP, BENT, DROOPS, FALLEN, STUCK
    }

    /** A feather, and where on it it is held. */
    private record Held(int x, int y, List<String> rows) {
    }

    /** Which rows of a screen may be drawn on: a picture among what was told is cut where that is. */
    record Room(int from, int to) {

        static final Room ALL = new Room(0, Integer.MAX_VALUE);

        private boolean has(final int row) {
            return row >= from && row < to;
        }
    }

    /** The colour of the dot there, or nought for none. */
    @FunctionalInterface
    private interface IDots {
        int at(int x, int y);
    }

    private TerminalArt() {
    }

    /** Blot, as worn as it is by now. */
    static void blot(final TextScreen screen, final int x, final int y, final Room room, final Wear wear) {
        switch (wear) {
            case FRESH -> blot(screen, x, y, room, Face.FRESH, Quill.UP, -1);
            case SLEEPY -> blot(screen, x, y, room, Face.SLEEPY, Quill.UP, -1);
            case APART -> blot(screen, x, y, room, Face.APART, Quill.BENT, -1);
            case TONGUE -> blot(screen, x, y, room, Face.TONGUE, Quill.DROOPS, -1);
            case DIZZY -> blot(screen, x, y, room, Face.DIZZY, Quill.FALLEN, -1);
            case GONE -> blot(screen, x, y, room, Face.GONE, Quill.STUCK, -1);
        }
    }

    /**
     * Blot with that face and its feather there.
     *
     * @param stars how far round the stars over its head are, or -1 for none
     */
    static void blot(final TextScreen screen, final int x, final int y, final Room room, final Face face,
                     final Quill quill, final int stars) {
        final Inks inks = BLOT.get();
        final Map<Integer, String> other = FACES.get(face);
        final Held held = QUILLS.get(quill);
        dots(screen, x, y, BLOT_WIDE, BODY.size(), room, (dx, dy) -> {
            for (int i = 0; i < STARS_AT.length && stars >= 0; i++) {
                if (dy == STARS_UP[i] && dx == (STARS_AT[i] + stars) % STARS_ROUND) {
                    return i == 1 ? inks.shine() : inks.star();
                }
            }
            final int feather = ink(inks, at(held.rows(), dx - held.x(), dy - held.y()));
            return feather != 0 ? feather : dx >= BODY.getFirst().length() ? 0
                    : ink(inks, other.getOrDefault(dy, BODY.get(dy)).charAt(dx));
        });
    }

    /** Small Blot, writing: another picture with each beat, its eyes shut now and then. */
    static void little(final TextScreen screen, final int x, final int y, final boolean writes, final long beat) {
        final List<String> rows = LITTLE.get(!writes ? 0 : beat % 13L == 0L ? 2 : (int) (beat % 2L));
        dots(screen, x, y, LITTLE_WIDE, rows.size(), Room.ALL, (dx, dy) -> ink(BLOT.get(), at(rows, dx, dy)));
    }

    /** The star, its light {@code turned} so far round it, from 0 to 1. */
    static void star(final TextScreen screen, final int x, final int y, final Room room, final TerminalLook.Inks inks,
                     final double turned) {
        dots(screen, x, y, STAR_WIDE, STAR.size(), room, (dx, dy) -> {
            if (at(STAR, dx, dy) != '#') {
                return 0;
            }
            // Lit from the upper left, as something with four faces is.
            final double along = ((dx + dy) / (2.0 * STAR_WIDE - 2) - 0.2) / 0.6;
            final int ink = turned == 0.0 ? TerminalLook.glow(inks, along) : TerminalLook.round(inks, along + turned);
            return dx + dy < STAR_WIDE - 2 ? FastColor.ARGB32.lerp(0.35F, ink, inks.words()) : ink;
        });
    }

    static void name(final TextScreen screen, final int x, final int y, final TerminalLook.Inks inks) {
        dots(screen, x, y, NAME_WIDE, NAME.size() + 1, Room.ALL, (dx, dy) -> {
            if (at(NAME, dx, dy) == '#') {
                final int ink = TerminalLook.glow(inks, dx / (double) NAME_WIDE);
                return FastColor.ARGB32.lerp(0.28F * (1.0F - dy / 5.0F), ink, inks.words());
            }
            return at(NAME, dx - 1, dy - 1) == '#' ? BLOT.get().shadow() : 0;
        });
    }

    /** The small star beside what Orion says. */
    static void spark(final TextScreen screen, final int x, final int y, final Room room,
                      final TerminalLook.Inks inks) {
        dots(screen, x, y, SPARK_WIDE, SPARK.size(), room, (dx, dy) -> at(SPARK, dx, dy) == '#'
                ? TerminalLook.glow(inks, (dx + dy) / 8.0) : 0);
    }

    /** A picture of that many dots by that many, its colours read one row after another. */
    static void picture(final TextScreen screen, final int x, final int y, final Room room, final int wide,
                        final int[] colours) {
        dots(screen, x, y, wide, colours.length / wide, room, (dx, dy) -> colours[dy * wide + dx]);
    }

    private static char at(final List<String> rows, final int x, final int y) {
        return y >= 0 && y < rows.size() && x >= 0 && x < rows.get(y).length() ? rows.get(y).charAt(x) : '.';
    }

    private static int ink(final Inks inks, final char dot) {
        return switch (dot) {
            case 'o' -> inks.body();
            case 'O' -> inks.shade();
            case 'e' -> inks.shine();
            case 'E' -> inks.eye();
            case 'v' -> inks.edge();
            case 'V' -> inks.feather();
            case 'w' -> inks.quill();
            case 'p' -> inks.tongue();
            default -> 0;
        };
    }

    private static int rows(final int dots) {
        return (dots + 1) / 2;
    }

    private static void dots(final TextScreen screen, final int x, final int y, final int wide, final int tall,
                             final Room room, final IDots dots) {
        for (int row = 0; row < rows(tall); row++) {
            if (!room.has(y + row)) {
                continue;
            }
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
