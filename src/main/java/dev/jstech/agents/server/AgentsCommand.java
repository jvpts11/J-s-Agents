/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.jstech.core.text.GameText;
import dev.jstech.core.text.Text;
import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /jsagents}, for who runs the server: reads its file of providers again, says what is asked with them, and
 * lists, pauses or takes off the agents players left at work.
 */
@TextHolder
public final class AgentsCommand {

    private static final TextKey READ = TextKey.of("jsagents.command.reload",
            "The server's providers were read again: they answer for %s models.");
    private static final TextKey UNREAD = TextKey.of("jsagents.command.reload.unread",
            "%s does not read, so the settings from before go on. The server's log says where it goes wrong.");
    private static final TextKey WRONG = TextKey.of("jsagents.command.reload.wrong", "Wrong there: %s.");
    private static final TextKey NO_USAGE = TextKey.of("jsagents.command.asked.none",
            "Nobody asked anything with the server's keys this hour.");
    private static final TextKey USAGE = TextKey.of("jsagents.command.asked",
            "%s: %s questions and about %s tokens this hour");
    private static final TextKey NO_DUTIES = TextKey.of("jsagents.command.duties.none", "No agent is at work here.");
    private static final TextKey PAUSED = TextKey.of("jsagents.command.duties.paused", "%s agents at work were paused.");
    private static final TextKey RETIRED = TextKey.of("jsagents.command.duties.retired",
            "%s agents at work were taken off.");
    private static final TextKey NOBODY = TextKey.of("jsagents.command.duties.nobody",
            "No agent at work goes by %s: name one, its address, or a player.");
    private static final int OWNER = 3;
    private static final String NAME = "name";

    private AgentsCommand() {
    }

    public static void register(final CommandDispatcher<CommandSourceStack> to) {
        to.register(Commands.literal("jsagents").requires(source -> source.hasPermission(OWNER))
                .then(Commands.literal("reload").executes(context -> on(context, AgentsCommand::reload)))
                .then(Commands.literal("asked").executes(context -> on(context, AgentsCommand::usage)))
                .then(Commands.literal("duties").executes(context -> on(context, AgentsCommand::duties))
                        .then(Commands.literal("pause").then(Commands.argument(NAME, StringArgumentType.greedyString())
                                .executes(context -> on(context, (source, server) -> operate(source, server,
                                        StringArgumentType.getString(context, NAME), false)))))
                        .then(Commands.literal("retire").then(Commands.argument(NAME, StringArgumentType.greedyString())
                                .executes(context -> on(context, (source, server) -> operate(source, server,
                                        StringArgumentType.getString(context, NAME), true)))))));
    }

    /** One thing it does, and what it counts of it. */
    @FunctionalInterface
    private interface IDoing {

        int does(CommandSourceStack source, AgentsServer server);
    }

    private static int on(final CommandContext<CommandSourceStack> context, final IDoing doing) {
        return AgentsServer.now().map(server -> doing.does(context.getSource(), server)).orElse(0);
    }

    private static int reload(final CommandSourceStack source, final AgentsServer server) {
        final boolean read = server.book().load();
        // What a provider would not take before may be what was just put right.
        server.client().forget();
        if (!read) {
            source.sendFailure(GameText.component(UNREAD.with("jsagents-server.toml")));
            return 0;
        }
        final int ready = server.book().ready().size();
        say(source, READ.with(ready));
        server.book().wrong().forEach(each -> source.sendFailure(GameText.component(WRONG.with(each))));
        return ready;
    }

    private static int usage(final CommandSourceStack source, final AgentsServer server) {
        final Map<UUID, QuestionLimit.Usage> all = server.limit().usage();
        if (all.isEmpty()) {
            say(source, NO_USAGE.text());
        }
        all.forEach((player, usage) -> {
            final ServerPlayer there = source.getServer().getPlayerList().getPlayer(player);
            say(source, USAGE.with(there == null ? player.toString() : there.getGameProfile().getName(),
                    usage.questions(), usage.tokens()));
        });
        return all.size();
    }

    private static int duties(final CommandSourceStack source, final AgentsServer server) {
        final List<String> all = server.duties().lines();
        if (all.isEmpty()) {
            say(source, NO_DUTIES.text());
        }
        all.forEach(each -> say(source, Text.literal(each)));
        return all.size();
    }

    private static int operate(final CommandSourceStack source, final AgentsServer server, final String named,
                               final boolean off) {
        final int many = server.duties().operates(named, off);
        if (many == 0) {
            source.sendFailure(GameText.component(NOBODY.with(named)));
        } else {
            say(source, (off ? RETIRED : PAUSED).with(many));
        }
        return many;
    }

    private static void say(final CommandSourceStack source, final Text what) {
        source.sendSuccess(() -> GameText.component(what), true);
    }
}
