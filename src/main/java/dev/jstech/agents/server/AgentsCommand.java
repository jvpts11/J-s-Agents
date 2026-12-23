/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import com.mojang.brigadier.CommandDispatcher;
import dev.jstech.core.text.GameText;
import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** {@code /jsagents reload}: reads the server's file of providers again, for who runs the server. */
@TextHolder
public final class AgentsCommand {

    private static final TextKey READ = TextKey.of("jsagents.command.reload",
            "The server's providers were read again: they answer for %s models.");

    private static final int OWNER = 3;

    private AgentsCommand() {
    }

    public static void register(final CommandDispatcher<CommandSourceStack> to) {
        to.register(Commands.literal("jsagents").requires(source -> source.hasPermission(OWNER))
                .then(Commands.literal("reload").executes(context -> AgentsServer.now().map(server -> {
                    server.book().load();
                    final int ready = server.book().ready().size();
                    context.getSource().sendSuccess(() -> GameText.component(READ.with(ready)), true);
                    return ready;
                }).orElse(0))));
    }
}
