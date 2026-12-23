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
import java.util.Optional;

/** A provider's picture brought down to one a computer's paint programs keep. */
public final class Pictures {

    private Pictures() {
    }

    /**
     * The picture of a file, for whoever closes it. It is read as a stream: handed over as bytes the game would put the
     * whole file on a stack of 64 kilobytes, which a screen with fades in it does not fit.
     */
    public static NativeImage image(final byte[] file) throws IOException {
        return NativeImage.read(new ByteArrayInputStream(file));
    }

    /** The picture those bytes hold, or empty when they hold none this game reads. */
    public static Optional<Drawing> read(final byte[] file) {
        try (NativeImage image = image(file)) {
            final int width = image.getWidth();
            final int[] argb = new int[width * image.getHeight()];
            for (int at = 0; at < argb.length; at++) {
                final int abgr = image.getPixelRGBA(at % width, at / width);
                argb[at] = abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF;
            }
            return Optional.of(Drawing.scaled(width, image.getHeight(), argb));
        } catch (final IOException noPicture) {
            return Optional.empty();
        }
    }

    /** What a file of that picture holds, its fades made ready for the colours Paint has. */
    public static String file(final Drawing drawing) {
        final Drawing ready = Dither.of(drawing);
        return PaintPicture.of(ready.width(), ready.height(), ready.argb()).file();
    }
}
