/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jstech.computers.api.machine.ITypedLine;
import dev.jstech.computers.program.cli.CliLine;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TypedRunTest {

    private Line line;
    private TypedRun run;

    @BeforeEach
    void type() {
        line = new Line();
        run = new TypedRun(window -> null, 2, line, List.of());
    }

    @Test
    void tell_saysOnlyWhatIsNewSinceTheLastTime() {
        line.prints("one", "two");
        assertEquals("one\ntwo\n", run.tell());
        assertEquals("", run.tell());

        line.prints("three");

        assertEquals("three\n", run.tell());
    }

    @Test
    void tell_saysALineDrawnOverItsLastOneAgain() {
        line.prints("Copying", "10%");
        run.tell();
        line.said.set(1, CliLine.plain("90%"));
        line.prints("Done");

        assertEquals("90%\nDone\n", run.tell());
    }

    @Test
    void tell_saysAllThereIsWhereTheFirstLinesWereLetGo() {
        line.prints("one", "two", "three");
        run.tell();
        line.said.removeFirst();
        line.prints("four");

        assertEquals("two\nthree\nfour\n", run.tell());
    }

    @Test
    void says_looksForTheWordsInWhatIsNewAlone() {
        line.prints("Ready");
        assertTrue(run.says("ready"));
        run.tell();
        assertFalse(run.says("ready"));
    }

    @Test
    void goesOn_stopsOneThatAsksWithNothingLeftToGiveIt() {
        assertTrue(run.goesOn());
        line.asks = true;

        assertFalse(run.goesOn());

        assertEquals(ITypedLine.End.STOPPED, line.end);
        assertTrue(run.note().contains("waited for an answer"));
        assertFalse(run.well());
    }

    /** A line somebody typed, which does what it is told to. */
    private static final class Line implements ITypedLine {

        private final List<CliLine> said = new ArrayList<>();
        private End end = End.GOING;
        private boolean asks;

        private void prints(final String... lines) {
            for (final String each : lines) {
                said.add(CliLine.plain(each));
            }
        }

        @Override
        public End end() {
            return end;
        }

        @Override
        public List<CliLine> printed() {
            return List.copyOf(said);
        }

        @Override
        public boolean asking() {
            return asks;
        }

        @Override
        public void stop() {
            end = End.STOPPED;
        }
    }
}
