/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.run.IHands;
import dev.jstech.core.api.client.ManualPages;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** The game's manuals as an agent reads them: a page when it names one, and the pages that speak of it otherwise. */
final class Manuals {

    private static final int MOST = 12;

    private Manuals() {
    }

    static IHands.Outcome look(final String words) {
        final List<ManualPages.Page> found = ManualPages.find(words, MOST);
        if (found.isEmpty()) {
            return IHands.Outcome.of(false, "No page of the manuals speaks of that. Look for it with fewer or other"
                    + " words, one alone if need be.");
        }
        final Optional<ManualPages.Page> one = found.size() == 1 ? Optional.of(found.getFirst())
                : found.stream().filter(page -> page.title().equalsIgnoreCase(words.strip())).findFirst();
        return one.flatMap(page -> ManualPages.text(page.id())).map(text -> IHands.Outcome.of(true, text))
                .orElseGet(() -> IHands.Outcome.of(true, "These pages speak of it. Give a page's title to read it.\n"
                        + found.stream().map(page -> "- " + page.title() + " (" + page.manual() + "): " + page.line())
                        .collect(Collectors.joining("\n"))));
    }
}
