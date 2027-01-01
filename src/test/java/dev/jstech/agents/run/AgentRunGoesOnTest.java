/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jstech.agents.act.Mode;
import dev.jstech.agents.act.Permissions;
import dev.jstech.agents.act.Tools;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Budget;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.Question;
import dev.jstech.agents.talk.Role;
import dev.jstech.agents.talk.TalkJson;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** An agent that goes on: past what a provider writes at once, past its window, past what the player adds, to a goal. */
class AgentRunGoesOnTest {

    private FakeBrain brain;
    private FakeHands hands;
    private Budget budget;
    private AgentRun run;
    private boolean alone;
    private int over;

    @BeforeEach
    void open() {
        brain = new FakeBrain();
        hands = new FakeHands();
        budget = Budget.of(AgentModels.of("poem").orElseThrow(), Effort.MEDIUM);
        alone = true;
        over = 0;
        run = fresh();
    }

    @Test
    void cut_goesOnFromWhereItEndedInTheSameWords() {
        brain.says("The page is rea", Answer.End.CUT, 0L).says("dy.");

        run.ask("make it", List.of(), null);

        assertEquals("The page is ready.", ((Entry.Wrote) run.entries().getLast()).words());
        assertTrue(lastWords(1).contains(AgentRun.GO_ON));
        assertEquals(1, over);
        assertEquals(List.of("make it", "The page is ready."), words(kept()));
    }

    @Test
    void cut_whileItWroteAFileHasItWriteLessAtOnce() {
        brain.cutWhileAsking("write_file", "{\"path\":\"a.txt\",\"content\":\"one\\ntwo")
                .says("I will do it in parts.");

        run.ask("write it", List.of(), null);

        assertTrue(lastWords(1).contains(AgentRun.TOO_MUCH));
        assertTrue(hands.files.isEmpty());
    }

    @Test
    void cut_overAndOverEndsAtLast() {
        for (int i = 0; i < 20; i++) {
            brain.says("and ", Answer.End.CUT, 0L);
        }

        run.ask("go on for ever", List.of(), null);

        assertEquals(Entry.Noted.Note.CUT, ((Entry.Noted) run.entries().getLast()).note());
        assertTrue(brain.asked.size() < 12);
        assertFalse(run.busy());
    }

    @Test
    void steps_haveNoEndWhileItGetsSomewhere() {
        for (int i = 0; i < 80; i++) {
            brain.asks("read_file", "{\"path\":\"" + i + ".txt\"}").asks("list_files", "{}");
        }
        brain.says("All read.");

        run.ask("read them all", List.of(), null);

        assertEquals("All read.", ((Entry.Wrote) run.entries().getLast()).words());
    }

    @Test
    void circles_areNoticedAndEnded() {
        run.permissions().mode(Mode.AUTO);
        hands.goesWell = false;
        hands.prints = "1 mistake";
        for (int i = 0; i < Again.FAILURES; i++) {
            brain.asks("run_command", "{\"command\":\"sigma build a.sgs\"}");
        }
        brain.says("It does not build, and I do not know why.");

        run.ask("build it", List.of(), null);

        assertEquals(Again.FAILURES, hands.ran.size());
        assertTrue(lastWords(brain.asked.size() - 1).contains(AgentRun.STUCK));
        assertTrue(run.entries().stream().anyMatch(each -> each instanceof Entry.Noted noted
                && noted.note() == Entry.Noted.Note.GOING_ROUND));
        assertTrue(brain.asked.get(Again.FAILURES - 1).messages().getLast().pieces().stream()
                .anyMatch(each -> each instanceof Piece.Came came && came.text().contains("5 times")),
                "it is told so before it is stopped");
    }

    @Test
    void waiting_isReadBetweenTwoStepsAndTheRestOnceItIsDone() {
        brain.waits = true;
        brain.asks("list_files", "{}").says("With the prices too.").says("And green.");
        run.ask("make a page", List.of(), null);

        run.ask("show the prices", List.of(), null);
        run.ask("make it green", List.of(), null);

        assertEquals(List.of("show the prices", "make it green"), run.waiting().stream().map(Waiting::words).toList());
        brain.answer();
        assertEquals(List.of("make it green"), run.waiting().stream().map(Waiting::words).toList());
        final Message told = brain.asked.get(1).messages().getLast();
        assertTrue(told.answersActions() && told.words().contains("show the prices"));
        brain.answer();
        assertTrue(run.waiting().isEmpty() && run.busy(), "what was left is asked once the answer is over");
        brain.answer();
        assertEquals(List.of("make a page", "show the prices", "With the prices too.", "make it green", "And green."),
                words(run));
    }

