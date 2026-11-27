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
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.items.tools.multitool.VEMultitoolItems;
import com.veteam.voluminousenergy.util.VEAttachments;
import com.veteam.voluminousenergy.util.VECodecs;
import com.veteam.voluminousenergy.util.VEItemCapabilities;
import com.veteam.voluminousenergy.util.records.BlastFurnaceData;
import com.veteam.voluminousenergy.util.records.CounterLength;
import com.veteam.voluminousenergy.util.records.FluidPumpData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.List;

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
        tests.add(GameTestDefinition.of("processor_air_compressor_uses_cave_air", 20, ProcessorTests::airCompressorUsesCaveAir));
        tests.add(GameTestDefinition.of("processor_blast_furnace_temperature_round_trip", 20, ProcessorTests::blastFurnaceTemperatureRoundTrip));
        tests.add(GameTestDefinition.of("processor_hydroponic_guaranteed_secondary_output", 20, ProcessorTests::hydroponicGuaranteedSecondaryOutput));
        tests.add(GameTestDefinition.of("processor_crusher_ignores_unused_output_slot", 20, ProcessorTests::crusherIgnoresUnusedOutputSlot));
        tests.add(GameTestDefinition.of("processor_sawmill_follows_log_config", 20, ProcessorTests::sawmillFollowsLogConfig));
        tests.add(GameTestDefinition.of("processor_sawmill_explicit_log_recipe_wins", 20, ProcessorTests::sawmillExplicitLogRecipeWins));
        tests.add(GameTestDefinition.of("processor_sawmill_log_plank_pairs", 20, ProcessorTests::sawmillLogPlankPairs));
        tests.add(GameTestDefinition.of("processor_sawmill_saws_stripped_logs", 20, ProcessorTests::sawmillSawsStrippedLogs));
        tests.add(GameTestDefinition.of("processor_recipe_metadata", 20, ProcessorTests::recipeMetadata));
        tests.add(GameTestDefinition.of("processor_item_recipe_beats_tag_recipe", 20, ProcessorTests::itemRecipeBeatsTagRecipe));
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
     * A Combustion Generator loaded from a save in the middle of a burn accepts fuel and oxidizer
     * buckets before its processor runs again.
     */
    private static void combustionTakesBucketsAfterReload(GameTestHelper helper) {
        VETileEntity burning = fueledGenerator(helper, MACHINE);

        helper.runAfterDelay(2, () -> {
            CompoundTag saved = burning.saveWithoutMetadata(helper.getLevel().registryAccess());
            VETileEntity reloaded = MachineKit.place(helper, SECOND_MACHINE, VEBlocks.COMBUSTION_GENERATOR.block().get());
            reloaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));

            helper.assertTrue(reloaded.getData(VEAttachments.COUNTER_LENGTH).counter() > 0, "the reloaded generator is not mid-burn");
            helper.assertTrue(reloaded.getInventory().isItemValid(GENERATOR_FUEL_BUCKET_SLOT, new ItemStack(VEFluids.DIESEL_BUCKET_REG.get())),
                    "the reloaded generator refuses a Diesel Bucket");
            helper.assertTrue(reloaded.getInventory().isItemValid(GENERATOR_OXIDIZER_BUCKET_SLOT, new ItemStack(VEFluids.OXYGEN_BUCKET_REG.get())),
                    "the reloaded generator refuses an Oxygen Bucket");
            GameTestLog.pass(helper, "processor_combustion_takes_buckets_after_reload", "");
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
     * A Stirling Generator loaded from a save in the middle of a burn accepts Coal before its
     * processor runs again.
     */
    private static void stirlingTakesFuelAfterReload(GameTestHelper helper) {
        VETileEntity burning = MachineKit.place(helper, MACHINE, VEBlocks.STIRLING_GENERATOR.block().get());
        burning.getInventory().setStackInSlot(0, new ItemStack(Items.COAL));

        helper.runAfterDelay(2, () -> {
            CompoundTag saved = burning.saveWithoutMetadata(helper.getLevel().registryAccess());
            VETileEntity reloaded = MachineKit.place(helper, SECOND_MACHINE, VEBlocks.STIRLING_GENERATOR.block().get());
            reloaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));

            helper.assertTrue(reloaded.getData(VEAttachments.COUNTER_LENGTH).counter() > 0, "the reloaded generator is not mid-burn");
            helper.assertTrue(reloaded.getInventory().isItemValid(0, new ItemStack(Items.COAL)), "the reloaded generator refuses Coal");
            GameTestLog.pass(helper, "processor_stirling_takes_fuel_after_reload", "");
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
     * An Electric Furnace takes 200 ticks for Raw Iron, twice its 100-tick blasting recipe, the same as
     * a vanilla furnace.
     */
    private static void furnaceBlastsOresAtVanillaSpeed(GameTestHelper helper) {
        VETileEntity furnace = poweredElectricFurnace(helper, Items.RAW_IRON);

        helper.runAfterDelay(2, () -> {
            int length = furnace.getData(VEAttachments.COUNTER_LENGTH).length();
            helper.assertTrue(length >= 200 && length <= 202, "the cycle for Raw Iron is " + length + " ticks, not about 200");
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

        helper.runAfterDelay(5, () -> {
            helper.assertTrue(compressor.getFluidStackFromTank(0).getAmount() > 0, "the Air Compressor made no Compressed Air from cave air");
            int spent = full - compressor.getEnergy().getEnergyStored();
            helper.assertTrue(spent >= 3 * perTick, "the Air Compressor spent " + spent + " FE in 5 ticks at " + perTick + " FE/t");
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
     * An Oak Log, which the gametest data gives its own Sawmill recipe, runs that recipe instead of
     * leaving the Sawmill with two candidates.
     */
    private static void sawmillExplicitLogRecipeWins(GameTestHelper helper) {
        VETileEntity sawmill = MachineKit.place(helper, MACHINE, VEBlocks.SAWMILL.block().get());
        sawmill.getInventory().setStackInSlot(0, new ItemStack(Items.OAK_LOG));

        List<VERecipe> candidates = VERecipe.getPotentialRecipes(sawmill);
        helper.assertValueEqual(candidates.size(), 1, "Sawmill recipes matching an Oak Log");
        helper.assertFalse(((SawmillRecipe) candidates.getFirst()).isLogRecipe(), "generic sawing won over the Oak Log's own recipe");
        GameTestLog.pass(helper, "processor_sawmill_explicit_log_recipe_wins", "");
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
     * A Stripped Birch Log saws into Birch Planks, the same as a Birch Log.
     */
    private static void sawmillSawsStrippedLogs(GameTestHelper helper) {
        VETileEntity sawmill = MachineKit.place(helper, MACHINE, VEBlocks.SAWMILL.block().get());
        sawmill.getInventory().setStackInSlot(0, new ItemStack(Items.STRIPPED_BIRCH_LOG));

        List<VERecipe> candidates = VERecipe.getPotentialRecipes(sawmill);
        helper.assertValueEqual(candidates.size(), 1, "Sawmill recipes matching a Stripped Birch Log");
        BasicParser parser = candidates.getFirst().getParser();
        helper.assertTrue(parser.isCompleteRecipe(sawmill), "a Stripped Birch Log does not complete generic sawing");
        helper.assertTrue(parser.canCompleteRecipe(sawmill), "the Sawmill cannot take the planks of a Stripped Birch Log");
        parser.completeRecipe(sawmill);
        helper.assertTrue(sawmill.getInventory().getStackInSlot(0).isEmpty(), "the Stripped Birch Log was not used up");
        helper.assertTrue(sawmill.getInventory().getStackInSlot(1).is(Items.BIRCH_PLANKS), "a Stripped Birch Log sawed into " + sawmill.getInventory().getStackInSlot(1));
        GameTestLog.pass(helper, "processor_sawmill_saws_stripped_logs", "");
    }

    /**
     * Stirling recipes encode their energy per tick, experience recipes keep their bounds when set
     * again, and Implosion Compressor recipes show the Implosion Compressor as their toast icon.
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
            helper.assertValueEqual(crushing.getMinExp(), 3, "minimum experience after setting it");
            helper.assertValueEqual(crushing.getMaxExp(), 7, "maximum experience after setting it");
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
}
