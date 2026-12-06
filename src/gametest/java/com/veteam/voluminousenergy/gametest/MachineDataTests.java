package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.blocks.machines.tanks.TankBlock;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntities;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.fluids.VEFluids;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.tools.energy.VEEnergyStorage;
import com.veteam.voluminousenergy.tools.sidemanager.VESlotManager;
import com.veteam.voluminousenergy.util.CapabilityAdapters;
import com.veteam.voluminousenergy.util.SlotType;
import com.veteam.voluminousenergy.util.TankType;
import com.veteam.voluminousenergy.util.VEDataComponents;
import com.veteam.voluminousenergy.util.VERelationalTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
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
        tests.add(GameTestDefinition.of("data_output_fluid_bucketless_fluid", 20, MachineDataTests::outputFluidBucketlessFluid));
        tests.add(GameTestDefinition.of("data_apply_implicit_components_before_level", 20, MachineDataTests::applyImplicitComponentsBeforeLevel));
        tests.add(GameTestDefinition.of("data_energy_push_to_non_ve_block", 20, MachineDataTests::energyPushToNonVeBlock));
        tests.add(GameTestDefinition.of("data_relational_tank_partial_and_invalid_nbt", 20, MachineDataTests::relationalTankPartialAndInvalidNbt));
    }

    private static final Map<BlockPos, VEEnergyStorage> NON_VE_RECEIVERS = new ConcurrentHashMap<>();

    @EventBusSubscriber(modid = VoluminousEnergy.MODID)
    static class NonVeEnergyCapabilityRegistrar {
        @SubscribeEvent
        static void registerCapabilities(RegisterCapabilitiesEvent event) {
            event.registerBlock(Capabilities.Energy.BLOCK,
                    (level, pos, state, blockEntity, side) -> {
                        VEEnergyStorage receiver = NON_VE_RECEIVERS.get(pos);
                        return receiver == null ? null : CapabilityAdapters.toEnergyHandler(receiver);
                    },
                    Blocks.TARGET);
        }
    }

    /**
     * All 6 tank blocks keep {@code FLUID_STACK_DATA} through their real loot tables when mined,
     * place back with the fluid, omit tooltip lines when empty, and clear the component once emptied.
     */
    private static void minedTankKeepsFluidForTooltip(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.NETHERITE_PICKAXE);
        List<Block> tankBlocks = List.of(
                VEBlocks.ALUMINUM_TANK.block().get(),
                VEBlocks.TITANIUM_TANK.block().get(),
                VEBlocks.NETHERITE_TANK.block().get(),
                VEBlocks.NIGHALITE_TANK.block().get(),
                VEBlocks.EIGHZO_TANK.block().get(),
                VEBlocks.SOLARIUM_TANK.block().get());
        ItemStack aluminumDrop = ItemStack.EMPTY;
        for (Block tankBlock : tankBlocks) {
            VETileEntity tank = MachineKit.place(helper, MACHINE, tankBlock);
            MachineKit.setTank(tank, 0, new FluidStack(VEFluids.CRUDE_OIL_REG.get(), 4000));
            List<ItemStack> drops = Block.getDrops(helper.getBlockState(MACHINE), helper.getLevel(),
                    helper.absolutePos(MACHINE), tank, null, pickaxe);
            helper.assertValueEqual(drops.size(), 1, tankBlock + " drop count");
            ItemStack dropped = drops.getFirst();
            SimpleFluidContent tooltipFluid = dropped.get(VEDataComponents.FLUID_STACK_DATA.get());
            helper.assertTrue(tooltipFluid != null && tooltipFluid.is(VEFluids.CRUDE_OIL_REG.get()),
                    tankBlock + " mined drop tooltip fluid is " + tooltipFluid);
            helper.assertValueEqual(tooltipFluid.getAmount(), 4000, tankBlock + " mined drop tooltip amount");
            if (tankBlock == VEBlocks.ALUMINUM_TANK.block().get()) {
                aluminumDrop = dropped;
            }
        }

        VETileEntity placed = MachineKit.place(helper, SECOND_MACHINE, VEBlocks.ALUMINUM_TANK.block().get());
        placed.applyComponentsFromItemStack(aluminumDrop);
        helper.assertValueEqual(placed.getFluidStackFromTank(0).getAmount(), 4000, "crude oil in the placed tank");
        helper.assertTrue(placed.components().get(VEDataComponents.FLUID_STACK_DATA.get()) == null, "the placed tank kept the tooltip fluid as a component");

        MachineKit.setTank(placed, 0, FluidStack.EMPTY);
        List<ItemStack> emptyDrops = Block.getDrops(helper.getBlockState(SECOND_MACHINE), helper.getLevel(),
                helper.absolutePos(SECOND_MACHINE), placed, null, pickaxe);
        helper.assertTrue(emptyDrops.getFirst().get(VEDataComponents.FLUID_STACK_DATA.get()) == null, "an empty mined tank has a tooltip fluid");

        // An item carrying SimpleFluidContent.EMPTY must not render a phantom fluid line.
        ItemStack emptyContentTank = new ItemStack(VEBlocks.ALUMINUM_TANK.block().get());
        emptyContentTank.set(VEDataComponents.FLUID_STACK_DATA.get(), SimpleFluidContent.EMPTY);
        List<Component> tooltip = new ArrayList<>();
        ((TankBlock) VEBlocks.ALUMINUM_TANK.block().get()).appendHoverText(emptyContentTank, Item.TooltipContext.EMPTY, TooltipDisplay.DEFAULT, tooltip::add, TooltipFlag.NORMAL);
        helper.assertTrue(tooltip.isEmpty(), "empty SimpleFluidContent produced tooltip lines: " + tooltip);
        GameTestLog.pass(helper, "data_mined_tank_keeps_fluid_for_tooltip", "");
    }

    /**
     * A Crusher mined through its loot table after moving its input slot to another face exposes
     * that slot on the new face as soon as it is placed again, even when its capabilities were
     * looked up before its data loaded.
     */
    private static void minedMachineKeepsSideConfiguration(GameTestHelper helper) {
        Block block = VEBlocks.CRUSHER.block().get();
        VETileEntity crusher = MachineKit.place(helper, MACHINE, block);
        crusher.getInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE));
        Direction moved = crusher.getSlotManagers().getFirst().getDirection() == Direction.UP ? Direction.DOWN : Direction.UP;
        crusher.updatePacketFromGui(moved.get3DDataValue(), 0);
        helper.assertValueEqual(facesExposing(crusher, 0), List.of(moved), "faces exposing the input slot before mining");

        List<ItemStack> drops = Block.getDrops(helper.getBlockState(MACHINE), helper.getLevel(),
                helper.absolutePos(MACHINE), crusher, null, new ItemStack(Items.NETHERITE_PICKAXE));
        helper.assertValueEqual(drops.size(), 1, "mined Crusher drop count");
        VETileEntity placed = MachineKit.place(helper, SECOND_MACHINE, block);
        placed.getCapabilityMap();
        placed.applyComponentsFromItemStack(drops.getFirst());
        helper.assertValueEqual(facesExposing(placed, 0), List.of(moved), "faces exposing the input slot after placing");
        GameTestLog.pass(helper, "data_mined_machine_keeps_side_configuration", "");
    }

    /**
     * A Crusher holding exactly one tick's worth of energy can still spend it.
     */
    private static void exactEnergyRunsOneMoreTick(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        VEEnergyStorage energy = crusher.getEnergy();
        energy.setEnergy(energy.getConsumption());

        helper.assertTrue(crusher.consumeEnergy(), "the Crusher could not spend its last tick of energy");
        helper.assertValueEqual(energy.getEnergyStored(), 0, "energy left");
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
        tank.getInventory().setStackInSlot(TANK_BUCKET_INPUT_SLOT, new ItemStack(Items.WATER_BUCKET));

        IItemHandler top = tank.getCapabilityMap().getItemStackHandler(Direction.UP, tank);
        IItemHandler bottom = tank.getCapabilityMap().getItemStackHandler(Direction.DOWN, tank);
        helper.assertTrue(top.extractItem(TANK_BUCKET_INPUT_SLOT, 1, false).isEmpty(), "a pipe extracted from the bucket input slot");
        helper.assertValueEqual(bottom.insertItem(TANK_BUCKET_OUTPUT_SLOT, new ItemStack(Items.BUCKET), false).getCount(), 1, "buckets refused by the bucket output slot");
        helper.assertTrue(tank.getInventory().getStackInSlot(TANK_BUCKET_OUTPUT_SLOT).isEmpty(), "the bucket output slot took a piped item");
        GameTestLog.pass(helper, "data_bucket_slots_keep_their_roles", "");
    }

    /**
     * Adding energy near the top of a huge buffer stops at its capacity, and loading more energy than
     * the capacity loads the capacity.
     */
    private static void energyStorageStaysInBounds(GameTestHelper helper) {
        VEEnergyStorage storage = new VEEnergyStorage(Integer.MAX_VALUE, 1000);
        storage.setEnergy(Integer.MAX_VALUE - 10);
        storage.addEnergy(100);
        helper.assertValueEqual(storage.getEnergyStored(), Integer.MAX_VALUE, "energy after adding past capacity");

        VEEnergyStorage small = new VEEnergyStorage(1000, 100);
        CompoundTag saved = new CompoundTag();
        saved.putInt("energy", 5000);
        small.deserialize(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertValueEqual(small.getEnergyStored(), 1000, "energy loaded past capacity");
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
        generator.getEnergy().setEnergy(50_000);
        int perTick = Math.min(generator.getEnergy().getMaxExtract(), Config.BATTERY_BOX_TRANSFER.get());

        helper.runAfterDelay(1, () -> {
            int received = batteryBox.getEnergy().getEnergyStored();
            helper.assertTrue(received > 0 && received % perTick == 0, "the Battery Box received " + received + " FE, not a multiple of " + perTick);
            helper.assertValueEqual(generator.getEnergy().getEnergyStored(), 50_000 - received, "energy left in the generator");
            GameTestLog.pass(helper, "data_generator_pushes_power_at_its_own_rate", "received=" + received);
        });
    }

    /**
     * An empty bucket in a tank holding a fluid with no bucket item ({@link Items#AIR}) neither
     * consumes the bucket nor drains the fluid.
     */
    private static void outputFluidBucketlessFluid(GameTestHelper helper) {
        VETileEntity tankTile = MachineKit.place(helper, MACHINE, VEBlocks.ALUMINUM_TANK.block().get());
        VERelationalTank relationalTank = tankTile.getRelationalTank(0);
        // Subclass FluidTank so getFluid() returns Fluids.EMPTY (whose bucket is Items.AIR) while
        // reporting 1 000 mB present, exercising the bucket != Items.AIR guard without registering a Fluid.
        FluidTank bucketlessTank = new FluidTank(4000) {
            private int simulatedAmount = 1000;

            @Override
            public int getFluidAmount() {
                return simulatedAmount;
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                int drained = Math.min(simulatedAmount, maxDrain);
                if (action.execute()) {
                    simulatedAmount -= drained;
                }
                return FluidStack.EMPTY;
            }
        };
        relationalTank.setTank(bucketlessTank);
        tankTile.getInventory().setStackInSlot(TANK_BUCKET_INPUT_SLOT, new ItemStack(Items.BUCKET));
        relationalTank.setInput(tankTile.getInventory().getStackInSlot(TANK_BUCKET_INPUT_SLOT));
        relationalTank.setOutput(ItemStack.EMPTY);

        tankTile.outputFluid(relationalTank, TANK_BUCKET_INPUT_SLOT, TANK_BUCKET_OUTPUT_SLOT);
        helper.assertValueEqual(tankTile.getInventory().getStackInSlot(TANK_BUCKET_INPUT_SLOT).getCount(), 1, "empty bucket was consumed");
        helper.assertTrue(tankTile.getInventory().getStackInSlot(TANK_BUCKET_OUTPUT_SLOT).isEmpty(), "output slot received an item for a bucketless fluid");
        helper.assertValueEqual(bucketlessTank.getFluidAmount(), 1000, "bucketless fluid was drained");
        GameTestLog.pass(helper, "data_output_fluid_bucketless_fluid", "");
    }

    /**
     * Applying mined item components to a {@link VETileEntity} before its level is set preserves
     * them and restores inventory and side configuration once {@code setLevel} runs.
     */
    private static void applyImplicitComponentsBeforeLevel(GameTestHelper helper) {
        Block block = VEBlocks.CRUSHER.block().get();
        VETileEntity source = MachineKit.place(helper, MACHINE, block);
        source.getInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 7));
        Direction moved = source.getSlotManagers().getFirst().getDirection() == Direction.UP ? Direction.DOWN : Direction.UP;
        source.updatePacketFromGui(moved.get3DDataValue(), 0);
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(MACHINE), helper.getLevel(),
                helper.absolutePos(MACHINE), source, null, new ItemStack(Items.NETHERITE_PICKAXE));

        VETileEntity unattached = VETileEntities.CRUSHER_FACTORY.create(helper.absolutePos(SECOND_MACHINE), block.defaultBlockState());
        helper.assertTrue(unattached.getLevel() == null, "freshly constructed tile already had a level");
        unattached.applyComponentsFromItemStack(drops.getFirst());
        unattached.setLevel(helper.getLevel());
        helper.assertValueEqual(unattached.getInventory().getStackInSlot(0).getCount(), 7, "saved cobblestone restored on setLevel");
        helper.assertValueEqual(unattached.getSlotManagers().getFirst().getDirection(), moved, "saved side direction restored on setLevel");
        GameTestLog.pass(helper, "data_apply_implicit_components_before_level", "");
    }

    /**
     * A Combustion Generator pushes power at its own {@code maxExtract} rate into an adjacent
     * non-Voluminous Energy block exposing {@link Capabilities.EnergyStorage#BLOCK}.
     */
    private static void energyPushToNonVeBlock(GameTestHelper helper) {
        VETileEntity generator = MachineKit.place(helper, MACHINE, VEBlocks.COMBUSTION_GENERATOR.block().get());
        BlockPos targetRel = MACHINE.east();
        BlockPos targetAbs = helper.absolutePos(targetRel);
        helper.setBlock(targetRel, Blocks.TARGET);
        VEEnergyStorage receiver = new VEEnergyStorage(100_000, 100_000);
        NON_VE_RECEIVERS.put(targetAbs, receiver);
        int stored = 50_000;
        generator.getEnergy().setEnergy(stored);
        int expectedPerTick = Math.min(generator.getEnergy().getMaxExtract(), stored);

        helper.runAfterDelay(1, () -> {
            NON_VE_RECEIVERS.remove(targetAbs);
            int received = receiver.getEnergyStored();
            helper.assertTrue(received > 1_000 && received == expectedPerTick,
                    "non-VE receiver got " + received + " FE, expected " + expectedPerTick);
            helper.assertValueEqual(generator.getEnergy().getEnergyStored(), stored - received, "energy left in generator");
            GameTestLog.pass(helper, "data_energy_push_to_non_ve_block", "received=" + received);
        });
    }

    /**
     * {@link VERelationalTank#readGuiProperties(CompoundTag)} preserves defaults on partial NBT and
     * normalizes out-of-range direction integers without throwing.
     */
    private static void relationalTankPartialAndInvalidNbt(GameTestHelper helper) {
        VERelationalTank tank = new VERelationalTank(new FluidTank(4000), 0, TankType.INPUT, "input_tank:input_tank_gui");
        tank.setSideStatus(true);
        tank.setSideDirection(Direction.NORTH);

        tank.readGuiProperties(new CompoundTag());
        helper.assertTrue(tank.getSideStatus(), "partial NBT wiped tank sideStatus");
        helper.assertValueEqual(tank.getSideDirection(), Direction.NORTH, "partial NBT wiped tank sideDirection");

        CompoundTag invalid = new CompoundTag();
        invalid.putInt(tank.getNBTPrefix() + "_direction", 99);
        tank.readGuiProperties(invalid);
        helper.assertTrue(tank.getSideDirection() != null, "out-of-range tank direction left direction null");
        GameTestLog.pass(helper, "data_relational_tank_partial_and_invalid_nbt", "");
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
            if (!tile.getCapabilityMap().getItemStackHandler(side, tile).getStackInSlot(slot).isEmpty()) {
                faces.add(side);
            }
        }
        return faces;
    }
}
