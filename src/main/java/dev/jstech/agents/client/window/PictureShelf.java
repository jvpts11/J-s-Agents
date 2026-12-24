/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import com.mojang.blaze3d.platform.NativeImage;
import dev.jstech.agents.JsAgents;
import dev.jstech.agents.act.Drawing;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.link.ComputerLink;
import dev.jstech.agents.client.link.Pictures;
import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.talk.Piece;
import dev.jstech.computers.api.client.DesktopNotifications;
import dev.jstech.computers.api.client.Desktops;
import dev.jstech.computers.api.machine.PaintPicture;
import dev.jstech.core.api.client.PixelSurface;
import dev.jstech.core.text.TextKey;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The pictures a window shows: the screens the player shared, what GFT made, and what of it was saved on the
 * computer. Each is handed to the graphics card once, and let go as the window closes.
 */
final class PictureShelf {

    private final ComputerLink link;
    private final Map<Object, Shown> shown = new IdentityHashMap<>();
    private final List<Runnable> closing = new ArrayList<>();
    private final List<Saved> library = new ArrayList<>();
    /* Where each picture made was saved: from then on that file is the player's, and is not written again. */
    private final Map<Entry.Drew, String> kept = new IdentityHashMap<>();
    private boolean listed;
    /* The names of those not read yet, the next first. */
    private final Deque<String> unread = new ArrayDeque<>();
    /* How many are on their way from the computer now. */
    private int coming;

    private static final String FOLDER = "/GFT";
    /* How many are read at a time: the next ones as the page comes to them. */
    private static final int AT_ONCE = 24;
    private static final int MOST_NAMES = 50;

    private static int names;

    /** A picture ready to be drawn. */
    interface Shown {

        int width();

        int height();

        void draw(GuiGraphics graphics, int x, int y, int w, int h);
    }

    /** Something the player does with a picture made, by the words and the picture of its button. */
    record Doing(TextKey says, Icon icon, Runnable then) {
    }

    /** A picture saved on the computer. */
    record Saved(String path, Shown picture) {
    }

    PictureShelf(final ComputerLink link) {
        this.link = link;
    }

    /** A screen the player shared; empty when it does not read as a picture. */
    Optional<Shown> screen(final Piece.Picture picture) {
        final Shown had = shown.get(picture);
        if (had != null) {
            return Optional.of(had);
        }
        try {
            final NativeImage image = Pictures.image(picture.png());
            final DynamicTexture texture = new DynamicTexture(image);
            texture.setFilter(true, false);
            final ResourceLocation name = JsAgents.id("shared/" + names++);
            Minecraft.getInstance().getTextureManager().register(name, texture);
            closing.add(() -> Minecraft.getInstance().getTextureManager().release(name));
            final Shown fresh = new Screen(name, image.getWidth(), image.getHeight());
            shown.put(picture, fresh);
            return Optional.of(fresh);
        } catch (final IOException noPicture) {
            return Optional.empty();
        }
    }

    /** A picture GFT made. */
    Shown made(final Drawing drawing) {
        return shown.computeIfAbsent(drawing, any -> painted(drawing.width(), drawing.height(), drawing.argb()));
    }

    /** What the player does with one: keep it, hang it, or open it in Paint. */
    List<Doing> doings(final Entry.Drew drew) {
        return List.of(new Doing(AgentTexts.SAVE_PICTURE, Icon.SAVE, () -> save(drew, 1, path ->
                        say(AgentTexts.SAVED, name(path)))),
                new Doing(AgentTexts.WALLPAPER, Icon.FRAME, () -> save(drew, 1, this::hang)),
                new Doing(AgentTexts.SAVE_PAINT, Icon.BRUSH, () -> save(drew, 1, path ->
                        Desktops.openFile(link.host(), path))));
    }

    /** Hangs one saved before as the wallpaper. */
    void hang(final Saved saved) {
        hang(saved.path());
    }

