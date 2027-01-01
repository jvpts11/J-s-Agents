/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.content;

import dev.jstech.agents.model.Brand;
import dev.jstech.computers.api.shell.IShellCall;
import dev.jstech.computers.api.shell.IShellCommand;
import dev.jstech.computers.api.shell.ShellManual;
import dev.jstech.computers.program.cli.CommandGroup;
import dev.jstech.computers.program.cli.CommandScope;
import dev.jstech.core.text.Text;
import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;

/**
 * What opens an agent in a terminal: {@code brent}, {@code tome} and {@code orion}, each with a request after it or
 * none. What is piped into it goes with the request, as {@code cat log.txt | brent "what is wrong here?"} does.
 */
final class AgentCommand implements IShellCommand {

    private final Brand brand;

    /** What stands between the folder and the request, in what the agent's program is told as it opens. */
    static final char BETWEEN = '\n';
    /* What the program is told is no longer than this, the folder and the request in it. */
    private static final int MOST_TOLD = 1_024;

    AgentCommand(final Brand brand) {
        this.brand = brand;
    }

    /** The sentences the prompt shows of these commands. */
    @TextHolder
    static final class Texts {

        private static final TextKey BRENT = TextKey.of("jsagents.command.brent",
                "Opens Brent Code, Neurotic's coding agent, in this folder");
        private static final TextKey TOME = TextKey.of("jsagents.command.tome",
                "Has tome, ClosedAI's agent, do one thing in this folder");
        private static final TextKey ORION = TextKey.of("jsagents.command.orion",
                "Opens Orion-CLI, Doodle's agent, which sees the screen");
        private static final TextKey USAGE = TextKey.of("jsagents.command.usage", "%s [options] [request]");
        private static final TextKey ABOUT = TextKey.of("jsagents.command.about",
                "Works on the files of this computer, in the folder you are in. It asks before it changes anything or"
                        + " runs a command. A model of its has to be loaded on a machine of the network.");
        private static final TextKey EFFORT = TextKey.of("jsagents.command.effort",
                "How hard it tries: more thought and a longer wait. A small model stops at medium.");
        private static final TextKey MODE = TextKey.of("jsagents.command.mode",
                "How much it does before it asks: --edits changes files on its own, --auto goes on by itself until it"
                        + " is done. It asks about everything when neither is said.");
        private static final TextKey PLAN = TextKey.of("jsagents.command.plan",
                "Only reads, and shows a plan that nothing is changed before you accept");
        private static final TextKey GOAL = TextKey.of("jsagents.command.goal",
                "The request is something you want to be so: it works round after round until it is");
        private static final TextKey CONTINUE = TextKey.of("jsagents.command.continue",
                "Goes on with the last conversation held in this folder");
        private static final TextKey RESUME = TextKey.of("jsagents.command.resume",
                "Has you pick which conversation it goes on with");
        private static final TextKey PRINT = TextKey.of("jsagents.command.print",
                "Does what is asked, prints its answer and gives the prompt back");
        private static final TextKey UNKNOWN = TextKey.of("jsagents.command.unknown_option",
                "%1$s: unknown option %2$s. help %1$s lists what there is");
        private static final TextKey REQUEST = TextKey.of("jsagents.command.request",
                "What you want done, in quotes when it has any of | < > in it");
        private static final TextKey EXAMPLE = TextKey.of("jsagents.command.example", "asks it that at once");
        private static final TextKey NEEDS_PLAYER = TextKey.of("jsagents.command.needs_player",
                "%s answers a person at the terminal, not a script");

        private Texts() {
        }
    }

    @Override
    public String name() {
        return brand.command();
    }

    @Override
    public Text summary() {
        return switch (brand) {
            case BRENT -> Texts.BRENT.text();
            case GFT -> Texts.TOME.text();
            case ORION -> Texts.ORION.text();
        };
    }

    @Override
    public CommandScope scope() {
        return CommandScope.everywhere().fromPackage(AgentsContent.terminal(brand).toString());
    }

    @Override
    public CommandGroup group() {
        return CommandGroup.PROGRAMMING;
    }

    @Override
    public ShellManual manual() {
        final ShellManual.Builder page = ShellManual.usage(Texts.USAGE.with(name())).says(Texts.ABOUT)
                .option(AgentOptions.EFFORT + " low|medium|high|xhigh|max", Texts.EFFORT)
                .option(AgentOptions.EDITS + ", " + AgentOptions.AUTO, Texts.MODE);
        if (brand == Brand.BRENT) {
            page.option(AgentOptions.PLAN, Texts.PLAN);
        }
        page.option(AgentOptions.GOAL, Texts.GOAL)
                .option(AgentOptions.CONTINUE_SHORT + ", " + AgentOptions.CONTINUE, Texts.CONTINUE);
        if (brand != Brand.GFT) {
            page.option(AgentOptions.RESUME_SHORT + ", " + AgentOptions.RESUME, Texts.RESUME)
                    .option(AgentOptions.PRINT_SHORT + ", " + AgentOptions.PRINT, Texts.PRINT);
        }
        return page.option("request", Texts.REQUEST)
                .example(name() + " \"add a page that lists what was sold today\"", Texts.EXAMPLE).build();
    }

    @Override
    public void run(final IShellCall call) {
        if (call.player().isEmpty()) {
            call.out().error(Texts.NEEDS_PLAYER.with(brand.terminal()));
            return;
        }
        final String wrong = AgentOptions.wrong(brand, call.typed());
        if (!wrong.isEmpty()) {
            call.out().error(Texts.UNKNOWN.with(name(), wrong));
            return;
        }
        final StringBuilder request = new StringBuilder(unquoted(call.typed().strip()));
        final String piped = String.join("\n", call.input());
        if (!piped.isBlank()) {
            request.append(request.isEmpty() ? "" : "\n\n");
            // Of what does not fit it is told the end, where a tool says how it went.
            final int room = Math.max(0, MOST_TOLD - call.folder().length() - 1 - request.length());
            request.append(piped, Math.max(0, piped.length() - room), piped.length());
        }
        call.openTerminal(AgentsContent.terminal(brand), call.folder() + BETWEEN + request);
    }

    private static String unquoted(final String typed) {
        final boolean quoted = typed.length() > 1 && typed.startsWith("\"") && typed.endsWith("\"")
                && typed.indexOf('"', 1) == typed.length() - 1;
        return quoted ? typed.substring(1, typed.length() - 1) : typed;
    }
}
