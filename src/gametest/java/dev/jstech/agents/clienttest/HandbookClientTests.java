/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import dev.jstech.agents.content.AgentsContent;
import dev.jstech.core.client.guide.GuideClient;
import dev.jstech.core.client.guide.ManualScreen;
import dev.jstech.core.guide.GuideStyle;
import dev.jstech.testkit.client.ClientTest;
import dev.jstech.testkit.client.ClientTestHelper;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** The mod's book in a player's hands. */
public final class HandbookClientTests {

    private static final String BOOK = "jsagents:handbook";
    private static final int SETTLE = 4;
    private static final int OPEN = 60;
    private static final List<String> PAGES = List.of("what_leaves", "providers", "asking_first", "finding_models",
            "loading_models", "chatting", "trying_harder", "brent", "gft", "orion", "brent_code", "tome", "orion_cli",
            "autopilot", "at_work", "letters", "server_keys");

    private HandbookClientTests() {
    }

    @ClientTest(timeoutTicks = 2_400)
    public static void handbook_opensOnItsCoverAndOnEachPage(final ClientTestHelper test) {
        test.thenGive(0, new ItemStack(AgentsContent.HANDBOOK.get()))
                .then(SETTLE, () -> GuideClient.open(BOOK, ""))
                .thenAwaitScreen(ManualScreen.class, OPEN)
                .then(SETTLE, () -> book(test).turn(-book(test).spread() - 1))
                .thenAssert(SETTLE, () -> book(test).spread() == -1
                        && book(test).style().cover().kind() == GuideStyle.CoverKind.BOOK, "it closes to its cover")
                .thenScreenshot(2, "handbook-cover")
                .then(0, () -> book(test).turn(1))
                .thenScreenshot(SETTLE, "handbook-front")
                .then(0, () -> test.mc().setScreen(null));
        for (final String page : PAGES) {
            test.then(1, () -> GuideClient.open(BOOK, "jsagents:" + page))
                    .thenAwaitScreen(ManualScreen.class, OPEN)
                    .thenAssert(SETTLE, () -> book(test).spread() > 0, page + " is a page of it")
                    .thenScreenshot(1, "handbook-" + page)
                    .then(0, () -> test.mc().setScreen(null));
        }
    }

    private static ManualScreen book(final ClientTestHelper test) {
        return test.screen(ManualScreen.class);
    }
}