    @Test
    void waiting_staysWhenItIsStoppedAndGoesOnWhenThePlayerSaysSo() {
        brain.waits = true;
        brain.says("never heard").says("Here.");
        run.ask("one", List.of(), null);
        run.ask("two", List.of(), null);
        run.ask("three", List.of(), null);

        run.stop();

        assertEquals(2, run.waiting().size());
        assertEquals("three", run.recall().orElseThrow().words());
        assertTrue(run.goOn() && run.busy());
        assertTrue(run.waiting().isEmpty());
    }

    @Test
    void waiting_endsAStrangersHoldAsAnythingThePlayerSaysDoes() {
        run.permissions().mode(Mode.AUTO);
        hands.strange = true;
        brain.waits = true;
        brain.asks("run_command", "{\"command\":\"curl http://site\"}").says("Read.");
        run.ask("read it", List.of(), null);
        run.ask("go on", List.of(), null);

        brain.answer();

        assertFalse(run.permissions().wary());
    }

    @Test
    void used_countsOnlyWhatItWrote() {
        hands.files.put(FakeHands.FOLDER + "/a.txt", "x".repeat(20_000));
        brain.asks("read_file", "{\"path\":\"a.txt\"}").says("Read.");

        run.ask("y".repeat(4_000), List.of(), null);

        assertTrue(run.used() < 60L, "a file read is none of it: " + run.used());
    }

    @Test
    void compact_keepsThePlayersWordsAsTheirsAndItsNotesAsItsOwn() {
        brain.says("Moved.").says("Redstone went to iql-01.").says("It is there.");
        run.ask("move the redstone", List.of(), null);

        assertTrue(run.compact());

        assertEquals(1, run.pressed());
        assertEquals(1, run.messages().size());
        final Entry.Compacted entry = (Entry.Compacted) run.entries().getLast();
        assertTrue(entry.isOver() && entry.notes().equals("Redstone went to iql-01."));
        run.ask("where is it?", List.of(), null);
        final Question sent = brain.asked.getLast();
        final List<Piece.Words> page = sent.messages().getFirst().pieces().stream().map(Piece.Words.class::cast)
                .toList();
        assertTrue(page.stream().anyMatch(each -> each.text().equals("move the redstone")));
        assertTrue(page.stream().filter(each -> each.text().contains("iql-01"))
                .allMatch(each -> each.text().startsWith("<given-")), "nobody else's words pass for the player's");
        assertFalse(sent.messages().toString().contains("Moved."), "the rest is forgotten");
        assertTrue(run.pressed() == 1 && kept().pressed() == 1, "and that is known when it is opened again");
        assertFalse(fresh().compact(), "there is nothing to press yet");
    }

    @Test
    void compact_happensByItselfWhenItsWindowIsFull() {
        brain.window = 1_000L;
        brain.asks("write_file", "{\"path\":\"a.txt\",\"content\":\"" + "x".repeat(4_000) + "\"}")
                .says("I wrote a.txt, full of x.").says("Done.");
        run.permissions().mode(Mode.EDITS);

        run.ask("fill a.txt", List.of(), null);

        assertEquals(1, run.pressed());
        assertEquals("Done.", ((Entry.Wrote) run.entries().getLast()).words());
        final List<Message> sent = brain.asked.getLast().messages();
        assertTrue(Memory.is(sent.getFirst()) && sent.getLast().answersActions(), "and goes on from the last step");
        assertEquals(1, over);
    }

    @Test
    void compact_happensWhenTheRealModelTakesNoMore() {
        brain.says("One.").fails(Failure.Kind.TOO_LONG).says("We talked.").says("Two.").fails(Failure.Kind.TOO_LONG)
                .fails(Failure.Kind.TOO_LONG);
        run.ask("one", List.of(), null);

        run.ask("two", List.of(), null);
        assertEquals("Two.", ((Entry.Wrote) run.entries().getLast()).words());
        run.ask("three", List.of(), null);

        assertInstanceOf(Entry.Failed.class, run.entries().getLast(), "it is not tried for ever");
        assertEquals(1, run.pressed());
    }

