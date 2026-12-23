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

import dev.jstech.agents.act.Act;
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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AgentRunTest {

    private static final String FOLDER = "/home/player/shop";

    private Brain brain;
    private Hands hands;
    private AgentRun run;
    private int over;
    private Budget budget;
    private Map<String, IColleagues.Colleague> colleagues;

    @BeforeEach
    void open() {
        brain = new Brain();
        hands = new Hands();
        over = 0;
        budget = Budget.of(AgentModels.of("poem").orElseThrow(), Effort.MEDIUM);
        colleagues = new HashMap<>();
        run = new AgentRun(() -> "who", Tools.of(Brand.BRENT, true), brain, hands, new Permissions(FOLDER),
                () -> budget, name -> Optional.ofNullable(colleagues.get(name)))
                .heardBy(() -> { }, () -> over++);
    }

    @Test
    void ask_asksOnceForWordsWhenTheAnswerHasNone() {
        brain.says(" ").says("It is done.");

        run.ask("do it", List.of(), null);

        assertEquals(List.of("do it", "It is done."), words(run));
        assertEquals(2, brain.asked.size());
        assertTrue(brain.asked.getLast().messages().size() > run.messages().size() - 1,
                "it is asked with a word more than the conversation keeps");
        assertTrue(run.messages().stream().noneMatch(message -> message.words().contains("what came of it")));
        brain.says(" ").says(" ");

        run.ask("and this", List.of(), null);

        assertEquals(4, brain.asked.size(), "no more than once an answer");
        assertEquals(Entry.Noted.Note.SILENT, ((Entry.Noted) run.entries().getLast()).note());
    }

    @Test
    void ask_ofALargeModelHasItsWorkLookedOver() {
        budget = Budget.of(AgentModels.of("legend").orElseThrow(), Effort.HIGH);
        run.permissions().edits(true);
        brain.asks("write_file", "{\"path\":\"a.txt\",\"content\":\"one\"}").says("Written.")
                .says("a.txt says one, and two was asked for.")
                .asks("write_file", "{\"path\":\"a.txt\",\"content\":\"two\"}").says("Now it says two.");

        run.ask("write two in a.txt", List.of(), null);

        assertEquals("two", hands.files.get(FOLDER + "/a.txt"));
        final Question review = brain.asked.get(2);
        assertTrue(review.system().contains("GOOD") && review.messages().getFirst().words()
                .contains("write two in a.txt") && review.messages().getFirst().words().contains("+ one"),
                "the reviewer is told what was asked and what was done: " + review.messages());
        assertTrue(brain.asked.get(3).messages().getLast().words().contains("two was asked for"));
        assertEquals("Now it says two.", words(run).getLast());
        assertEquals(1, run.entries().stream().filter(Entry.Helpers.class::isInstance).count(), "once, no more");
        assertEquals(1, over);
    }

    @Test
    void ask_isOverWhenTheReviewerFindsNothing() {
        budget = Budget.of(AgentModels.of("masterpiece").orElseThrow(), Effort.HIGH);
        run.permissions().edits(true);
        brain.asks("write_file", "{\"path\":\"a.txt\",\"content\":\"one\"}").says("Written.").says("GOOD.");

        run.ask("write one", List.of(), null);
        assertEquals(3, brain.asked.size());
        assertEquals(1, over);
        brain.says("Nothing was changed.");
        run.ask("what is in it?", List.of(), null);

        assertEquals(4, brain.asked.size(), "an answer that changed nothing is not looked over");
        assertEquals(List.of("write one", "Written.", "what is in it?", "Nothing was changed."), words(run));
    }

    @Test
    void delegate_leadsNoMoreThanTheModelCan() {
        budget = Budget.of(AgentModels.of("ode").orElseThrow(), Effort.MEDIUM);
        final String task = "{\"name\":\"look\",\"task\":\"look at it\"}";
        brain.asksAll("delegate", task, task, task).says("one").says("two").says("Both are back.");

        run.ask("look at three things", List.of(), null);

        assertEquals(2, ((Entry.Helpers) run.entries().get(1)).all().size());
        assertTrue(run.messages().get(2).pieces().stream().map(Piece.Came.class::cast).filter(Piece.Came::failed)
                .allMatch(each -> each.text().contains("2 at once")));
        assertEquals("Both are back.", words(run).getLast());
    }

    @Test
    void askAgent_asksTheOneBesideItWithoutAPlayersYes() {
        final Brain other = new Brain().says("It is blue.");
        colleagues.put("orion", new IColleagues.Colleague("Orion", () -> "you are orion", List.of(), other, hands,
                budget));
        brain.asks("ask_agent", "{\"to\":\"orion\",\"message\":\"what colour is it?\"}").says("Orion says blue.");

        run.ask("ask orion", List.of(), null);

        assertEquals("what colour is it?", other.asked.getFirst().messages().getFirst().words());
        assertEquals("you are orion", other.asked.getFirst().system());
        assertEquals("It is blue.", ((Piece.Came) run.messages().get(2).pieces().getFirst()).text());
        final Entry.Helper shown = ((Entry.Helpers) run.entries().get(1)).all().getFirst();
        assertEquals(Entry.Helper.Kind.AGENT, shown.kind());
        assertEquals("Orion", shown.name());
    }

    @Test
    void askAgent_farAwayWaitsForThePlayersYes() {
        brain.asks("ask_agent", "{\"to\":\"keeper@pc\",\"message\":\"how much?\"}").says("It would not say.");

        run.ask("ask the keeper", List.of(), null);

        assertInstanceOf(Act.AskAgent.class, run.wanted().orElseThrow().act());
        run.wanted().orElseThrow().answer(Wanted.Reply.NO, "");
        assertEquals("It would not say.", words(run).getLast());
    }

    @Test
    void ask_showsTheAnswerAndIsOver() {
        brain.says("Hello.");

        run.ask("hi", List.of(), null);

        assertEquals(List.of("hi", "Hello."), words());
        assertEquals(AgentRun.State.IDLE, run.state());
        assertEquals(1, over);
    }

    @Test
    void ask_readsInItsFolderWithoutAskingAndGoesOn() {
        hands.files.put(FOLDER + "/a.txt", "one\ntwo\n");
        brain.asks("read_file", "{\"path\":\"a.txt\"}").says("It has two lines.");

        run.ask("what is in a.txt?", List.of(), null);

        assertEquals(2, brain.asked.size());
        final Piece.Came came = (Piece.Came) brain.asked.get(1).messages().getLast().pieces().getFirst();
        assertEquals("    1  one\n    2  two\n", came.text());
        assertFalse(came.failed());
        assertEquals(List.of("what is in a.txt?", "It has two lines."), words());
    }

    @Test
    void change_waitsForThePlayerAndShowsWhatItChanges() {
        hands.files.put(FOLDER + "/a.txt", "one\ntwo\n");
        brain.asks("edit_file", "{\"path\":\"a.txt\",\"old\":\"two\",\"new\":\"2\"}").says("Done.");

        run.ask("change it", List.of(), null);

        assertEquals(AgentRun.State.ASKING, run.state());
        assertEquals("one\ntwo\n", hands.files.get(FOLDER + "/a.txt"));
        final Wanted wanted = run.wanted().orElseThrow();
        assertEquals(1, wanted.diff().orElseThrow().added());
        wanted.answer(Wanted.Reply.YES, "");
        assertEquals("one\n2\n", hands.files.get(FOLDER + "/a.txt"));
        assertEquals(1, over);
    }

    @Test
    void change_thePlayerRefusesIsNotMadeAndTheAgentIsToldWhy() {
        brain.asks("write_file", "{\"path\":\"b.txt\",\"content\":\"x\"}").says("As you say.");
        run.ask("write b", List.of(), null);

        run.wanted().orElseThrow().answer(Wanted.Reply.NO, "call it c.txt");

        assertTrue(hands.files.isEmpty());
        assertEquals("The player said no. They said: call it c.txt", lastCame().text());
        assertEquals(Entry.Did.State.DENIED, did().state());
    }

    @Test
    void change_ofATextThatIsThereTwiceIsSentBack() {
        hands.files.put(FOLDER + "/a.txt", "x x");
        brain.asks("edit_file", "{\"path\":\"a.txt\",\"old\":\"x\",\"new\":\"y\"}").says("Hm.");

        run.ask("change it", List.of(), null);

        assertTrue(lastCame().failed() && lastCame().text().contains("more than once"));
        assertTrue(run.wanted().isEmpty());
    }

    @Test
    void command_allowedForGoodIsNotAskedAboutAgain() {
        brain.asks("run_command", "{\"command\":\"ls\"}").asks("run_command", "{\"command\":\"ls -l\"}").says("Two.");
        run.ask("list", List.of(), null);

        run.wanted().orElseThrow().answer(Wanted.Reply.FOR_GOOD, "");

        assertEquals(List.of("ls", "ls -l"), hands.ran);
        assertEquals(1, over);
    }

    @Test
    void planMode_changesNothingUntilThePlanIsTaken() {
        run.planning(true);
        brain.asks("run_command", "{\"command\":\"ls\"}").asks("present_plan", "{\"steps\":[\"Do it\",\"Try it\"]}")
                .asks("write_file", "{\"path\":\"b.txt\",\"content\":\"x\"}").says("Done.");

        run.ask("do it", List.of(), null);

        assertTrue(hands.ran.isEmpty());
        assertInstanceOf(Act.PresentPlan.class, run.wanted().orElseThrow().act());
        run.wanted().orElseThrow().answer(Wanted.Reply.FOR_GOOD, "");
        assertFalse(run.planning());
        assertEquals("x", hands.files.get(FOLDER + "/b.txt"));
        assertTrue(brain.asked.getFirst().messages().getFirst().words().contains(AgentRun.PLAN_ON));
    }

    @Test
    void planMode_goesOnWhenThePlanIsNotTaken() {
        run.planning(true);
        brain.asks("present_plan", "{\"steps\":[\"Do it\"]}").says("Then this.");
        run.ask("do it", List.of(), null);

        run.wanted().orElseThrow().answer(Wanted.Reply.NO, "");

        assertTrue(run.planning());
        assertEquals(AgentRun.State.IDLE, run.state());
        run.ask("smaller", List.of(), null);
        assertEquals(1, brain.asked.get(1).messages().stream().filter(Message::answersActions).count());
        assertEquals("Then this.", words().getLast());
    }

    @Test
    void helpers_workAtOnceAndTheirAnswersComeBackTogether() {
        brain.answers.add(new Answer(new Message(Role.AGENT, List.of(
                new Piece.Asks("a", "delegate", "{\"name\":\"explore\",\"task\":\"read\"}"),
                new Piece.Asks("b", "delegate", "{\"name\":\"check\",\"task\":\"build\",\"commands\":true}"))),
                Answer.End.ACTS, 0L, 0L));
        brain.says("six files").asks("run_command", "{\"command\":\"sigma build\"}").says("0 errors").says("All good.");

        run.ask("add an alert", List.of(), null);

        final Entry.Helpers helpers = (Entry.Helpers) run.entries().stream()
                .filter(Entry.Helpers.class::isInstance).findFirst().orElseThrow();
        assertEquals(Entry.Did.State.DONE, helpers.all().getFirst().state());
        assertEquals("check", run.wanted().orElseThrow().helper());
        run.wanted().orElseThrow().answer(Wanted.Reply.YES, "");
        assertEquals(List.of("sigma build"), hands.ran);
        assertEquals("All good.", words().getLast());
        assertEquals(List.of("six files", "0 errors"), brain.asked.getLast().messages().getLast().pieces().stream()
                .map(piece -> ((Piece.Came) piece).text()).toList());
        assertFalse(brain.asked.get(1).tools().stream().anyMatch(tool -> tool.name().equals("write_file")));
    }

    @Test
    void stop_leavesAConversationTheProviderTakes() {
        brain.asks("run_command", "{\"command\":\"ls\"}").says("Another time, then.");
        run.ask("list", List.of(), null);
        final Wanted stale = run.wanted().orElseThrow();

        run.stop();
        stale.answer(Wanted.Reply.YES, "");

        assertTrue(hands.ran.isEmpty() && run.wanted().isEmpty());
        assertTrue(run.messages().getLast().answersActions());
        run.ask("never mind", List.of(), null);
        assertEquals("Another time, then.", words().getLast());
    }

    @Test
    void failed_saysWhyAndLetsThePlayerTryAgain() {
        brain.fails(Failure.Kind.OVERLOADED).says("Here I am.");

        run.ask("hi", List.of(), null);

        assertInstanceOf(Entry.Failed.class, run.entries().getLast());
        run.ask("and now?", List.of(), null);
        assertEquals("Here I am.", words().getLast());
    }

    @Test
    void question_isGivenOnlySoManySteps() {
        for (int i = 0; i < budget.steps() + 5; i++) {
            brain.asks("list_files", "{}");
        }

        run.ask("go on for ever", List.of(), null);

        assertEquals(budget.steps(), brain.asked.size());
        assertTrue(brain.asked.getLast().messages().getLast().words().contains("the last step"),
                "it is told in time to say what it did");
        assertTrue(brain.asked.get(budget.steps() - 2).messages().getLast().words().isEmpty());
        assertTrue(run.messages().stream().noneMatch(message -> message.words().contains("the last step")));
        assertEquals(Entry.Noted.Note.TOO_MANY_STEPS, ((Entry.Noted) run.entries().getLast()).note());
    }

    @Test
    void from_showsAConversationKeptAsItWas() {
        hands.files.put(FOLDER + "/a.txt", "one\n");
        brain.asks("read_file", "{\"path\":\"a.txt\"}").says("One line.");
        run.ask("read it", List.of(new AgentRun.Attached("/home/player/notes.txt", "n")), null);
        final List<Message> kept = run.messages().stream().map(TalkJson::line)
                .map(line -> TalkJson.read(line).orElseThrow()).toList();

        final AgentRun again = new AgentRun(() -> "who", List.of(), brain, hands, new Permissions(FOLDER),
                () -> budget, IColleagues.NONE);
        again.from(kept);

        assertEquals(List.of("read it", "One line."), words(again));
        assertEquals(List.of("notes.txt"), ((Entry.Said) again.entries().getFirst()).attached());
        assertEquals(Entry.Did.State.DONE, ((Entry.Did) again.entries().get(1)).state());
    }

    @Test
    void system_andToolsStayTheSameThroughAConversation() {
        run.planning(true);
        brain.says("a").says("b");
        run.ask("one", List.of(), null);
        run.planning(false);
        run.ask("two", List.of(), null);

        assertEquals(brain.asked.getFirst().system(), brain.asked.getLast().system());
        assertEquals(brain.asked.getFirst().tools(), brain.asked.getLast().tools());
        assertEquals(brain.asked.getFirst().messages(), brain.asked.getLast().messages().subList(0, 1));
    }

    private List<String> words() {
        return words(run);
    }

    private static List<String> words(final AgentRun of) {
        final List<String> out = new ArrayList<>();
        for (final Entry entry : of.entries()) {
            if (entry instanceof Entry.Said said) {
                out.add(said.words());
            } else if (entry instanceof Entry.Wrote wrote) {
                out.add(wrote.words());
            }
        }
        return out;
    }

    private Piece.Came lastCame() {
        return (Piece.Came) brain.asked.getLast().messages().getLast().pieces().getFirst();
    }

    private Entry.Did did() {
        return (Entry.Did) run.entries().stream().filter(Entry.Did.class::isInstance).findFirst().orElseThrow();
    }

    /** A brain that answers at once what it was told to. */
    private static final class Brain implements IBrain {

        private final Deque<Object> answers = new ArrayDeque<>();
        private final List<Question> asked = new ArrayList<>();
        private int ids;

        Brain says(final String words) {
            answers.add(new Answer(new Message(Role.AGENT, List.of(new Piece.Words(words))), Answer.End.DONE, 0L, 0L));
            return this;
        }

        Brain asksAll(final String tool, final String... inputs) {
            final List<Piece> all = new ArrayList<>();
            for (final String input : inputs) {
                all.add(new Piece.Asks("t" + ids++, tool, input));
            }
            answers.add(new Answer(new Message(Role.AGENT, all), Answer.End.ACTS, 0L, 0L));
            return this;
        }

        Brain asks(final String tool, final String input) {
            answers.add(new Answer(new Message(Role.AGENT, List.of(new Piece.Asks("t" + ids++, tool, input))),
                    Answer.End.ACTS, 0L, 0L));
            return this;
        }

        Brain fails(final Failure.Kind kind) {
            answers.add(Failure.of(kind));
            return this;
        }

        @Override
        public long window() {
            return 200_000L;
        }

        @Override
        public Runnable ask(final UUID about, final Question question, final IHearing to) {
            asked.add(question);
            switch (answers.poll()) {
                case Answer answer -> {
                    if (!answer.message().words().isEmpty()) {
                        to.words(answer.message().words());
                    }
                    to.done(answer);
                }
                case Failure failure -> to.failed(failure);
                case null, default -> throw new AssertionError("asked once more than it was told to answer");
            }
            return () -> { };
        }
    }

    /** Hands on a computer of a few files. */
    private static final class Hands implements IHands {

        private final Map<String, String> files = new HashMap<>();
        private final List<String> ran = new ArrayList<>();

        @Override
        public String folder() {
            return FOLDER;
        }

        @Override
        public void act(final Act act, final Consumer<Outcome> then) {
            switch (act) {
                case Act.ReadFile read -> then.accept(files.containsKey(read.path())
                        ? Outcome.of(true, files.get(read.path())) : Outcome.of(false, "No such file."));
                case Act.RunCommand run -> {
                    ran.add(run.command());
                    then.accept(Outcome.of(true, "ok"));
                }
                default -> then.accept(Outcome.of(true, "a.txt"));
            }
        }

        @Override
        public void write(final String path, final String content, final String before, final Consumer<Outcome> then) {
            files.put(path, content);
            then.accept(Outcome.of(true, "Written."));
        }

        @Override
        public void stop() {
            // Everything it does is done at once.
        }
    }
}
