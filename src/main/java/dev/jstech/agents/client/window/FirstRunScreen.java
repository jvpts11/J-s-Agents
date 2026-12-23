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
import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Brand;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * What the player reads the first time they open an agent, before anything leaves the game: what is sent, where to,
 * and that nothing is until they say so. It stands over the computer's own screen, which stays open under it.
 */
public final class FirstRunScreen extends Screen {

    private final AgentModel model;
    @Nullable
    private final ComputerLink link;
    private final Pen pen = new Pen();

    private static final int WIDE = 334;
    private static final float LARGE = 1.33F;

    private FirstRunScreen(final AgentModel model, @Nullable final ComputerLink link) {
        super(Component.literal(AgentTexts.say(ScreenTexts.FIRST_TITLE)));
        this.model = model;
        this.link = link;
    }

    /** Opens it over whatever is open, for that agent on that computer; it is not opened twice. */
    public static void open(final Brand brand, @Nullable final ComputerLink link) {
        final Minecraft game = Minecraft.getInstance();
        if (game.screen != null && !(game.screen instanceof FirstRunScreen)
                && !(game.screen instanceof ProvidersScreen)) {
            game.pushGuiLayer(new FirstRunScreen(brand.models().getFirst(), link));
        }
    }

    /** Where words holding that stand now, so that a test clicks what a player sees, or empty when none do. */
    public Optional<int[]> find(final String words) {
        return pen.find(words);
    }

    @Override
    public void renderBackground(final GuiGraphics graphics, final int mouseX, final int mouseY,
                                 final float partialTick) {
        graphics.fill(0, 0, width, height, ScreenLook.PALETTE.get().shade());
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        final ScreenLook.Colours c = ScreenLook.PALETTE.get();
        pen.begin(graphics, font, mouseX, mouseY);
        final int w = Math.min(WIDE, width - 16);
        final List<String> sends = pen.wrap(AgentTexts.say(ScreenTexts.FIRST_SENDS), w - 26);
        final List<String> keys = pen.wrap(AgentTexts.say(ScreenTexts.FIRST_KEYS), w - 26);
        final List<String> asks = pen.wrap(AgentTexts.say(ScreenTexts.FIRST_ASKS), w - 26);
        final int h = 28 + (sends.size() + keys.size() + asks.size()) * Pen.LINE + 14 + 32;
        final int x = (width - w) / 2;
        final int y = (height - h) / 2;
        pen.box(x, y, w, h, c.screen(), c.line());
        pen.fill(x, y, 2, h, c.accent());
        pen.large(AgentTexts.say(ScreenTexts.FIRST_TITLE), x + 13, y + 10, c.accent(), LARGE);
        int at = lines(sends, x + 13, y + 28, c.words()) + 6;
        at = lines(keys, x + 13, at, c.words()) + 6;
        lines(asks, x + 13, at, c.dim());
        final String later = AgentTexts.say(ScreenTexts.FIRST_NOT_NOW);
        final String now = AgentTexts.say(ScreenTexts.FIRST_SET_UP);
        final int laterX = x + w - 13 - pen.width(later) - 16;
        ScreenButtons.draw(pen, c, laterX, y + h - 24, later, false, this::onClose);
        ScreenButtons.draw(pen, c, laterX - 6 - pen.width(now) - 16, y + h - 24, now, true, this::accept);
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        return pen.click(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** What its main button does, for a test too: the player read it, and goes on to set a provider up. */
    public void accept() {
        Links.book().accepted(true);
        Links.book().save();
        onClose();
        ProvidersScreen.open(model, link);
    }

    private int lines(final List<String> all, final int x, final int y, final int ink) {
        for (int i = 0; i < all.size(); i++) {
            pen.words(all.get(i), x, y + i * Pen.LINE, ink);
        }
        return y + all.size() * Pen.LINE;
    }
}
