/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.run;

import dev.jstech.agents.act.Act;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Hands on a computer of a few files. */
final class FakeHands implements IHands {

    final Map<String, String> files = new HashMap<>();
    final List<String> ran = new ArrayList<>();
    /* What a read says of a file that is not among them, and what a command prints and whether it went well. */
    String unread = NO_FILE;
    String prints = "ok";
    boolean goesWell = true;
    /* Whether what it runs prints a stranger's words, and whether a picture is paid for. */
    boolean strange;
    boolean paints;
    int painted;

    static final String FOLDER = "/home/player/shop";

    @Override
    public String folder() {
        return FOLDER;
    }

    @Override
    public void act(final Act act, final Consumer<Outcome> then) {
        switch (act) {
            case Act.ReadFile read -> then.accept(files.containsKey(read.path())
                    ? Outcome.of(true, files.get(read.path())) : Outcome.of(false, unread));
            case Act.RunCommand run -> {
                ran.add(run.command());
                final Outcome printed = Outcome.of(goesWell, prints);
                then.accept(strange ? printed.ofAStranger() : printed);
            }
            case Act.MakePicture picture -> {
                painted += picture.paid() ? 1 : 0;
                then.accept(Outcome.of(true, "It is in front of the player."));
            }
            default -> then.accept(Outcome.of(true, "a.txt"));
        }
    }

    @Override
    public void write(final String path, final String content, final String before, final Consumer<Outcome> then) {
        files.put(path, content);
        then.accept(Outcome.of(true, "Written."));
    }

    @Override
    public boolean paints() {
        return paints;
    }

    @Override
    public void stop() {
        // Everything it does is done at once.
    }
}
