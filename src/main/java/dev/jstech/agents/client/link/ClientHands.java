/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.CommandWords;
import dev.jstech.agents.act.Drawing;
import dev.jstech.agents.book.Leaves;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.provider.WireFormat;
import dev.jstech.agents.run.IHands;
import dev.jstech.agents.talk.Piece;
import dev.jstech.computers.api.client.DesktopPictures;
import dev.jstech.computers.api.client.Desktops;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/** Does what an agent asks for on the computer it is open on, through the server, as its player. */
public final class ClientHands implements IHands {

    private final ComputerLink link;
    private final Supplier<String> folder;
    private final Supplier<AgentModel> model;
    private final Supplier<Effort> effort;
    /* What is under way for this agent, by the numbers the computer knows it by: another agent's goes on. */
    private final Set<Integer> under = new HashSet<>();
    private final boolean terminal;
    @Nullable
    private ProviderClient.Call drawing;

    /** How wide the picture of a screen is that an agent looks at. */
    private static final int SCREEN = 1_024;

    /**
     * @param effort   how hard the agents it deploys try, as it does itself
     * @param terminal whether it is open in a terminal, which shows no pictures and keeps them as files
     */
    public ClientHands(final ComputerLink link, final Supplier<String> folder, final Supplier<AgentModel> model,
                       final Supplier<Effort> effort, final boolean terminal) {
        this.terminal = terminal;
        this.link = link;
        this.folder = folder;
        this.model = model;
        this.effort = effort;
    }

    @Override
    public String folder() {
        return folder.get();
    }

    @Override
    public String home() {
        return link.standing().map(Standing::home).orElse("");
    }

    /** Whether the player's own provider makes pictures, for a model whose words they agreed to send it. */
    @Override
    public boolean paints() {
        final Provider provider = Links.book().of(model.get());
        return provider.ready() && provider.format() == WireFormat.OPENAI && !provider.pictureModel().isEmpty()
                && Recipient.of(provider).told();
    }

    @Override
    public void act(final Act act, final Consumer<Outcome> then) {
        switch (act) {
            case Act.ListFiles list -> work(DoWork.Kind.LIST, list.path(), "", then);
            case Act.ReadFile read -> work(DoWork.Kind.READ, read.path(), "", then);
            case Act.SearchFiles search -> work(DoWork.Kind.SEARCH, search.path(), search.text(), then);
            case Act.DeleteFile delete -> work(DoWork.Kind.DELETE, delete.path(), "", changing(then));
            case Act.MakeFolder make -> work(DoWork.Kind.FOLDER, make.path(), "", changing(then));
            case Act.RunCommand run -> {
                final boolean strange = CommandWords.reachesOut(run.command());
                final Consumer<Outcome> told = changing(then);
                work(DoWork.Kind.RUN, folder(), run.command(), outcome -> told.accept(strange
                        ? outcome.ofAStranger() : outcome));
            }
            case Act.SeeScreen ignored -> look(link, then);
            case Act.MakePicture picture -> draw(picture, then);
            case Act.ListAgents ignored -> work(DoWork.Kind.AGENTS, "", "", then);
            case Act.AskAgent ask -> work(DoWork.Kind.LETTER, ask.to(), ask.words(), then);
            case Act.Deploy deploy -> deploy(deploy.duty(), then);
            case Act.Retire retire -> work(DoWork.Kind.RETIRE, retire.name(), "", then);
            default -> then.accept(Outcome.of(false, "That cannot be done here."));
        }
    }

    @Override
    public void write(final String path, final String content, @Nullable final String before,
                      final Consumer<Outcome> then) {
        work(DoWork.Kind.WRITE, path, content, before, changing(then));
    }

    @Override
    public void stop() {
        link.stopWork(under);
        under.clear();
        if (drawing != null) {
            drawing.stop();
            drawing = null;
        }
    }

    /** Looks at the desktop in front of the player. */
    public static void look(final ComputerLink link, final Consumer<Outcome> then) {
        final boolean coming = DesktopPictures.take(link.host(), SCREEN, png -> then.accept(png.length == 0
                ? Outcome.of(false, "The screen went away before it was seen.") : new Outcome(true,
                "This is the screen now.", Optional.of(new Piece.Picture("screen", png)), Optional.empty(), false)));
        if (!coming) {
            then.accept(Outcome.of(false, "The desktop is not in front of the player now, so there is nothing to look"
                    + " at."));
        }
    }