    /** The pictures saved so far, read from the computer the first time they are asked for. */
    List<Saved> library() {
        if (!listed) {
            listed = true;
            link.work(DoWork.Kind.LIST, folder(), "", null, done -> {
                if (done.ok()) {
                    done.text().lines().filter(name -> name.endsWith("." + PaintPicture.EXTENSION))
                            .forEach(unread::add);
                    more();
                } else if (ComputerLink.unanswered(done)) {
                    // Nobody said there are none: it is asked again the next time it is looked at.
                    listed = false;
                }
            });
        }
        return List.copyOf(library);
    }

    /** How many there are, the ones not read yet with them. */
    int held() {
        return library.size() + unread.size();
    }

    /** Reads the next of them, as the page comes to the last that was read. */
    void more() {
        if (coming > 0) {
            return;
        }
        for (int i = 0; i < AT_ONCE && !unread.isEmpty(); i++) {
            load(folder() + "/" + unread.poll());
        }
    }

    /** Reads the library again the next time it is shown. */
    void again() {
        listed = false;
        library.clear();
        unread.clear();
    }

    void close() {
        closing.forEach(Runnable::run);
        closing.clear();
        shown.clear();
        library.clear();
        kept.clear();
    }

    private void load(final String path) {
        coming++;
        link.work(DoWork.Kind.READ, path, "", null, done -> {
            coming--;
            if (done.ok()) {
                PaintPicture.read(done.text()).ifPresent(picture -> library.add(new Saved(path,
                        painted(picture.width(), picture.height(), picture.argb()))));
            }
        });
    }

    /* Saved once, under a name nothing there has; what the player made of it since is theirs. */
    private void save(final Entry.Drew drew, final int tried, final Consumer<String> then) {
        final String had = kept.get(drew);
        if (had != null) {
            then.accept(had);
            return;
        }
        final String path = folder() + "/" + file(drew, tried);
        link.work(DoWork.Kind.WRITE, path, Pictures.file(drew.drawing()), null, done -> {
            if (done.ok()) {
                kept.put(drew, path);
                Desktops.filesChanged();
                again();
                then.accept(path);
            } else if (done.text().equals(DoWork.CHANGED) && tried < MOST_NAMES) {
                save(drew, tried + 1, then);
            } else {
                say(AgentTexts.NOT_SAVED, name(path));
            }
        });
    }

    private void hang(final String path) {
        link.work(DoWork.Kind.WALLPAPER, path, "", null, done -> say(done.ok() ? AgentTexts.HUNG
                : AgentTexts.NOT_SAVED, name(path)));
    }

    private static String name(final String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private void say(final TextKey what, final String file) {
        DesktopNotifications.show(link.host(), Component.literal(Brand.GFT.shown()),
                Component.literal(AgentTexts.say(what)), Component.literal(file), AgentsContent.window(Brand.GFT));
    }

    private String folder() {
        return link.standing().map(Standing::pictures).orElse("") + FOLDER;
    }

    /* A name a disk takes, whatever the model called it, with a number after it from the second one on. */
    private static String file(final Entry.Drew drew, final int tried) {
        final String plain = drew.name().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        final String name = plain.isEmpty() ? "picture" : plain.substring(0, Math.min(32, plain.length()));
        return name + (tried == 1 ? "" : "-" + tried) + "." + PaintPicture.EXTENSION;
    }

    private Shown painted(final int width, final int height, final int[] argb) {
        final PixelSurface surface = new PixelSurface(width, height);
        for (int at = 0; at < argb.length; at++) {
            surface.set(at % width, at / width, argb[at]);
        }
        surface.changed();
        closing.add(surface::close);
        return new Painted(surface);
    }

    /** One drawn pixel by pixel. */
    private record Painted(PixelSurface surface) implements Shown {

        @Override
        public int width() {
            return surface.width();
        }

        @Override
        public int height() {
            return surface.height();
        }

        @Override
        public void draw(final GuiGraphics graphics, final int x, final int y, final int w, final int h) {
            surface.blit(graphics, x, y, w, h);
        }
    }

    /** One taken of a screen. */
    private record Screen(ResourceLocation name, int width, int height) implements Shown {

        @Override
        public void draw(final GuiGraphics graphics, final int x, final int y, final int w, final int h) {
            graphics.blit(name, x, y, w, h, 0.0F, 0.0F, width, height, width, height);
        }
    }
}
