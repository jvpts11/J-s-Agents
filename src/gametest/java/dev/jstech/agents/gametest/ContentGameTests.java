/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.gametest;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Grade;
import dev.jstech.agents.run.Prompts;
import dev.jstech.agents.yard.AgentsYard;
import dev.jstech.agents.yard.YardSetup;
import dev.jstech.computers.ai.ModelFile;
import dev.jstech.computers.api.machine.CommandAnswer;
import dev.jstech.computers.api.machine.ComputerFolder;
import dev.jstech.computers.api.machine.IPrompt;
import dev.jstech.computers.registry.ComputingComponents;
import dev.jstech.testkit.gametest.GameTestPlayers;
import dev.jstech.testkit.gametest.ScenarioBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the mod adds to the game: its models, their files left in the old datacenters, its programs and commands. */
@GameTestHolder(JsAgents.MODID)
@PrefixGameTestTemplate(false)
public final class ContentGameTests {

    private static final int LONG = 2_400;
    private static final int CHESTS = 400;

    private ContentGameTests() {
    }

    /** Every model is one J's Computers knows, by its own name, its size and its window. */
    @GameTest(template = YardSetup.ARENA)
    public static void models_areAmongTheNetworks(final GameTestHelper helper) {
        for (final AgentModel model : AgentModels.ALL) {
            helper.assertTrue(AgentsYard.def(model).name().equals(model.shown())
                    && AgentsYard.def(model).parameters() == model.parameters()
                    && AgentsYard.def(model).largestWindow() == model.window(), model.shown() + " is as it was made");
        }
        helper.succeed();
    }

    /** The mod's own tables give a medium with a model of the agents' on it, each table every one it names. */
    @GameTest(template = YardSetup.ARENA)
    public static void models_areGivenByTheirTables(final GameTestHelper helper) {
        final Set<String> found = new TreeSet<>();
        for (final String table : List.of("small", "medium", "large", "huge")) {
            for (int i = 0; i < CHESTS; i++) {
                final List<ItemStack> drawn = drawn(helper, JsAgents.id("models/" + table));
                helper.assertTrue(drawn.size() == 1 && carried(drawn.getFirst()) != null, table + " gives one model");
                found.add(carried(drawn.getFirst()));
            }
        }
        final Set<String> all = new TreeSet<>(AgentModels.ALL.stream().map(AgentModel::shown).toList());
        helper.assertTrue(found.equals(all), "every model is found somewhere: " + found);
        helper.succeed();
    }

    /** They are among what the abandoned datacenters' chests hold, now and then, and in no other chest. */
    @GameTest(template = YardSetup.ARENA)
    public static void models_areFoundInTheAbandonedDatacenters(final GameTestHelper helper) {
        final double found = share(helper, "jsc:chests/abandoned/hyperscale_datacenter/exa");
        helper.assertTrue(found > 0.1 && found < 0.6, "a chest there has one now and then: " + found);
        helper.assertTrue(share(helper, "jsc:chests/abandoned/hyperscale_datacenter/exa_vault") > 0.25,
                "and its vault more often");
        helper.assertTrue(share(helper, "minecraft:chests/simple_dungeon") == 0.0, "and a dungeon never");
        helper.succeed();
    }

    /** The largest are rare, and still somebody who goes on looking finds each: one campus holds a single such vault. */
    @GameTest(template = YardSetup.ARENA)
    public static void models_ofTheLargestAreWorthLookingFor(final GameTestHelper helper) {
        final Map<String, Integer> found = new TreeMap<>();
        for (int i = 0; i < CHESTS; i++) {
            drawn(helper, ResourceLocation.parse("jsc:chests/abandoned/hyperscale_datacenter/exa_vault")).stream()
                    .map(ContentGameTests::carried).filter(Objects::nonNull)
                    .forEach(name -> found.merge(name, 1, Integer::sum));
        }
        for (final AgentModel model : AgentModels.ALL) {
            final double share = (double) found.getOrDefault(model.shown(), 0) / CHESTS;
            helper.assertTrue(model.grade() != Grade.HUGE || share > 0.05, "one vault in twenty at the least has "
                    + model.shown() + ": " + found);
        }
        helper.succeed();
    }