    /*
     * On the model that proposes it and trying as hard. The player has just said yes, which is what lets their provider
     * answer for it from now on: that is written down once it is at work, for this place, this model and this provider.
     */
    private void deploy(final Duty asked, final Consumer<Outcome> then) {
        final AgentModel on = model.get();
        final boolean mine = Links.book().of(on).ready();
        final Duty duty = new Duty(UUID.randomUUID(), asked.name(), asked.instructions(), asked.every(),
                asked.hears(), asked.commands(), asked.folders(), on.id(), effort.get(), asked.computer(),
                Recipient.away(link, on));
        final Optional<String> wrong = duty.wrong();
        if (wrong.isPresent()) {
            then.accept(Outcome.of(false, wrong.get()));
            return;
        }
        work(DoWork.Kind.DEPLOY, "", duty.json().toString(), outcome -> {
            if (outcome.ok() && mine) {
                Links.leaves().give(new Leaves.Leave(duty.id(), duty.name(), Links.place(), on.id(), duty.effort(),
                        Recipient.of(Links.book().of(on)).id()));
            }
            then.accept(outcome);
        });
    }

    private void work(final DoWork.Kind kind, final String path, final String text, final Consumer<Outcome> then) {
        work(kind, path, text, null, then);
    }

    private void work(final DoWork.Kind kind, final String path, final String text, @Nullable final String before,
                      final Consumer<Outcome> then) {
        final int[] id = new int[1];
        final boolean[] over = new boolean[1];
        id[0] = link.work(kind, path, text, before, done -> {
            over[0] = true;
            under.remove(id[0]);
            then.accept(outcome(done));
        });
        if (!over[0]) {
            under.add(id[0]);
        }
    }

    /* A provider with a model of pictures makes it; otherwise the agent's own drawing is what there is. */
    private void draw(final Act.MakePicture picture, final Consumer<Outcome> then) {
        if (!picture.paid() || !paints()) {
            then.accept(own(picture, ""));
            return;
        }
        final Minecraft game = Minecraft.getInstance();
        drawing = Links.providers().picture(Links.book().of(model.get()), picture.words(), picture.wide(), made -> {
            final Optional<Drawing> read = Pictures.read(made);
            game.execute(() -> {
                drawing = null;
                then.accept(read.map(each -> shown(each, "")).orElseGet(() -> own(picture, "The model of pictures sent"
                        + " something that is no picture this game reads, so your own drawing is shown instead. ")));
            });
        }, failure -> game.execute(() -> {
            drawing = null;
            then.accept(own(picture, "The model of pictures could not make it (" + AgentTexts.why(failure.kind(),
                    model.get()) + "), so your own drawing is shown instead. Tell the player why. "));
        }));
    }

    private Outcome own(final Act.MakePicture picture, final String why) {
        final String missed = Drawing.missed(picture.drawing(), picture.wide());
        return Drawing.of(picture.drawing(), picture.wide()).map(drawing -> shown(drawing, why
                + (missed.isEmpty() ? "" : missed + ". Draw it again if that matters. "))).orElse(Outcome.of(false,
                why + "The drawing has no line that names a shape. Draw it again, one shape a line."));
    }

    private Outcome shown(final Drawing drawing, final String before) {
        final String size = drawing.width() + " by " + drawing.height();
        return new Outcome(true, before + (terminal ? "The picture, " + size + ", is kept among the player's pictures on"
                + " this computer; the terminal tells them under which name." : "The picture is in front of the player, "
                + size + ". They can save it or hang it as the wallpaper."), Optional.empty(),
                Optional.of(drawing), false);
    }

    private static Outcome outcome(final WorkDone done) {
        final Outcome out = Outcome.of(done.ok(), done.text());
        return done.strange() ? out.ofAStranger() : out;
    }

    /* The windows open on the desktop read their folders again after anything that may have changed them. */
    private static Consumer<Outcome> changing(final Consumer<Outcome> then) {
        return outcome -> {
            Desktops.filesChanged();
            then.accept(outcome);
        };
    }
}
