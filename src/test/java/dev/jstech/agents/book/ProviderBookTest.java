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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProviderBookTest {

    private static final AgentModel MASTERPIECE = AgentModels.of("masterpiece").orElseThrow();
    private static final AgentModel ODE = AgentModels.of("ode").orElseThrow();
    private static final Provider MINE = new Provider(WireFormat.OPENAI, "https://api.example.com", "sk-\"quoted\"",
            "a-real-model", "");

    @TempDir
    private Path folder;
    private Path home;
    private Path mine;
    private Path servers;

    @BeforeEach
    void open() {
        home = folder.resolve("home");
        mine = folder.resolve("jsagents-client.toml");
        servers = folder.resolve("jsagents-server.toml");
    }

    @Test
    void load_writesAFileThatSaysWhatItIsAndSetsNothing() throws IOException {
        final ProviderBook book = player();
        assertTrue(book.load());
        assertTrue(Files.readString(mine).contains("[brent.masterpiece]"));
        assertTrue(book.ready().isEmpty());
    }

    @Test
    void save_isReadBackAsItWasAndLeavesNoKeyInTheGamesFolder() throws IOException {
        final ProviderBook book = player();
        book.own(MASTERPIECE, MINE);
        book.save();
        final ProviderBook again = player();
        again.load();
        assertEquals(MINE, again.of(MASTERPIECE));
        assertEquals(Provider.NONE, again.of(ODE));
        assertEquals(List.of("masterpiece"), again.ready());
        assertFalse(Files.readString(mine).contains("sk-"), "what a modpack is made of holds no key");
        assertTrue(Files.readString(home.resolve(KeyRing.FILE)).contains("sk-"));
    }

    @Test
    void load_movesAKeyOutOfTheGamesFolder() throws IOException {
        Files.writeString(mine, "accepted = true\n[brent.ode]\nformat = \"openai\"\nurl = \"https://a.example.com\"\n"
                + "key = \"sk-old\"\nmodel = \"m\"\n");
        final ProviderBook book = player();
        book.load();
        assertEquals("sk-old", book.of(ODE).key());
        assertFalse(Files.readString(mine).contains("sk-old"));
        assertFalse(Files.readString(mine).contains("accepted"), "a yes that came with a file is nobody's");
    }

    @Test
    void key_isGivenForNoAddressButItsOwn() {
        final ProviderBook book = player();
        book.own(ODE, MINE);
        book.save();
        // A pack's settings, or a slip, point the same model somewhere else.
        final KeyRing ring = new KeyRing(home);
        ring.load();
        assertEquals("", ring.key("https://evil.example.com", "ode"));
        assertEquals(MINE.key(), ring.key("https://api.example.com", "ode"));
    }

    @Test
    void sharing_putsOneProviderBehindEveryModelOfAnAgent() {
        final ProviderBook book = player();
        book.shared(Brand.BRENT, MINE);
        book.sharing(Brand.BRENT, true);
        book.save();
        final ProviderBook again = player();
        again.load();
        assertEquals(MINE, again.of(ODE));
        assertEquals(Provider.NONE, again.own(ODE));
        assertEquals(5, again.ready().size());
    }

    @Test
    void server_readsItsLimitsAndHoldsThemToTheirBounds() throws IOException {
        Files.writeString(servers, "questions_an_hour = 99999999\ntokens_an_hour = \"5_000\"\n");
        final ProviderBook book = ProviderBook.ofServer(folder);
        book.load();
        assertEquals(ProviderBook.MOST_QUESTIONS, book.questionsAnHour());
        assertEquals(5_000L, book.tokensAnHour());
        assertEquals(0L, book.allTokensAnHour());
    }

    @Test
    void load_leavesAFileThatDoesNotReadAsItIs() throws IOException {
        Files.writeString(mine, "[brent\nkey = sk-oops");
        final ProviderBook book = player();
        assertFalse(book.load());
        assertTrue(book.ready().isEmpty());
        assertEquals("[brent\nkey = sk-oops", Files.readString(mine));
    }

    @Test
    void load_ofABrokenFileKeepsWhatWasReadBefore() throws IOException {
        Files.writeString(servers, "wakes_an_hour = 7\nquestions_an_hour = 5\n");
        final ProviderBook book = ProviderBook.ofServer(folder);
        assertTrue(book.load());
        Files.writeString(servers, "wakes_an_hour = = 7");
        assertFalse(book.load());
        assertEquals(7, book.wakesAnHour());
        assertEquals(5, book.questionsAnHour());
        assertEquals(1, book.wrong().size());
    }

    @Test
    void load_ofABrokenFileAtTheStartLetsNoAgentWork() throws IOException {
        Files.writeString(servers, "wakes_an_hour = = 0");
        final ProviderBook book = ProviderBook.ofServer(folder);
        assertFalse(book.load());
        assertEquals(0, book.wakesAnHour(), "whoever wrote it may have forbidden it");
    }

    @Test
    void provider_neverSaysItsKey() {
        assertFalse(MINE.toString().contains("sk-"));
    }

    private ProviderBook player() {
        final KeyRing ring = new KeyRing(home);
        ring.load();
        return ProviderBook.ofPlayer(folder, ring);
    }
}
