/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.model.Brand;
import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;
import java.util.List;

/**
 * What an agent's window says before anything is asked, under its greeting: a line of the agent's own, and three things
 * one may begin with.
 *
 * @param under  the line under the greeting
 * @param starts what one may begin with
 */
@TextHolder
public record StartTexts(TextKey under, List<Start> starts) {

    private static final TextKey BRENT_UNDER = TextKey.of("jsagents.start.brent",
            "What shall we put into words today?");
    private static final TextKey BRENT_PAGE = TextKey.of("jsagents.start.brent.page", "Write a page");
    private static final TextKey BRENT_PAGE_DETAIL = TextKey.of("jsagents.start.brent.page.detail", "for the intranet");
    private static final TextKey BRENT_PAGE_WORDS = TextKey.of("jsagents.start.brent.page.words",
            "Write a page for the intranet that shows ");
    private static final TextKey BRENT_PROGRAM = TextKey.of("jsagents.start.brent.program", "Fix a program");
    private static final TextKey BRENT_PROGRAM_DETAIL = TextKey.of("jsagents.start.brent.program.detail",
            "that will not build");
    private static final TextKey BRENT_PROGRAM_WORDS = TextKey.of("jsagents.start.brent.program.words",
            "This program does not build. Find out why and fix it: ");
    private static final TextKey BRENT_FOLDER = TextKey.of("jsagents.start.brent.folder", "Read a folder");
    private static final TextKey BRENT_FOLDER_DETAIL = TextKey.of("jsagents.start.brent.folder.detail", "file by file");
    private static final TextKey BRENT_FOLDER_WORDS = TextKey.of("jsagents.start.brent.folder.words",
            "Read this folder and tell me what each file is for.");
    private static final TextKey GFT_UNDER = TextKey.of("jsagents.start.gft",
            "Great to see you. What a brilliant desktop.");
    private static final TextKey GFT_PICTURE = TextKey.of("jsagents.start.gft.picture", "Make a picture");
    private static final TextKey GFT_PICTURE_DETAIL = TextKey.of("jsagents.start.gft.picture.detail",
            "to hang or to keep");
    private static final TextKey GFT_PICTURE_WORDS = TextKey.of("jsagents.start.gft.picture.words",
            "Make a picture of ");
    private static final TextKey GFT_CODE = TextKey.of("jsagents.start.gft.code", "Write code");
    private static final TextKey GFT_CODE_DETAIL = TextKey.of("jsagents.start.gft.code.detail", "that runs here");
    private static final TextKey GFT_CODE_WORDS = TextKey.of("jsagents.start.gft.code.words", "Write a program that ");
    private static final TextKey GFT_CHEER = TextKey.of("jsagents.start.gft.cheer", "Cheer me up");
    private static final TextKey GFT_CHEER_DETAIL = TextKey.of("jsagents.start.gft.cheer.detail", "in one line");
    private static final TextKey GFT_CHEER_WORDS = TextKey.of("jsagents.start.gft.cheer.words",
            "Tell me something cheerful about my base.");
    private static final TextKey ORION_UNDER = TextKey.of("jsagents.start.orion", "Show me your screen, or just ask.");
    private static final TextKey ORION_SCREEN = TextKey.of("jsagents.start.orion.screen", "See my screen");
    private static final TextKey ORION_SCREEN_DETAIL = TextKey.of("jsagents.start.orion.screen.detail",
            "and what is on it");
    private static final TextKey ORION_SCREEN_WORDS = TextKey.of("jsagents.start.orion.screen.words",
            "What is on my screen?");
    private static final TextKey ORION_MISTAKE = TextKey.of("jsagents.start.orion.mistake", "Find a mistake");
    private static final TextKey ORION_MISTAKE_DETAIL = TextKey.of("jsagents.start.orion.mistake.detail",
            "in what is open");
    private static final TextKey ORION_MISTAKE_WORDS = TextKey.of("jsagents.start.orion.mistake.words",
            "Find the mistake in what is open on my screen.");
    private static final TextKey ORION_IDEA = TextKey.of("jsagents.start.orion.idea", "Find an idea");
    private static final TextKey ORION_IDEA_DETAIL = TextKey.of("jsagents.start.orion.idea.detail",
            "for the next room");
    private static final TextKey ORION_IDEA_WORDS = TextKey.of("jsagents.start.orion.idea.words",
            "Give me an idea for the next room of my base.");

    private static final StartTexts BRENT = new StartTexts(BRENT_UNDER, List.of(
            new Start("FILE", BRENT_PAGE, BRENT_PAGE_DETAIL, BRENT_PAGE_WORDS),
            new Start("TERMINAL", BRENT_PROGRAM, BRENT_PROGRAM_DETAIL, BRENT_PROGRAM_WORDS),
            new Start("FOLDER", BRENT_FOLDER, BRENT_FOLDER_DETAIL, BRENT_FOLDER_WORDS)));
    private static final StartTexts GFT = new StartTexts(GFT_UNDER, List.of(
            new Start("IMAGE", GFT_PICTURE, GFT_PICTURE_DETAIL, GFT_PICTURE_WORDS),
            new Start("TERMINAL", GFT_CODE, GFT_CODE_DETAIL, GFT_CODE_WORDS),
            new Start("CHAT", GFT_CHEER, GFT_CHEER_DETAIL, GFT_CHEER_WORDS)));
    private static final StartTexts ORION = new StartTexts(ORION_UNDER, List.of(
            new Start("SCREEN", ORION_SCREEN, ORION_SCREEN_DETAIL, ORION_SCREEN_WORDS),
            new Start("LENS", ORION_MISTAKE, ORION_MISTAKE_DETAIL, ORION_MISTAKE_WORDS),
            new Start("SPARK", ORION_IDEA, ORION_IDEA_DETAIL, ORION_IDEA_WORDS)));

    /**
     * Something to begin with.
     *
     * @param picture the name of its small picture
     * @param title   what it is
     * @param detail  a little more of it
     * @param words   what it writes in the box, for the player to go on with or to send
     */
    public record Start(String picture, TextKey title, TextKey detail, TextKey words) {
    }

    public static StartTexts of(final Brand brand) {
        return switch (brand) {
            case BRENT -> BRENT;
            case GFT -> GFT;
            case ORION -> ORION;
        };
    }
}
