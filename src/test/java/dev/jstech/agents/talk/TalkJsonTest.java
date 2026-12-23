/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.talk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jstech.agents.model.Effort;
import java.util.List;
import org.junit.jupiter.api.Test;

class TalkJsonTest {

    private static final byte[] PNG = {1, 2, 3};

    @Test
    void question_readsBackWhatWasWritten() {
        final Question question = new Question("who", List.of(new Message(Role.PLAYER, List.of(
                new Piece.Words("look\n\"here\""), new Piece.Picture("screen", PNG))),
                new Message(Role.AGENT, List.of(new Piece.Thought("anthropic", "{\"a\":1}"),
                        new Piece.Asks("t1", "run", "{\"command\":\"ls\"}"))),
                new Message(Role.PLAYER, List.of(new Piece.Came("t1", "one\ntwo", true)))),
                List.of(new ToolSpec("run", "runs", "{}")), 512, Effort.EXTRA);

        final Question read = TalkJson.question(TalkJson.write(question));

        assertEquals(question.system(), read.system());
        assertEquals(question.tools(), read.tools());
        assertEquals(512, read.mostAnswer());
        assertEquals(Effort.EXTRA, read.effort());
        assertEquals(question.messages().subList(1, 3), read.messages().subList(1, 3));
        assertArrayEquals(PNG, ((Piece.Picture) read.messages().getFirst().pieces().get(1)).png());
    }

    @Test
    void line_keepsNoThoughtAndNoPicturesBytes() {
        final String line = TalkJson.line(new Message(Role.AGENT, List.of(new Piece.Thought("anthropic", "secret"),
                new Piece.Picture("base.pix", PNG), new Piece.Words("there"))));

        final Message read = TalkJson.read(line).orElseThrow();

        assertTrue(!line.contains("secret") && !line.contains("\n"));
        assertEquals("[picture: base.pix]\nthere", read.words());
    }

    @Test
    void read_isEmptyForWhatIsNoMessage() {
        assertTrue(TalkJson.read("not json").isEmpty());
        assertTrue(TalkJson.read("{\"role\":\"agent\"}").isEmpty());
        assertTrue(TalkJson.read("{\"role\":\"agent\",\"pieces\":[{\"kind\":\"spell\"}]}").isEmpty());
        assertTrue(TalkJson.read("").isEmpty());
    }

    @Test
    void question_refusesWhatIsNone() {
        assertThrows(IllegalArgumentException.class, () -> TalkJson.question("[]"));
        assertThrows(IllegalArgumentException.class, () -> TalkJson.question("{\"system\":\"who\"}"));
    }
}
