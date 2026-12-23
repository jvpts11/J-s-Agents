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
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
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
    private boolean listed;

    private static final String FOLDER = "/GFT";
    private static final int MOST_LISTED = 24;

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
        return List.of(new Doing(AgentTexts.SAVE_PICTURE, Icon.SAVE, () -> save(drew, () -> say(AgentTexts.SAVED,
                        file(drew)))),
                new Doing(AgentTexts.WALLPAPER, Icon.FRAME, () -> save(drew, () -> hang(path(drew)))),
                new Doing(AgentTexts.SAVE_PAINT, Icon.BRUSH, () -> save(drew, () -> Desktops.openFile(link.host(),
                        path(drew)))));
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
                    done.text().lines().filter(name -> name.endsWith("." + PaintPicture.EXTENSION)).limit(MOST_LISTED)
                            .forEach(name -> load(folder() + "/" + name));
                }
            });
        }
        return List.copyOf(library);
    }

    /** Reads the library again the next time it is shown. */
    void again() {
        listed = false;
        library.clear();
    }

    void close() {
        closing.forEach(Runnable::run);
        closing.clear();
        shown.clear();
        library.clear();
    }

    private void load(final String path) {
        link.work(DoWork.Kind.READ, path, "", null, done -> {
            if (done.ok()) {
                PaintPicture.read(done.text()).ifPresent(picture -> library.add(new Saved(path,
                        painted(picture.width(), picture.height(), picture.argb()))));
            }
        });
    }

    private void save(final Entry.Drew drew, final Runnable then) {
        link.work(DoWork.Kind.KEEP, path(drew), Pictures.file(drew.drawing()), null, done -> {
            if (done.ok()) {
                Desktops.filesChanged();
                again();
                then.run();
            } else {
                say(AgentTexts.NOT_SAVED, file(drew));
            }
        });
    }

    private void hang(final String path) {
        link.work(DoWork.Kind.WALLPAPER, path, "", null, done -> say(done.ok() ? AgentTexts.HUNG
                : AgentTexts.NOT_SAVED, path.substring(path.lastIndexOf('/') + 1)));
    }

    private void say(final TextKey what, final String file) {
        DesktopNotifications.show(link.host(), Component.literal(Brand.GFT.shown()),
                Component.literal(AgentTexts.say(what)), Component.literal(file), AgentsContent.window(Brand.GFT));
    }

    private String folder() {
        return link.standing().map(Standing::pictures).orElse("") + FOLDER;
    }

    private String path(final Entry.Drew drew) {
        return folder() + "/" + file(drew);
    }

    /* A name a disk takes, whatever the model called it. */
    private static String file(final Entry.Drew drew) {
        final String plain = drew.name().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        final String name = plain.isEmpty() ? "picture" : plain.substring(0, Math.min(32, plain.length()));
        return name + "." + PaintPicture.EXTENSION;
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
