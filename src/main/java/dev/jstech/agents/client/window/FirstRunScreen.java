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
import dev.jstech.agents.client.link.ComputerLink;
import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.client.link.Recipient;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * What the player reads before anything leaves the game: what is sent, and who it goes to, by name. It comes once
 * before they set a provider up, and again before the first word goes to anybody they were not told of: a provider
 * that came with a modpack's settings, or a server that answers with its own. Nothing is sent until they say so. It
 * stands over the computer's own screen, which stays open under it.
 */
public final class FirstRunScreen extends Screen {

    private final AgentModel model;
    @Nullable
    private final ComputerLink link;
    /* Who would answer now and was not told of yet; empty while nobody would. */
    private final Optional<Recipient> to;
    @Nullable
    private Screen parent;
    private final Pen pen = new Pen();

    private static final int WIDE = 334;
    private static final float LARGE = 1.33F;
    /* What is remembered of who read what leaves the game, before anybody is named. */
    private static final String READ = "what leaves the game";

    private FirstRunScreen(final AgentModel model, @Nullable final ComputerLink link, final Optional<Recipient> to) {
        super(Component.literal(AgentTexts.say(ScreenTexts.FIRST_TITLE)));
        this.model = model;
        this.link = link;
        this.to = to;
    }

    /** Whether the player has something to read before that model answers there. */
    public static boolean due(final AgentModel model, @Nullable final ComputerLink link) {
        return !read() || untold(model, link).isPresent();
    }

    /** Whether they read what leaves the game at all. */
    static boolean read() {
        return Links.keys().told(READ);
    }

    /** Whether this, or the screen where providers are set, stands over a computer's screen now. */
    public static boolean stands() {
        final Screen now = Minecraft.getInstance().screen;
        return now instanceof FirstRunScreen || now instanceof ProvidersScreen;
    }

    /** Opens it over an agent just opened, once its computer has said who would answer, when there is anything new. */
    public static void before(final Brand brand, final AgentSession session) {
        session.link().known(() -> Minecraft.getInstance().execute(() -> {
            if (due(session.model(), session.link())) {
                open(brand, session.model(), session.link());
            }
        }));
    }

    /** Opens it over whatever is open, for that agent on that computer; it is not opened twice, nor over no screen. */
    public static void open(final Brand brand, final AgentModel model, @Nullable final ComputerLink link) {
        final Minecraft game = Minecraft.getInstance();
        if (game.screen != null && !stands()) {
            game.pushGuiLayer(new FirstRunScreen(model.brand() == brand ? model : brand.models().getFirst(), link,
                    untold(model, link)));
        }
    }

    /** The same as a screen of its own, for the list of mods, which it goes back to. */
    static Screen alone(final Screen parent) {
        final FirstRunScreen out = new FirstRunScreen(AgentModels.ALL.getFirst(), null, Optional.empty());
        out.parent = parent;
        return out;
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
        final List<String> goes = to.map(who -> pen.wrap(who.server() ? AgentTexts.say(ScreenTexts.FIRST_TO_SERVER)
                : AgentTexts.say(ScreenTexts.FIRST_TO, who.shown()), w - 26)).orElse(List.of());
        final List<String> keys = pen.wrap(AgentTexts.say(ScreenTexts.FIRST_KEYS), w - 26);
        final List<String> asks = pen.wrap(AgentTexts.say(ScreenTexts.FIRST_ASKS), w - 26);
        final int h = 28 + (sends.size() + goes.size() + keys.size() + asks.size()) * Pen.LINE + 14
                + (goes.isEmpty() ? 0 : 6) + 32;
        final int x = (width - w) / 2;
        final int y = (height - h) / 2;
        pen.box(x, y, w, h, c.screen(), c.line());
        pen.fill(x, y, 2, h, c.accent());
        pen.large(AgentTexts.say(ScreenTexts.FIRST_TITLE), x + 13, y + 10, c.accent(), LARGE);
        int at = lines(sends, x + 13, y + 28, c.words()) + 6;
        at = goes.isEmpty() ? at : lines(goes, x + 13, at, c.accent()) + 6;
        at = lines(keys, x + 13, at, c.words()) + 6;
        lines(asks, x + 13, at, c.dim());
        buttons(c, x + w - 13, y + h - 24);
    }

    private void buttons(final ScreenLook.Colours c, final int right, final int y) {
        int at = button(c, right, y, AgentTexts.say(ScreenTexts.FIRST_NOT_NOW), false, this::onClose);
        if (to.isPresent()) {
            at = button(c, at, y, AgentTexts.say(ScreenTexts.FIRST_ANOTHER), false, this::another);
        }
        button(c, at, y, AgentTexts.say(to.isPresent() ? ScreenTexts.FIRST_AGREE : ScreenTexts.FIRST_SET_UP), true,
                this::accept);
    }

    /* A button that ends there; where the next one to its left ends. */
    private int button(final ScreenLook.Colours c, final int right, final int y, final String words,
                       final boolean main, final Runnable then) {
        final int x = right - pen.width(words) - 16;
        ScreenButtons.draw(pen, c, x, y, words, main, then);
        return x - 6;
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        return button == 0 && pen.click(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (parent == null) {
            super.onClose();
        } else {
            Minecraft.getInstance().setScreen(parent);
        }
    }

    /**
     * What its main button does, for a test too: the player read it, and says yes to who is named; or, with nobody to
     * name yet, goes on to set a provider up.
     */
    public void accept() {
        Links.keys().tell(READ);
        to.ifPresent(Recipient::tell);
        if (to.isPresent()) {
            onClose();
        } else {
            another();
        }
    }

    private void another() {
        Links.keys().tell(READ);
        if (parent != null) {
            Minecraft.getInstance().setScreen(ProvidersScreen.alone(parent));
            return;
        }
        onClose();
        ProvidersScreen.show(model, link);
    }

    private int lines(final List<String> all, final int x, final int y, final int ink) {
        for (int i = 0; i < all.size(); i++) {
            pen.words(all.get(i), x, y + i * Pen.LINE, ink);
        }
        return y + all.size() * Pen.LINE;
    }

    private static Optional<Recipient> untold(final AgentModel model, @Nullable final ComputerLink link) {
        return link == null ? Optional.empty() : Recipient.of(link, model).filter(who -> !who.told());
    }
}