    /** The three commands are of the prompt once their programs are on the computer, and of no computer without. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void commands_comeWithTheirPrograms(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> {
                    final ServerPlayer player = GameTestPlayers.connected(helper, "agents-prompt");
                    try {
                        final IPrompt prompt = yard.open().prompt(JsAgents.id("tests"), player);
                        for (final Brand brand : Brand.values()) {
                            final CommandAnswer manual = prompt.type("help " + brand.command());
                            helper.assertTrue(!manual.failed() && manual.lines().stream().anyMatch(line ->
                                    line.text().contains(brand.command())), brand.command() + " has its manual");
                        }
                    } finally {
                        GameTestPlayers.leave(player);
                    }
                    // A computer runs a line of its own, with nobody at it, only to be told it needs somebody.
                    final CommandAnswer script = yard.open().prompt(JsAgents.id("script"), null)
                            .type("brent \"hello\"");
                    helper.assertTrue(script.failed() && script.lines().toString().contains("Brent Code"),
                            "an agent answers a person: " + script.lines());
                })
                .thenSucceed();
    }

    /** What the agents are told of the game's languages is so: the program and the page build, the questions answer. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void examples_theAgentsAreShownWorkInTheGame(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        yard.compiles();
        final List<String> lines = new ArrayList<>(List.of("sigma build Hello.sgs", "sigma build Counter.sgs",
                "sigma build Stock.blz", "help iql"));
        Prompts.QUESTIONS.forEach(question -> lines.add("iql " + question));
        final IPrompt[] prompt = new IPrompt[1];
        final GameTestSequence sequence = helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.stands(), "the computer comes up on its network"))
                .thenExecute(() -> {
                    final String folder = yard.open().files().folder(ComputerFolder.HOME);
                    helper.assertTrue(yard.open().files().write(folder + "/Hello.sgs", Prompts.PROGRAM).ok()
                            && yard.open().files().write(folder + "/Counter.sgs", Prompts.WINDOW).ok()
                            && yard.open().files().write(folder + "/Stock.blz", Prompts.PAGE).ok(), "all are written");
                    helper.assertTrue(yard.open().programs().stream().map(ResourceLocation::getPath).toList()
                            .containsAll(Prompts.TOOLS), "what builds them is on the computer");
                    prompt[0] = yard.open().prompt(JsAgents.id("tests"), null);
                    prompt[0].type("cd " + folder);
                });
        for (final String line : lines) {
            sequence.thenExecute(() -> {
                        final CommandAnswer answer = prompt[0].type(line);
                        helper.assertTrue(!answer.failed(), line + ": " + answer.lines());
                    })
                    .thenWaitUntil(() -> helper.assertTrue(!prompt[0].busy(), line + " ends"));
        }
        sequence.thenSucceed();
    }

    /** The windows are programs of the computer, by their agents' names. */
    @GameTest(template = YardSetup.ARENA, timeoutTicks = LONG)
    public static void programs_areOnTheComputer(final GameTestHelper helper) {
        final AgentsYard yard = AgentsYard.build(ScenarioBuilder.forGameTest(helper));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.open().ready(), "the computer comes up"))
                .thenExecute(() -> {
                    for (final Brand brand : Brand.values()) {
                        helper.assertTrue(yard.open().hasProgram(AgentsContent.window(brand))
                                && yard.open().hasProgram(AgentsContent.terminal(brand)), brand.shown() + " is on it");
                    }
                })
                .thenSucceed();
    }

    /* How many of the chests of that table have a model of the agents', of all of them. */
    private static double share(final GameTestHelper helper, final String table) {
        int found = 0;
        for (int i = 0; i < CHESTS; i++) {
            if (drawn(helper, ResourceLocation.parse(table)).stream().anyMatch(stack -> carried(stack) != null)) {
                found++;
            }
        }
        return (double) found / CHESTS;
    }

    private static List<ItemStack> drawn(final GameTestHelper helper, final ResourceLocation table) {
        final LootTable found = helper.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(
                Registries.LOOT_TABLE, table));
        helper.assertTrue(found != LootTable.EMPTY, table + " is a table there is");
        return found.getRandomItems(new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN,
                Vec3.atCenterOf(helper.absolutePos(BlockPos.ZERO))).create(LootContextParamSets.CHEST));
    }

    /* The agents' model a medium carries, by its name, or null. */
    private static String carried(final ItemStack medium) {
        final String file = medium.get(ComputingComponents.CARRIED_MODEL.get());
        final ModelFile model = file == null ? null : ModelFile.read(file);
        return model != null && model.language().startsWith(JsAgents.MODID + ":") ? model.name() : null;
    }
}
