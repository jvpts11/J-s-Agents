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
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The agents' marks: Brent's quill, GFT's closed ring and Orion's star of four points; and the same three drawn as
 * pictures, large for the page a window opens on and small beside what each says.
 */
public final class Marks {

    private static final Map<Brand, ResourceLocation> PICTURES = new EnumMap<>(Brand.class);
    /** How many pixels a mark is a side. */
    public static final int SIDE = 8;

    static {
        for (final Brand brand : Brand.values()) {
            PICTURES.put(brand, JsAgents.id("textures/gui/mark/" + brand.id() + ".png"));
        }
    }

    private Marks() {
    }

    /** How many pixels the small picture of that agent is a side, and the large one. */
    static int side(final Brand brand, final boolean large) {
        return switch (brand) {
            case BRENT -> large ? 34 : 13;
            case GFT -> large ? 32 : 13;
            case ORION -> large ? 38 : 15;
        };
    }

    /** Draws the agent's picture, large or small. */
    static void picture(final GuiGraphics graphics, final Brand brand, final boolean large, final int x,
                        final int y) {
        // Its file has a line of nothing round it, so that none of its far side shows at its edge when drawn smaller.
        final int side = side(brand, large) + 2;
        graphics.blit(JsAgents.id("textures/gui/art/" + brand.id() + (large ? "_large" : "_small") + ".png"), x - 1,
                y - 1, side, side, 0.0F, 0.0F, side, side, side, side);
    }

    /** Draws the mark, {@code scale} pixels to each of its own. */
    public static void draw(final GuiGraphics graphics, final Brand brand, final int x, final int y,
                            final int scale) {
        graphics.blit(PICTURES.get(brand), x, y, SIDE * scale, SIDE * scale, 0.0F, 0.0F, SIDE, SIDE, SIDE, SIDE);
    }

    /** The same as it is drawn on a dark ground, its darkest ink made light. */
    public static void onDark(final GuiGraphics graphics, final Brand brand, final int x, final int y) {
        graphics.blit(JsAgents.id("textures/gui/mark/" + brand.id() + "_dark.png"), x, y, SIDE, SIDE, 0.0F, 0.0F, SIDE,
                SIDE, SIDE, SIDE);
    }
}
