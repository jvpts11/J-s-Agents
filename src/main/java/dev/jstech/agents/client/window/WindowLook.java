/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.model.Brand;
import dev.jstech.core.palette.Palette;
import dev.jstech.core.palette.PaletteHolder;
import dev.jstech.core.palette.Palettes;
import java.util.Map;

/**
 * The colours of the agents' windows: Brent's paper, ink and clay, GFT's graphite, in which its pictures stand out, and
 * Orion's clear sky from blue through violet to rose.
 */
@PaletteHolder
final class WindowLook {

    /**
     * @param main          the ground of the conversation, at its top
     * @param mainLow       the same at its foot
     * @param side          the ground of the panels at its sides, at their top
     * @param sideLow       the same at their foot
     * @param ink           the words
     * @param soft          the words of a list
     * @param dim           words that matter less
     * @param accent        what is pressed, and the bar beside what is picked
     * @param accentLow     the line under a button
     * @param onAccent      what stands on the accent
     * @param sel           a row picked
     * @param user          the ground of the player's own words
     * @param userEdge      the line round them
     * @param edge          the lines between things
     * @param field         the ground of what is written in, and of cards
     * @param fieldEdge     the line round what is written in
     * @param hint          what a box says while nothing is written in it
     * @param icon          a small picture's lines
     * @param iconFill      what is inside them
     * @param tint          the head of a card
     * @param shade         the shadow under what stands over the ground
     * @param code          the ground of code
     * @param codeInk       code
     * @param codeDim       a comment, and code's title
     * @param tag           a line of a page's markup
     * @param mark          a line of a page's program
     * @param trouble       the ground of what went wrong
     * @param troubleEdge   its edge
     * @param troubleInk    its title
     * @param added         a line added
     * @param addedOn       the ground it stands on
     * @param addedGutter   the ground of its number
     * @param removed       a line taken away
     * @param removedOn     the ground it stands on
     * @param removedGutter the ground of its number
     * @param lineTag       a line of markup among those
     * @param lineMark      a line of a page's program among those
     * @param online        the light of a machine that serves
     * @param glow1         where the agent's own fade begins
     * @param glow2         its second colour
     * @param glow3         its third
     * @param glow4         where it ends
     * @param tile1         what the picture of the first thing to begin with stands on
     * @param tile2         the second's
     * @param tile3         the third's
     * @param picture1      that picture's lines
     * @param picture2      the second's
     * @param picture3      the third's
     */
    record Colours(int main, int mainLow, int side, int sideLow, int ink, int soft, int dim, int accent, int accentLow,
                   int onAccent, int sel, int user, int userEdge, int edge, int field, int fieldEdge, int hint,
                   int icon, int iconFill, int tint, int shade, int code, int codeInk, int codeDim, int tag, int mark,
                   int trouble, int troubleEdge, int troubleInk, int added, int addedOn, int addedGutter, int removed,
                   int removedOn, int removedGutter, int lineTag, int lineMark, int online, int glow1, int glow2,
                   int glow3, int glow4, int tile1, int tile2, int tile3, int picture1, int picture2, int picture3) {
    }

