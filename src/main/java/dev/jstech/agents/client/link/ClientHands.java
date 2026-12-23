/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.act.Act;
import dev.jstech.agents.act.Drawing;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.ProviderClient;
import dev.jstech.agents.provider.WireFormat;
import dev.jstech.agents.run.IHands;
import dev.jstech.agents.talk.Piece;
import dev.jstech.computers.api.client.DesktopPictures;
import dev.jstech.computers.api.client.Desktops;
import java.util.Optional;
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
    @Nullable
    private ProviderClient.Call drawing;

    /** How wide the picture of a screen is that an agent looks at. */
    private static final int SCREEN = 1_024;

    /** @param effort how hard the agents it deploys try, as it does itself */
    public ClientHands(final ComputerLink link, final Supplier<String> folder, final Supplier<AgentModel> model,
                       final Supplier<Effort> effort) {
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
    public void act(final Act act, final Consumer<Outcome> then) {
        switch (act) {
            case Act.ListFiles list -> work(DoWork.Kind.LIST, list.path(), "", then);
            case Act.ReadFile read -> work(DoWork.Kind.READ, read.path(), "", then);
            case Act.SearchFiles search -> work(DoWork.Kind.SEARCH, search.path(), search.text(), then);
            case Act.DeleteFile delete -> work(DoWork.Kind.DELETE, delete.path(), "", changing(then));
            case Act.MakeFolder make -> work(DoWork.Kind.FOLDER, make.path(), "", changing(then));
            case Act.RunCommand run -> work(DoWork.Kind.RUN, folder(), run.command(), changing(then));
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
        final Consumer<Outcome> told = changing(then);
        link.work(DoWork.Kind.WRITE, path, content, before, done -> told.accept(outcome(done)));
    }

    @Override
    public void stop() {
        link.stopWork();
        if (drawing != null) {
            drawing.stop();
            drawing = null;
        }
    }

    /** Looks at the desktop in front of the player. */
    public static void look(final ComputerLink link, final Consumer<Outcome> then) {
        final boolean coming = DesktopPictures.take(link.host(), SCREEN, png -> then.accept(png.length == 0
                ? Outcome.of(false, "The screen went away before it was seen.") : new Outcome(true,
                "This is the screen now.", Optional.of(new Piece.Picture("screen", png)), Optional.empty())));
        if (!coming) {
            then.accept(Outcome.of(false, "There is no desktop in front of the player to look at."));
        }
    }

    /*
     * On the model that proposes it and trying as hard. The player has just said yes, which is what lets their provider
     * answer for it from now on; the server is told of it after, and never decides it.
     */
    private void deploy(final Duty asked, final Consumer<Outcome> then) {
        final Duty duty = new Duty(UUID.randomUUID(), asked.name(), asked.instructions(), asked.every(),
                asked.letters(), asked.commands(),
                asked.folders().stream().map(each -> Paths.in(folder(), each)).toList(),
                model.get().id(), effort.get(), asked.computer());
        final Optional<String> wrong = duty.wrong();
        if (wrong.isPresent()) {
            then.accept(Outcome.of(false, wrong.get()));
            return;
        }
        Links.leaves().give(duty.id());
        work(DoWork.Kind.DEPLOY, "", duty.json().toString(), then);
    }

    private void work(final DoWork.Kind kind, final String path, final String text, final Consumer<Outcome> then) {
        link.work(kind, path, text, null, done -> then.accept(outcome(done)));
    }

    /* A provider with a model of pictures makes it; otherwise the agent's own drawing is what there is. */
    private void draw(final Act.MakePicture picture, final Consumer<Outcome> then) {
        final Provider provider = Links.book().of(model.get());
        final boolean painter = provider.ready() && provider.format() == WireFormat.OPENAI
                && !provider.pictureModel().isEmpty() && Links.book().accepted();
        if (!painter) {
            then.accept(own(picture));
            return;
        }
        drawing = Links.providers().picture(provider, picture.words(), picture.wide(), made ->
                Minecraft.getInstance().execute(() -> {
                    drawing = null;
                    then.accept(Pictures.read(made).map(ClientHands::shown).orElseGet(() -> own(picture)));
                }), failure -> Minecraft.getInstance().execute(() -> {
                    drawing = null;
                    then.accept(own(picture));
                }));
    }

    private static Outcome own(final Act.MakePicture picture) {
        return Drawing.of(picture.drawing(), picture.wide()).map(ClientHands::shown).orElse(Outcome.of(false,
                "The drawing has no line that names a shape. Draw it again, one shape a line."));
    }

    private static Outcome shown(final Drawing drawing) {
        return new Outcome(true, "The picture is in front of the player, " + drawing.width() + " by "
                + drawing.height() + ". They can save it or hang it as the wallpaper.", Optional.empty(),
                Optional.of(drawing));
    }

    private static Outcome outcome(final WorkDone done) {
        return Outcome.of(done.ok(), done.text());
    }

    /* The windows open on the desktop read their folders again after anything that may have changed them. */
    private static Consumer<Outcome> changing(final Consumer<Outcome> then) {
        return outcome -> {
            Desktops.filesChanged();
            then.accept(outcome);
        };
    }
}
