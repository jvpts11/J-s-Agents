/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.content;

import dev.jstech.agents.model.Brand;
import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;
import java.util.Map;

/** What the agents' programs are called and what each does, where a computer lists its programs. */
@TextHolder
final class ProgramTexts {

    private static final TextKey BRENT = TextKey.of("program.jsagents.brent", "Brent");
    private static final TextKey BRENT_DOES = TextKey.of("program.jsagents.brent.desc",
            "Chats, writes and works on projects: the most careful of the three.");
    private static final TextKey GFT = TextKey.of("program.jsagents.gft", "GFT");
    private static final TextKey GFT_DOES = TextKey.of("program.jsagents.gft.desc",
            "Chats, and makes pictures for the desktop and for Paint.");
    private static final TextKey ORION = TextKey.of("program.jsagents.orion", "Orion");
    private static final TextKey ORION_DOES = TextKey.of("program.jsagents.orion.desc",
            "Chats, sees the screen when it is shared, and takes in the most at once.");
    private static final TextKey BRENT_CODE = TextKey.of("program.jsagents.brent_code", "Brent Code");
    private static final TextKey BRENT_CODE_DOES = TextKey.of("program.jsagents.brent_code.desc",
            "A coding agent for the terminal, with plans and helpers.");
    private static final TextKey TOME = TextKey.of("program.jsagents.tome", "tome");
    private static final TextKey TOME_DOES = TextKey.of("program.jsagents.tome.desc",
            "One request at the prompt, done and gone; it draws too.");
    private static final TextKey ORION_CLI = TextKey.of("program.jsagents.orion_cli", "Orion-CLI");
    private static final TextKey ORION_CLI_DOES = TextKey.of("program.jsagents.orion_cli.desc",
            "An agent for the terminal that sees the screen around it.");

    /** A program's name, and what it does. */
    record Says(TextKey name, TextKey does) {
    }

    private static final Map<Brand, Says> WINDOWS = Map.of(Brand.BRENT, new Says(BRENT, BRENT_DOES), Brand.GFT,
            new Says(GFT, GFT_DOES), Brand.ORION, new Says(ORION, ORION_DOES));
    private static final Map<Brand, Says> TERMINALS = Map.of(Brand.BRENT, new Says(BRENT_CODE, BRENT_CODE_DOES),
            Brand.GFT, new Says(TOME, TOME_DOES), Brand.ORION, new Says(ORION_CLI, ORION_CLI_DOES));

    private ProgramTexts() {
    }

    static Says window(final Brand brand) {
        return WINDOWS.get(brand);
    }

    static Says terminal(final Brand brand) {
        return TERMINALS.get(brand);
    }
}
