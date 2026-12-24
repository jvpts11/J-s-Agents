/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.yard;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.content.AgentsContent;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.run.Prompts;
import dev.jstech.computers.ComputingModule;
import dev.jstech.computers.CoolingItems;
import dev.jstech.computers.ExaBoards;
import dev.jstech.computers.ExaGraphics;
import dev.jstech.computers.api.ai.LanguageModelDef;
import dev.jstech.computers.api.ai.LanguageModels;
import dev.jstech.computers.api.ai.LoadedLanguageModel;
import dev.jstech.computers.api.machine.Computers;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.network.INetwork;
import dev.jstech.computers.api.network.Networks;
import dev.jstech.computers.blockentity.AbstractCabinetComputerBlockEntity;
import dev.jstech.computers.blockentity.MainframeBlockEntity;
import dev.jstech.computers.blockentity.PersonalComputerBlockEntity;
import dev.jstech.computers.hardware.DiskSize;
import dev.jstech.computers.hardware.StorageTier;
import dev.jstech.computers.host.IHostAddress;
import dev.jstech.core.jstechseries.tier.HardwareEra;
import dev.jstech.testkit.gametest.ScenarioBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * A network with what the agents need, along the x axis at y 2: a Mainframe, a cable, a router, a cable, and an Exa
 * computer on Frames 12 that both runs the agents and has their models loaded, with a monitor at its other side.
 */
public record AgentsYard(ServerLevel level, BlockPos mainframe, BlockPos computer) {

    /** Where the computer stands, where its monitor hangs and where the player stands before it. */
    public static final BlockPos COMPUTER = new BlockPos(5, 2, 2);
    public static final BlockPos MONITOR = new BlockPos(6, 2, 2);
    public static final BlockPos SEAT = new BlockPos(8, 2, 2);
    /** The window its tests load models with, small so that several fit. */
    public static final long WINDOW = 8_192L;

    private static final BlockPos MAINFRAME = new BlockPos(1, 2, 2);
    static final ResourceLocation NETWORK_OS = ResourceLocation.fromNamespaceAndPath("jsc", "mc_net");
    private static final ResourceLocation FRAMES_12 = ResourceLocation.fromNamespaceAndPath("jsc", "frames_12");
    private static final ResourceLocation TENSORSTREAM = ResourceLocation.fromNamespaceAndPath("jsc",
            "tensorstream");
    private static final ResourceLocation NEURAL_MANAGER = ResourceLocation.fromNamespaceAndPath("jsc",
            "neural_manager");
    /* The board's last slot is a full-length one; its second is x1, which takes no such card. */
    private static final int LAST_SLOT = 3;

    /** Builds it all, switched on, every program of the agents on the computer. */
    public static AgentsYard build(final ScenarioBuilder world) {
        final AgentsYard yard = build(world, MAINFRAME);
        world.setBlock(MONITOR, ComputingModule.MONITOR.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        return yard;
    }

    /** The same with its Mainframe there, and the rest of it east of that. */
    static AgentsYard build(final ScenarioBuilder world, final BlockPos at) {
        world.setBlock(at, ComputingModule.MAINFRAME.get());
        final MainframeBlockEntity mainframe = world.blockEntity(at, MainframeBlockEntity.class);
        cabinet(mainframe.getInventory());
        installed(mainframe.installOs(NETWORK_OS), NETWORK_OS);
        mainframe.togglePower();
        world.setBlock(at.east(), ComputingModule.HBW_CABLE);
        world.setBlock(at.east(2), ComputingModule.PERSONAL_ROUTER.get());
        world.setBlock(at.east(3), ComputingModule.ETHERNET_CABLE);
        return new AgentsYard(world.level(), mainframe.getBlockPos(), desk(world, at.east(4), Direction.EAST)
                .getBlockPos());
    }

    /** One of the agents' computers there, on, with every program of theirs. */
    static PersonalComputerBlockEntity desk(final ScenarioBuilder world, final BlockPos at, final Direction facing) {
        world.setBlock(at, ComputingModule.EXA_PERSONAL_COMPUTER.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, facing));
        final PersonalComputerBlockEntity computer = world.blockEntity(at, PersonalComputerBlockEntity.class);
        desk(computer);
        installed(computer.installOs(FRAMES_12), FRAMES_12);
        computer.console().install(TENSORSTREAM.toString());
        computer.console().install(NEURAL_MANAGER.toString());
        for (final Brand brand : Brand.values()) {
            computer.console().install(AgentsContent.window(brand).toString());
            computer.console().install(AgentsContent.terminal(brand).toString());
        }
        computer.togglePower();
        return computer;
    }

    /** Puts on the computer what builds Σ# and what runs it. */
    public void compiles() {
        final PersonalComputerBlockEntity on = (PersonalComputerBlockEntity) level.getBlockEntity(computer);
        Prompts.TOOLS.forEach(tool -> on.console().install(ResourceLocation.fromNamespaceAndPath("jsc", tool)
                .toString()));
    }

