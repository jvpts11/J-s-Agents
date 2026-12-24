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
import dev.jstech.agents.yard.YardSetup;
import dev.jstech.core.guide.markdown.CodecJsonBlocks;
import dev.jstech.core.guide.markdown.ManualFile;
import dev.jstech.core.guide.markdown.MarkdownManuals;
import dev.jstech.core.guide.markdown.ModManualFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The mod's book: it reads whole in both its languages, names pages there are, and is made at a table. */
@GameTestHolder(JsAgents.MODID)
@PrefixGameTestTemplate(false)
public final class HandbookGameTests {

    private static final String BOOK = "jsagents:handbook";
    private static final String PORTUGUESE = "pt_br";
    /* A page named in a sentence or at a page's end. */
    private static final Pattern LINK = Pattern.compile("\\]\\((js[a-z]*:[a-z0-9_]+)\\)|(?:SEE\\] |, )(js[a-z]*:[a-z0-9_]+)");

    private HandbookGameTests() {
    }

    @GameTest(template = YardSetup.ARENA)
    public static void handbook_readsWholeInBothLanguages(final GameTestHelper helper) {
        final MarkdownManuals.Gathered english = gathered(ManualFile.ENGLISH);
        final MarkdownManuals.Gathered portuguese = gathered(PORTUGUESE);
        for (final MarkdownManuals.Gathered each : List.of(english, portuguese)) {
            helper.assertTrue(each.problems().stream().noneMatch(problem -> problem.contains(JsAgents.MODID)),
                    "its files say what they mean: " + each.problems().stream()
                            .filter(problem -> problem.contains(JsAgents.MODID)).toList());
            helper.assertTrue(each.manuals().containsKey(BOOK) && each.manuals().get(BOOK).chapters().stream()
                    .allMatch(chapter -> each.chapters().containsKey(chapter)), "its chapter is one there is: "
                    + each.manuals().get(BOOK));
        }
        helper.assertTrue(ours(english).size() == 17 && ours(english).equals(ours(portuguese)),
                "both have the same pages: " + ours(english) + " and " + ours(portuguese));
        helper.succeed();
    }

    /** Every page it sends the reader to is there, in this book or in the series' own. */
    @GameTest(template = YardSetup.ARENA)
    public static void handbook_sendsToPagesThereAre(final GameTestHelper helper) {
        final Set<String> pages = gathered(ManualFile.ENGLISH).entries().keySet();
        final Set<String> lost = new TreeSet<>();
        final Path root = ModList.get().getModFileById(JsAgents.MODID).getFile().findResource("assets",
                JsAgents.MODID, "jstech", "manuals");
        try (Stream<Path> files = Files.walk(root)) {
            for (final Path file : files.filter(path -> path.toString().endsWith(".md")).toList()) {
                final Matcher named = LINK.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (named.find()) {
                    final String page = named.group(1) != null ? named.group(1) : named.group(2);
                    if (!pages.contains(page)) {
                        lost.add(file.getFileName() + " names " + page);
                    }
                }
            }
        } catch (final IOException unread) {
            throw new UncheckedIOException(unread);
        }
        helper.assertTrue(lost.isEmpty(), "pages that are nowhere: " + lost);
        helper.succeed();
    }

    @GameTest(template = YardSetup.ARENA)
    public static void handbook_isBoundAtATable(final GameTestHelper helper) {
        final ItemStack leather = new ItemStack(Items.LEATHER);
        final ItemStack paper = new ItemStack(Items.PAPER);
        final CraftingInput table = CraftingInput.of(3, 3, List.of(leather, paper, ItemStack.EMPTY, leather, paper,
                new ItemStack(Items.FEATHER), leather, paper, ItemStack.EMPTY));
        final ItemStack made = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, table,
                helper.getLevel()).map(recipe -> recipe.value().assemble(table, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(made.is(AgentsContent.HANDBOOK.get()) && made.getCount() == 1, "the book is made: " + made);
        helper.succeed();
    }

    private static Set<String> ours(final MarkdownManuals.Gathered from) {
        final Set<String> out = new TreeSet<>(from.entries().keySet());
        out.removeIf(id -> !id.startsWith(JsAgents.MODID + ":"));
        return out;
    }

    private static MarkdownManuals.Gathered gathered(final String language) {
        return MarkdownManuals.gather(ModManualFiles.all(), language, CodecJsonBlocks.INSTANCE);
    }
}
