/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.NativeImage;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.link.Pictures;
import dev.jstech.agents.client.window.AgentWindow;
import dev.jstech.agents.fake.FakeProvider;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Entry;
import dev.jstech.computers.api.machine.PaintPicture;
import dev.jstech.testkit.client.ClientTest;
import dev.jstech.testkit.client.ClientTestHelper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Random;
import org.lwjgl.glfw.GLFW;

/** The agents' windows on a desktop, as a player uses them. */
public final class WindowClientTests {

    private static final String FOLDER = "C:/Users/Public/Documents";
    private static final String PAGE = """
            @page "/"
            <h1>Our stock</h1>
            @foreach (StockInfo row in Network.Stock()) {
                <p>@row.Item: @row.Amount</p>
            }
            """;
    private static final String MOON = """
            sky #0b1030 #6b4a7a
            circle 92 20 10 #f4efd0
            circle 88 18 9 #1d1d44
            rect 0 52 128 20 #1c3a2a
            rect 20 34 22 20 #6d5236
            poly #8a3030 16 34 46 34 31 22
            rect 28 42 6 12 #2c1e12
            rect 35 38 5 5 #ffd76a
            rect 60 40 30 14 #8d949c
            rect 64 44 4 4 #5fe07a
            rect 72 44 4 4 #ef6a5a
            dots #ffffff 10 8 24 14 40 6 57 12 70 5 110 9 120 18 104 30
            """;

    private WindowClientTests() {
    }

    /** Brent asks before it writes a file, writes it on a yes, and the conversation is there again later. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brent_asksThenWritesAndIsKept(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode").opens(Brand.BRENT);
        desk.provider().asks("I'll add a page that asks the network what there is.", new FakeProvider.Act("write_file",
                        "{\"path\":\"sales.blz\",\"content\":" + quoted(PAGE) + "}"))
                .says("Done: **sales.blz** lists what the network holds, a line for each item. Open it in the browser"
                        + " to see it.");
        desk.until(() -> Desk.serves(Opened.window().session().model()), "the model to be served",
                        () -> Opened.window().session().link().standing().toString())
                .shot("brent-empty")
                .then(() -> test.type("Make a page that shows what we have, please"))
                .shot("brent-typed")
                .then(() -> test.key(GLFW.GLFW_KEY_ENTER))
                .until(() -> Opened.window().session().run().wanted().isPresent(), "Brent to ask",
                        WindowClientTests::told)
                .shot("brent-asks")
                .then(() -> test.assertTrue(desk.provider().asked().size() == 1, "and nothing goes on meanwhile"))
                .clicks(AgentTexts.say(AgentTexts.YES))
                .until(WindowClientTests::idle, "the answer to be over", WindowClientTests::told)
                .server(computer -> computer.files().read("C:/Users/Public/sales.blz").content().equals(PAGE),
                        "the file to be on the disk")
                .shot("brent-done")
                .server(computer -> computer.files().exists("C:/Users/Public/.brent/index.json"),
                        "the conversation to be kept")
                .then(() -> test.assertTrue(desk.provider().last().header("x-api-key").equals(Desk.KEY),
                        "the player's own key was used"))
                .clicks(AgentTexts.say(AgentTexts.NEW_CHAT))
                .then(() -> test.assertTrue(Opened.window().session().entries().isEmpty(), "a new one is empty"))
                .shot("brent-new-chat")
                .clicks("Make a page")
                .until(() -> Opened.window().session().entries().size() >= 3, "the conversation to come back",
                        WindowClientTests::told)
                .shot("brent-again");
    }

    /** Two windows of the same agent on one computer, each with its own talk: both are in the list afterwards. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brent_keepsTheTalksOfBothItsWindows(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode").opens(Brand.BRENT);
        final AgentWindow[] first = new AgentWindow[1];
        desk.provider().says("Hello from the first.").says("Hello from the second.");
        desk.until(() -> Desk.serves(Opened.window().session().model()), "the model to be served",
                        () -> Opened.window().session().link().standing().toString())
                .then(() -> {
                    first[0] = Opened.window();
                    Opened.forget();
                })
                .opens(Brand.BRENT)
                .then(() -> test.assertTrue(first[0] != Opened.window(), "a second window is another one"))
                .then(() -> first[0].say("The first talk"))
                .until(() -> desk.provider().asked().size() == 1 && !first[0].session().run().busy(),
                        "the first to be answered", WindowClientTests::told)
                .then(() -> Opened.window().say("The second talk"))
                .until(() -> desk.provider().asked().size() == 2 && idle(), "the second to be answered",
                        WindowClientTests::told)
                .server(computer -> {
                    final String index = computer.files().read("C:/Users/Public/.brent/index.json").content();
                    return index.contains("The first talk") && index.contains("The second talk");
                }, "both talks to be in the list");
    }

    /** GFT draws, and what it drew is saved and hung on the desktop. */
    @ClientTest(timeoutTicks = 9_000)
    public static void gft_drawsAndItHangsOnTheDesktop(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("gft_tiny").opens(Brand.GFT);
        desk.provider().asks("One base at night, coming up!", new FakeProvider.Act("make_picture",
                        "{\"name\":\"base-at-night\",\"description\":\"a base at night\",\"wide\":true,\"drawing\":"
                                + quoted(MOON) + "}"))
                .says("There it is: your base, with its lights on.");
        desk.until(() -> Desk.serves(Opened.window().session().model()), "the model to be served",
                        () -> Opened.window().session().link().standing().toString())
                .shot("gft-empty")
                .then(() -> Opened.window().say("Draw my base at night"))
                .until(() -> idle() && Opened.window().session().entries().stream()
                        .anyMatch(Entry.Drew.class::isInstance), "the picture to be drawn", WindowClientTests::told)
                .shot("gft-picture")
                .clicks(AgentTexts.say(AgentTexts.SAVE_PICTURE))
                .server(computer -> computer.files().exists("C:/Users/Public/Pictures/GFT/base-at-night."
                        + PaintPicture.EXTENSION), "the picture to be saved")
                .clicks(AgentTexts.say(AgentTexts.WALLPAPER))
                .shot("gft-wallpaper")
                .clicks(AgentTexts.say(AgentTexts.IMAGES))
                .shot("gft-images")
                .clicks(AgentTexts.say(AgentTexts.LIBRARY))
                .shot("gft-library");
    }

