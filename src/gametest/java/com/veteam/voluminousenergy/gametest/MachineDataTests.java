package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.fluids.VEFluids;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.tools.energy.VEEnergyStorage;
import com.veteam.voluminousenergy.tools.sidemanager.VESlotManager;
import com.veteam.voluminousenergy.util.SlotType;
import com.veteam.voluminousenergy.util.VEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Machine data that survives mining and loading, energy storage bounds, and the roles of item slots
 * seen through a machine's faces (spec machines/storage-and-transfer).
 */
public class MachineDataTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
    private static final BlockPos SECOND_MACHINE = new BlockPos(0, 1, 0);
    private static final int TANK_BUCKET_INPUT_SLOT = 0;
    private static final int TANK_BUCKET_OUTPUT_SLOT = 1;

    private MachineDataTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        tests.add(GameTestDefinition.of("data_mined_tank_keeps_fluid_for_tooltip", 20, MachineDataTests::minedTankKeepsFluidForTooltip));
        tests.add(GameTestDefinition.of("data_mined_machine_keeps_side_configuration", 20, MachineDataTests::minedMachineKeepsSideConfiguration));
        tests.add(GameTestDefinition.of("data_exact_energy_runs_one_more_tick", 20, MachineDataTests::exactEnergyRunsOneMoreTick));
        tests.add(GameTestDefinition.of("data_bucket_slots_keep_their_roles", 20, MachineDataTests::bucketSlotsKeepTheirRoles));
        tests.add(GameTestDefinition.of("data_energy_storage_stays_in_bounds", 20, MachineDataTests::energyStorageStaysInBounds));
        tests.add(GameTestDefinition.of("data_slot_manager_keeps_defaults_on_partial_data", 20, MachineDataTests::slotManagerKeepsDefaultsOnPartialData));
        tests.add(GameTestDefinition.of("data_capability_lookup_without_block_entity", 20, MachineDataTests::capabilityLookupWithoutBlockEntity));
        tests.add(GameTestDefinition.of("data_generator_pushes_power_at_its_own_rate", 20, MachineDataTests::generatorPushesPowerAtItsOwnRate));
    }

    /**
     * A mined Aluminum Tank holding Crude Oil carries the fluid for its tooltip, places back with it,
     * and once emptied carries no fluid.
     */
    private static void minedTankKeepsFluidForTooltip(GameTestHelper helper) {
        Block block = VEBlocks.ALUMINUM_TANK.block().get();
        VETileEntity tank = MachineKit.place(helper, MACHINE, block);
        MachineKit.setTank(tank, 0, new FluidStack(VEFluids.CRUDE_OIL_REG.get(), 4000));

        DataComponentMap saved = tank.collectComponents();
        SimpleFluidContent tooltipFluid = saved.get(VEDataComponents.FLUID_STACK_DATA.get());
        helper.assertTrue(tooltipFluid != null && tooltipFluid.is(VEFluids.CRUDE_OIL_REG.get()), "the mined tank's tooltip fluid is " + tooltipFluid);
        helper.assertValueEqual(tooltipFluid.getAmount(), 4000, "the mined tank's tooltip amount");

        VETileEntity placed = placeFromItem(helper, SECOND_MACHINE, block, saved);
        helper.assertValueEqual(placed.getFluidStackFromTank(0).getAmount(), 4000, "crude oil in the placed tank");
        helper.assertTrue(placed.components().get(VEDataComponents.FLUID_STACK_DATA.get()) == null, "the placed tank kept the tooltip fluid as a component");

        MachineKit.setTank(placed, 0, FluidStack.EMPTY);
        helper.assertTrue(placed.collectComponents().get(VEDataComponents.FLUID_STACK_DATA.get()) == null, "an empty mined tank has a tooltip fluid");
        GameTestLog.pass(helper, "data_mined_tank_keeps_fluid_for_tooltip", "");
    }

    /**
     * A Crusher mined after moving its input slot to another face exposes that slot on the new face as
     * soon as it is placed again, even when its capabilities were looked up before its data loaded.
     */
    private static void minedMachineKeepsSideConfiguration(GameTestHelper helper) {
        Block block = VEBlocks.CRUSHER.block().get();
        VETileEntity crusher = MachineKit.place(helper, MACHINE, block);
        crusher.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE));
        Direction moved = crusher.getSlotManagers().getFirst().getDirection() == Direction.UP ? Direction.DOWN : Direction.UP;
        crusher.updatePacketFromGui(moved.get3DDataValue(), 0);
        helper.assertValueEqual(facesExposing(crusher, 0), List.of(moved), "faces exposing the input slot before mining");

        VETileEntity placed = MachineKit.place(helper, SECOND_MACHINE, block);
        placed.getCapabilityMap();
        placed.applyComponentsFromItemStack(itemWith(block, crusher.collectComponents()));
        helper.assertValueEqual(facesExposing(placed, 0), List.of(moved), "faces exposing the input slot after placing");
        GameTestLog.pass(helper, "data_mined_machine_keeps_side_configuration", "");
    }

    /**
     * A Crusher holding exactly one tick's worth of energy can still spend it.
     */
    private static void exactEnergyRunsOneMoreTick(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        VEEnergyStorage energy = crusher.getEnergy();
        energy.set(energy.getConsumption());

        helper.assertTrue(crusher.consumeEnergy(), "the Crusher could not spend its last tick of energy");
        helper.assertValueEqual(energy.getAmountAsInt(), 0, "energy left");
        GameTestLog.pass(helper, "data_exact_energy_runs_one_more_tick", "");
    }

    /**
     * Through an enabled face, an Aluminum Tank's bucket output slot refuses insertion and its bucket
     * input slot refuses extraction.
     */
    private static void bucketSlotsKeepTheirRoles(GameTestHelper helper) {
        VETileEntity tank = MachineKit.place(helper, MACHINE, VEBlocks.ALUMINUM_TANK.block().get());
        tank.updatePacketFromGui(true, TANK_BUCKET_INPUT_SLOT);
        tank.updatePacketFromGui(true, TANK_BUCKET_OUTPUT_SLOT);
        tank.updatePacketFromGui(Direction.UP.get3DDataValue(), TANK_BUCKET_INPUT_SLOT);
        tank.updatePacketFromGui(Direction.DOWN.get3DDataValue(), TANK_BUCKET_OUTPUT_SLOT);
        tank.getInventory().setStack(TANK_BUCKET_INPUT_SLOT, new ItemStack(Items.WATER_BUCKET));

        ResourceHandler<ItemResource> top = tank.getCapabilityMap().getItemStackHandler(Direction.UP, tank);
        ResourceHandler<ItemResource> bottom = tank.getCapabilityMap().getItemStackHandler(Direction.DOWN, tank);
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(top.extract(TANK_BUCKET_INPUT_SLOT, ItemResource.of(Items.WATER_BUCKET), 1, transaction), 0, "Water Buckets a pipe extracted from the bucket input slot");
            helper.assertValueEqual(bottom.insert(TANK_BUCKET_OUTPUT_SLOT, ItemResource.of(Items.BUCKET), 1, transaction), 0, "buckets a pipe put in the bucket output slot");
            transaction.commit();
        }
        helper.assertTrue(tank.getInventory().getStack(TANK_BUCKET_OUTPUT_SLOT).isEmpty(), "the bucket output slot took a piped item");
        GameTestLog.pass(helper, "data_bucket_slots_keep_their_roles", "");
    }

    /**
     * Adding energy near the top of a huge buffer stops at its capacity, and loading more energy than
     * the capacity loads the capacity.
     */
    private static void energyStorageStaysInBounds(GameTestHelper helper) {
        VEEnergyStorage storage = new VEEnergyStorage(Integer.MAX_VALUE, 1000);
        storage.set(Integer.MAX_VALUE - 10);
        storage.addEnergy(100);
        helper.assertValueEqual(storage.getAmountAsInt(), Integer.MAX_VALUE, "energy after adding past capacity");

        VEEnergyStorage small = new VEEnergyStorage(1000, 100);
        CompoundTag saved = new CompoundTag();
        saved.putInt("energy", 5000);
        small.deserialize(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertValueEqual(small.getAmountAsInt(), 1000, "energy loaded past capacity");
        GameTestLog.pass(helper, "data_energy_storage_stays_in_bounds", "");
    }

    /**
     * Loading a slot manager from data that lacks its keys keeps its defaults, and an out-of-range
     * direction loads without throwing.
     */
    private static void slotManagerKeepsDefaultsOnPartialData(GameTestHelper helper) {
        VESlotManager manager = new VESlotManager(0, Direction.NORTH, true, SlotType.INPUT);
        manager.read(new CompoundTag());
        helper.assertTrue(manager.getStatus(), "the slot was disabled by data without a status");
        helper.assertValueEqual(manager.getDirection(), Direction.NORTH, "direction after data without a direction");

        CompoundTag saved = new CompoundTag();
        manager.write(saved);
        String directionKey = saved.keySet().stream().filter(key -> key.endsWith("_direction")).findFirst().orElseThrow();
        saved.putInt(directionKey, 9);
        manager.read(saved);
        GameTestLog.pass(helper, "data_slot_manager_keeps_defaults_on_partial_data", "");
    }

    /**
     * A capability lookup on a Crusher from another thread, where the level hands providers no block
     * entity, answers nothing instead of throwing.
     */
    private static void capabilityLookupWithoutBlockEntity(GameTestHelper helper) {
        MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(MACHINE);
        BlockState state = level.getBlockState(pos);

        // Passing the state keeps the lookup from waiting on this thread to load the chunk.
        Object[] found;
        try {
            found = CompletableFuture.supplyAsync(() -> new Object[]{
                    level.getCapability(Capabilities.Item.BLOCK, pos, state, null, Direction.UP),
                    level.getCapability(Capabilities.Energy.BLOCK, pos, state, null, Direction.UP),
                    level.getCapability(Capabilities.Fluid.BLOCK, pos, state, null, Direction.UP)
            }).get(5, TimeUnit.SECONDS);
        } catch (Exception exception) {
            helper.fail("the lookup threw " + exception);
            return;
        }
        for (Object capability : found) {
            helper.assertTrue(capability == null, "a capability without a block entity: " + capability);
        }
        GameTestLog.pass(helper, "data_capability_lookup_without_block_entity", "");
    }

    /**
     * A Combustion Generator holding 50 000 FE beside a Battery Box pushes as much as the Battery Box
     * takes per tick, not the Primitive Stirling Generator's rate, and loses exactly what it sends.
     */
    private static void generatorPushesPowerAtItsOwnRate(GameTestHelper helper) {
        VETileEntity generator = MachineKit.place(helper, MACHINE, VEBlocks.COMBUSTION_GENERATOR.block().get());
        VETileEntity batteryBox = MachineKit.place(helper, MACHINE.east(), VEBlocks.BATTERY_BOX.block().get());
        generator.getEnergy().set(50_000);
        int perTick = Math.min(generator.getEnergy().getMaxExtract(), Config.BATTERY_BOX_TRANSFER.get());

        helper.runAfterDelay(1, () -> {
            int received = batteryBox.getEnergy().getAmountAsInt();
            helper.assertTrue(received > 0 && received % perTick == 0, "the Battery Box received " + received + " FE, not a multiple of " + perTick);
            helper.assertValueEqual(generator.getEnergy().getAmountAsInt(), 50_000 - received, "energy left in the generator");
            GameTestLog.pass(helper, "data_generator_pushes_power_at_its_own_rate", "received=" + received);
        });
    }

    private static VETileEntity placeFromItem(GameTestHelper helper, BlockPos pos, Block block, DataComponentMap components) {
        VETileEntity tile = MachineKit.place(helper, pos, block);
        tile.applyComponentsFromItemStack(itemWith(block, components));
        return tile;
    }

    private static ItemStack itemWith(Block block, DataComponentMap components) {
        ItemStack item = new ItemStack(block);
        item.applyComponents(components);
        return item;
    }

    /**
     * The faces whose item handler shows the stack in the given slot; the slot must hold an item.
     */
    private static List<Direction> facesExposing(VETileEntity tile, int slot) {
        List<Direction> faces = new ArrayList<>();
        for (Direction side : Direction.values()) {
            if (!tile.getCapabilityMap().getItemStackHandler(side, tile).getResource(slot).isEmpty()) {
                faces.add(side);
            }
        }
        return faces;
    }
}
