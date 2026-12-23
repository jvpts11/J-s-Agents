/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import dev.jstech.computers.client.os.DesktopScreen;
import dev.jstech.testkit.client.ClientTest;
import dev.jstech.testkit.client.ClientTestHelper;
import org.lwjgl.glfw.GLFW;

/** What Frames 12's Autopilot has no command for, answered by the agent within reach. */
public final class AutopilotClientTests {

    private static final int INTO_THE_SEARCH = 30;
    private static final int A_MOMENT = 30;

    private AutopilotClientTests() {
    }

    @ClientTest(timeoutTicks = 9_000)
    public static void autopilot_isAnsweredByAnAgent(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode");
        desk.provider().says("Redstone is red because of the light it gives off as it carries a signal.");
        desk.then(() -> test.click(test.screen(DesktopScreen.class).startButtonX() + INTO_THE_SEARCH,
                        test.screen(DesktopScreen.class).startButtonY()))
                .then(() -> test.type("why is redstone red"))
                .then(() -> test.key(GLFW.GLFW_KEY_ENTER))
                .until(() -> desk.provider().asked().size() == 1, "the agent to be asked", () -> "it was not");
        // The answer comes in its own time, a few letters after others.
        test.then(A_MOMENT, () -> { });
        desk.shot("autopilot-answers");
    }
}
