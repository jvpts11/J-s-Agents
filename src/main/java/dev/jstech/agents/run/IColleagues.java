/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.model.Budget;
import dev.jstech.agents.talk.ToolSpec;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** The other agents of the computer one works on, whom it asks for something as it would a helper. */
@FunctionalInterface
public interface IColleagues {

    /** For an agent with nobody beside it. */
    IColleagues NONE = name -> Optional.empty();

    /** The one of that name, or empty when no agent of this computer is called so or none could answer. */
    Optional<Colleague> called(String name);

    /**
     * Another agent, ready to be asked.
     *
     * @param shown  its name, as every screen shows it
     * @param told   what its model is told of it
     * @param tools  what it may do meanwhile
     * @param brain  what answers for it
     * @param hands  what it does things with
     * @param budget what its answer may take
     * @param sees   whether it is the one to look at pictures, which are then handed on with what it is asked
     */
    record Colleague(String shown, Supplier<String> told, List<ToolSpec> tools, IBrain brain, IHands hands,
                     Budget budget, boolean sees) {
    }
}
