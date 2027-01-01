/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import com.mojang.blaze3d.platform.NativeImage;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.talk.Piece;
import dev.jstech.computers.api.client.DesktopClipboard;
import dev.jstech.computers.api.client.DesktopPictures;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;

/**
 * The pictures a player gives an agent by their own hand: what they copied on the computer, a file of it, or one of
 * their real machine that they let go over the game. Each is made a PNG no wider than an agent looks at.
 */
public final class GivenPictures {

    private static final int WIDEST = 1_024;
    private static final long MOST_BYTES = 16L * 1_024L * 1_024L;
    private static final int MOST_SIDE = 8_192;
    private static final int COLOURS = 4;
    private static final List<String> ENDINGS = List.of(".png", ".jpg", ".jpeg", ".bmp", ".gif");

    private GivenPictures() {
    }

    /**
     * Takes what was copied last on that computer, when it was no text: its picture, or each of its files.
     *
     * @param picture handed the picture, a PNG
     * @param file    handed the whole path of each file
     * @return whether there was any of it
     */
    public static boolean paste(final ComputerLink link, final Consumer<byte[]> picture,
                                final Consumer<String> file) {
        final Optional<byte[]> copied = DesktopClipboard.picture();
        copied.ifPresent(png -> small(png, picture));
        final List<String> files = copied.isPresent() ? List.of() : DesktopClipboard.files(link.host());
        files.forEach(file);
        return copied.isPresent() || !files.isEmpty();
    }

    /** Hands {@code then} the file at {@code path} of that computer to go with a question: its picture, or its words. */
    public static void read(final ComputerLink link, final String path, final Consumer<AgentRun.Attached> then,
                            final Consumer<String> refused) {
        link.work(DoWork.Kind.READ, path, "", null, done -> {
            if (!done.ok()) {
                refused.accept(done.text());
                return;
            }
            DesktopPictures.ofFile(done.text(), png -> then.accept(png.length == 0
                    ? new AgentRun.Attached(path, done.text())
                    : new AgentRun.Attached(path, "", new Piece.Picture(path, png))));
        });
    }

    /**
     * Reads those files of the player's own machine, which they let go over the game: each picture is handed to
     * {@code picture}, a PNG, and the name of each that is none to {@code refused}.
     */
    public static void dropped(final List<Path> files, final Consumer<byte[]> picture,
                               final Consumer<String> refused) {
        for (final Path file : files) {
            final String name = file.getFileName().toString();
            if (ENDINGS.stream().noneMatch(name.toLowerCase(Locale.ROOT)::endsWith)) {
                refused.accept(name);
                continue;
            }
            CompletableFuture.supplyAsync(() -> bytes(file), Util.backgroundExecutor())
                    .thenAcceptAsync(read -> small(read, png -> {
                        if (png.length == 0) {
                            refused.accept(name);
                        } else {
                            picture.accept(png);
                        }
                    }), Minecraft.getInstance());
        }
    }

    /* Brings a picture of any kind down to what an agent looks at, away from the game's own thread. */
    private static void small(final byte[] file, final Consumer<byte[]> then) {
        CompletableFuture.supplyAsync(() -> png(file), Util.backgroundExecutor())
                .thenAcceptAsync(then, Minecraft.getInstance());
    }

    private static byte[] bytes(final Path file) {
        try {
            return Files.size(file) > MOST_BYTES ? new byte[0] : Files.readAllBytes(file);
        } catch (final IOException unreadable) {
            return new byte[0];
        }
    }

    private static byte[] png(final byte[] file) {
        if (file.length == 0) {
            return file;
        }
        // Read outside of Java's own memory, which is where the library that knows these files looks.
        final ByteBuffer held = MemoryUtil.memAlloc(file.length);
        try (NativeImage whole = image(held.put(file).flip())) {
            if (whole == null) {
                return new byte[0];
            }
            final int width = Math.min(WIDEST, whole.getWidth());
            final int height = Math.max(1, (int) ((long) whole.getHeight() * width / whole.getWidth()));
            try (NativeImage out = new NativeImage(width, height, false)) {
                whole.resizeSubRectTo(0, 0, whole.getWidth(), whole.getHeight(), out);
                return out.asByteArray();
            }
        } catch (final IOException unwritable) {
            return new byte[0];
        } finally {
            MemoryUtil.memFree(held);
        }
    }

    /* The size is looked at first: a few letters of a file may say it is as large as the machine's memory. */
    @Nullable
    private static NativeImage image(final ByteBuffer file) {
        final int[] width = new int[1];
        final int[] height = new int[1];
        final int[] kinds = new int[1];
        if (!STBImage.stbi_info_from_memory(file, width, height, kinds) || width[0] < 1 || height[0] < 1
                || width[0] > MOST_SIDE || height[0] > MOST_SIDE) {
            return null;
        }
        final ByteBuffer pixels = STBImage.stbi_load_from_memory(file, width, height, kinds, COLOURS);
        if (pixels == null) {
            return null;
        }
        try {
            final NativeImage out = new NativeImage(width[0], height[0], false);
            for (int at = 0; at < width[0] * height[0]; at++) {
                // The bytes stand as the game keeps a pixel: red first, and how opaque it is last.
                out.setPixelRGBA(at % width[0], at / width[0], pixels.getInt(at * COLOURS));
            }
            return out;
        } finally {
            STBImage.stbi_image_free(pixels);
        }
    }
}
