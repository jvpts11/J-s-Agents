/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.WireFormat;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProviderBookTest {

    private static final AgentModel MASTERPIECE = AgentModels.of("masterpiece").orElseThrow();
    private static final AgentModel ODE = AgentModels.of("ode").orElseThrow();
    private static final Provider MINE = new Provider(WireFormat.OPENAI, "https://api.example.com", "sk-\"quoted\"",
            "a-real-model", "");

    @TempDir
    private Path folder;

    @Test
    void load_writesAFileThatSaysWhatItIsAndSetsNothing() throws IOException {
        final ProviderBook book = book(ProviderBook.Side.PLAYER);
        book.load();

        final String text = Files.readString(folder.resolve("jsagents-client.toml"));
        assertTrue(text.contains("[brent.masterpiece]") && text.contains("give this file to nobody"));
        assertFalse(book.accepted());
        assertTrue(book.ready().isEmpty());
    }

    @Test
    void save_isReadBackAsItWas() {
        final ProviderBook book = book(ProviderBook.Side.PLAYER);
        book.own(MASTERPIECE, MINE);
        book.accepted(true);
        book.autopilot("ode");
        book.save();

        final ProviderBook again = book(ProviderBook.Side.PLAYER);
        again.load();

        assertEquals(MINE, again.of(MASTERPIECE));
        assertEquals(Provider.NONE, again.of(ODE));
        assertTrue(again.accepted());
        assertEquals("ode", again.autopilot());
        assertEquals(List.of("masterpiece"), again.ready());
    }

    @Test
    void sharing_putsOneProviderBehindEveryModelOfAnAgent() {
        final ProviderBook book = book(ProviderBook.Side.PLAYER);
        book.shared(Brand.BRENT, MINE);
        book.sharing(Brand.BRENT, true);
        book.save();

        final ProviderBook again = book(ProviderBook.Side.PLAYER);
        again.load();

        assertEquals(MINE, again.of(ODE));
        assertEquals(Provider.NONE, again.own(ODE));
        assertEquals(5, again.ready().size());
    }

    @Test
    void server_readsItsLimitAndHoldsItToItsBounds() throws IOException {
        Files.writeString(folder.resolve("jsagents-server.toml"), "questions_an_hour = 99999999\n");
        final ProviderBook book = book(ProviderBook.Side.SERVER);

        book.load();

        assertEquals(ProviderBook.MOST_QUESTIONS, book.questionsAnHour());
    }

    @Test
    void load_leavesAFileThatDoesNotReadAsItIs() throws IOException {
        final Path file = folder.resolve("jsagents-client.toml");
        Files.writeString(file, "[brent\nkey = sk-oops");
        final ProviderBook book = book(ProviderBook.Side.PLAYER);

        book.load();

        assertTrue(book.ready().isEmpty());
        assertEquals("[brent\nkey = sk-oops", Files.readString(file));
    }

    @Test
    void provider_neverSaysItsKey() {
        assertFalse(MINE.toString().contains("sk-"));
    }

    private ProviderBook book(final ProviderBook.Side side) {
        return new ProviderBook(folder, side);
    }
}
