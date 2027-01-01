/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PermissionsTest {

    private Permissions permissions;

    @BeforeEach
    void open() {
        permissions = new Permissions("/home/player/shop");
    }

    @Test
    void asks_beforeEveryChangeAndEveryCommand() {
        assertTrue(permissions.asks(new Act.WriteFile("/home/player/shop/a.txt", "")));
        assertTrue(permissions.asks(new Act.EditFile("/home/player/shop/a.txt", "a", "b")));
        assertTrue(permissions.asks(new Act.MakeFolder("/home/player/shop/b")));
        assertTrue(permissions.asks(new Act.DeleteFile("/home/player/shop/a.txt")));
        assertTrue(permissions.asks(new Act.RunCommand("ls")));
        assertTrue(permissions.asks(new Act.SeeScreen()));
        assertTrue(permissions.asks(new Act.PresentPlan(List.of("one"))));
    }

    @Test
    void asks_beforeReadingOutsideTheFolderItWorksIn() {
        assertFalse(permissions.asks(new Act.ReadFile("/home/player/shop/Pages/Index.blz", 0, 0)));
        assertFalse(permissions.asks(new Act.ListFiles("/home/player/shop")));
        assertTrue(permissions.asks(new Act.ReadFile("/home/player/shop-secrets/a.txt", 0, 0)));
        assertTrue(permissions.asks(new Act.ReadFile("/home/player/shop/../diary.txt", 0, 0)));
        assertTrue(new Permissions("").asks(new Act.ReadFile("/a.txt", 0, 0)));
    }

    @Test
    void forGood_letsThroughOnlyTheCommandsNamed() {
        permissions.forGood(new Act.RunCommand("dir /s"));
        assertFalse(permissions.asks(new Act.RunCommand("dir notes")));
        assertTrue(permissions.asks(new Act.RunCommand("dir; rm -rf /")));
        assertTrue(permissions.asks(new Act.RunCommand("dir && rm x")));
        assertTrue(permissions.asks(new Act.RunCommand("rm x")));
        // Leave for what builds may be given too, and lasts no longer than the conversation.
        assertTrue(Permissions.canBeForGood(new Act.RunCommand("sigma build --check")));
    }

    @Test
    void forGood_neverCoversALineThatHidesAnother() {
        permissions.forGood(new Act.RunCommand("echo hello"));
        assertFalse(permissions.asks(new Act.RunCommand("echo hello")));
        assertTrue(permissions.asks(new Act.RunCommand("echo $(cat z)")));
        assertTrue(permissions.asks(new Act.RunCommand("echo hello > notes.txt")));
        assertFalse(Permissions.canBeForGood(new Act.RunCommand("echo $(rm x) > y")));
    }

    @Test
    void forGood_ofAnEditDoesNotCoverADelete() {
        permissions.forGood(new Act.EditFile("/home/player/shop/a.txt", "a", "b"));

        assertFalse(permissions.asks(new Act.WriteFile("/home/player/shop/b.txt", "")));
        assertTrue(permissions.asks(new Act.DeleteFile("/home/player/shop/a.txt")));
        assertFalse(Permissions.canBeForGood(new Act.DeleteFile("/a")));
    }

    @Test
    void words_areTheCommandsOfEveryPartOfALine() {
        assertEquals(Set.of("ls", "grep", "sudo rm"), CommandWords.of("ls -l | grep 'a;b' && sudo rm -rf /"));
        assertEquals(Set.of("echo"), CommandWords.of("echo \"unclosed ; rm x"));
        assertEquals(Set.of(), CommandWords.of("  "));
    }

    @Test
    void paths_areWorkedOutFromTheFolder() {
        assertEquals("/home/player/shop/a.txt", Paths.in("/home/player/shop", "a.txt"));
        assertEquals("/home/player/b.txt", Paths.in("/home/player/shop", "../b.txt"));
        assertEquals("C:/Users/x", Paths.in("C:/", "C:\\Users\\.\\x"));
        assertEquals("C:/a", Paths.in("C:/", "a"));
        assertEquals("~/a", Paths.in("/home/player", "~/a"));
        assertEquals("/home/steve/a", Paths.in("/home/player", "~/b/../a", "/home/steve"));
        assertEquals("Pages/Index.blz", Paths.from("/home/player/shop", "/home/player/shop/Pages/Index.blz"));
        assertEquals("/home/player/shop2/a", Paths.from("/home/player/shop", "/home/player/shop2/a"));
        assertEquals("/", Paths.tidy("/../.."));
    }

    @Test
    void folder_letsItWriteThereAndNowhereElse() {
        final Permissions leave = new Permissions("C:/agents/keeper");
        leave.folder("C:/agents/keeper");
        leave.commands(List.of("iql query", "IQL Send 'B'", CommandWords.HIDDEN));
        assertFalse(leave.asks(new Act.WriteFile("C:/agents/keeper/notes.md", "a")));
        assertTrue(leave.asks(new Act.WriteFile("C:/agents/keeper/../other/notes.md", "a")));
        assertTrue(leave.asks(new Act.EditFile("C:/shop.sgs", "a", "b")));
        assertFalse(leave.asks(new Act.RunCommand("iql QUERY items")));
        assertFalse(leave.asks(new Act.RunCommand("iql SEND 64 dirt TO NETWORK 'B'")));
        assertTrue(leave.asks(new Act.RunCommand("iql SEND 64 dirt TO NETWORK 'Thief'")));
        assertTrue(leave.asks(new Act.RunCommand("iql SEND ALL TO NETWORK 'B'")));
        assertTrue(leave.asks(new Act.RunCommand("iql SELECT 64 dirt")));
        assertTrue(leave.asks(new Act.RunCommand("iql QUERY items > all.txt")));
    }

    @Test
    void wary_leavesOnlyALookAtTheStockUntilThePlayerSpeaks() {
        final Permissions leave = new Permissions("C:/agents/keeper");
        leave.folder("C:/agents/keeper");
        leave.commands(List.of("iql query", "iql send 'b'"));
        leave.letters();
        leave.wary(true);
        assertFalse(leave.asks(new Act.RunCommand("iql QUERY items")));
        assertFalse(leave.asks(new Act.ReadFile("C:/agents/keeper/notes.md", 0, 0)));
        assertTrue(leave.asks(new Act.RunCommand("iql SEND 64 dirt TO NETWORK 'B'")));
        assertTrue(leave.asks(new Act.WriteFile("C:/agents/keeper/notes.md", "a")));
        assertTrue(leave.asks(new Act.AskAgent("other@pc", "pass it on")));
        leave.forGood(new Act.WriteFile("C:/agents/keeper/notes.md", "a"));
        assertFalse(leave.asks(new Act.WriteFile("C:/agents/keeper/notes.md", "b")), "what is said since counts");
        assertTrue(leave.asks(new Act.RunCommand("iql SEND 64 dirt TO NETWORK 'B'")));
        leave.wary(false);
        assertFalse(leave.asks(new Act.RunCommand("iql SEND 64 dirt TO NETWORK 'B'")));
    }

    @Test
    void mode_editsChangesFilesAndNothingElse() {
        permissions.mode(Mode.EDITS);
        assertFalse(permissions.asks(new Act.WriteFile("/home/player/shop/a.txt", "")));
        assertTrue(permissions.asks(new Act.DeleteFile("/home/player/shop/a.txt")));
        assertTrue(permissions.asks(new Act.RunCommand("sigma run Shop.sgs")));
        assertTrue(permissions.asks(new Act.WriteFile("/etc/hosts", "")));
        permissions.mode(Mode.ASK);
        assertTrue(permissions.asks(new Act.WriteFile("/home/player/shop/a.txt", "")));
    }

    @Test
    void mode_autoAsksAboutNothing() {
        permissions.mode(Mode.AUTO);
        for (final boolean readAStranger : new boolean[] {false, true}) {
            permissions.wary(readAStranger);
            for (final Act act : List.of(new Act.WriteFile("/home/player/a.txt", ""),
                    new Act.DeleteFile("/home/player/a"), new Act.RunCommand("sigma run Shop.sgs && rm old.txt"),
                    new Act.RunCommand("iql CRAFT 64 torch"), new Act.RunCommand("iql QUERY items"),
                    new Act.RunCommand("iql SEND 64 dirt TO NETWORK 'B'"), new Act.ReadFile("/home/player/b", 0, 0),
                    new Act.WriteFile("/etc/hosts", ""), new Act.DeleteFile("C:/Frames/a"),
                    new Act.RunCommand("ssh keeper ls"), new Act.RunCommand("sudo rm a.txt"),
                    new Act.PresentPlan(List.of("a step")), new Act.Retire("keeper"))) {
                assertFalse(permissions.asks(act), act.toString());
            }
        }
    }

    @Test
    void mode_planLetsALookThroughAndNoMore() {
        permissions.mode(Mode.PLAN);
        assertFalse(permissions.asks(new Act.RunCommand("ls -l && cat Shop.sgs")));
        assertTrue(permissions.asks(new Act.RunCommand("cat /home/player/diary.txt")));
        assertTrue(permissions.asks(new Act.RunCommand("find . -delete")));
    }

    @Test
    void wary_letsWhatStaysInItsFolderGoOnForAPlayerWhoLetIt() {
        permissions.mode(Mode.EDITS);
        permissions.commands(List.of("sigma"));
        permissions.wary(true);
        assertFalse(permissions.asks(new Act.WriteFile("/home/player/shop/a.txt", "")));
        assertFalse(permissions.asks(new Act.RunCommand("sigma build Shop.sgs")));
        assertTrue(permissions.asks(new Act.RunCommand("sigma run Shop.sgs")));
        assertTrue(permissions.asks(new Act.WriteFile("/home/player/a.txt", "")));
        assertTrue(permissions.asks(new Act.RunCommand("iql SEND 64 dirt TO NETWORK 'B'")));
        permissions.wary(false);
        assertFalse(permissions.asks(new Act.RunCommand("sigma run Shop.sgs")));
    }

    @Test
    void known_runsNoFileNamedAsACommandIs() {
        final Permissions leave = new Permissions("");
        leave.commands(List.of("ls"));
        leave.known(List.of("dir", "del"));
        assertTrue(leave.asks(new Act.RunCommand("ls")), "on a system without it, ls is whatever ls.bat holds");
        leave.known(List.of("ls"));
        assertFalse(leave.asks(new Act.RunCommand("ls")));
    }

    @Test
    void asks_everyTimeAboutACommandThatIsGivenLinesToRead() {
        permissions.forGood(new Act.RunCommand("cat"));
        final Act.RunCommand fed = new Act.RunCommand("cat", List.of("anything"), false);

        assertFalse(permissions.asks(new Act.RunCommand("cat")));
        assertTrue(permissions.asks(fed), "the lines may be commands of another shell");
        assertFalse(Permissions.canBeForGood(fed));
        permissions.forGood(fed);
        assertTrue(permissions.asks(fed));
        permissions.mode(Mode.AUTO);
        assertFalse(permissions.asks(fed));
    }

    @Test
    void asks_ofAWindowAsOfTheScreenAndNothingOfACommandLetRunAlready() {
        assertTrue(permissions.asks(new Act.SeeWindow("Doom")));
        assertFalse(permissions.asks(new Act.SeeWindow("")));
        assertFalse(permissions.asks(new Act.CheckRun(3, 60, "", true)));
        permissions.forGood(new Act.SeeWindow("Doom"));
        assertFalse(permissions.asks(new Act.SeeWindow("Doom")));
        assertFalse(permissions.asks(new Act.SeeScreen()));
    }

    @Test
    void kept_talksAndTheSystemAreNoPartOfAFolderAroundThem() {
        final Permissions leave = new Permissions("/home/player");
        leave.edits(true);
        assertTrue(leave.asks(new Act.ReadFile("/home/player/.gft/chats/a-0.jsonl", 0, 0)));
        assertTrue(leave.asks(new Act.WriteFile("/etc/hosts", "x")));
        assertFalse(leave.asks(new Act.WriteFile("/home/player/a.txt", "x")));
    }

    @Test
    void asks_ofAnotherAgentOnlyWhenItIsNoneOfThisComputer() {
        final Permissions leave = new Permissions("");

        assertFalse(leave.asks(new Act.AskAgent("GFT", "draw")));
        assertTrue(leave.asks(new Act.AskAgent("keeper@pc", "how much?")));
        leave.forGood(new Act.AskAgent("keeper@pc", "how much?"));
        assertFalse(leave.asks(new Act.AskAgent("Keeper@pc", "and now?")));
        assertTrue(leave.asks(new Act.AskAgent("other@pc", "how much?")));
        leave.letters();
        assertFalse(leave.asks(new Act.AskAgent("other@pc", "how much?")));
        assertTrue(leave.asks(new Act.Retire("keeper")) && !Permissions.canBeForGood(new Act.Retire("keeper")));
    }
}
