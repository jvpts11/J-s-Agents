/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.net;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Takes what the server sends, on the player's game; a server has nobody to take it. */
@FunctionalInterface
public interface IFromServer {

    /** What takes it, set as the player's game sets up. */
    final class Holder {

        private static volatile IFromServer taker = payload -> { };

        private Holder() {
        }

        public static void set(final IFromServer fresh) {
            taker = fresh;
        }

        static void give(final CustomPacketPayload payload) {
            taker.take(payload);
        }
    }

    void take(CustomPacketPayload payload);
}
