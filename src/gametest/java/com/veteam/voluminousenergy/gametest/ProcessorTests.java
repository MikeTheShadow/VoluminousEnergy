package com.veteam.voluminousenergy.gametest;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.containers.VEContainers;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.fluids.VEFluids;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.items.data.CombustibleFluidsData;
import com.veteam.voluminousenergy.items.data.OxidizerFluidsData;
import com.veteam.voluminousenergy.recipe.CombustionGeneratorRecipe;
import com.veteam.voluminousenergy.recipe.CrusherRecipe;
import com.veteam.voluminousenergy.recipe.ImplosionCompressorRecipe;
import com.veteam.voluminousenergy.recipe.StirlingGeneratorRecipe;
import com.veteam.voluminousenergy.recipe.SawmillRecipe;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.recipe.parser.BasicParser;
import com.veteam.voluminousenergy.recipe.parser.SawmillParser;
import com.veteam.voluminousenergy.recipe.processor.BasicProcessor;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.items.tools.multitool.VEMultitoolItems;
import com.veteam.voluminousenergy.persistence.ChunkFluid;
import com.veteam.voluminousenergy.persistence.ChunkFluids;
import com.veteam.voluminousenergy.persistence.SingleChunkFluid;
import com.veteam.voluminousenergy.util.MultiFluidSlotWrapper;
import com.veteam.voluminousenergy.util.VEAttachments;
import com.veteam.voluminousenergy.util.VECodecs;
import com.veteam.voluminousenergy.util.VEDataComponents;
import com.veteam.voluminousenergy.util.VEItemCapabilities;
import com.veteam.voluminousenergy.util.records.BlastFurnaceData;
import com.veteam.voluminousenergy.util.records.ChunkFluidData;
import com.veteam.voluminousenergy.util.records.CounterLength;
import com.veteam.voluminousenergy.util.records.FluidPumpData;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import oshi.util.tuples.Pair;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Machine processors: counters, lit state, and which inputs a machine accepts (specs
 * machines/recipe-inputs, machines/combustion-generator, and machines/processing-and-generation).
 */