    /** The computer the agents are on, at its address. */
    public IHostAddress host() {
        return IHostAddress.of(computer);
    }

    /** The monitor a player sees the computer on. */
    public IHostAddress screen() {
        return IHostAddress.of(computer.east());
    }

    public IComputer open() {
        return Computers.at(level, host()).orElseThrow(() -> new IllegalStateException("the computer is not there"));
    }

    /** Whether the computer is up and on its network. */
    public boolean stands() {
        final IComputer opened = open();
        return opened.ready() && Networks.of(opened).isPresent() && opened.network().isPresent();
    }

    public INetwork network() {
        return Networks.of(open()).orElseThrow(() -> new IllegalStateException("the computer is on no network"));
    }

    /** Has the network load that model on the computer, its file written there first. */
    public void load(final AgentModel model) {
        load(model, WINDOW);
    }

    /** The same, from a file with a window that long, as one found in a chest has the longest of its model. */
    public void load(final AgentModel model, final long window) {
        final LanguageModelDef def = def(model);
        open().files().makeFolder("C:/models");
        final String file = "C:/models/" + model.id() + ".mdl";
        if (!open().files().exists(file) && !open().files().write(file, LanguageModels.file(def, window)).ok()) {
            throw new IllegalStateException("the file of " + model.shown() + " was not written");
        }
        final LanguageModels.Answer answer = LanguageModels.load(network(), model.id(), open(), "tests");
        if (!answer.ok()) {
            throw new IllegalStateException(model.shown() + " was not loaded: " + answer.said().english());
        }
    }

    public void unload(final AgentModel model) {
        LanguageModels.unload(network(), model.id(), open());
    }

    /** That model as it is loaded, or null while it is not. */
    public LoadedLanguageModel loaded(final AgentModel model) {
        final List<LoadedLanguageModel> all = LanguageModels.loaded(network());
        return all.stream().filter(each -> each.model().id().equals(JsAgents.id(model.id()))).findFirst()
                .orElse(null);
    }

    public static LanguageModelDef def(final AgentModel model) {
        return LanguageModels.get(JsAgents.id(model.id())).orElseThrow(() -> new IllegalStateException(
                "J's Computers does not know " + model.shown()));
    }

    static void installed(final boolean did, final ResourceLocation system) {
        if (!did) {
            throw new IllegalStateException(system + " did not go on");
        }
    }

    static void cabinet(final ItemStackHandler parts) {
        put(parts, AbstractCabinetComputerBlockEntity.MOTHERBOARD_SLOT, ComputingModule.MOTHERBOARD_MTX_S_2011.get());
        put(parts, AbstractCabinetComputerBlockEntity.CPU_SLOTS_START, ComputingModule.CPU_SERVO_2620.get());
        put(parts, AbstractCabinetComputerBlockEntity.COOLER_SLOTS_START, CoolingItems.STANDARD_STOCK_COOLER.get());
        put(parts, AbstractCabinetComputerBlockEntity.RAM_SLOTS_START, ComputingModule.RAM_DDR3_8192.get());
        put(parts, AbstractCabinetComputerBlockEntity.PSU_SLOT, ComputingModule.PSU_650G.get());
        put(parts, AbstractCabinetComputerBlockEntity.DISK_SLOTS_START,
                ComputingModule.disk(StorageTier.HDD, DiskSize.GB_500));
    }

    private static void desk(final PersonalComputerBlockEntity computer) {
        final ItemStackHandler parts = computer.getHardware();
        final Item board = ExaBoards.MOTHERBOARD_ATX_EXA_1954.get();
        put(parts, PersonalComputerBlockEntity.MOTHERBOARD_SLOT, board);
        put(parts, PersonalComputerBlockEntity.CPU_SLOT, YardParts.cpuFor(board));
        put(parts, computer.hardwareLayout().coolerStart(), YardParts.coolerFor(HardwareEra.ADVANCED));
        put(parts, PersonalComputerBlockEntity.RAM_SLOTS_START, YardParts.ramFor(board));
        put(parts, PersonalComputerBlockEntity.PSU_SLOT, YardParts.psuFor(HardwareEra.EXA));
        for (int seat = 0; seat < computer.computer().cooling().fans(); seat++) {
            put(parts, computer.hardwareLayout().fanStart() + seat, CoolingItems.ADVANCED_CASE_FAN.get());
        }
        // Of the board's own bus, and one the desk keeps cool and its supply feeds two of, a model at work on both.
        final Item card = ExaGraphics.GPU_VERTEX_RTX_6070.get();
        put(parts, PersonalComputerBlockEntity.GPU_SLOTS_START, card);
        put(parts, PersonalComputerBlockEntity.GPU_SLOTS_START + LAST_SLOT, card);
        put(parts, PersonalComputerBlockEntity.DISK_SLOTS_START, YardParts.diskFor(HardwareEra.EXA));
    }

    private static void put(final ItemStackHandler parts, final int slot, final Item part) {
        parts.setStackInSlot(slot, new ItemStack(part));
    }
}
