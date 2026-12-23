/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.model;

/**
 * One of the agents' models: a file found in the world, which a machine of the network loads into its memory and the
 * agents answer with.
 *
 * @param id         its name in ids and files
 * @param shown      its name as every list shows it, a brand of the game's world
 * @param brand      whose it is
 * @param parameters how many parameters it has, which is what it weighs: two bytes each
 * @param window     the longest context window it takes, in tokens
 * @param grade      how large it is for what it can be asked to do
 * @param nature     what it is told of itself, on top of what every model of its agent is
 */
public record AgentModel(String id, String shown, Brand brand, long parameters, long window, Grade grade,
                         String nature) {

    /* A conversation takes of its machine a token a tick for each million parameters the model has. */
    private static final long PARAMETERS_PER_TOKEN = 1_000_000L;

    /** The tokens a tick one conversation holds of the machine the model is loaded on. */
    public long tokens() {
        return Math.max(1L, parameters / PARAMETERS_PER_TOKEN);
    }

    /** Its name where there is little room, without its line's: {@code Big-Chungus} of {@code GFT-6.9-Big-Chungus}. */
    public String brief() {
        return switch (brand) {
            case BRENT -> shown;
            case GFT -> shown.substring(shown.indexOf('-', shown.indexOf('-') + 1) + 1);
            case ORION -> shown.substring(shown.indexOf('-') + 1);
        };
    }
}