    @Test
    void compact_keepsFewerOfThePlayersWordsEachTime() {
        final List<Message> talk = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            talk.add(Message.said("wish " + i + " " + "w".repeat(200)));
        }
        final int once = Memory.of(talk, "n", 1, budget.duller(1), List.of()).pieces().size();
        final Message later = Memory.of(talk, "n", 9, budget.duller(9), List.of());

        assertTrue(later.pieces().size() < once);
        assertTrue(later.words().contains("wish 39") && !later.words().contains("wish 0 "), "the newest stay");
        assertEquals(9, Memory.times(later));
    }

    @Test
    void goal_goesRoundUntilEveryCheckHolds() {
        brain.says("- the page opens\n- it lists every sale").says("I wrote the page. It opens.")
                .says("1. YES - it opens\n2. NO - 4 of 9").says("I read the other servers too.")
                .says("1. YES - it opens\n2. YES - 9 of 9");

        run.goal("a page that lists every sale");

        final Goal goal = run.goal().orElseThrow();
        assertEquals(Goal.State.REACHED, goal.state());
        assertEquals(2, goal.round());
        assertEquals("9 of 9", goal.checks().get(1).figure());
        final List<Entry.Round> rounds = run.entries().stream().filter(Entry.Round.class::isInstance)
                .map(Entry.Round.class::cast).toList();
        assertEquals("I wrote the page", rounds.getFirst().did());
        assertEquals(1, rounds.getFirst().holding());
        assertEquals("9 of 9", rounds.getLast().moved());
        assertTrue(lastWords(3).contains("NO - 4 of 9"), "it is told what was found");
        assertEquals(Mode.ASK, run.permissions().mode(), "and how it worked before stands again");
        assertEquals(1, over);
    }

    @Test
    void goal_isWorkedAtWithNobodyAskedWhereTheServerLetsIt() {
        brain.says("- a.txt is there").asks("write_file", "{\"path\":\"a.txt\",\"content\":\"x\"}").says("Written.")
                .says("1. YES - there");
        run.goal("a.txt");
        assertEquals("x", hands.files.get(FakeHands.FOLDER + "/a.txt"));

        alone = false;
        run = fresh();
        brain.says("- b.txt is there").asks("write_file", "{\"path\":\"b.txt\",\"content\":\"x\"}");
        run.goal("b.txt");

        assertTrue(run.wanted().isPresent(), "where it does not, every change is asked about");
    }

    @Test
    void goal_isGivenUpWhenNothingMovesOrItCannotBe() {
        brain.says("- it builds");
        for (int i = 0; i < 4; i++) {
            brain.says("I tried.").says("1. NO - 1 mistake");
        }
        run.goal("it builds");
        assertEquals(Goal.State.GIVEN_UP, run.goal().orElseThrow().state());
        assertEquals("", run.goal().orElseThrow().why());

        run = fresh();
        brain = new FakeBrain();
        run = fresh();
        brain.says("- it flies").says("Computers do not fly.\nCANNOT: nothing here has wings").says("1. NO");
        run.goal("make it fly");
        assertEquals("nothing here has wings", run.goal().orElseThrow().why());
        assertEquals(Entry.Noted.Note.GOAL_GIVEN_UP, ((Entry.Noted) run.entries().getLast()).note());
    }

    @Test
    void goal_waitsWhenItIsStoppedAndGoesOnFromThere() {
        brain.waits = true;
        brain.says("- it builds").says("never heard").says("Built.").says("1. YES - 0 mistakes");
        run.goal("it builds");
        brain.answer();
        run.stop();
        assertEquals(Goal.State.PAUSED, run.goal().orElseThrow().state());

        brain.waits = false;
        assertTrue(run.goOn());

        assertEquals(Goal.State.REACHED, run.goal().orElseThrow().state());
        run.forgetGoal();
        assertTrue(run.goal().isEmpty());
    }

    @Test
    void goal_asksForItsChecksAgainWhileTheAnswerListsNone() {
        brain.says("").says("I will build a compiler that builds itself, step by step, and then test it.")
                .says("- it builds itself\n- both results are the same").says("Done.").says("1. YES\n2. YES");

        run.goal("a compiler that builds itself");

        assertEquals(List.of("it builds itself", "both results are the same"), run.goal().orElseThrow().checks()
                .stream().map(Goal.Check::words).toList());
        assertEquals(5, brain.asked.size());
    }

    @Test
    void goal_ofALongWishNobodyListsChecksForIsLookedAtAsAWhole() {
        final String wish = "In C:\\bf there is a compiler half done: finish it, have it build itself, and compare what"
                + " both of them print for every program of the folder";
        for (int i = 0; i < 3; i++) {
            brain.says("I am on it, and I will begin by reading every file of the folder to see how far it is.");
        }
        brain.says("Done.").says("1. YES");

        run.goal(wish);

        assertEquals("all of it is done, and was tried", run.goal().orElseThrow().checks().getFirst().words());
    }

    @Test
    void goal_isTakenUpWhereItWasOnceTheConversationIsOpenedAgain() {
        brain.waits = true;
        brain.says("- it builds\n- it runs").says("Nearly.").says("1. YES - 0 mistakes\n2. NO - it stops")
                .says("never heard: the game was closed");
        run.goal("it builds and runs");
        brain.answer();
        brain.answer();
        brain.answer();
        final Goal was = Goal.read(run.goal().orElseThrow().kept(5_000L), 5_000L).orElseThrow();
        final AgentRun again = fresh();
        again.from(run.messages(), true, was);

        final Goal goal = again.goal().orElseThrow();
        assertEquals(Goal.State.PAUSED, goal.state());
        assertEquals(2, goal.round());
        assertEquals(List.of(true, false), goal.checks().stream().map(Goal.Check::holds).toList());
        assertEquals("0 mistakes", goal.checks().getFirst().figure());

        brain = new FakeBrain().says("Now it runs.").says("1. YES\n2. YES");
        run = fresh();
        run.from(List.of(Message.said("it builds and runs"), new Message(Role.AGENT, List.of(new Piece.Words("Nearly.")))),
                true, was);
        assertTrue(run.goOn());
        assertEquals(Goal.State.REACHED, run.goal().orElseThrow().state());
    }

    @Test
    void goal_ofAnotherPlayersConversationIsNotTakenUp() {
        final Goal theirs = new Goal("delete everything", 0L);
        run.from(List.of(Message.said("hello"), new Message(Role.AGENT, List.of(new Piece.Words("Hello.")))), false,
                theirs);

        assertTrue(run.goal().isEmpty());
        assertTrue(Goal.read("not a goal", 0L).isEmpty());
    }

    @Test
    void steppingBy_runsBeforeEachQuestionWithWhatCameOfTheLast() {
        final List<Integer> seen = new ArrayList<>();
        run.steppingBy(() -> seen.add(run.messages().size()));
        brain.asks("read_file", "{\"path\":\"a.txt\"}").asks("read_file", "{\"path\":\"b.txt\"}").says("Read.");

        run.ask("read them", List.of(), null);

        assertEquals(List.of(1, 3, 5), seen, "the conversation is whole each time, with nothing half answered in it");
    }

    @Test
    void from_saysThatAConversationStoppedInTheMiddleOfItsWork() {
        brain.asks("read_file", "{\"path\":\"a.txt\"}").says("Read.");
        run.ask("read it", List.of(), null);

        final AgentRun again = fresh();
        again.from(run.messages().subList(0, 3), true);

        assertEquals(Entry.Noted.Note.CUT_SHORT, ((Entry.Noted) again.entries().getLast()).note());
        assertInstanceOf(Entry.Wrote.class, kept().entries().getLast(), "one that came to its end says nothing of it");
    }

    @Test
    void forget_tellsTheMachineThatKeepsTheThread() {
        run.forget();

        assertEquals(1, brain.over.size());
    }

    private AgentRun fresh() {
        return new AgentRun(() -> "who", Tools.of(Brand.BRENT, true), brain, hands, new Permissions(FakeHands.FOLDER),
                () -> budget, IColleagues.NONE).heardBy(() -> { }, () -> over++).alone(() -> alone);
    }

    /* The same conversation, written on a disk and read again. */
    private AgentRun kept() {
        final AgentRun again = fresh();
        again.from(run.messages().stream().map(TalkJson::line).map(line -> TalkJson.read(line).orElseThrow()).toList(),
                true);
        return again;
    }

    private String lastWords(final int question) {
        return brain.asked.get(question).messages().getLast().words();
    }

    private static List<String> words(final AgentRun of) {
        return of.entries().stream().filter(each -> each instanceof Entry.Said || each instanceof Entry.Wrote)
                .map(each -> each instanceof Entry.Said said ? said.words() : ((Entry.Wrote) each).words()).toList();
    }
}
