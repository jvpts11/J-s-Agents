/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import dev.jstech.agents.model.Brand;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.machine.IProgramWork;

/** What an agent's program for the terminal does on its computer with nobody at it: keeps the deployed ones at work. */
public record DutyWork(Brand brand) implements IProgramWork {

    /* What each holds of the computer's memory, asleep or awake. */
    private static final int EACH = 24;

    @Override
    public void tick(final IComputer computer) {
        AgentsServer.guarded(() -> AgentsServer.now().ifPresent(server -> server.duties().tick(computer, brand)));
    }

    @Override
    public int memoryMb(final IComputer computer) {
        return AgentsServer.now().map(server -> server.duties().on(computer, brand) * EACH).orElse(0);
    }
}
