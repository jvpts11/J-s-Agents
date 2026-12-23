/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Diff;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * A second look at what an agent did, by one that did none of it: what it is told, and what it makes of it. The larger
 * models have their work looked over before they call it done.
 */
final class Reviews {

    /** What begins the words a reviewer's findings are given back to the agent with. */
    static final String FOUND = "[Second look: ";

    private static final String FINE = "good";
    private static final int MOST_DIFF = 6_000;
    private static final int MOST_OUTCOME = 1_200;

    private Reviews() {
    }

    /** What the reviewer is asked: what the player wanted, what was done about it since, and what the agent says. */
    static String task(final List<Entry> entries, final String folder) {
        int from = entries.size() - 1;
        while (from > 0 && !(entries.get(from) instanceof Entry.Said)) {
            from--;
        }
        final StringBuilder out = new StringBuilder("The player asked:\n");
        out.append(entries.get(from) instanceof Entry.Said said ? said.words() : "(their words are not here)");
        out.append("\n\nWhat was done:\n");
        String account = "";
        for (final Entry each : entries.subList(from, entries.size())) {
            switch (each) {
                case Entry.Did did when did.state() == Entry.Did.State.DONE && did.act().changes() -> did(did, folder,
                        out);
                case Entry.Wrote wrote -> account = wrote.words();
                default -> {
                    // What it read and thought on the way is not what is looked over.
                }
            }
        }
        return out.append("\nWhat the agent says of it:\n").append(account).toString();
    }

    /** Whether the reviewer found nothing to put right. */
    static boolean fine(final String words) {
        final String said = words.strip().toLowerCase(Locale.ROOT).replaceAll("^[*_`\"]+", "");
        return said.isEmpty() || said.startsWith(FINE);
    }

    /** What the agent is told of what was found. */
    static String found(final String words) {
        return FOUND + "somebody else looked over what you did and found this. Put right what is right in it, leave"
                + " what is not, and tell the player in a sentence or two how it stands.]\n" + words.strip();
    }

    private static void did(final Entry.Did did, final String folder, final StringBuilder to) {
        final String brief = Telling.brief(did.act(), folder);
        switch (did.act()) {
            case Act.RunCommand ignored -> to.append("Ran: ").append(brief).append('\n')
                    .append(cut(did.outcome(), MOST_OUTCOME)).append('\n');
            default -> to.append("Changed ").append(brief).append('\n')
                    .append(did.diff().map(diff -> cut(written(diff), MOST_DIFF)).orElse("")).append('\n');
        }
    }

    private static String written(final Diff diff) {
        return diff.lines().stream().map(line -> switch (line.kind()) {
            case ADDED -> "+ " + line.text();
            case REMOVED -> "- " + line.text();
            default -> "  " + line.text();
        }).collect(Collectors.joining("\n"));
    }

    private static String cut(final String text, final int most) {
        return text.length() <= most ? text : text.substring(0, most) + "\n(the rest is left out)";
    }
}
