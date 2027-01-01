/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.client.link.ClientBrain;
import dev.jstech.agents.client.link.ComputerLink;
import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.provider.Answer;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.run.Entry;
import dev.jstech.agents.run.IBrain;
import dev.jstech.agents.run.Prompts;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Question;
import dev.jstech.computers.api.client.IAutopilotAnswerer;
import dev.jstech.computers.host.IHostAddress;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.chat.Component;

/**
 * Answers what Frames 12's Autopilot has no command for, with the smallest of the agents' models that would answer on
 * the computer's network, or the one the player's file names.
 */
final class AutopilotHand implements IAutopilotAnswerer {

    /* The model that would answer as it was last asked, for the pane to name. */
    private AgentModel answering = AgentModels.ALL.getFirst();

    /* A model's thinking counts as its answer does, so three sentences may take far more than they are long. */
    private static final int MOST = 8_192;
    /* What the player's file says for Autopilot to stay inside the game. */
    private static final String OFF = "off";

    @Override
    public Component name() {
        return Component.literal(answering.brand().shown().equals(answering.shown()) ? answering.shown()
                : answering.brand().shown() + " (" + answering.shown() + ")");
    }

    @Override
    public boolean ready(final IHostAddress computer) {
        if (Links.book().autopilot().equalsIgnoreCase(OFF)) {
            return false;
        }
        // Asked for as long as the pane is up: what it needs to know of the computer is kept fresh meanwhile.
        final ComputerLink link = Links.to(computer);
        link.watch();
        if (link.standing().isEmpty()) {
            // The first question on a computer may come before it said what is loaded: the answer waits for that.
            return !Links.book().ready().isEmpty();
        }
        final Optional<AgentModel> found = model(link);
        found.ifPresent(model -> answering = model);
        return found.isPresent();
    }

    @Override
    public void answer(final IHostAddress computer, final String question, final IReply reply) {
        final ComputerLink link = Links.to(computer);
        link.known(() -> ask(link, question, reply));
    }

    private void ask(final ComputerLink link, final String question, final IReply reply) {
        final AgentModel model = model(link).orElse(answering);
        answering = model;
        final Prompts.Place place = new Prompts.Place(link.standing().map(Standing::computer).orElse(""),
                link.standing().map(Standing::system).orElse(""), List.of(), "", "");
        final StringBuilder so = new StringBuilder();
        new ClientBrain(link, () -> model).ask(UUID.randomUUID(), new IBrain.Talk(UUID.randomUUID(), "Autopilot"),
                new Question(Prompts.autopilot(model.brand(), place),
                List.of(Message.said(question)), List.of(), MOST, Effort.LOW), new IBrain.IHearing() {
                    @Override
                    public void queued(final int before) {
                        // The pane says it is waiting already.
                    }

                    @Override
                    public void words(final String more) {
                        so.append(more);
                        reply.soFar(so.toString());
                    }

                    @Override
                    public void done(final Answer answer) {
                        final String words = answer.message().words().strip();
                        final boolean cut = answer.end() == Answer.End.CUT;
                        final String note = !cut && !words.isEmpty() ? ""
                                : AgentTexts.say(cut ? Entry.Noted.Note.CUT : Entry.Noted.Note.SILENT, model);
                        reply.done(words.isEmpty() || note.isEmpty() ? words + note : words + "\n" + note);
                    }

                    @Override
                    public void failed(final Failure failure) {
                        reply.failed(Component.literal(AgentTexts.title(failure.kind(), model) + " "
                                + AgentTexts.why(failure.kind(), model)));
                    }
                });
    }

    private static Optional<AgentModel> model(final ComputerLink link) {
        final Optional<AgentModel> wanted = AgentModels.of(Links.book().autopilot());
        if (wanted.isPresent()) {
            return wanted.filter(model -> ClientBrain.trouble(link, model).isEmpty());
        }
        return AgentModels.ALL.stream().filter(model -> ClientBrain.trouble(link, model).isEmpty())
                .min(Comparator.comparingLong(AgentModel::parameters));
    }
}
