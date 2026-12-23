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

import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;

class BudgetTest {

    @Test
    void of_holdsTheEffortToWhatTheModelCan() {
        assertEquals(Effort.MEDIUM, Budget.of(model("ode"), Effort.MAX).effort());
        assertEquals(Effort.LOW, Budget.of(model("ode"), Effort.LOW).effort());
        assertEquals(Effort.MAX, Budget.of(model("gft_big_chungus"), Effort.MAX).effort());
    }

    @Test
    void of_givesALargerModelMoreOfEverything() {
        for (final Brand brand : Brand.values()) {
            final Budget small = usual(brand.models().getFirst());
            final Budget huge = usual(brand.models().getLast());

            assertTrue(huge.steps() > 5 * small.steps() && huge.reads() > small.reads()
                    && huge.helpers() > small.helpers() && huge.answer() > small.answer(), brand.shown());
            assertEquals(0, small.reviews());
            assertTrue(huge.reviews() > 0, "what the largest did is looked over");
        }
    }

    @Test
    void of_givesNoLessForMoreEffort() {
        for (final AgentModel model : AgentModels.ALL) {
            final List<Budget> all = Effort.upTo(model.grade().most()).stream().map(each -> Budget.of(model, each))
                    .toList();

            assertEquals(all, all.stream().sorted(Comparator.comparingInt(Budget::steps)).toList(), model.shown());
            assertEquals(all, all.stream().sorted(Comparator.comparingInt(Budget::answer)).toList(), model.shown());
        }
    }

    @Test
    void ofHelper_leadsNobodyAndIsNotLookedOver() {
        final Budget helper = usual(model("legend")).ofHelper();

        assertEquals(0, helper.helpers());
        assertEquals(0, helper.reviews());
        assertTrue(helper.steps() < usual(model("legend")).steps());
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