    /** Orion sees the screen once the player shares it, and not before. */
    @ClientTest(timeoutTicks = 9_000)
    public static void orion_seesTheScreenOnceItIsShared(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("orion_nano").opens(Brand.ORION);
        desk.provider().says("I cannot see anything yet.").says("I see a desktop, with my own window in the middle.");
        desk.until(() -> Desk.serves(Opened.window().session().model()), "the model to be served",
                        () -> Opened.window().session().link().standing().toString())
                .shot("orion-empty")
                .then(() -> Opened.window().say("What is on my screen?"))
                .until(WindowClientTests::idle, "the answer to be over", WindowClientTests::told)
                .then(() -> test.assertTrue(!desk.provider().last().body().toString().contains("data:image"),
                        "no picture goes unasked"))
                .clicks(AgentTexts.say(AgentTexts.SHARE))
                .then(() -> Opened.window().say("And now?"))
                .until(() -> desk.provider().asked().size() == 2 && idle(), "the answer to be over",
                        WindowClientTests::told)
                .then(() -> test.assertTrue(desk.provider().last().body().toString().contains("data:image/png;base64,"),
                        "the picture goes with the question"))
                .shot("orion-sees");
    }

    /** A screen of many colours is a large file, larger than the game reads from memory in one piece. */
    @ClientTest
    public static void picture_ofAnySizeIsRead(final ClientTestHelper test) {
        test.then(0, () -> {
            final int side = 400;
            final Random colours = new Random(7L);
            try (NativeImage noise = new NativeImage(side, side, false)) {
                for (int at = 0; at < side * side; at++) {
                    noise.setPixelRGBA(at % side, at / side, 0xFF << 24 | colours.nextInt(0x1000000));
                }
                final byte[] file = noise.asByteArray();
                test.assertTrue(file.length > 64 * 1024, "it is a large one: " + file.length);
                test.assertTrue(Pictures.read(file).isPresent(), "and it is read");
            } catch (final IOException broken) {
                throw new UncheckedIOException(broken);
            }
        });
    }

    /** A project is a folder with what Brent keeps to in it: its files beside the conversation, its rules told. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brent_worksInAProject(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode");
        desk.provider().says("Two files. The page asks the network, and the program prints a line.");
        test.thenServer(0, level -> {
            desk.computer(level).files().makeFolder(FOLDER + "/shop");
            desk.computer(level).files().write(FOLDER + "/shop/sales.blz", PAGE);
            desk.computer(level).files().write(FOLDER + "/shop/Stock.sgs", "using System.IO.*;\n");
        });
        desk.opens(Brand.BRENT)
                .until(() -> Desk.serves(Opened.window().session().model()), "the model to be served",
                        () -> Opened.window().session().link().standing().toString())
                .clicks("+")
                .then(() -> test.type("Shop"))
                .then(() -> test.key(GLFW.GLFW_KEY_TAB))
                .then(() -> test.key(GLFW.GLFW_KEY_END))
                .then(() -> test.type("/Documents/shop"))
                .then(() -> test.key(GLFW.GLFW_KEY_TAB))
                .then(() -> test.type("Prices are in emeralds."))
                .shot("brent-project-form")
                .clicks(AgentTexts.say(AgentTexts.SAVE))
                .shot("brent-project")
                .then(() -> Opened.window().say("What is in this project?"))
                .until(() -> desk.provider().asked().size() == 1 && idle(), "the answer to be over",
                        WindowClientTests::told)
                .then(() -> test.assertTrue(desk.provider().last().body().toString()
                        .contains("Prices are in emeralds."), "it is told what the player wrote"))
                .shot("brent-project-talk");
    }

    private static boolean idle() {
        final AgentRun run = Opened.window().session().run();
        return !run.busy() && !run.entries().isEmpty();
    }

    private static String told() {
        final AgentRun run = Opened.window().session().run();
        return run.state() + " " + run.entries();
    }

    static String quoted(final String text) {
        return new JsonPrimitive(text).toString();
    }
}
