/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.duty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jstech.agents.model.Effort;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DutyTest {

    private static final Duty KEEPER = new Duty(UUID.randomUUID(), "stock-keeper",
            "Look at the iron.\nSend what is over.", 10, Hears.MINE,
            List.of("iql query", "iql send 'base b'"), List.of("C:/shop"), "ode", Effort.MEDIUM, "", false);

    @Test
    void read_givesBackWhatWasWritten() {
        assertEquals(Optional.of(KEEPER), Duty.read(KEEPER.json().toString()));
        assertEquals(Optional.empty(), Duty.read("{}"));
        assertEquals(Optional.empty(), Duty.read("not json"));
        assertEquals(Optional.empty(), Duty.read(KEEPER.json().toString().replace("[\"C:/shop\"]", "\"C:/shop\"")));
        assertEquals(Optional.empty(), Duty.read("[".repeat(100_000)));
        final Duty bare = Duty.read("{\"id\":\"" + KEEPER.id() + "\"}").orElseThrow();
        assertEquals(Hears.NOBODY, bare.hears(), "what it does not say is as little as it can be");
        assertTrue(!bare.byServer() && bare.commands().isEmpty() && !bare.known());
    }

    @Test
    void wrong_saysWhatWouldNotWork() {
        assertEquals(Optional.empty(), KEEPER.wrong());
        for (final Duty bad : List.of(named("Stock Keeper"), named(""), named("-keeper"), named("a".repeat(33)),
                named("brent"), every(-1, true), every(2_000, true), every(0, false), model("none"),
                typing("iql"), typing("dir", "SQL"), typing("iql send"), typing("sudo"), in("/"), in("C:/"),
                in("~"))) {
            assertTrue(bad.wrong().isPresent(), bad.toString());
        }
        assertEquals(Optional.empty(), every(0, true).wrong());
        assertEquals(Optional.empty(), named("k9").wrong());
    }

    private static Duty in(final String folder) {
        return new Duty(KEEPER.id(), KEEPER.name(), KEEPER.instructions(), KEEPER.every(), Hears.MINE,
                KEEPER.commands(), List.of(folder), KEEPER.model(), KEEPER.effort(), "", false);
    }

    private static Duty named(final String name) {
        return new Duty(KEEPER.id(), name, KEEPER.instructions(), KEEPER.every(), Hears.MINE, KEEPER.commands(),
                KEEPER.folders(), KEEPER.model(), KEEPER.effort(), "", false);
    }

    private static Duty every(final int minutes, final boolean letters) {
        return new Duty(KEEPER.id(), KEEPER.name(), KEEPER.instructions(), minutes, letters ? Hears.ANYBODY : Hears.NOBODY, KEEPER.commands(),
                KEEPER.folders(), KEEPER.model(), KEEPER.effort(), "", false);
    }

    private static Duty typing(final String... commands) {
        return new Duty(KEEPER.id(), KEEPER.name(), KEEPER.instructions(), KEEPER.every(), Hears.MINE, List.of(commands),
                KEEPER.folders(), KEEPER.model(), KEEPER.effort(), "", false);
    }

    private static Duty model(final String id) {
        return new Duty(KEEPER.id(), KEEPER.name(), KEEPER.instructions(), KEEPER.every(), Hears.MINE, KEEPER.commands(),
                KEEPER.folders(), id, KEEPER.effort(), "", false);
    }
}
