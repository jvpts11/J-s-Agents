/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.yard;

import dev.jstech.computers.hardware.CoolerSpec;
import dev.jstech.computers.hardware.CpuSpec;
import dev.jstech.computers.hardware.DiskSpec;
import dev.jstech.computers.hardware.IExpansionCardSpec;
import dev.jstech.computers.hardware.MotherboardSpec;
import dev.jstech.computers.hardware.PsuSpec;
import dev.jstech.computers.hardware.RamSpec;
import dev.jstech.computers.registry.ComputingContent;
import dev.jstech.computers.registry.HardwareRegistry;
import dev.jstech.core.jstechseries.tier.Era;
import java.util.Comparator;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import java.util.stream.StreamSupport;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The parts a computer of an era is built with, found by what they are, so that no list of them is kept here. */
final class YardParts {

    private static final String COMPUTERS = "jsc";

    private YardParts() {
    }

    static Item cpuFor(final Item board) {
        final MotherboardSpec spec = HardwareRegistry.board(new ItemStack(board));
        return best(item -> HardwareRegistry.cpu(new ItemStack(item)) instanceof CpuSpec cpu && !cpu.alien()
                        && cpu.socket().equals(spec.socket()) && cpu.era() == spec.era(),
                item -> HardwareRegistry.cpu(new ItemStack(item)).cores()
                        * HardwareRegistry.cpu(new ItemStack(item)).freqMhz(), "processor");
    }

    static Item ramFor(final Item board) {
        final MotherboardSpec spec = HardwareRegistry.board(new ItemStack(board));
        return best(item -> HardwareRegistry.ram(new ItemStack(item)) instanceof RamSpec ram
                        && spec.acceptedRam().contains(ram.generation()) && ram.era() == spec.era(),
                item -> HardwareRegistry.ram(new ItemStack(item)).bufferItems(), "memory");
    }

    static Item cardFor(final Item board, final Class<? extends IExpansionCardSpec> kind) {
        final MotherboardSpec spec = HardwareRegistry.board(new ItemStack(board));
        return best(item -> kind.isInstance(HardwareRegistry.card(new ItemStack(item)))
                && inEra(item, spec.era()) && spec.slotAt(0) != null
                && spec.slotAt(0).takes(HardwareRegistry.card(new ItemStack(item))), item -> 0L, "card");
    }

    static Item psuFor(final Era era) {
        return best(item -> HardwareRegistry.psu(new ItemStack(item)) instanceof PsuSpec && inEra(item, era),
                item -> HardwareRegistry.psu(new ItemStack(item)).wattage(), "power supply");
    }

    static Item coolerFor(final Era era) {
        return best(item -> HardwareRegistry.cooler(new ItemStack(item)) instanceof CoolerSpec cooler
                        && cooler.era() == era && cooler.kind() == CoolerSpec.Kind.STOCK,
                item -> HardwareRegistry.cooler(new ItemStack(item)).takesAwayWatts(), "cooler");
    }

    static Item diskFor(final Era era) {
        return best(item -> HardwareRegistry.disk(item) instanceof DiskSpec disk && disk.era() == era,
                item -> HardwareRegistry.disk(item).capacityItems(), "disk");
    }

    private static boolean inEra(final Item item, final Era era) {
        return new ItemStack(item).is(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(COMPUTERS,
                ComputingContent.eraTag(era))));
    }

    private static Item best(final Predicate<Item> fits, final ToLongFunction<Item> score, final String what) {
        return StreamSupport.stream(BuiltInRegistries.ITEM.spliterator(), false)
                .filter(item -> COMPUTERS.equals(BuiltInRegistries.ITEM.getKey(item).getNamespace())).filter(fits)
                .max(Comparator.comparingLong(score))
                .orElseThrow(() -> new IllegalStateException("J's Computers has no such " + what));
    }
}
