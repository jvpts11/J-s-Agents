/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import com.mojang.blaze3d.platform.NativeImage;
import dev.jstech.agents.act.Dither;
import dev.jstech.agents.act.Drawing;
import dev.jstech.computers.api.machine.PaintPicture;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Optional;

/** A provider's picture brought down to one a computer's paint programs keep. */
public final class Pictures {

    /* Larger than any provider makes one: a few letters of a file may say it is as large as the machine's memory. */
    private static final int MOST_SIDE = 4_096;
    private static final long PNG = 0x89504E470D0A1A0AL;
    private static final int WIDTH_AT = 16;
    private static final int HEAD = 24;

    private Pictures() {
    }

    /**
     * The picture of a file, for whoever closes it. It is read as a stream: handed over as bytes the game would put the
     * whole file on a stack of 64 kilobytes, which a screen with fades in it does not fit.
     */
    public static NativeImage image(final byte[] file) throws IOException {
        return NativeImage.read(new ByteArrayInputStream(file));
    }

    /**
     * The picture those bytes hold, or empty when they hold none this game reads, or one no paint program would take
     * however it was brought down. It takes its time, so it is asked for away from the game's own thread.
     */
    public static Optional<Drawing> read(final byte[] file) {
        if (!takes(file)) {
            return Optional.empty();
        }
        try (NativeImage image = image(file)) {
            final int width = image.getWidth();
            final int[] argb = new int[width * image.getHeight()];
            for (int at = 0; at < argb.length; at++) {
                final int abgr = image.getPixelRGBA(at % width, at / width);
                argb[at] = abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF;
            }
            return Optional.of(Drawing.scaled(width, image.getHeight(), argb));
        } catch (final IOException | IllegalStateException noPicture) {
            return Optional.empty();
        }
    }

    /** What a file of that picture holds, its fades made ready for the colours Paint has. */
    public static String file(final Drawing drawing) {
        final Drawing ready = Dither.of(drawing);
        return PaintPicture.of(ready.width(), ready.height(), ready.argb()).file();
    }

    /* Whether it is a PNG of a size worth reading, told from its first bytes: the rest may unfold to anything. */
    private static boolean takes(final byte[] file) {
        if (file.length < HEAD || ByteBuffer.wrap(file).getLong() != PNG) {
            return false;
        }
        final int width = ByteBuffer.wrap(file).getInt(WIDTH_AT);
        final int height = ByteBuffer.wrap(file).getInt(WIDTH_AT + Integer.BYTES);
        return width > 0 && height > 0 && width <= MOST_SIDE && height <= MOST_SIDE;
    }
}
