/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BudgetTest {

    @Test
    void of_holdsTheEffortToWhatTheModelCan() {
        assertEquals(Effort.MEDIUM, Budget.of(model("ode"), Effort.MAX).effort());
        assertEquals(Effort.LOW, Budget.of(model("ode"), Effort.LOW).effort());
        assertEquals(Effort.MAX, Budget.of(model("gft_big_chungus"), Effort.MAX).effort());
    }

    @Test
    void of_givesALargerModelMoreOfEverythingButSteps() {
        for (final Brand brand : Brand.values()) {
            final Budget small = usual(brand.models().getFirst());
            final Budget huge = usual(brand.models().getLast());

            assertTrue(huge.reads() > small.reads() && huge.helpers() > small.helpers()
                    && huge.memory() > small.memory(), brand.shown());
            assertEquals(0, small.reviews());
            assertTrue(huge.reviews() > 0, "what the largest did is looked over");
            assertEquals(0, small.steps(), "each takes as many steps as its work needs");
            assertEquals(small.answer(), huge.answer(), "and none is cut short for being small");
        }
    }

    @Test
    void within_holdsItToAsManyStepsAsWhoeverPaysSays() {
        assertEquals(12, usual(model("ode")).within(12).steps());
        assertEquals(12, usual(model("legend")).within(12).ofHelper().steps());
    }

    @Test
    void ofHelper_leadsNobodyAndIsNotLookedOver() {
        final Budget helper = usual(model("legend")).ofHelper();

        assertEquals(0, helper.helpers());
        assertEquals(0, helper.reviews());
    }

    @Test
    void duller_triesLessTheOftenerItWasPressedAndALargerOneLater() {
        final Budget small = usual(model("poem"));
        final Budget huge = Budget.of(model("masterpiece"), Effort.MAX);

        assertEquals(small, small.duller(0));
        assertEquals(small.effort().lower(1), small.duller(1).effort());
        assertTrue(small.duller(1).helpers() < small.helpers());
        assertEquals(huge.effort(), huge.duller(1).effort());
        assertTrue(huge.duller(1).memory() < huge.memory(), "but it keeps less of it from the first time on");
        assertEquals(Effort.LOW, huge.duller(40).effort());
        assertTrue(huge.duller(40).helpers() >= 1 && huge.duller(40).memory() >= 200);
    }

    @Test
    void models_areEachOfANatureOfTheirOwn() {
        assertEquals(AgentModels.ALL.size(), AgentModels.ALL.stream().map(AgentModel::nature).distinct().count());
    }

    private static Budget usual(final AgentModel model) {
        return Budget.of(model, model.grade().usual());
    }

    private static AgentModel model(final String id) {
        return AgentModels.of(id).orElseThrow();
    }
}
