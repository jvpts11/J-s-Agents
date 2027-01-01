/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.yard;

import dev.jstech.computers.ComputingModule;
import dev.jstech.computers.api.machine.Computers;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.network.FederatedNetwork;
import dev.jstech.computers.block.WanGatewayBlock;
import dev.jstech.computers.blockentity.AbstractCabinetComputerBlockEntity;
import dev.jstech.computers.blockentity.ServerRackBlockEntity;
import dev.jstech.computers.blockentity.WanGatewayBlockEntity;
import dev.jstech.computers.hardware.DiskSize;
import dev.jstech.computers.hardware.StorageTier;
import dev.jstech.computers.item.ServerHardwareHandler;
import dev.jstech.computers.program.Programs;
import dev.jstech.computers.registry.ComputingComponents;
import dev.jstech.computers.storage.StorageKey;
import dev.jstech.computers.wan.WanRight;
import dev.jstech.testkit.gametest.ScenarioBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/**
 * Two networks with what the agents need and the line that federates them: here, with two of the agents' computers, and
 * there, with one; each with a rack to store items in.
 *
 * @param here    the first network, with the computer that has its models
 * @param second  the other computer of the first network
 * @param there   the second network
 * @param gateway the second network's gateway, whose port says what the first may do there
 */
public record Campus(AgentsYard here, BlockPos second, AgentsYard there, WanGatewayBlockEntity gateway,
                     ServerRackBlockEntity rack, ServerRackBlockEntity farRack) {

    private static final BlockPos MAINFRAME = new BlockPos(7, 2, 1);
    private static final BlockPos FAR_MAINFRAME = new BlockPos(8, 2, 7);
    private static final BlockPos GATEWAY = new BlockPos(4, 2, 1);
    private static final BlockPos FAR_GATEWAY = new BlockPos(4, 2, 7);
    /* The ports the line joins, counted from 1, by where they are on the backs of the two gateways. */
    private static final ResourceLocation DEBIAN = ResourceLocation.fromNamespaceAndPath("jsc", "debian");
    private static final int PORT = 1;
    private static final int FAR_PORT = 4;
    private static final List<BlockPos> LINE = List.of(new BlockPos(2, 2, 3), new BlockPos(2, 2, 4),
            new BlockPos(2, 2, 5), new BlockPos(3, 2, 5));

    public static Campus build(final ScenarioBuilder world) {
        final AgentsYard here = AgentsYard.build(world, MAINFRAME);
        final AgentsYard there = AgentsYard.build(world, FAR_MAINFRAME);
        world.setBlock(MAINFRAME.east(2).south(), ComputingModule.ETHERNET_CABLE);
        final BlockPos second = AgentsYard.desk(world, MAINFRAME.east(2).south(2), Direction.SOUTH).getBlockPos();
        world.setBlock(MAINFRAME.south(), ComputingModule.HBW_CABLE);
        final ServerRackBlockEntity rack = rack(world, MAINFRAME.south(2));
        world.setBlock(FAR_MAINFRAME.south(), ComputingModule.HBW_CABLE);
        final ServerRackBlockEntity farRack = rack(world, FAR_MAINFRAME.south(2));
        gateway(world, GATEWAY, Direction.NORTH, PORT);
        world.setBlock(MAINFRAME.west(), ComputingModule.HBW_CABLE);
        final WanGatewayBlockEntity gateway = gateway(world, FAR_GATEWAY, Direction.SOUTH, FAR_PORT);
        world.setBlock(FAR_MAINFRAME.west(), ComputingModule.HBW_CABLE);
        LINE.forEach(at -> world.setBlock(at, ComputingModule.VLDC_CABLE));
        return new Campus(here, second, there, gateway, rack, farRack);
    }

    /** Lets the first network do that in the second, or no longer. */
    public void lets(final WanRight right, final boolean may) {
        gateway.setPortSettings(FAR_PORT, gateway.portSettings(FAR_PORT).with(right, may));
    }

    /** The other computer of the first network. */
    public IComputer secondComputer() {
        return Computers.of(here.level().getBlockEntity(second)).orElseThrow(() -> new IllegalStateException(
                "the second computer is not there"));
    }

    /** Whether every computer is up on its network and the two networks reach each other. */
    public boolean stands() {
        return here.stands() && there.stands() && secondComputer().ready() && secondComputer().hostname().isPresent()
                && far().isPresent();
    }

    /** The second network as the first sees it. */
    public Optional<FederatedNetwork> far() {
        return here.network().federated().stream().filter(each -> each.network().id().equals(there.network().id()))
                .findFirst();
    }

    /** How much of that item the first network stores, and the second. */
    public long stored(final Item item) {
        return here.network().stored(StorageKey.of(item));
    }

    public long farStored(final Item item) {
        return there.network().stored(StorageKey.of(item));
    }

    private static ServerRackBlockEntity rack(final ScenarioBuilder world, final BlockPos at) {
        world.setBlock(at, ComputingModule.SERVER_RACK.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        final ServerRackBlockEntity rack = world.blockEntity(at, ServerRackBlockEntity.class);
        rack.getServers().setStackInSlot(0, server());
        rack.insertDrive(0, new ItemStack(ComputingModule.disk(StorageTier.NVME, DiskSize.TB_1)));
        rack.insertDrive(0, new ItemStack(ComputingModule.disk(StorageTier.NVME, DiskSize.TB_1)));
        // A server with no system keeps nothing.
        AgentsYard.installed(rack.unitHost(0).installOs(DEBIAN), DEBIAN);
        return rack;
    }

    private static ItemStack server() {
        final NonNullList<ItemStack> parts = NonNullList.withSize(ServerHardwareHandler.SLOTS, ItemStack.EMPTY);
        parts.set(ServerHardwareHandler.MOBO, new ItemStack(ComputingModule.MOTHERBOARD_EEB_S_2011.get()));
        parts.set(ServerHardwareHandler.CPU_START, new ItemStack(ComputingModule.CPU_SERVO_2620.get()));
        parts.set(ServerHardwareHandler.RAM_START, new ItemStack(ComputingModule.RAM_DDR3_8192.get()));
        parts.set(ServerHardwareHandler.PSU, new ItemStack(ComputingModule.PSU_650G.get()));
        final ItemStack server = new ItemStack(ComputingModule.SERVER.get());
        server.set(ComputingComponents.SERVER_HARDWARE.get(), ItemContainerContents.fromItems(parts));
        return server;
    }

    /* A gateway with a card in each slot up to the one that works that port, running what works a line. */
    private static WanGatewayBlockEntity gateway(final ScenarioBuilder world, final BlockPos at,
                                                 final Direction facing, final int port) {
        world.setBlock(at, ComputingModule.WAN_GATEWAY.get().defaultBlockState().setValue(WanGatewayBlock.FACING,
                facing));
        ComputingModule.WAN_GATEWAY.get().setPlacedBy(world.level(), world.absolute(at), world.getBlockState(at), null,
                ItemStack.EMPTY);
        final WanGatewayBlockEntity gateway = world.blockEntity(at, WanGatewayBlockEntity.class);
        AgentsYard.cabinet(gateway.getInventory());
        for (int slot = 0; slot < port; slot++) {
            gateway.getInventory().setStackInSlot(AbstractCabinetComputerBlockEntity.GPU_SLOTS_START + slot,
                    new ItemStack(ComputingModule.VLDC_CARD.get()));
        }
        AgentsYard.installed(gateway.installOs(AgentsYard.NETWORK_OS), AgentsYard.NETWORK_OS);
        gateway.console().install(Programs.BORDERLINK.toString());
        gateway.togglePower();
        return gateway;
    }
}