    private static final Palette<Colours> BRENT = Palettes.declare(JsAgents.MODID, "window/brent",
            new Colours(0xFFFBF7EF, 0xFFFBF7EF, 0xFFF1E8D8, 0xFFF1E8D8, 0xFF2D231D, 0xFF54463B, 0xFF7A6A5B,
                    0xFFB4532F, 0xFF8F3D20, 0xFFFFFFFF, 0xFFE6D8C0, 0xFFE6D8C0, 0xFFE6D8C0, 0xFFE0D3BD, 0xFFFFFDF9,
                    0xFFCDB99C, 0xFF8C7C6A, 0xFF9C8A76, 0xFFE2A765, 0xFFF6E6D8, 0x143A2010, 0xFF2B2420, 0xFFE9E2D6,
                    0xFFA89C8C, 0xFF9CC4A4, 0xFFE8B07A, 0xFFFBEAEA, 0xFFE3B3B3, 0xFF9C2B2B, 0xFF2F7D3A, 0xFFEDF6EA,
                    0xFFDCECD7, 0xFFB3261E, 0xFFFBE9E6, 0xFFF4D3CE, 0xFF8A5A2A, 0xFF7B3FA0, 0xFF4E9A51, 0xFFD98350,
                    0xFFB4532F, 0xFFB4532F, 0xFF8F3D20, 0xFFFBE3D3, 0xFFDFE8D6, 0xFFF6DFA8, 0xFF8F3D20, 0xFF4B6B34,
                    0xFF8A5F12));
    private static final Palette<Colours> GFT = Palettes.declare(JsAgents.MODID, "window/gft",
            new Colours(0xFF212121, 0xFF212121, 0xFF171717, 0xFF171717, 0xFFECECEC, 0xFFBDBDBD, 0xFF9B9B9B,
                    0xFFFFFFFF, 0xFFC8C8C8, 0xFF212121, 0xFF2A2A2A, 0xFF323232, 0xFF323232, 0xFF2E2E2E, 0xFF2C2C2C,
                    0xFF3D3D3D, 0xFF8E8E8E, 0xFFC4C4C4, 0xFF4A4A4A, 0xFF343434, 0x30000000, 0xFF141414, 0xFFE6E6E6,
                    0xFF9A9A9A, 0xFF8AC6F2, 0xFFE8C07A, 0xFF3A2022, 0xFF6B3438, 0xFFFF9A94, 0xFF7FE0A0, 0xFF1B3325,
                    0xFF244431, 0xFFFF9A94, 0xFF3B2022, 0xFF4D2A2D, 0xFF8AC6F2, 0xFFE8C07A, 0xFF19C39A, 0xFFFFFFFF,
                    0xFFFFFFFF, 0xFFE0E0E0, 0xFFC8C8C8, 0xFF0F5A48, 0xFF33447C, 0xFF6E4420, 0xFF19C39A, 0xFF8EA6FF,
                    0xFFF2A65A));
    private static final Palette<Colours> ORION = Palettes.declare(JsAgents.MODID, "window/orion",
            new Colours(0xFFFFFFFF, 0xFFE3EDFF, 0xFFF3F7FF, 0xFFE6EEFF, 0xFF1C2340, 0xFF47506E, 0xFF5E6884,
                    0xFF2F6FE8, 0xFF2559BD, 0xFFFFFFFF, 0xFFDDE9FF, 0xFFFFFFFF, 0xFFD9E4F8, 0xFFD9E4F8, 0xFFFFFFFF,
                    0xFFB9CDF5, 0xFF7A849E, 0xFF8C97B5, 0xFFFFFFFF, 0xFFEAF1FF, 0x121C2340, 0xFF1A2140, 0xFFE3E8F2,
                    0xFF98A2B3, 0xFF8AB4F8, 0xFFC58AF9, 0xFFFCE8E6, 0xFFF1B8B2, 0xFFB3261E, 0xFF188038, 0xFFE6F4EA,
                    0xFFCDE9D5, 0xFFB3261E, 0xFFFCE8E6, 0xFFF6CFCB, 0xFF1D5FC4, 0xFF8B3FC0, 0xFF2F9E5B, 0xFF2F7BF0,
                    0xFF7A5CF5, 0xFFC45BE0, 0xFFEE6FB4, 0xFFDDEAFD, 0xFFEDE4FE, 0xFFFBE4F3, 0xFF2F6FE8, 0xFF7A4CE8,
                    0xFFC2408F));
    /**
     * What a window tells how its agent works with: how much it does before it asks, and how much it forgot.
     *
     * @param worn     the ground of what says how often its conversation was pressed
     * @param wornTo   where that ground ends at its right
     * @param wornEdge the line round it
     * @param wornInk  its words
     * @param ask      the ground of the way it works in, while it asks first
     * @param askBar   the bar at its left
     * @param askInk   its words
     * @param edits    the same three while it changes files on its own
     * @param editsBar the bar
     * @param editsInk the words
     * @param auto     the same three while it goes on by itself
     * @param autoBar  the bar
     * @param autoInk  the words
     * @param goal     the same three for a goal
     * @param goalBar  the bar
     * @param goalInk  the words
     */
    record Ways(int worn, int wornTo, int wornEdge, int wornInk, int ask, int askBar, int askInk, int edits,
                int editsBar, int editsInk, int auto, int autoBar, int autoInk, int goal, int goalBar, int goalInk) {
    }

    private static final Palette<Ways> BRENT_WAYS = Palettes.declare(JsAgents.MODID, "window/brent_ways",
            new Ways(0xFFFBF7EF, 0xFFFBF7EF, 0xFFE0D3BD, 0xFF7A5A9A, 0xFFF1E8D8, 0xFFB4532F, 0xFF54463B, 0xFFDCECD7,
                    0xFF2F7D3A, 0xFF2A5A2F, 0xFFFBE3B8, 0xFFD08A1A, 0xFF8A5A10, 0xFFECE0F6, 0xFF8A5AC0, 0xFF5A3A86));
    private static final Palette<Ways> GFT_WAYS = Palettes.declare(JsAgents.MODID, "window/gft_ways",
            new Ways(0xFF2B2440, 0xFF2B2440, 0xFF5A4A86, 0xFFD8C8FF, 0xFF343434, 0xFF6A6A6A, 0xFFBDBDBD, 0xFF1B3325,
                    0xFF19C39A, 0xFF7FE0A0, 0xFF3A2E14, 0xFFF0B23A, 0xFFFFD48A, 0xFF2B2440, 0xFF8A6AE0, 0xFFD8C8FF));
    private static final Palette<Ways> ORION_WAYS = Palettes.declare(JsAgents.MODID, "window/orion_ways",
            new Ways(0xFFE6DDFF, 0xFFFBE3F1, 0xFFD9E4F8, 0xFF6A4A9A, 0xFFEAF1FF, 0xFF2F6FE8, 0xFF47506E, 0xFFE6F4EA,
                    0xFF188038, 0xFF14612C, 0xFFFDF0D5, 0xFFD08A1A, 0xFF7A4C0A, 0xFFEDE4FE, 0xFF7A5CF5, 0xFF5A3AB0));
    private static final Map<Brand, Palette<Colours>> ALL = Map.of(Brand.BRENT, BRENT, Brand.GFT, GFT, Brand.ORION,
            ORION);
    private static final Map<Brand, Palette<Ways>> WAYS = Map.of(Brand.BRENT, BRENT_WAYS, Brand.GFT, GFT_WAYS,
            Brand.ORION, ORION_WAYS);

    private WindowLook() {
    }

    static Colours of(final Brand brand) {
        return ALL.get(brand).get();
    }

    static Ways ways(final Brand brand) {
        return WAYS.get(brand).get();
    }
}
