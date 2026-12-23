/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.fake.FakeProvider;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.WireFormat;
import dev.jstech.agents.yard.AgentsYard;
import dev.jstech.computers.ComputingModule;
import dev.jstech.computers.api.machine.Computers;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.client.os.DesktopScreen;
import dev.jstech.computers.host.IHostAddress;
import dev.jstech.testkit.client.ClientTestHelper;
import dev.jstech.testkit.gametest.ScenarioBuilder;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.lwjgl.glfw.GLFW;

/**
 * A player at the desk of a yard, a model loaded and a provider of the test's behind it: the steps every client test
 * of the agents begins with, and the ways it clicks and types on the desktop.
 */
final class Desk {

    private final ClientTestHelper test;
    private final FakeProvider fake = new FakeProvider();

    static final int SETTLE = 6;
    static final int WAIT = 400;
    static final String KEY = "sk-the-players-own";
    private static final int BOOT = 2_400;
    private static final String TERMINAL = "Megashell";

    Desk(final ClientTestHelper test) {
        this.test = test;
        test.afterTest(() -> {
            fake.close();
            Links.book().load();
        });
    }

    /** The provider the player set for the model, which says what the test tells it to. */
    FakeProvider provider() {
        return fake;
    }

    /** Builds the yard, loads those models and sits the player down, their provider set for each of them. */
    Desk sits(final String... models) {
        final AgentsYard[] yard = new AgentsYard[1];
        test.thenServer(0, level -> {
                    final ScenarioBuilder world = ScenarioBuilder.at(level, test.abs(BlockPos.ZERO));
                    yard[0] = AgentsYard.build(world);
                    world.setBlock(AgentsYard.MONITOR, ComputingModule.MONITOR.get().defaultBlockState()
                            .setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
                })
                .thenTeleport(SETTLE, AgentsYard.SEAT, Direction.WEST)
                .thenWaitUntilServer(level -> yard[0].stands(), BOOT, "the computer to come up on its network",
                        level -> "it is not up");
        for (final String id : models) {
            final AgentModel model = AgentModels.of(id).orElseThrow();
            test.thenServer(0, level -> yard[0].load(model))
                    .thenWaitUntilServer(level -> yard[0].loaded(model) != null, BOOT, model.shown() + " to load",
                            level -> "it is not loaded");
        }
        test.then(0, () -> {
                    Links.book().accepted(true);
                    for (final String id : models) {
                        final AgentModel model = AgentModels.of(id).orElseThrow();
                        Links.book().own(model, new Provider(model.brand() == Brand.BRENT ? WireFormat.ANTHROPIC
                                : WireFormat.OPENAI, fake.url(), KEY, "a-real-model", ""));
                    }
                })
                .thenRightClick(SETTLE, AgentsYard.MONITOR)
                .thenAwaitScreen(DesktopScreen.class, BOOT)
                .then(SETTLE, () -> test.mc().getToasts().clear());
        return this;
    }

    /** Opens the agent's window from the desktop's menu of programs, and waits for it to know its computer. */
    Desk opens(final Brand brand) {
        test.then(SETTLE, () -> launch(brand.shown()))
                .thenWaitUntil(() -> Opened.window() != null && Opened.window().session().link().standing()
                        .isPresent(), WAIT, brand.shown() + " to open");
        return this;
    }

    /** Opens the system's terminal and types that line. */
    Desk types(final String line) {
        test.then(SETTLE, () -> launch(TERMINAL))
                .then(SETTLE * 2, () -> test.type(line))
                .then(1, () -> test.key(GLFW.GLFW_KEY_ENTER));
        return this;
    }

    Desk then(final Runnable does) {
        test.then(SETTLE, does);
        return this;
    }

    Desk until(final BooleanSupplier is, final String what, final Supplier<String> otherwise) {
        test.thenWaitUntil(is, WAIT, what, otherwise);
        return this;
    }

    /** Looks at what a player would see now. */
    Desk shot(final String name) {
        test.then(1, () -> test.mc().getToasts().clear());
        test.thenScreenshot(SETTLE, name);
        return this;
    }

    /** Asks the server's side of the computer that. */
    Desk server(final Predicate<IComputer> is, final String what) {
        test.thenWaitUntilServer(level -> is.test(computer(level)), WAIT, what, level -> "it is not so");
        return this;
    }

    /** Clicks the words of the window opened last that hold {@code words}. */
    Desk clicks(final String words) {
        test.then(SETTLE, () -> {
            final int[] at = Opened.window().find(words).orElse(null);
            test.assertTrue(at != null, "\"" + words + "\" is in the window");
            final DesktopScreen desktop = test.screen(DesktopScreen.class);
            test.click(desktop.desktopX() + at[0] * desktop.desktopScale() + 0.5,
                    desktop.desktopY() + at[1] * desktop.desktopScale() + 0.5);
        });
        return this;
    }

    /** The computer, on the server's side. */
    IComputer computer(final ServerLevel level) {
        return Computers.at(level, host()).orElseThrow();
    }

    IHostAddress host() {
        return IHostAddress.of(test.abs(AgentsYard.COMPUTER));
    }

    ClientTestHelper test() {
        return test;
    }

    static boolean serves(final AgentModel model) {
        return Opened.window().session().link().serving(model).isPresent();
    }

    private void launch(final String label) {
        final DesktopScreen desktop = test.screen(DesktopScreen.class);
        test.click(desktop.startButtonX(), desktop.startButtonY());
        final int item = desktop.launcherLabels().indexOf(label);
        test.assertTrue(item >= 0, "the menu lists " + label + ": " + desktop.launcherLabels());
        test.click(desktop.startMenuItemX(item), desktop.startMenuItemY(item));
    }
}