public class ProcessorTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
    private static final int CRUSHER_INPUT_SLOT = 0;
    private static final int CRUSHER_OUTPUT_SLOT = 1;
    private static final BlockPos SECOND_MACHINE = new BlockPos(0, 1, 0);
    private static final int GENERATOR_FUEL_BUCKET_SLOT = 0;
    private static final int GENERATOR_OXIDIZER_BUCKET_SLOT = 2;
    private static final int ELECTRIC_FURNACE_INPUT_SLOT = 0;
    private static final int ELECTRIC_FURNACE_OUTPUT_SLOT = 1;
    private static final int GAS_FURNACE_INPUT_SLOT = 2;

    private ProcessorTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        tests.add(GameTestDefinition.of("processor_upgrade_near_completion_finishes", 60, ProcessorTests::upgradeNearCompletionFinishes));
        tests.add(GameTestDefinition.of("processor_unpowered_machine_stays_unlit", 20, ProcessorTests::unpoweredMachineStaysUnlit));
        tests.add(GameTestDefinition.of("processor_incomplete_multiblock_stays_unlit", 20, ProcessorTests::incompleteMultiblockStaysUnlit));
        tests.add(GameTestDefinition.of("processor_input_valid_before_first_tick", 20, ProcessorTests::inputValidBeforeFirstTick));
        tests.add(GameTestDefinition.of("processor_combustion_burns_on_first_tick", 20, ProcessorTests::combustionBurnsOnFirstTick));
        tests.add(GameTestDefinition.of("processor_combustion_unlit_after_burn", 20, ProcessorTests::combustionUnlitAfterBurn));
        tests.add(GameTestDefinition.of("processor_combustion_takes_buckets_after_reload", 20, ProcessorTests::combustionTakesBucketsAfterReload));
        tests.add(GameTestDefinition.of("processor_combustion_toast_symbol", 20, ProcessorTests::combustionToastSymbol));
        tests.add(GameTestDefinition.of("processor_stirling_pauses_when_full", 20, ProcessorTests::stirlingPausesWhenFull));
        tests.add(GameTestDefinition.of("processor_stirling_takes_fuel_after_reload", 20, ProcessorTests::stirlingTakesFuelAfterReload));
        tests.add(GameTestDefinition.of("processor_primitive_stirling_burns_when_full", 20, ProcessorTests::primitiveStirlingBurnsWhenFull));
        tests.add(GameTestDefinition.of("processor_pump_starts_late_and_spares_waterlogged_blocks", 20, ProcessorTests::pumpStartsLateAndSparesWaterloggedBlocks));
        tests.add(GameTestDefinition.of("processor_furnace_blasts_ores_at_vanilla_speed", 20, ProcessorTests::furnaceBlastsOresAtVanillaSpeed));
        tests.add(GameTestDefinition.of("processor_furnace_restarts_on_new_input", 20, ProcessorTests::furnaceRestartsOnNewInput));
        tests.add(GameTestDefinition.of("processor_furnace_keeps_renamed_output", 20, ProcessorTests::furnaceKeepsRenamedOutput));
        tests.add(GameTestDefinition.of("processor_gas_furnace_burns_last_fuel", 20, ProcessorTests::gasFurnaceBurnsLastFuel));
        tests.add(GameTestDefinition.of("processor_tooling_station_keeps_mismatched_fuel", 20, ProcessorTests::toolingStationKeepsMismatchedFuel));
        tests.add(GameTestDefinition.of("processor_air_compressor_uses_cave_air", 40, ProcessorTests::airCompressorUsesCaveAir));
        tests.add(GameTestDefinition.of("processor_blast_furnace_temperature_round_trip", 20, ProcessorTests::blastFurnaceTemperatureRoundTrip));
        tests.add(GameTestDefinition.of("processor_hydroponic_guaranteed_secondary_output", 20, ProcessorTests::hydroponicGuaranteedSecondaryOutput));
        tests.add(GameTestDefinition.of("processor_crusher_ignores_unused_output_slot", 20, ProcessorTests::crusherIgnoresUnusedOutputSlot));
        tests.add(GameTestDefinition.of("processor_sawmill_follows_log_config", 20, ProcessorTests::sawmillFollowsLogConfig));
        tests.add(GameTestDefinition.of("processor_sawmill_explicit_log_recipe_wins", 20, ProcessorTests::sawmillExplicitLogRecipeWins));
        tests.add(GameTestDefinition.of("processor_sawmill_log_plank_pairs", 20, ProcessorTests::sawmillLogPlankPairs));
        tests.add(GameTestDefinition.of("processor_sawmill_saws_stripped_logs", 20, ProcessorTests::sawmillSawsStrippedLogs));
        tests.add(GameTestDefinition.of("processor_recipe_metadata", 20, ProcessorTests::recipeMetadata));
        tests.add(GameTestDefinition.of("processor_item_recipe_beats_tag_recipe", 20, ProcessorTests::itemRecipeBeatsTagRecipe));
        tests.add(GameTestDefinition.of("processor_pump_nether_flowing_reload_lit_and_default", 30, ProcessorTests::pumpNetherFlowingReloadLitAndDefault));
        tests.add(GameTestDefinition.of("processor_solar_panel_end_and_thunderstorm", 20, ProcessorTests::solarPanelEndAndThunderstorm));
        tests.add(GameTestDefinition.of("processor_idle_tiles_no_client_sync", 20, ProcessorTests::idleTilesNoClientSync));
        tests.add(GameTestDefinition.of("processor_combustion_fixed_time_one_and_invalid_oxidizer", 20, ProcessorTests::combustionFixedTimeOneAndInvalidOxidizer));
        tests.add(GameTestDefinition.of("processor_gas_furnace_partial_and_zero_energy_fuel", 20, ProcessorTests::gasFurnacePartialAndZeroEnergyFuel));
        tests.add(GameTestDefinition.of("processor_h27_proportional_multipliers", 40, ProcessorTests::h27ProportionalMultipliers));
        tests.add(GameTestDefinition.of("processor_basic_final_tick_guards_and_stalled_lit", 20, ProcessorTests::basicFinalTickGuardsAndStalledLit));
        tests.add(GameTestDefinition.of("processor_battery_box_fe_simulation", 20, ProcessorTests::batteryBoxFeSimulation));
        tests.add(GameTestDefinition.of("processor_dimensional_laser_rfid_removal", 30, ProcessorTests::dimensionalLaserRfidRemoval));
        tests.add(GameTestDefinition.of("processor_audit_follow_up_fixes", 60, ProcessorTests::auditFollowUpFixes));
    }

    /**
     * Inserting 4 Quartz Multipliers into a Crusher with 5 ticks left on a 200-tick craft finishes the
     * craft instead of running its counter below zero.
     */
    private static void upgradeNearCompletionFinishes(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        crusher.getEnergy().setEnergy(crusher.getEnergy().getMaxEnergyStored());
        crusher.getInventory().setStackInSlot(CRUSHER_INPUT_SLOT, new ItemStack(Items.END_STONE_BRICKS));

        helper.runAfterDelay(2, () -> {
            CounterLength running = crusher.getData(VEAttachments.COUNTER_LENGTH);
            helper.assertTrue(running.length() > 100, "the Crusher is not running a long craft: " + running);
            crusher.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(5, running.length()));
            crusher.getInventory().setStackInSlot(VEContainers.CRUSHER_FACTORY.upgradeSlotId(), new ItemStack(VEItems.QUARTZ_MULTIPLIER.get(), 4));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(crusher.getData(VEAttachments.COUNTER_LENGTH).counter() >= 0, "the counter went below zero");
            helper.assertFalse(crusher.getInventory().getStackInSlot(CRUSHER_OUTPUT_SLOT).isEmpty(), "the craft has not finished");
            GameTestLog.note("processor_upgrade_near_completion_finishes", "");
        });
    }

    /**
     * An unpowered Crusher holding a valid input stays unlit.
     */
    private static void unpoweredMachineStaysUnlit(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        crusher.getInventory().setStackInSlot(CRUSHER_INPUT_SLOT, new ItemStack(Items.END_STONE_BRICKS));

        helper.runAfterDelay(5, () -> {
            helper.assertFalse(isLit(helper, MACHINE), "the unpowered Crusher is lit");
            GameTestLog.pass(helper, "processor_unpowered_machine_stays_unlit", "");
        });
    }

    /**
     * A powered Distillation Unit holding Crude Oil but missing its casing stays unlit.
     */
    private static void incompleteMultiblockStaysUnlit(GameTestHelper helper) {
        VETileEntity unit = MachineKit.place(helper, MACHINE, VEBlocks.DISTILLATION_UNIT.block().get());
        unit.getEnergy().setEnergy(unit.getEnergy().getMaxEnergyStored());
        MachineKit.setTank(unit, 0, new FluidStack(VEFluids.CRUDE_OIL_REG.get(), 4000));

        helper.runAfterDelay(5, () -> {
            helper.assertFalse(isLit(helper, MACHINE), "the Distillation Unit without its casing is lit");
            GameTestLog.pass(helper, "processor_incomplete_multiblock_stays_unlit", "");
        });
    }

    /**
     * A Combustion Generator holding 1 000 mB each of Diesel and Oxygen starts burning at once, drains
     * one burn's worth of each, produces the rated FE/t, and lights up.
     */
    private static void combustionBurnsOnFirstTick(GameTestHelper helper) {
        // Reload oxidizer data after injecting a stale entry to confirm reload clears removed entries
        // and rebuilds the oxidizer lookup before the first Combustion Generator burn.
        OxidizerFluidsData.updateFromPacket(new HashMap<>(Map.of(Fluids.WATER, new OxidizerFluidsData.OxidizerProperties(2.0F, 100))));
        OxidizerFluidsData.loadData(helper.getLevel().getServer().getResourceManager());
        helper.assertFalse(OxidizerFluidsData.isOxidizer(new FluidStack(Fluids.WATER, 1000)), "stale oxidizer survived reload");

        VETileEntity generator = fueledGenerator(helper, MACHINE);
        FluidStack oxygen = new FluidStack(VEFluids.OXYGEN_REG.get(), 1000);
        int expected = (int) (CombustibleFluidsData.getEnergyPerTick(new FluidStack(VEFluids.DIESEL_REG.get(), 1000))
                * OxidizerFluidsData.getOxidizerMultiplier(oxygen));
        int oxygenPerBurn = OxidizerFluidsData.getOxidizerAmount(oxygen.getFluid());

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(expected > 0, "Diesel with Oxygen is rated " + expected + " FE/t");
            helper.assertValueEqual(generator.getEnergy().getProduction(), expected, "production");
            helper.assertValueEqual(generator.getFluidStackFromTank(0).getAmount(), 750, "diesel left");
            helper.assertValueEqual(generator.getFluidStackFromTank(1).getAmount(), 1000 - oxygenPerBurn, "oxygen left");
            helper.assertTrue(isLit(helper, MACHINE), "the burning Combustion Generator is not lit");
            GameTestLog.pass(helper, "processor_combustion_burns_on_first_tick", "production=" + expected);
        });
    }

    /**
     * A Combustion Generator whose burn ends with its tanks empty stops producing and goes unlit.
     */
    private static void combustionUnlitAfterBurn(GameTestHelper helper) {
        VETileEntity generator = fueledGenerator(helper, MACHINE);

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(isLit(helper, MACHINE), "the burning Combustion Generator is not lit");
            MachineKit.setTank(generator, 0, FluidStack.EMPTY);
            MachineKit.setTank(generator, 1, FluidStack.EMPTY);
            generator.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(2, generator.getData(VEAttachments.COUNTER_LENGTH).length()));
        });
        helper.runAfterDelay(8, () -> {
            helper.assertFalse(isLit(helper, MACHINE), "the Combustion Generator is still lit after its burn");
            helper.assertValueEqual(generator.getEnergy().getProduction(), 0, "production after the burn");
            GameTestLog.pass(helper, "processor_combustion_unlit_after_burn", "");
        });
    }

    /**
     * A Combustion Generator loaded from a save in the middle of a burn populates potential recipes
     * when it resumes ticking and accepts fuel and oxidizer buckets.
     */
    private static void combustionTakesBucketsAfterReload(GameTestHelper helper) {
        VETileEntity burning = fueledGenerator(helper, MACHINE);

        helper.runAfterDelay(2, () -> {
            CompoundTag saved = burning.saveWithoutMetadata(helper.getLevel().registryAccess());
            VETileEntity reloaded = MachineKit.place(helper, SECOND_MACHINE, VEBlocks.COMBUSTION_GENERATOR.block().get());
            reloaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));

            helper.runAfterDelay(2, () -> {
                helper.assertTrue(reloaded.getData(VEAttachments.COUNTER_LENGTH).counter() > 0, "the reloaded generator is not mid-burn");
                BasicProcessor processor = (BasicProcessor) reloaded.getRecipeProcessor();
                helper.assertFalse(processor.getPotentialRecipes().isEmpty(), "reloaded Combustion Generator has empty potentialRecipes after ticking");
                helper.assertTrue(reloaded.getInventory().isItemValid(GENERATOR_FUEL_BUCKET_SLOT, new ItemStack(VEFluids.DIESEL_BUCKET_REG.get())),
                        "the reloaded generator refuses a Diesel Bucket");
                helper.assertTrue(reloaded.getInventory().isItemValid(GENERATOR_OXIDIZER_BUCKET_SLOT, new ItemStack(VEFluids.OXYGEN_BUCKET_REG.get())),
                        "the reloaded generator refuses an Oxygen Bucket");
                GameTestLog.pass(helper, "processor_combustion_takes_buckets_after_reload", "");
            });
        });
    }

    /**
     * Fuel combustion recipes show the Combustion Generator as their toast icon.
     */
    private static void combustionToastSymbol(GameTestHelper helper) {
        List<VERecipe> recipes = VERecipe.getCachedRecipes(CombustionGeneratorRecipe.RECIPE_TYPE);
        helper.assertFalse(recipes.isEmpty(), "no fuel combustion recipes are loaded");
        ItemStack symbol = recipes.getFirst().getToastSymbol();
        helper.assertTrue(symbol.is(VEBlocks.COMBUSTION_GENERATOR.block().get().asItem()), "the toast symbol is " + symbol);
        GameTestLog.pass(helper, "processor_combustion_toast_symbol", "");
    }

    /**
     * A Stirling Generator with a full energy buffer holds its burn instead of burning on and voiding
     * the energy.
     */
    private static void stirlingPausesWhenFull(GameTestHelper helper) {
        VETileEntity generator = MachineKit.place(helper, MACHINE, VEBlocks.STIRLING_GENERATOR.block().get());
        generator.getEnergy().setEnergy(generator.getEnergy().getMaxEnergyStored());
        generator.getInventory().setStackInSlot(0, new ItemStack(Items.COAL));

        helper.runAfterDelay(2, () -> {
            CounterLength started = generator.getData(VEAttachments.COUNTER_LENGTH);
            helper.assertTrue(started.counter() > 0, "the Stirling Generator did not start a burn");
            helper.runAfterDelay(5, () -> {
                helper.assertValueEqual(generator.getData(VEAttachments.COUNTER_LENGTH).counter(), started.counter(), "burn ticks left while full");
                GameTestLog.pass(helper, "processor_stirling_pauses_when_full", "");
            });
        });
    }

    /**
     * A Primitive Stirling Generator has no overburn protection: with a full energy buffer it burns on
     * and the energy it makes is lost.
     */
    private static void primitiveStirlingBurnsWhenFull(GameTestHelper helper) {
        VETileEntity generator = MachineKit.place(helper, MACHINE, VEBlocks.PRIMITIVE_STIRLING_GENERATOR.block().get());
        generator.getEnergy().setEnergy(generator.getEnergy().getMaxEnergyStored());
        generator.getInventory().setStackInSlot(0, new ItemStack(Items.COAL));

        helper.runAfterDelay(2, () -> {
            CounterLength started = generator.getData(VEAttachments.COUNTER_LENGTH);
            helper.assertTrue(started.counter() > 0, "the Primitive Stirling Generator did not start a burn");
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(generator.getData(VEAttachments.COUNTER_LENGTH).counter() < started.counter(), "the Primitive Stirling Generator held its burn while full");
                helper.assertValueEqual(generator.getEnergy().getEnergyStored(), generator.getEnergy().getMaxEnergyStored(), "energy stored while full");
                GameTestLog.pass(helper, "processor_primitive_stirling_burns_when_full", "");
            });
        });
    }

    /**
     * A Stirling Generator loaded from a save in the middle of a burn populates potential recipes
     * when it resumes ticking and accepts Coal.
     */
    private static void stirlingTakesFuelAfterReload(GameTestHelper helper) {
        VETileEntity burning = MachineKit.place(helper, MACHINE, VEBlocks.STIRLING_GENERATOR.block().get());
        burning.getInventory().setStackInSlot(0, new ItemStack(Items.COAL));

        helper.runAfterDelay(2, () -> {
            CompoundTag saved = burning.saveWithoutMetadata(helper.getLevel().registryAccess());
            VETileEntity reloaded = MachineKit.place(helper, SECOND_MACHINE, VEBlocks.STIRLING_GENERATOR.block().get());
            reloaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));

            helper.runAfterDelay(2, () -> {
                helper.assertTrue(reloaded.getData(VEAttachments.COUNTER_LENGTH).counter() > 0, "the reloaded generator is not mid-burn");
                BasicProcessor processor = (BasicProcessor) reloaded.getRecipeProcessor();
                helper.assertFalse(processor.getPotentialRecipes().isEmpty(), "reloaded Stirling Generator has empty potentialRecipes after ticking");
                helper.assertTrue(reloaded.getInventory().isItemValid(0, new ItemStack(Items.COAL)), "the reloaded generator refuses Coal");
                GameTestLog.pass(helper, "processor_stirling_takes_fuel_after_reload", "");
            });
        });
    }

    /**
     * A powered Pump placed over air starts on Water poured beneath it later, and its scan leaves the
     * waterlogged Chest beside it, and the Chest's contents, in place.
     */
    private static void pumpStartsLateAndSparesWaterloggedBlocks(GameTestHelper helper) {
        BlockPos below = MACHINE.below();
        BlockPos chestPos = MACHINE.east();
        helper.setBlock(below, Blocks.AIR);
        helper.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true));
        ChestBlockEntity chest = helper.getBlockEntity(chestPos, ChestBlockEntity.class);
        chest.setItem(0, new ItemStack(Items.DIAMOND));
        VETileEntity pump = MachineKit.place(helper, MACHINE, VEBlocks.PUMP.block().get());
        pump.getEnergy().setEnergy(pump.getEnergy().getMaxEnergyStored());

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(pump.getExistingData(VEAttachments.FLUID_PUMP).isEmpty(), "the Pump started over air");
            helper.setBlock(below, Blocks.WATER);
        });
        helper.runAfterDelay(6, () -> {
            FluidPumpData data = pump.getExistingData(VEAttachments.FLUID_PUMP).orElse(null);
            helper.assertTrue(data != null && data.fluid().isSame(Fluids.WATER), "the Pump did not start on the Water: " + data);
            helper.assertBlockPresent(Blocks.CHEST, chestPos);
            helper.assertTrue(chest.getItem(0).is(Items.DIAMOND), "the waterlogged Chest lost its contents");
            GameTestLog.pass(helper, "processor_pump_starts_late_and_spares_waterlogged_blocks", "");
        });
    }

    /**
     * Both the Electric Furnace and Gas Fired Furnace use twice a blasting recipe's cooking time
     * with no extra +2 overshoot: 200 ticks for Raw Iron (100-tick blasting) and 150 ticks for
     * Coarse Dirt (75-tick gametest blasting).
     */
    private static void furnaceBlastsOresAtVanillaSpeed(GameTestHelper helper) {
        VETileEntity electricIron = poweredElectricFurnace(helper, Items.RAW_IRON);
        VETileEntity electricFast = MachineKit.place(helper, SECOND_MACHINE, VEBlocks.ELECTRIC_FURNACE.block().get());
        electricFast.getEnergy().setEnergy(electricFast.getEnergy().getMaxEnergyStored());
        electricFast.getInventory().setStackInSlot(ELECTRIC_FURNACE_INPUT_SLOT, new ItemStack(Items.COARSE_DIRT));

        VETileEntity gasIron = MachineKit.place(helper, new BlockPos(4, 1, 0), VEBlocks.GAS_FIRED_FURNACE.block().get());
        MachineKit.setTank(gasIron, 0, new FluidStack(VEFluids.DIESEL_REG.get(), 1000));
        gasIron.getInventory().setStackInSlot(GAS_FURNACE_INPUT_SLOT, new ItemStack(Items.RAW_IRON));

        VETileEntity gasFast = MachineKit.place(helper, new BlockPos(4, 1, 4), VEBlocks.GAS_FIRED_FURNACE.block().get());
        MachineKit.setTank(gasFast, 0, new FluidStack(VEFluids.DIESEL_REG.get(), 1000));
        gasFast.getInventory().setStackInSlot(GAS_FURNACE_INPUT_SLOT, new ItemStack(Items.COARSE_DIRT));

        helper.runAfterDelay(2, () -> {
            helper.assertValueEqual(electricIron.getData(VEAttachments.COUNTER_LENGTH).length(), 200, "Electric Furnace cycle for Raw Iron");
            helper.assertValueEqual(electricFast.getData(VEAttachments.COUNTER_LENGTH).length(), 150, "Electric Furnace cycle for 75-tick blasting");
            helper.assertValueEqual(gasIron.getData(VEAttachments.COUNTER_LENGTH).length(), 200, "Gas Fired Furnace cycle for Raw Iron");
            helper.assertValueEqual(gasFast.getData(VEAttachments.COUNTER_LENGTH).length(), 150, "Gas Fired Furnace cycle for 75-tick blasting");
            GameTestLog.pass(helper, "processor_furnace_blasts_ores_at_vanilla_speed", "");
        });
    }

    /**
     * Swapping the Raw Iron in a part-done Electric Furnace for Raw Copper starts the new smelt from
     * the beginning.
     */
    private static void furnaceRestartsOnNewInput(GameTestHelper helper) {
        VETileEntity furnace = poweredElectricFurnace(helper, Items.RAW_IRON);

        helper.runAfterDelay(2, () -> {
            CounterLength running = furnace.getData(VEAttachments.COUNTER_LENGTH);
            furnace.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(50, running.length()));
            furnace.getInventory().setStackInSlot(ELECTRIC_FURNACE_INPUT_SLOT, new ItemStack(Items.RAW_COPPER));
        });
        helper.runAfterDelay(4, () -> {
            CounterLength restarted = furnace.getData(VEAttachments.COUNTER_LENGTH);
            helper.assertTrue(restarted.counter() > restarted.length() - 5, "the new input kept the old progress: " + restarted);
            GameTestLog.pass(helper, "processor_furnace_restarts_on_new_input", "");
        });
    }

    /**
     * An Electric Furnace finishing Raw Iron while its output slot holds a renamed Iron Ingot waits
     * instead of using up the Raw Iron.
     */
    private static void furnaceKeepsRenamedOutput(GameTestHelper helper) {
        VETileEntity furnace = poweredElectricFurnace(helper, Items.RAW_IRON);
        ItemStack renamed = new ItemStack(Items.IRON_INGOT);
        renamed.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
        furnace.getInventory().setStackInSlot(ELECTRIC_FURNACE_OUTPUT_SLOT, renamed);

        helper.runAfterDelay(2, () -> furnace.setData(VEAttachments.COUNTER_LENGTH,
                new CounterLength(2, furnace.getData(VEAttachments.COUNTER_LENGTH).length())));
        helper.runAfterDelay(6, () -> {
            helper.assertValueEqual(furnace.getInventory().getStackInSlot(ELECTRIC_FURNACE_INPUT_SLOT).getCount(), 1, "Raw Iron left");
            ItemStack output = furnace.getInventory().getStackInSlot(ELECTRIC_FURNACE_OUTPUT_SLOT);
            helper.assertTrue(output.has(DataComponents.CUSTOM_NAME) && output.getCount() == 1, "the output slot holds " + output);
            GameTestLog.pass(helper, "processor_furnace_keeps_renamed_output", "");
        });
    }

    /**
     * A Gas Fired Furnace with its last 250 mB of Diesel gets a full burn out of it.
     */
    private static void gasFurnaceBurnsLastFuel(GameTestHelper helper) {
        VETileEntity furnace = MachineKit.place(helper, MACHINE, VEBlocks.GAS_FIRED_FURNACE.block().get());
        MachineKit.setTank(furnace, 0, new FluidStack(VEFluids.DIESEL_REG.get(), 250));
        furnace.getInventory().setStackInSlot(GAS_FURNACE_INPUT_SLOT, new ItemStack(Items.RAW_IRON));

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(furnace.getFluidStackFromTank(0).isEmpty(), "the last Diesel was not drained");
            helper.assertTrue(furnace.getData(VEAttachments.FUEL_COUNTER_LENGTH).length() > 0, "the last 250 mB gave no burn time");
            GameTestLog.pass(helper, "processor_gas_furnace_burns_last_fuel", "");
        });
    }

    /**
     * A Tooling Station holding Diesel leaves it in its tank when the Multitool in slot 2 holds
     * Gasoline.
     */
    private static void toolingStationKeepsMismatchedFuel(GameTestHelper helper) {
        VETileEntity station = MachineKit.place(helper, MACHINE, VEBlocks.TOOLING_STATION.block().get());
        MachineKit.setTank(station, 0, new FluidStack(VEFluids.DIESEL_REG.get(), 4000));
        ItemStack multitool = new ItemStack(VEMultitoolItems.MULTI_TOOL.get());
        VEItemCapabilities.getFluidHandler(multitool).fill(new FluidStack(VEFluids.GASOLINE_REG.get(), 500), IFluidHandler.FluidAction.EXECUTE);
        station.getInventory().setStackInSlot(2, multitool);

        helper.runAfterDelay(5, () -> {
            helper.assertValueEqual(station.getFluidStackFromTank(0).getAmount(), 4000, "Diesel left in the Tooling Station");
            GameTestLog.pass(helper, "processor_tooling_station_keeps_mismatched_fuel", "");
        });
    }

    /**
     * An Air Compressor surrounded by cave air makes Compressed Air and spends energy on every working
     * tick.
     */
    private static void airCompressorUsesCaveAir(GameTestHelper helper) {
        for (Direction side : Direction.values()) {
            helper.setBlock(MACHINE.relative(side), Blocks.CAVE_AIR);
        }
        VETileEntity compressor = MachineKit.place(helper, MACHINE, VEBlocks.AIR_COMPRESSOR.block().get());
        int full = compressor.getEnergy().getMaxEnergyStored();
        compressor.getEnergy().setEnergy(full);
        int perTick = compressor.getEnergy().getConsumption();
        compressor.getInventory().setStackInSlot(0, new ItemStack(Items.BUCKET));

        helper.runAfterDelay(1, () -> {
            helper.assertValueEqual(compressor.getFluidStackFromTank(0).getAmount(), 0,
                    "newly placed Air Compressor produced air on tick 1");
        });
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(compressor.getFluidStackFromTank(0).getAmount() > 0, "the Air Compressor made no Compressed Air from cave air");
            int spent = full - compressor.getEnergy().getEnergyStored();
            helper.assertTrue(spent >= 20 * perTick, "the Air Compressor spent " + spent + " FE in 25 ticks at " + perTick + " FE/t");
            GameTestLog.pass(helper, "processor_air_compressor_uses_cave_air", "spent=" + spent);
        });
    }

    /**
     * Blast Furnace temperatures come back from a save in the right units.
     */
    private static void blastFurnaceTemperatureRoundTrip(GameTestHelper helper) {
        BlastFurnaceData temperatures = new BlastFurnaceData(1000, 727, 1340);
        BlastFurnaceData loaded = VECodecs.BLAST_FURNACE_CODEC.parse(JsonOps.INSTANCE,
                VECodecs.BLAST_FURNACE_CODEC.encodeStart(JsonOps.INSTANCE, temperatures).getOrThrow()).getOrThrow();
        helper.assertValueEqual(loaded, temperatures, "temperatures after a round trip");
        GameTestLog.pass(helper, "processor_blast_furnace_temperature_round_trip", "");
    }

    /**
     * A Hydroponic Incubator finishing a Torchflower cycle always puts out the recipe's 2 Torchflower
     * Seeds, whose chance is 1.
     */
    private static void hydroponicGuaranteedSecondaryOutput(GameTestHelper helper) {
        VETileEntity incubator = MachineKit.place(helper, MACHINE, VEBlocks.HYDROPONIC_INCUBATOR.block().get());
        incubator.getEnergy().setEnergy(incubator.getEnergy().getMaxEnergyStored());
        MachineKit.setTank(incubator, 0, new FluidStack(VEFluids.AMMONIUM_NITRATE_SOLUTION_REG.get(), 1000));
        incubator.getInventory().setStackInSlot(2, new ItemStack(Items.TORCHFLOWER_SEEDS));

        finishCurrentCycle(helper, incubator);
        helper.runAfterDelay(6, () -> {
            ItemStack seeds = incubator.getInventory().getStackInSlot(4);
            helper.assertTrue(seeds.is(Items.TORCHFLOWER_SEEDS) && seeds.getCount() == 2, "the first chanced output slot holds " + seeds);
            GameTestLog.pass(helper, "processor_hydroponic_guaranteed_secondary_output", "");
        });
    }

    /**
     * A Crusher whose second output slot holds a leftover item finishes a recipe that only makes a
     * primary output.
     */
    private static void crusherIgnoresUnusedOutputSlot(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        crusher.getEnergy().setEnergy(crusher.getEnergy().getMaxEnergyStored());
        crusher.getInventory().setStackInSlot(CRUSHER_INPUT_SLOT, new ItemStack(Items.END_STONE_BRICKS));
        crusher.getInventory().setStackInSlot(2, new ItemStack(Items.COBBLESTONE));

        finishCurrentCycle(helper, crusher);
        helper.runAfterDelay(6, () -> {
            helper.assertFalse(crusher.getInventory().getStackInSlot(CRUSHER_OUTPUT_SLOT).isEmpty(), "the Crusher stalled on the leftover item");
            GameTestLog.pass(helper, "processor_crusher_ignores_unused_output_slot", "");
        });
    }

    /**
     * Generic log sawing stops when the config turns it off, waits for the configured number of logs,
     * puts out the configured fluid, takes stripped logs, and keeps stray items out of its slots.
     */
    private static void sawmillFollowsLogConfig(GameTestHelper helper) {
        VETileEntity sawmill = MachineKit.place(helper, MACHINE, VEBlocks.SAWMILL.block().get());
        sawmill.getInventory().setStackInSlot(0, new ItemStack(Items.BIRCH_LOG));
        SawmillRecipe logRecipe = (SawmillRecipe) VERecipe.getCachedRecipes(sawmill.getRecipeType()).stream()
                .filter(recipe -> recipe instanceof SawmillRecipe sawmillRecipe && sawmillRecipe.isLogRecipe())
                .findFirst().orElseThrow();
        BasicParser parser = logRecipe.getParser();
        helper.assertTrue(parser.isCompleteRecipe(sawmill), "a Birch Log does not complete generic sawing");

        withConfig(Config.SAWMILL_ALLOW_NON_SAWMILL_RECIPE_LOGS_TO_BE_SAWED, false, () -> {
            helper.assertFalse(parser.isPartialRecipe(sawmill), "generic sawing is a candidate while turned off");
            helper.assertFalse(parser.isCompleteRecipe(sawmill), "generic sawing runs while turned off");
        });
        withConfig(Config.SAWMILL_LOG_CONSUMPTION_RATE, 2, () -> {
            helper.assertFalse(parser.isCompleteRecipe(sawmill), "one Birch Log completes a craft that takes two");
            sawmill.getInventory().setStackInSlot(0, new ItemStack(Items.BIRCH_LOG, 2));
            helper.assertTrue(parser.isCompleteRecipe(sawmill), "two Birch Logs do not complete a craft that takes two");
        });
        withConfig(Config.SAWMILL_FLUID_LOCATION, "minecraft:water", () -> withConfig(Config.SAWMILL_FLUID_AMOUNT, 100, () -> {
            FluidStack output = logRecipe.getOutputFluid(0);
            helper.assertTrue(output.is(Fluids.WATER) && output.getAmount() == 100, "generic sawing puts out " + output);
        }));
        helper.assertTrue(parser.canInsertItem(0, new ItemStack(Items.STRIPPED_OAK_LOG)), "the log slot refuses a Stripped Oak Log");
        helper.assertFalse(parser.canInsertItem(1, new ItemStack(Items.COBBLESTONE)), "the plank slot takes cobblestone");
        helper.assertTrue(parser.canInsertItem(1, new ItemStack(Items.BIRCH_PLANKS)), "the plank slot refuses Birch Planks");
        GameTestLog.pass(helper, "processor_sawmill_follows_log_config", "");
    }

    /**
     * An Oak Log, which the gametest data gives its own Sawmill recipe, runs that recipe through
     * real machine ticking instead of leaving the Sawmill with two candidates.
     */
    private static void sawmillExplicitLogRecipeWins(GameTestHelper helper) {
        VETileEntity sawmill = MachineKit.place(helper, MACHINE, VEBlocks.SAWMILL.block().get());
        sawmill.getEnergy().setEnergy(sawmill.getEnergy().getMaxEnergyStored());
        sawmill.getInventory().setStackInSlot(0, new ItemStack(Items.OAK_LOG));

        List<VERecipe> candidates = VERecipe.getPotentialRecipes(sawmill);
        helper.assertValueEqual(candidates.size(), 1, "Sawmill recipes matching an Oak Log");
        SawmillRecipe explicit = (SawmillRecipe) candidates.getFirst();
        helper.assertFalse(explicit.isLogRecipe(), "generic sawing won over the Oak Log's own recipe");

        finishCurrentCycle(helper, sawmill);
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(sawmill.getInventory().getStackInSlot(0).isEmpty(), "Oak Log was not consumed by ticking");
            helper.assertTrue(sawmill.getInventory().getStackInSlot(1).is(explicit.getResult(0).getItem()),
                    "explicit Oak Log recipe produced " + sawmill.getInventory().getStackInSlot(1));
            GameTestLog.pass(helper, "processor_sawmill_explicit_log_recipe_wins", "");
        });
    }

    /**
     * The logs generic sawing lists, as JEI shows them, pair each log and stripped log with its own
     * planks, and leave out logs with their own Sawmill recipe.
     */
    private static void sawmillLogPlankPairs(GameTestHelper helper) {
        SawmillRecipe logRecipe = (SawmillRecipe) VERecipe.getCachedRecipes(SawmillRecipe.RECIPE_TYPE).stream()
                .filter(recipe -> recipe instanceof SawmillRecipe sawmillRecipe && sawmillRecipe.isLogRecipe())
                .findFirst().orElseThrow();
        List<SawmillParser.LogAndPlank> pairs = ((SawmillParser) logRecipe.getParser()).logsAndPlanks();

        helper.assertTrue(pairs.stream().anyMatch(pair -> pair.log().is(Items.BIRCH_LOG) && pair.plank().is(Items.BIRCH_PLANKS)), "Birch Log is not paired with Birch Planks");
        helper.assertTrue(pairs.stream().anyMatch(pair -> pair.log().is(Items.STRIPPED_BIRCH_LOG) && pair.plank().is(Items.BIRCH_PLANKS)), "Stripped Birch Log is not paired with Birch Planks");
        helper.assertFalse(pairs.stream().anyMatch(pair -> pair.log().is(Items.OAK_LOG)), "Oak Log is listed though it has its own recipe");
        GameTestLog.pass(helper, "processor_sawmill_log_plank_pairs", "pairs=" + pairs.size());
    }

    /**
     * A Stripped Birch Log saws into Birch Planks, Sawdust, and Tree Sap through real machine
     * ticking, the same as a Birch Log.
     */
    private static void sawmillSawsStrippedLogs(GameTestHelper helper) {
        VETileEntity sawmill = MachineKit.place(helper, MACHINE, VEBlocks.SAWMILL.block().get());
        sawmill.getEnergy().setEnergy(sawmill.getEnergy().getMaxEnergyStored());
        sawmill.getInventory().setStackInSlot(0, new ItemStack(Items.STRIPPED_BIRCH_LOG));

        List<VERecipe> candidates = VERecipe.getPotentialRecipes(sawmill);
        helper.assertValueEqual(candidates.size(), 1, "Sawmill recipes matching a Stripped Birch Log");

        finishCurrentCycle(helper, sawmill);
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(sawmill.getInventory().getStackInSlot(0).isEmpty(), "the Stripped Birch Log was not used up");
            helper.assertTrue(sawmill.getInventory().getStackInSlot(1).is(Items.BIRCH_PLANKS), "a Stripped Birch Log sawed into " + sawmill.getInventory().getStackInSlot(1));
            helper.assertFalse(sawmill.getInventory().getStackInSlot(2).isEmpty(), "the Sawmill produced no secondary Sawdust");
            helper.assertFalse(sawmill.getFluidStackFromTank(0).isEmpty(), "the Sawmill produced no fluid output");
            GameTestLog.pass(helper, "processor_sawmill_saws_stripped_logs", "");
        });
    }

    /**
     * Stirling recipes encode their energy per tick, experience recipes keep their bounds across
     * network stream-codec serialization, and Implosion Compressor recipes show the Implosion
     * Compressor as their toast icon.
     */
    private static void recipeMetadata(GameTestHelper helper) {
        StirlingGeneratorRecipe stirling = (StirlingGeneratorRecipe) VERecipe.getCachedRecipes(StirlingGeneratorRecipe.RECIPE_TYPE).getFirst();
        JsonObject encoded = StirlingGeneratorRecipe.SERIALIZER.codec().codec()
                .encodeStart(JsonOps.INSTANCE, stirling).getOrThrow().getAsJsonObject();
        helper.assertValueEqual(encoded.get("energy_per_tick").getAsInt(), stirling.getEnergyPerTick(), "encoded energy per tick");

        CrusherRecipe crushing = (CrusherRecipe) VERecipe.getCachedRecipes(CrusherRecipe.RECIPE_TYPE).getFirst();
        int minExp = crushing.getMinExp();
        int maxExp = crushing.getMaxExp();
        try {
            crushing.setExperience(3, 7);
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
            CrusherRecipe.SERIALIZER.streamCodec().encode(buf, crushing);
            CrusherRecipe decoded = CrusherRecipe.SERIALIZER.streamCodec().decode(buf);
            helper.assertValueEqual(decoded.getMinExp(), 3, "decoded minimum experience");
            helper.assertValueEqual(decoded.getMaxExp(), 7, "decoded maximum experience");
        } finally {
            crushing.setExperience(minExp, maxExp);
        }

        ItemStack symbol = VERecipe.getCachedRecipes(ImplosionCompressorRecipe.RECIPE_TYPE).getFirst().getToastSymbol();
        helper.assertTrue(symbol.is(VEBlocks.IMPLOSION_COMPRESSOR.block().get().asItem()), "the Implosion Compressor toast symbol is " + symbol);
        GameTestLog.pass(helper, "processor_recipe_metadata", "");
    }

    /**
     * Rice Grain, which the seeds recipe matches through a tag and the Rice Grain recipe names, crushes
     * by the Rice Grain recipe into 2 Shredded Biomass.
     */
    private static void itemRecipeBeatsTagRecipe(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        crusher.getEnergy().setEnergy(crusher.getEnergy().getMaxEnergyStored());
        crusher.getInventory().setStackInSlot(CRUSHER_INPUT_SLOT, new ItemStack(VEItems.RICE_GRAIN.get()));
        helper.assertValueEqual(VERecipe.getPotentialRecipes(crusher).size(), 1, "Crusher recipes for Rice Grain");

        finishCurrentCycle(helper, crusher);
        helper.runAfterDelay(6, () -> {
            ItemStack output = crusher.getInventory().getStackInSlot(CRUSHER_OUTPUT_SLOT);
            helper.assertTrue(output.is(VEItems.SHREDDED_BIOMASS.get()) && output.getCount() == 2, "the Crusher made " + output);
            GameTestLog.pass(helper, "processor_item_recipe_beats_tag_recipe", "");
        });
    }

    /**
     * Lets the machine start its cycle, then skips it to its last ticks.
     */
    private static void finishCurrentCycle(GameTestHelper helper, VETileEntity tile) {
        helper.runAfterDelay(2, () -> tile.setData(VEAttachments.COUNTER_LENGTH,
                new CounterLength(2, tile.getData(VEAttachments.COUNTER_LENGTH).length())));
    }

    private static <T> void withConfig(ModConfigSpec.ConfigValue<T> option, T setting, Runnable check) {
        T previous = option.get();
        try {
            option.set(setting);
            check.run();
        } finally {
            option.set(previous);
        }
    }

    private static VETileEntity poweredElectricFurnace(GameTestHelper helper, Item input) {
        VETileEntity furnace = MachineKit.place(helper, MACHINE, VEBlocks.ELECTRIC_FURNACE.block().get());
        furnace.getEnergy().setEnergy(furnace.getEnergy().getMaxEnergyStored());
        furnace.getInventory().setStackInSlot(ELECTRIC_FURNACE_INPUT_SLOT, new ItemStack(input));
        return furnace;
    }

    private static VETileEntity fueledGenerator(GameTestHelper helper, BlockPos pos) {
        VETileEntity generator = MachineKit.place(helper, pos, VEBlocks.COMBUSTION_GENERATOR.block().get());
        MachineKit.setTank(generator, 0, new FluidStack(VEFluids.DIESEL_REG.get(), 1000));
        MachineKit.setTank(generator, 1, new FluidStack(VEFluids.OXYGEN_REG.get(), 1000));
        return generator;
    }

    private static boolean isLit(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getValue(BlockStateProperties.LIT);
    }

    /**
     * A Crusher placed this tick, before its processor has run, already accepts a valid input, as a
     * client's copy of the machine must.
     */
    private static void inputValidBeforeFirstTick(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        helper.assertTrue(crusher.getInventory().isItemValid(CRUSHER_INPUT_SLOT, new ItemStack(Items.END_STONE_BRICKS)), "the new Crusher refuses End Stone Bricks");
        helper.assertFalse(crusher.getInventory().isItemValid(CRUSHER_INPUT_SLOT, new ItemStack(Items.DIAMOND)), "the new Crusher accepts a diamond");
        GameTestLog.pass(helper, "processor_input_valid_before_first_tick", "");
    }

    /**
     * Pump works at positive Nether heights, ignores flowing fluids and waterlogged chests directly
     * beneath it, restores its saved scan cursor on reload, clears {@code LIT} when unpowered, and
     * serializes its default attachment cleanly.
     */
    private static void pumpNetherFlowingReloadLitAndDefault(GameTestHelper helper) {
        // Waterlogged chest directly below Pump must not initialize the Pump.
        helper.setBlock(MACHINE.below(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true));
        VETileEntity chestPump = MachineKit.place(helper, MACHINE, VEBlocks.PUMP.block().get());
        chestPump.getEnergy().setEnergy(chestPump.getEnergy().getMaxEnergyStored());
        chestPump.tick();
        helper.assertTrue(chestPump.getExistingData(VEAttachments.FLUID_PUMP).isEmpty(),
                "Pump initialized on a waterlogged chest beneath it");

        // Default FLUID_PUMP attachment must encode and decode cleanly.
        FluidPumpData defaultPump = chestPump.getData(VEAttachments.FLUID_PUMP);
        FluidPumpData roundTripped = VECodecs.FLUID_PUMP_DATA_CODEC.parse(JsonOps.INSTANCE,
                VECodecs.FLUID_PUMP_DATA_CODEC.encodeStart(JsonOps.INSTANCE, defaultPump).getOrThrow()).getOrThrow();
        helper.assertValueEqual(roundTripped, defaultPump, "default FluidPumpData round-trip");
        chestPump.removeData(VEAttachments.FLUID_PUMP);

        // Flowing water directly below Pump must not initialize the Pump.
        helper.setBlock(MACHINE.below(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 4));
        chestPump.tick();
        helper.assertTrue(chestPump.getExistingData(VEAttachments.FLUID_PUMP).isEmpty(),
                "Pump initialized on flowing water beneath it");

        // Powered Pump over source water lights up, then unpowered Pump clears LIT.
        helper.setBlock(MACHINE.below(), Blocks.WATER);
        chestPump.tick();
        helper.assertTrue(isLit(helper, MACHINE), "powered Pump over water did not light up");
        chestPump.getEnergy().setEnergy(0);
        chestPump.tick();
        helper.assertFalse(isLit(helper, MACHINE), "unpowered Pump stayed lit");

        // Positive Y (simulating Nether Y = 32) pumps lava source and restores saved cursor on reload.
        ServerLevel level = helper.getLevel();
        BlockPos highPos = helper.absolutePos(new BlockPos(2, 32, 2));
        BlockPos lavaSource = highPos.below();
        BlockPos flowingLava = highPos.offset(1, -1, 0);
        BlockPos reloadTarget = highPos.offset(2, -1, 0);
        try {
            level.setBlock(lavaSource, Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(flowingLava, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 4), Block.UPDATE_CLIENTS);
            level.setBlock(reloadTarget, Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(highPos, VEBlocks.PUMP.block().get().defaultBlockState(), Block.UPDATE_ALL);
            VETileEntity highPump = (VETileEntity) level.getBlockEntity(highPos);
            highPump.getEnergy().setEnergy(highPump.getEnergy().getMaxEnergyStored());
            highPump.tick();
            helper.assertTrue(highPump.getExistingData(VEAttachments.FLUID_PUMP).isPresent(), "Pump failed to start at Y = 32");

            // Reload with saved cursor right next to reloadTarget (lX=1, lY=-1, lZ=0 -> next step scans (2, -1, 0)).
            highPump.setData(VEAttachments.FLUID_PUMP, new FluidPumpData(1, -1, 0, Fluids.LAVA));
            CompoundTag saved = highPump.saveWithoutMetadata(level.registryAccess());
            level.setBlock(highPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(highPos, VEBlocks.PUMP.block().get().defaultBlockState(), Block.UPDATE_ALL);
            VETileEntity reloaded = (VETileEntity) level.getBlockEntity(highPos);
            reloaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
            reloaded.getEnergy().setEnergy(reloaded.getEnergy().getMaxEnergyStored());
            reloaded.tick();
            helper.assertTrue(level.getBlockState(reloadTarget).isAir(),
                    "reloaded Pump did not resume from saved cursor to pump (2,-1,0)");
            helper.assertValueEqual(reloaded.getFluidStackFromTank(0).getAmount(), 1000, "lava pumped after reload");
            helper.assertTrue(level.getBlockState(flowingLava).is(Blocks.LAVA), "Pump removed flowing lava");
        } finally {
            for (BlockPos p : List.of(highPos, lavaSource, flowingLava, reloadTarget)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        GameTestLog.pass(helper, "processor_pump_nether_flowing_reload_lit_and_default", "");
    }

    /**
     * Solar Panels generate 0 FE in The End (no skylight) and 20% of clear noon output during an
     * Overworld thunderstorm.
     */
    private static void solarPanelEndAndThunderstorm(GameTestHelper helper) {
        ServerLevel overworld = helper.getLevel();
        ServerLevel end = overworld.getServer().getLevel(Level.END);
        helper.assertTrue(end != null, "End dimension not loaded");

        BlockPos endPos = new BlockPos(0, 120, 0);
        try {
            end.setBlock(endPos, VEBlocks.SOLAR_PANEL.block().get().defaultBlockState(), Block.UPDATE_ALL);
            VETileEntity endPanel = (VETileEntity) end.getBlockEntity(endPos);
            endPanel.tick();
            helper.assertValueEqual(endPanel.getEnergy().getProduction(), 0, "End Solar Panel production");
            helper.assertValueEqual(endPanel.getEnergy().getEnergyStored(), 0, "End Solar Panel stored energy");
        } finally {
            end.setBlock(endPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        BlockPos skyPos = helper.absolutePos(new BlockPos(2, 120, 2));
        Holder<WorldClock> overworldClock = overworld.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
        long prevTime = overworld.clockManager().getTotalTicks(overworldClock);
        boolean prevRaining = overworld.getWeatherData().isRaining();
        boolean prevThundering = overworld.getWeatherData().isThundering();
        float prevRainLevel = overworld.getRainLevel(1.0F);
        float prevThunderLevel = overworld.getThunderLevel(1.0F);
        try {
            overworld.setBlock(skyPos, VEBlocks.SOLAR_PANEL.block().get().defaultBlockState(), Block.UPDATE_ALL);
            VETileEntity panel = (VETileEntity) overworld.getBlockEntity(skyPos);
            overworld.clockManager().setTotalTicks(overworldClock, 6000L);
            overworld.getWeatherData().setRaining(false);
            overworld.getWeatherData().setThundering(false);
            overworld.setRainLevel(0.0F);
            overworld.setThunderLevel(0.0F);
            panel.tick();
            int clearProduction = panel.getEnergy().getProduction();
            helper.assertTrue(clearProduction > 0, "Solar Panel produced 0 FE at clear noon");

            overworld.getWeatherData().setRaining(true);
            overworld.getWeatherData().setThundering(true);
            overworld.setRainLevel(1.0F);
            overworld.setThunderLevel(1.0F);
            panel.tick();
            int thunderProduction = panel.getEnergy().getProduction();
            helper.assertValueEqual(thunderProduction, (int) (clearProduction * 0.2F),
                    "Solar Panel thunderstorm production (20% of " + clearProduction + ")");
        } finally {
            overworld.setBlock(skyPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            overworld.clockManager().setTotalTicks(overworldClock, prevTime);
            overworld.getWeatherData().setRaining(prevRaining);
            overworld.getWeatherData().setThundering(prevThundering);
            overworld.setRainLevel(prevRainLevel);
            overworld.setThunderLevel(prevThunderLevel);
        }
        GameTestLog.pass(helper, "processor_solar_panel_end_and_thunderstorm", "");
    }

    /**
     * Idle full Solar Panel, unchipped Dimensional Laser, and stalled Battery Box do not set
     * {@code needsClientSync()} on subsequent idle ticks.
     */
    private static void idleTilesNoClientSync(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Full Solar Panel under clear noon sky
        BlockPos solarPos = helper.absolutePos(new BlockPos(2, 120, 2));
        Holder<WorldClock> overworldClock = level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
        long prevTime = level.clockManager().getTotalTicks(overworldClock);
        try {
            level.clockManager().setTotalTicks(overworldClock, 6000L);
            level.setBlock(solarPos, VEBlocks.SOLAR_PANEL.block().get().defaultBlockState(), Block.UPDATE_ALL);
            VETileEntity solar = (VETileEntity) level.getBlockEntity(solarPos);
            solar.getEnergy().setEnergy(solar.getEnergy().getMaxEnergyStored());
            solar.tick();
            solar.getRecipeProcessor().tick(solar);
            helper.assertFalse(needsClientSync(solar), "idle full Solar Panel dirtied client sync");
        } finally {
            level.setBlock(solarPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.clockManager().setTotalTicks(overworldClock, prevTime);
        }

        // Complete Dimensional Laser without an RFID chip
        BlockPos laserRel = new BlockPos(2, 4, 2);
        for (int dy = 1; dy <= 3; dy++) {
            helper.setBlock(laserRel.below(dy), VEBlocks.SOLARIUM_MACHINE_CASING_BLOCK.get());
        }
        VETileEntity laser = MachineKit.place(helper, laserRel, VEBlocks.DIMENSIONAL_LASER.block().get());
        laser.setData(VEAttachments.BUILD_TICK, 1000);
        laser.getEnergy().setEnergy(laser.getEnergy().getMaxEnergyStored());
        laser.tick();
        laser.getRecipeProcessor().tick(laser);
        helper.assertFalse(needsClientSync(laser), "idle unchipped Dimensional Laser dirtied client sync");

        // Battery Box holding a full battery with output slot occupied
        VETileEntity box = MachineKit.place(helper, SECOND_MACHINE, VEBlocks.BATTERY_BOX.block().get());
        box.getEnergy().setEnergy(box.getEnergy().getMaxEnergyStored());
        ItemStack fullBattery = new ItemStack(VEItems.MERCURY_BATTERY.get());
        IEnergyStorage fullCap = VEItemCapabilities.getEnergyStorage(fullBattery);
        while (fullCap.receiveEnergy(Integer.MAX_VALUE, false) > 0) {
            // Fill past per-call maxTransfer cap.
        }
        box.getInventory().setStackInSlot(0, fullBattery);
        box.getInventory().setStackInSlot(1, new ItemStack(VEItems.MERCURY_BATTERY.get()));
        box.tick();
        box.getRecipeProcessor().tick(box);
        helper.assertFalse(needsClientSync(box), "idle Battery Box dirtied client sync");
        GameTestLog.pass(helper, "processor_idle_tiles_no_client_sync", "");
    }

    private static boolean needsClientSync(VETileEntity tile) {
        try {
            Method method = VETileEntity.class.getDeclaredMethod("needsClientSync");
            method.setAccessible(true);
            return (boolean) method.invoke(tile);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Combustion Generator with {@code Fixed Process Time = 1} produces energy rather than voiding
     * fuel for 0 FE, and rejects oxidizers with non-positive amount or multiplier.
     */
    private static void combustionFixedTimeOneAndInvalidOxidizer(GameTestHelper helper) {
        VETileEntity generator = fueledGenerator(helper, MACHINE);
        withConfig(Config.COMBUSTION_GENERATOR_BALANCED_MODE, false, () ->
                withConfig(Config.COMBUSTION_GENERATOR_FIXED_TICK_TIME, 1, () -> {
                    generator.tick();
                    helper.assertTrue(generator.getEnergy().getEnergyStored() > 0,
                            "Combustion Generator with Fixed Process Time = 1 generated 0 FE");
                    helper.assertValueEqual(generator.getEnergy().getProduction(), 0,
                            "production not cleared after 1-tick burn");
                }));

        // Invalid oxidizer (<= 0 multiplier or amount) must not start a burn or drain tanks.
        try {
            OxidizerFluidsData.updateFromPacket(new HashMap<>(Map.of(
                    VEFluids.OXYGEN_REG.get(), new OxidizerFluidsData.OxidizerProperties(0.0F, 125))));
            VETileEntity zeroMultGen = fueledGenerator(helper, SECOND_MACHINE);
            zeroMultGen.tick();
            helper.assertValueEqual(zeroMultGen.getFluidStackFromTank(0).getAmount(), 1000, "zero-multiplier oxidizer drained fuel");
            helper.assertValueEqual(zeroMultGen.getFluidStackFromTank(1).getAmount(), 1000, "zero-multiplier oxidizer drained oxidizer");

            OxidizerFluidsData.updateFromPacket(new HashMap<>(Map.of(
                    VEFluids.OXYGEN_REG.get(), new OxidizerFluidsData.OxidizerProperties(2.0F, 0))));
            zeroMultGen.tick();
            helper.assertValueEqual(zeroMultGen.getFluidStackFromTank(0).getAmount(), 1000, "zero-amount oxidizer drained fuel");
        } finally {
            OxidizerFluidsData.loadData(helper.getLevel().getServer().getResourceManager());
        }
        GameTestLog.pass(helper, "processor_combustion_fixed_time_one_and_invalid_oxidizer", "");
    }

    /**
     * Gas Fired Furnace refuses to drain less than 250 mB of fuel or any non-combustible 0-energy
     * fluid.
     */
    private static void gasFurnacePartialAndZeroEnergyFuel(GameTestHelper helper) {
        VETileEntity partial = MachineKit.place(helper, MACHINE, VEBlocks.GAS_FIRED_FURNACE.block().get());
        MachineKit.setTank(partial, 0, new FluidStack(VEFluids.DIESEL_REG.get(), 100));
        partial.getInventory().setStackInSlot(GAS_FURNACE_INPUT_SLOT, new ItemStack(Items.RAW_IRON));

        VETileEntity nonFuel = MachineKit.place(helper, SECOND_MACHINE, VEBlocks.GAS_FIRED_FURNACE.block().get());
        MachineKit.setTank(nonFuel, 0, new FluidStack(Fluids.WATER, 1000));
        nonFuel.getInventory().setStackInSlot(GAS_FURNACE_INPUT_SLOT, new ItemStack(Items.RAW_IRON));

        helper.runAfterDelay(4, () -> {
            helper.assertValueEqual(partial.getFluidStackFromTank(0).getAmount(), 100, "partial 100 mB Diesel was drained");
            helper.assertValueEqual(partial.getData(VEAttachments.FUEL_COUNTER_LENGTH).counter(), 0, "partial fuel granted burn ticks");
            helper.assertValueEqual(nonFuel.getFluidStackFromTank(0).getAmount(), 1000, "Water was drained as fuel");
            helper.assertValueEqual(nonFuel.getData(VEAttachments.FUEL_COUNTER_LENGTH).counter(), 0, "Water granted burn ticks");
            GameTestLog.pass(helper, "processor_gas_furnace_partial_and_zero_energy_fuel", "");
        });
    }

    /**
     * H27 proportional Quartz Multiplier ratios ({@code 0.775}, {@code 0.55}, {@code 0.325},
     * {@code 0.025}) and Mythic Mysterious Multipliers clamp to at least 1 tick across short-cycle
     * machines (Air Compressor, Dimensional Laser) and furnaces, and mid-craft upgrade insertion
     * never resets furnace progress.
     */
    private static void h27ProportionalMultipliers(GameTestHelper helper) {
        ItemStack mythic = new ItemStack(VEItems.MYSTERIOUS_MULTIPLIER.get());
        mythic.set(VEDataComponents.MULTIPLIER_DATA, 0.005F);

        // Air Compressor (20-tick base): 1..4 Quartz -> 16, 11, 7, 1; Mythic -> 1.
        VETileEntity compressor = MachineKit.place(helper, MACHINE, VEBlocks.AIR_COMPRESSOR.block().get());
        int compUpgradeSlot = VEContainers.AIR_COMPRESSOR_FACTORY.upgradeSlotId();
        int[] expected20 = {16, 11, 7, 1};
        for (int count = 1; count <= 4; count++) {
            compressor.getInventory().setStackInSlot(compUpgradeSlot, new ItemStack(VEItems.QUARTZ_MULTIPLIER.get(), count));
            compressor.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(0, 0));
            int len = BasicProcessor.updateCounter(20, compressor);
            helper.assertValueEqual(len, expected20[count - 1], "Air Compressor length with " + count + " Quartz Multipliers");
        }
        compressor.getInventory().setStackInSlot(compUpgradeSlot, mythic.copy());
        compressor.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(0, 0));
        helper.assertValueEqual(BasicProcessor.updateCounter(20, compressor), 1, "Air Compressor length with Mythic multiplier");
        compressor.getEnergy().setEnergy(compressor.getEnergy().getMaxEnergyStored());
        compressor.tick();
        compressor.tick();
        helper.assertTrue(compressor.getFluidStackFromTank(0).getAmount() > 0,
                "Air Compressor with Mythic multiplier failed to produce Compressed Air");

        // Electric Furnace (200-tick base): 1..4 Quartz -> 155, 110, 65, 5; Mythic -> 1; mid-craft clamp >= 1.
        VETileEntity furnace = poweredElectricFurnace(helper, Items.RAW_IRON);
        int furnUpgradeSlot = VEContainers.ELECTRIC_FURNACE_FACTORY.upgradeSlotId();
        int[] expected200 = {155, 110, 65, 5};
        for (int count = 1; count <= 4; count++) {
            furnace.getInventory().setStackInSlot(furnUpgradeSlot, new ItemStack(VEItems.QUARTZ_MULTIPLIER.get(), count));
            furnace.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(0, 0));
            int len = BasicProcessor.updateCounter(200, furnace);
            helper.assertValueEqual(len, expected200[count - 1], "Electric Furnace length with " + count + " Quartz Multipliers");
        }
        // Mid-craft insertion of 4 Quartz Multipliers at 5 ticks left must clamp to 1, not reset to 5.
        furnace.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(5, 200));
        furnace.getInventory().setStackInSlot(furnUpgradeSlot, new ItemStack(VEItems.QUARTZ_MULTIPLIER.get(), 4));
        BasicProcessor.updateCounter(200, furnace);
        helper.assertValueEqual(furnace.getData(VEAttachments.COUNTER_LENGTH).counter(), 1,
                "Electric Furnace mid-craft upgrade counter reset instead of clamping to 1");

        // Dimensional Laser (20-tick base) with 3 Quartz Multipliers must extract without livelock.
        ServerLevel level = helper.getLevel();
        BlockPos laserRel = new BlockPos(0, 4, 0);
        for (int dy = 1; dy <= 3; dy++) {
            helper.setBlock(laserRel.below(dy), VEBlocks.SOLARIUM_MACHINE_CASING_BLOCK.get());
        }
        VETileEntity laser = MachineKit.place(helper, laserRel, VEBlocks.DIMENSIONAL_LASER.block().get());
        laser.setData(VEAttachments.BUILD_TICK, 1000);
        laser.getEnergy().setEnergy(laser.getEnergy().getMaxEnergyStored());
        laser.getInventory().setStackInSlot(VEContainers.DIMENSIONAL_LASER_FACTORY.upgradeSlotId(),
                new ItemStack(VEItems.QUARTZ_MULTIPLIER.get(), 3));
        ChunkPos laserChunk = ChunkPos.containing(helper.absolutePos(laserRel));
        ChunkFluids.loadInstance(level);
        if (ChunkFluids.getInstance().getChunkFluid(laserChunk) == null) {
            ChunkFluids.getInstance().add(new ChunkFluid(laserChunk,
                    new ArrayList<>(List.of(new Pair<>(VEFluids.CRUDE_OIL_REG.get(), 250)))));
        }
        ItemStack rfid = new ItemStack(VEItems.RFID_CHIP.get());
        rfid.set(VEDataComponents.CHUNK_FLUID_DATA, new ChunkFluidData(laserChunk.x(), laserChunk.z(),
                List.of(new FluidStack(VEFluids.CRUDE_OIL_REG.get(), 250))));
        laser.getInventory().setStackInSlot(2, rfid);
        for (int t = 0; t < 10; t++) {
            laser.tick();
        }
        helper.assertTrue(laser.getFluidStackFromTank(0).getAmount() > 0,
                "Dimensional Laser with 3 Quartz Multipliers livelocked instead of extracting");
        GameTestLog.pass(helper, "processor_h27_proportional_multipliers", "");
    }

    /**
     * {@code BasicProcessor.tick()} refuses to complete on the final tick ({@code counter == 1})
     * when unpowered or when a multiblock is broken, and clears {@code LIT} when output-stalled.
     */
    private static void basicFinalTickGuardsAndStalledLit(GameTestHelper helper) {
        // Unpowered Crusher at counter == 1 must not complete and must go unlit.
        VETileEntity unpowered = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        unpowered.getEnergy().setEnergy(unpowered.getEnergy().getMaxEnergyStored());
        unpowered.getInventory().setStackInSlot(CRUSHER_INPUT_SLOT, new ItemStack(Items.END_STONE_BRICKS));
        unpowered.tick();
        unpowered.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(1, 200));
        unpowered.getEnergy().setEnergy(0);
        unpowered.tick();
        helper.assertTrue(unpowered.getInventory().getStackInSlot(CRUSHER_OUTPUT_SLOT).isEmpty(),
                "unpowered Crusher completed recipe on counter == 1");
        helper.assertFalse(isLit(helper, MACHINE), "unpowered Crusher stayed lit on counter == 1");

        // Output-stalled Crusher at counter == 1 must clear LIT.
        VETileEntity stalled = MachineKit.place(helper, SECOND_MACHINE, VEBlocks.CRUSHER.block().get());
        stalled.getEnergy().setEnergy(stalled.getEnergy().getMaxEnergyStored());
        stalled.getInventory().setStackInSlot(CRUSHER_INPUT_SLOT, new ItemStack(Items.END_STONE_BRICKS));
        stalled.getInventory().setStackInSlot(CRUSHER_OUTPUT_SLOT, new ItemStack(Items.DIAMOND, 64));
        stalled.tick();
        stalled.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(1, 200));
        stalled.tick();
        helper.assertFalse(isLit(helper, SECOND_MACHINE), "output-stalled Crusher stayed lit");

        // Incomplete multiblock (Distillation Unit without casing) at counter == 1 must not complete.
        BlockPos unitPos = new BlockPos(4, 1, 0);
        VETileEntity unit = MachineKit.place(helper, unitPos, VEBlocks.DISTILLATION_UNIT.block().get());
        unit.getEnergy().setEnergy(unit.getEnergy().getMaxEnergyStored());
        MachineKit.setTank(unit, 0, new FluidStack(VEFluids.CRUDE_OIL_REG.get(), 4000));
        unit.tick();
        unit.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(1, 200));
        unit.tick();
        helper.assertValueEqual(unit.getFluidStackFromTank(0).getAmount(), 4000,
                "broken-multiblock Distillation Unit completed recipe on counter == 1");
        helper.assertFalse(isLit(helper, unitPos), "broken-multiblock Distillation Unit stayed lit");
        GameTestLog.pass(helper, "processor_basic_final_tick_guards_and_stalled_lit", "");
    }

    /**
     * Battery Box simulates item energy reception before extracting from its own buffer, never
     * voiding FE when an item only accepts part of the transfer rate.
     */
    private static void batteryBoxFeSimulation(GameTestHelper helper) {
        VETileEntity box = MachineKit.place(helper, MACHINE, VEBlocks.BATTERY_BOX.block().get());
        int startBoxEnergy = 10_000;
        box.getEnergy().setEnergy(startBoxEnergy);
        ItemStack battery = new ItemStack(VEItems.MERCURY_BATTERY.get());
        IEnergyStorage itemEnergy = VEItemCapabilities.getEnergyStorage(battery);
        int maxBattery = itemEnergy.getMaxEnergyStored();
        // Leave only 100 FE of room in the battery (less than transfer rate).
        int target = maxBattery - 100;
        while (itemEnergy.getEnergyStored() < target) {
            int added = itemEnergy.receiveEnergy(target - itemEnergy.getEnergyStored(), false);
            if (added <= 0) {
                break;
            }
        }
        box.getInventory().setStackInSlot(0, battery);

        box.tick();
        ItemStack moved = box.getInventory().getStackInSlot(1);
        helper.assertFalse(moved.isEmpty(), "fully charged battery did not move to output slot 1");
        helper.assertValueEqual(VEItemCapabilities.getEnergyStorage(moved).getEnergyStored(), maxBattery, "battery energy");
        helper.assertValueEqual(box.getEnergy().getEnergyStored(), startBoxEnergy - 100,
                "Battery Box extracted more FE than the battery accepted");
        GameTestLog.pass(helper, "processor_battery_box_fe_simulation", "");
    }

    /**
     * Removing a Dimensional Laser's RFID chip mid-cycle resets its counter to (0, 0), and
     * reinserting the chip resumes extraction cleanly within one cycle.
     */
    private static void dimensionalLaserRfidRemoval(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos laserRel = new BlockPos(2, 4, 2);
        for (int dy = 1; dy <= 3; dy++) {
            helper.setBlock(laserRel.below(dy), VEBlocks.SOLARIUM_MACHINE_CASING_BLOCK.get());
        }
        VETileEntity laser = MachineKit.place(helper, laserRel, VEBlocks.DIMENSIONAL_LASER.block().get());
        laser.setData(VEAttachments.BUILD_TICK, 1000);
        laser.getEnergy().setEnergy(laser.getEnergy().getMaxEnergyStored());

        ChunkPos chunkPos = ChunkPos.containing(helper.absolutePos(laserRel));
        ChunkFluids.loadInstance(level);
        if (ChunkFluids.getInstance().getChunkFluid(chunkPos) == null) {
            ChunkFluids.getInstance().add(new ChunkFluid(chunkPos,
                    new ArrayList<>(List.of(new Pair<>(VEFluids.CRUDE_OIL_REG.get(), 250)))));
        }
        ItemStack rfid = new ItemStack(VEItems.RFID_CHIP.get());
        rfid.set(VEDataComponents.CHUNK_FLUID_DATA, new ChunkFluidData(chunkPos.x(), chunkPos.z(),
                List.of(new FluidStack(VEFluids.CRUDE_OIL_REG.get(), 250))));
        laser.getInventory().setStackInSlot(2, rfid);
        laser.tick();
        laser.tick();
        helper.assertTrue(laser.getData(VEAttachments.COUNTER_LENGTH).counter() > 0, "Dimensional Laser did not start cycle");

        // Remove chip mid-cycle -> resets cleanly to (0, 0).
        laser.getInventory().setStackInSlot(2, ItemStack.EMPTY);
        laser.tick();
        helper.assertValueEqual(laser.getData(VEAttachments.COUNTER_LENGTH), new CounterLength(0, 0),
                "Dimensional Laser counter after RFID removal");

        // Reinsert chip -> resumes and extracts within 1 cycle.
        laser.getInventory().setStackInSlot(2, rfid);
        int cycleTicks = Config.DIMENSIONAL_LASER_PROCESS_TIME.get() + 5;
        for (int t = 0; t < cycleTicks; t++) {
            laser.tick();
        }
        helper.assertTrue(laser.getFluidStackFromTank(0).getAmount() > 0,
                "Dimensional Laser did not resume extraction after RFID reinsertion");
        GameTestLog.pass(helper, "processor_dimensional_laser_rfid_removal", "");
    }

    /**
     * Covers audit follow-up processor and recipe fixes: GeneratorProcessor final-tick FE and
     * allowOverflow pause, GasFiredFurnaceProcessor 1-tick unfueled guard and stalled LIT stability,
     * BasicProcessor reload progress preservation, PumpTileProcessor fluid mismatch and exhausted
     * reload cursor, AirCompressor/DimensionalLaser bucket dirtying, Sawmill zero-fluid config, and
     * dirty potentialRecipes recomputation on same-tick insertions.
     */
    private static void auditFollowUpFixes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // 1. GeneratorProcessor produces FE on the final tick and pauses on counter == 1 when full.
        VETileEntity stirling = MachineKit.place(helper, MACHINE, VEBlocks.STIRLING_GENERATOR.block().get());
        stirling.getEnergy().setEnergy(0);
        stirling.getEnergy().setProduction(40);
        stirling.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(1, 1));
        stirling.setLit(true);
        stirling.tick();
        helper.assertValueEqual(stirling.getEnergy().getEnergyStored(), 40,
                "Stirling Generator dropped final-tick FE");

        int fullCap = stirling.getEnergy().getMaxEnergyStored();
        stirling.getEnergy().setEnergy(fullCap);
        stirling.getEnergy().setProduction(40);
        stirling.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(1, 1));
        stirling.setLit(true);
        stirling.tick();
        helper.assertValueEqual(stirling.getData(VEAttachments.COUNTER_LENGTH).counter(), 1,
                "Stirling Generator discarded final tick instead of pausing when buffer was full");

        // 2. GasFiredFurnaceProcessor refuses free 1-tick smelting without fuel and stays lit while burning and output-stalled.
        VETileEntity gasFurnace = MachineKit.place(helper, MACHINE, VEBlocks.GAS_FIRED_FURNACE.block().get());
        gasFurnace.getInventory().setStackInSlot(4, new ItemStack(VEItems.QUARTZ_MULTIPLIER.get(), 4));
        gasFurnace.getInventory().setStackInSlot(2, new ItemStack(Items.COBBLESTONE, 2));
        gasFurnace.setData(VEAttachments.FUEL_COUNTER_LENGTH, new CounterLength(0, 0));
        gasFurnace.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(1, 1));
        gasFurnace.tick();
        gasFurnace.tick();
        helper.assertTrue(gasFurnace.getInventory().getStackInSlot(3).isEmpty(),
                "Gas Fired Furnace smelted a 1-tick recipe with no fuel");

        gasFurnace.setData(VEAttachments.FUEL_COUNTER_LENGTH, new CounterLength(20, 20));
        gasFurnace.getInventory().setStackInSlot(3, new ItemStack(Items.DIAMOND, 64));
        gasFurnace.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(1, 1));
        gasFurnace.tick();
        helper.assertTrue(isLit(helper, MACHINE),
                "Gas Fired Furnace cleared LIT while fuel was still burning and output was full");

        // 3. BasicProcessor preserves saved mid-craft progress across reload.
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        crusher.getEnergy().setEnergy(crusher.getEnergy().getMaxEnergyStored());
        crusher.getInventory().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 4));
        for (int t = 0; t < 20; t++) {
            crusher.tick();
        }
        int savedCounter = crusher.getData(VEAttachments.COUNTER_LENGTH).counter();
        helper.assertTrue(savedCounter > 0 && savedCounter < 200, "Crusher did not make progress: " + savedCounter);
        CompoundTag savedTag = crusher.saveWithoutMetadata(level.registryAccess());
        helper.setBlock(MACHINE, Blocks.AIR);
        VETileEntity reloadedCrusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        reloadedCrusher.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), savedTag));
        reloadedCrusher.tick();
        int afterReload = reloadedCrusher.getData(VEAttachments.COUNTER_LENGTH).counter();
        helper.assertTrue(afterReload <= savedCounter,
                "BasicProcessor reset saved progress on reload: before=" + savedCounter + " after=" + afterReload);

        // 4. PumpTileProcessor does not void world sources when tank holds mismatched fluid, and persists exhausted cursor.
        helper.setBlock(MACHINE.below(), Blocks.WATER);
        helper.setBlock(MACHINE.below().east(), Blocks.WATER);
        VETileEntity pump = MachineKit.place(helper, MACHINE, VEBlocks.PUMP.block().get());
        pump.getEnergy().setEnergy(pump.getEnergy().getMaxEnergyStored());
        pump.getRelationalTank(0).getTank().setFluid(new FluidStack(VEFluids.CRUDE_OIL_REG.get(), 1000));
        pump.tick();
        pump.tick();
        helper.assertTrue(helper.getBlockState(MACHINE.below()).is(Blocks.WATER)
                && helper.getBlockState(MACHINE.below().east()).is(Blocks.WATER),
                "Pump voided water source blocks despite mismatched Crude Oil in its tank");

        int minY = level.getMinY();
        int exhaustedOffset = minY - helper.absolutePos(MACHINE).getY();
        pump.getRelationalTank(0).getTank().setFluid(FluidStack.EMPTY);
        pump.setData(VEAttachments.FLUID_PUMP, new FluidPumpData(22, exhaustedOffset, 22, Fluids.WATER));
        CompoundTag pumpTag = pump.saveWithoutMetadata(level.registryAccess());
        helper.setBlock(MACHINE, Blocks.AIR);
        VETileEntity exhaustedPump = MachineKit.place(helper, MACHINE, VEBlocks.PUMP.block().get());
        exhaustedPump.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), pumpTag));
        exhaustedPump.tick();
        helper.assertTrue(exhaustedPump.getData(VEAttachments.FLUID_PUMP).y() < exhaustedOffset,
                "Pump did not persist exhausted lY below minY");
        CompoundTag exhaustedTag = exhaustedPump.saveWithoutMetadata(level.registryAccess());
        helper.setBlock(MACHINE, Blocks.AIR);
        VETileEntity reloadedExhausted = MachineKit.place(helper, MACHINE, VEBlocks.PUMP.block().get());
        reloadedExhausted.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), exhaustedTag));
        reloadedExhausted.tick();
        helper.assertFalse(isLit(helper, MACHINE), "Reloaded exhausted Pump lit up");

        // 5. SawmillRecipe with SAWMILL_FLUID_AMOUNT = 0 encodes over network and crafts over unrelated tank fluid.
        int prevSawmillAmount = Config.SAWMILL_FLUID_AMOUNT.get();
        try {
            Config.SAWMILL_FLUID_AMOUNT.set(0);
            SawmillRecipe logRecipe = VERecipe.getCachedRecipes(SawmillRecipe.RECIPE_TYPE).stream()
                    .filter(r -> r instanceof SawmillRecipe sr && sr.isLogRecipe())
                    .map(r -> (SawmillRecipe) r)
                    .findFirst()
                    .orElseThrow();
            helper.assertTrue(logRecipe.getOutputFluids().isEmpty(),
                    "SAWMILL_FLUID_AMOUNT = 0 still returned non-empty output fluids");
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            @SuppressWarnings("unchecked")
            net.minecraft.network.codec.StreamCodec<RegistryFriendlyByteBuf, SawmillRecipe> codec =
                    (net.minecraft.network.codec.StreamCodec<RegistryFriendlyByteBuf, SawmillRecipe>) logRecipe.getSerializer().streamCodec();
            codec.encode(buf, logRecipe);
            codec.decode(buf);

            VETileEntity sawmill = MachineKit.place(helper, MACHINE, VEBlocks.SAWMILL.block().get());
            sawmill.getEnergy().setEnergy(sawmill.getEnergy().getMaxEnergyStored());
            sawmill.getRelationalTank(0).getTank().setFluid(new FluidStack(Fluids.WATER, 100));
            sawmill.getInventory().setStackInSlot(0, new ItemStack(Items.BIRCH_LOG, 1));
            for (int t = 0; t < logRecipe.getProcessTime() + 5; t++) {
                sawmill.tick();
            }
            helper.assertFalse(sawmill.getInventory().getStackInSlot(1).isEmpty(),
                    "Sawmill deadlocked with SAWMILL_FLUID_AMOUNT = 0 and Water in output tank");
        } finally {
            Config.SAWMILL_FLUID_AMOUNT.set(prevSawmillAmount);
        }

        // 6. Dirty potentialRecipes cache recomputes immediately on same-tick replacement and multi-input check.
        VETileEntity freshCrusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        freshCrusher.getInventory().setStackInSlot(0, new ItemStack(Items.RAW_GOLD, 1));
        freshCrusher.tick();
        freshCrusher.getInventory().setStackInSlot(0, ItemStack.EMPTY);
        helper.assertTrue(freshCrusher.getInventory().isItemValid(0, new ItemStack(Items.RAW_IRON)),
                "Crusher rejected a different valid item on the same tick after emptying slot 0");

        VETileEntity mixer = MachineKit.place(helper, MACHINE, VEBlocks.FLUID_MIXER.block().get());
        mixer.tick();
        mixer.getRelationalTank(0).getTank().setFluid(new FluidStack(VEFluids.HYDROGEN_REG.get(), 1000));
        ((BasicProcessor) mixer.getRecipeProcessor()).markRecipeDirty();
        helper.assertFalse(
                MultiFluidSlotWrapper.acceptsFluid(
                        mixer, mixer.getRelationalTank(1), new FluidStack(Fluids.WATER, 1000)),
                "Fluid Mixer accepted incompatible fluid into tank 1 on the same tick after filling tank 0");

        // 7. Air Compressor fills a waiting empty bucket once tank 0 reaches 1,000 mB.
        VETileEntity airComp = MachineKit.place(helper, MACHINE, VEBlocks.AIR_COMPRESSOR.block().get());
        airComp.getEnergy().setEnergy(airComp.getEnergy().getMaxEnergyStored());
        airComp.getRelationalTank(0).getTank().setFluid(new FluidStack(VEFluids.COMPRESSED_AIR_REG.get(), 950));
        airComp.getInventory().setStackInSlot(0, new ItemStack(Items.BUCKET));
        airComp.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(1, 20));
        airComp.tick();
        airComp.tick();
        helper.assertTrue(airComp.getInventory().getStackInSlot(1).is(VEFluids.COMPRESSED_AIR_BUCKET_REG.get()),
                "Air Compressor did not fill waiting empty bucket after reaching 1,000 mB");

        GameTestLog.pass(helper, "processor_audit_follow_up_fixes", "");
    }
}
