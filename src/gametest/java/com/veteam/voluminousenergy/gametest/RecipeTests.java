package com.veteam.voluminousenergy.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.blocks.tiles.inventory.VEItemStackHandler;
import com.veteam.voluminousenergy.fluids.CrudeOil;
import com.veteam.voluminousenergy.fluids.NaturalGas;
import com.veteam.voluminousenergy.fluids.VEFluids;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.items.data.CombustibleFluidsData;
import com.veteam.voluminousenergy.items.data.OxidizerFluidsData;
import com.veteam.voluminousenergy.items.tools.multitool.VEMultitoolItems;
import com.veteam.voluminousenergy.recipe.AqueoulizerRecipe;
import com.veteam.voluminousenergy.recipe.CrusherRecipe;
import com.veteam.voluminousenergy.recipe.DimensionalLaserRecipe;
import com.veteam.voluminousenergy.recipe.DistillationRecipe;
import com.veteam.voluminousenergy.recipe.HydroponicIncubatorRecipe;
import com.veteam.voluminousenergy.recipe.IndustrialBlastingRecipe;
import com.veteam.voluminousenergy.recipe.SawmillRecipe;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.recipe.VERecipes;
import com.veteam.voluminousenergy.recipe.parser.BasicParser;
import com.veteam.voluminousenergy.recipe.processor.BasicProcessor;
import com.veteam.voluminousenergy.recipe.processor.CombustionGeneratorProcessor;
import com.veteam.voluminousenergy.recipe.processor.GeneratorProcessor;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.tools.sidemanager.VESlotManager;
import com.veteam.voluminousenergy.util.SlotType;
import com.veteam.voluminousenergy.util.TankType;
import com.veteam.voluminousenergy.util.VEItemCapabilities;
import com.veteam.voluminousenergy.util.VERelationalTank;
import com.veteam.voluminousenergy.util.recipe.FluidIngredient;
import com.veteam.voluminousenergy.util.recipe.VERecipeCodecs;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Runs one real recipe through every kind of recipe processor (test plan T2.17 and T2.18), and checks
 * recipe encoding, Blast Furnace heat-source rules, Primitive Blast Furnace charring, torch yields, and
 * Stone Gear crafting (specs machines/dimensional-laser, machines/blast-furnace,
 * machines/primitive-blast-furnace, items/solid-fuels, and core/lifecycle-and-data).
 */
public class RecipeTests {
    private static final BlockPos MACHINE = new BlockPos(4, 1, 1);
    private static final Identifier PLAINS_LASING = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "dimensional_lasing/crude_oil_plains");
    private static final ResourceKey<Recipe<?>> STEEL_BLASTING = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "industrial_blasting/steel"));
    private static final BlockPos CANE_FURNACE = new BlockPos(1, 1, 2);
    private static final BlockPos CACTUS_FURNACE = new BlockPos(3, 1, 2);
    private static final ResourceKey<Recipe<?>> LOG_CHARRING = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "primitive_blast_furnacing/logs_to_charcoal"));
    private static final BlockPos FUEL_FURNACE = new BlockPos(2, 1, 2);
    private static final String TORCH_RECIPE_PATH = "vanilla_crafting/torch/";
    private static final int TICKS_PER_TORCH = 400;
    private static final int CHARRING_TICKS = 200;
    private static final BlockPos ELECTROLYZER = new BlockPos(1, 1, 2);
    private static final BlockPos SEPARATOR = new BlockPos(3, 1, 2);
    private static final List<ResourceKey<Recipe<?>>> NATURAL_GAS_LASING = List.of(
            ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "dimensional_lasing/natural_gas")),
            ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "dimensional_lasing/natural_gas_hot_eroded_humid")));
    private static final List<ResourceKey<Recipe<?>>> REMOVED_LIGHT_FUEL_LASING = List.of(
            ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "dimensional_lasing/light_fuel")),
            ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "dimensional_lasing/light_fuel_hot_eroded_humid")));
    private static final ResourceKey<Recipe<?>> CRUDE_OIL_DISTILLING = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "distilling/crude_oil"));
    private static final String COMBUSTION_FUEL_DATA = "fluid_data/combustion";
    private static final Identifier DIESEL_FUEL = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, COMBUSTION_FUEL_DATA + "/diesel.json");

    private RecipeTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        recipe(tests, "crusher", VEBlocks.CRUSHER.block(), VERecipes.VERecipeTypes.CRUSHING, null);
        recipe(tests, "electrolyzer", VEBlocks.ELECTROLYZER.block(), VERecipes.VERecipeTypes.ELECTROLYZING, null);
        recipe(tests, "centrifugal_agitator", VEBlocks.CENTRIFUGAL_AGITATOR.block(), VERecipes.VERecipeTypes.CENTRIFUGAL_AGITATING, null);
        recipe(tests, "compressor", VEBlocks.COMPRESSOR.block(), VERecipes.VERecipeTypes.COMPRESSING, null);
        recipe(tests, "aqueoulizer", VEBlocks.AQUEOULIZER.block(), VERecipes.VERecipeTypes.AQUEOULIZING, null);
        recipe(tests, "distillation_unit", VEBlocks.DISTILLATION_UNIT.block(), VERecipes.VERecipeTypes.DISTILLING, VEBlocks.ALUMINUM_MACHINE_CASING_BLOCK);
        recipe(tests, "centrifugal_separator", VEBlocks.CENTRIFUGAL_SEPARATOR.block(), VERecipes.VERecipeTypes.CENTRIFUGAL_SEPARATION, null);
        recipe(tests, "implosion_compressor", VEBlocks.IMPLOSION_COMPRESSOR.block(), VERecipes.VERecipeTypes.IMPLOSION_COMPRESSING, null);
        recipe(tests, "blast_furnace", VEBlocks.BLAST_FURNACE.block(), VERecipes.VERecipeTypes.INDUSTRIAL_BLASTING, VEBlocks.TITANIUM_MACHINE_CASING_BLOCK);
        recipe(tests, "primitive_blast_furnace", VEBlocks.PRIMITIVE_BLAST_FURNACE.block(), VERecipes.VERecipeTypes.PRIMITIVE_BLAST_FURNACING, null);
        recipe(tests, "sawmill", VEBlocks.SAWMILL.block(), VERecipes.VERecipeTypes.SAWMILLING, null);
        recipe(tests, "fluid_electrolyzer", VEBlocks.FLUID_ELECTROLYZER.block(), VERecipes.VERecipeTypes.FLUID_ELECTROLYZING, null);
        recipe(tests, "fluid_mixer", VEBlocks.FLUID_MIXER.block(), VERecipes.VERecipeTypes.FLUID_MIXING, null);
        recipe(tests, "hydroponic_incubator", VEBlocks.HYDROPONIC_INCUBATOR.block(), VERecipes.VERecipeTypes.HYDROPONIC_INCUBATING, null);
        recipe(tests, "stirling_generator", VEBlocks.STIRLING_GENERATOR.block(), VERecipes.VERecipeTypes.STIRLING, null);
        recipe(tests, "primitive_stirling_generator", VEBlocks.PRIMITIVE_STIRLING_GENERATOR.block(), VERecipes.VERecipeTypes.STIRLING, null);
        recipe(tests, "combustion_generator", VEBlocks.COMBUSTION_GENERATOR.block(), VERecipes.VERecipeTypes.FUEL_COMBUSTION, null);
        tests.add(GameTestDefinition.of("recipe_electric_furnace", 400, RecipeTests::electricFurnace));
        tests.add(GameTestDefinition.of("recipe_gas_fired_furnace", 400, RecipeTests::gasFiredFurnace));
        tests.add(GameTestDefinition.large("recipe_air_compressor", 200, RecipeTests::airCompressor));
        tests.add(GameTestDefinition.large("recipe_pump", 1200, RecipeTests::pump));
        tests.add(GameTestDefinition.of("recipe_tooling_station", 100, RecipeTests::toolingStation));
        tests.add(GameTestDefinition.of("recipe_hydroponic_fluid_result", 20, RecipeTests::hydroponicFluidResult));
        tests.add(GameTestDefinition.of("recipe_lasing_codec_round_trip", 20, RecipeTests::lasingCodecRoundTrip));
        tests.add(GameTestDefinition.of("recipe_blasting_heat_fluids_per_recipe", 20, RecipeTests::blastingHeatFluidsPerRecipe));
        tests.add(GameTestDefinition.of("recipe_blasting_data_map_heats_fluid", 20, RecipeTests::blastingDataMapHeatsFluid));
        tests.add(GameTestDefinition.of("recipe_blasting_heat_source_drain", 20, RecipeTests::blastingHeatSourceDrain));
        tests.add(GameTestDefinition.of("recipe_blasting_heat_source_codec", 20, RecipeTests::blastingHeatSourceCodec));
        tests.add(GameTestDefinition.of("recipe_primitive_charring_counts", 3 * CHARRING_TICKS, RecipeTests::primitiveCharringCounts));
        tests.add(GameTestDefinition.of("recipe_primitive_charring_logs", 20, RecipeTests::primitiveCharringLogs));
        tests.add(GameTestDefinition.of("recipe_torch_yield_matches_burn_time", 20, RecipeTests::torchYieldMatchesBurnTime));
        tests.add(GameTestDefinition.of("recipe_ingredient_counts_survive_network", 20, RecipeTests::ingredientCountsSurviveNetwork));
        tests.add(GameTestDefinition.of("recipe_ingredient_counts_enforced", 20, RecipeTests::ingredientCountsEnforced));
        tests.add(GameTestDefinition.of("recipe_shift_click_top_up_starts_recipe", 20, RecipeTests::shiftClickTopUpStartsRecipe));
        tests.add(GameTestDefinition.of("recipe_lasing_region_fluids", 20, RecipeTests::lasingRegionFluids));
        tests.add(GameTestDefinition.of("recipe_fluid_ingredient_codec_round_trip", 20, RecipeTests::fluidIngredientCodecRoundTrip));
        tests.add(GameTestDefinition.of("recipe_combustion_fuel_codec_round_trip", 20, RecipeTests::combustionFuelCodecRoundTrip));
        tests.add(GameTestDefinition.of("recipe_stone_gear_crafts_from_cobblestone_and_stone", 20, RecipeTests::stoneGearCraftsFromCobblestoneAndStone));
        tests.add(GameTestDefinition.of("recipe_decoding_leaves_cache_unchanged", 20, RecipeTests::decodingLeavesCacheUnchanged));
        tests.add(GameTestDefinition.of("recipe_network_sync_names_item", 20, RecipeTests::networkSyncNamesItem));
        tests.add(GameTestDefinition.of("recipe_sawmill_and_parser_edge_cases", 20, RecipeTests::sawmillAndParserEdgeCases));
    }

    private static void recipe(List<GameTestDefinition> tests, String machine, Supplier<Block> block, Supplier<? extends RecipeType<?>> type,
                               Supplier<Block> casing) {
        String name = "recipe_" + machine;
        tests.add(GameTestDefinition.large(name, 2400, helper -> runRecipe(helper, name, block.get(), type.get(), casing == null ? null : casing.get())));
    }

    /**
     * Loads the inputs of a recipe that only those inputs match, powers the machine, and waits for
     * the recipe's first output or, for a generator, for energy.
     */
    private static void runRecipe(GameTestHelper helper, String name, Block block, RecipeType<?> type, Block casing) {
        // The oxidizer lookups read a cache that only a player's data sync builds; no player has joined here.
        OxidizerFluidsData.getAllOxidizerFluids();
        VETileEntity tile = MachineKit.place(helper, MACHINE, block);
        if (casing != null) {
            placeCasing(helper, tile, casing);
        }
        VERecipe recipe = chooseRecipe(tile, type);
        boolean generator = tile.getRecipeProcessor() instanceof GeneratorProcessor || tile.getRecipeProcessor() instanceof CombustionGeneratorProcessor;
        if (!generator && tile.getEnergy() != null) {
            helper.onEachTick(() -> tile.getEnergy().set(tile.getEnergy().getCapacity()));
        }
        int inputsBefore = inputTotal(tile);

        helper.succeedWhen(() -> {
            if (generator) {
                helper.assertTrue(tile.getEnergy().getAmountAsInt() > 0, "no energy generated from " + recipe.id() + ":\n" + MachineKit.describe(tile));
            } else {
                helper.assertTrue(hasOutput(tile, recipe), "no output yet from " + recipe.id() + ":\n" + MachineKit.describe(tile));
                helper.assertTrue(inputTotal(tile) < inputsBefore, "inputs not consumed by " + recipe.id());
            }
            GameTestLog.note(name, recipe.id().toString());
        });
    }

    private static VERecipe chooseRecipe(VETileEntity tile, RecipeType<?> type) {
        for (VERecipe recipe : VERecipe.getCachedRecipes(type)) {
            clear(tile);
            loadInputs(tile, recipe);
            if (VERecipe.getPotentialRecipes(tile).size() == 1 && VERecipe.getCompleteRecipe(tile) == recipe) {
                return recipe;
            }
        }
        throw new IllegalStateException("No recipe of " + type + " can be loaded on its own into " + MachineKit.name(tile.getBlockState().getBlock()));
    }

    private static void clear(VETileEntity tile) {
        VEItemStackHandler inventory = tile.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            inventory.setStack(slot, ItemStack.EMPTY);
        }
        for (VERelationalTank tank : tile.getRelationalTanks()) {
            tank.getTank().setFluid(FluidStack.EMPTY);
        }
    }

    private static void loadInputs(VETileEntity tile, VERecipe recipe) {
        VEItemStackHandler inventory = tile.getInventory();
        for (int ingredient = 0; recipe.hasIngredient(ingredient); ingredient++) {
            if (recipe.getIngredient(ingredient).isEmpty()) {
                continue;
            }
            ItemStack input = RecipeKit.firstInput(recipe, ingredient);
            for (VESlotManager manager : tile.getSlotManagers()) {
                int slot = manager.getSlotNum();
                if (manager.getSlotType() == SlotType.INPUT && inventory.getStack(slot).isEmpty() && recipe.getParser().canInsertItem(slot, input)) {
                    inventory.setStack(slot, input);
                    break;
                }
            }
        }
        for (VESlotManager manager : tile.getSlotManagers()) {
            int slot = manager.getSlotNum();
            if (manager.getSlotType() == SlotType.INPUT && inventory.getStack(slot).isEmpty() && recipe.getParser().canInsertItem(slot, new ItemStack(Items.GUNPOWDER))) {
                inventory.setStack(slot, new ItemStack(Items.GUNPOWDER));
            }
        }

        List<FluidIngredient> fluidIngredients = recipe.getFluidIngredients();
        for (VERelationalTank tank : tile.getRelationalTanks()) {
            if (tank.getTankType() == TankType.OUTPUT) {
                continue;
            }
            if (tank.getRecipePos() < fluidIngredients.size() && !fluidIngredients.get(tank.getRecipePos()).isEmpty()) {
                FluidStack fluid = sourceFluid(fluidIngredients.get(tank.getRecipePos()));
                tank.getTank().setFluid(fluid.copyWithAmount(tank.getTank().getCapacity()));
            } else if (tank.getTank().isEmpty()) {
                tank.getTank().setFluid(new FluidStack(Fluids.LAVA, tank.getTank().getCapacity()));
            }
        }
    }

    private static FluidStack sourceFluid(FluidIngredient ingredient) {
        for (FluidStack fluid : ingredient.getFluids()) {
            if (fluid.getFluid().isSource(fluid.getFluid().defaultFluidState())) {
                return fluid;
            }
        }
        return ingredient.getFluids()[0];
    }

    /**
     * Whether the recipe's first item result or first fluid result has appeared. Either can be
     * a chance roll, so one is enough.
     */
    private static boolean hasOutput(VETileEntity tile, VERecipe recipe) {
        ItemStack result = recipe.getResult(0);
        if (!result.isEmpty()) {
            for (VESlotManager manager : tile.getSlotManagers()) {
                if (manager.getSlotType() == SlotType.OUTPUT && tile.getInventory().getStack(manager.getSlotNum()).is(result.getItem())) {
                    return true;
                }
            }
        }
        if (recipe.getOutputFluids().isEmpty()) {
            return false;
        }
        FluidStack fluid = recipe.getOutputFluid(0);
        for (VERelationalTank tank : tile.getRelationalTanks()) {
            if (tank.getTankType() == TankType.OUTPUT && tank.getTank().getFluid().is(fluid.getFluid())) {
                return true;
            }
        }
        return false;
    }

    private static int inputTotal(VETileEntity tile) {
        int total = 0;
        for (VESlotManager manager : tile.getSlotManagers()) {
            if (manager.getSlotType() == SlotType.INPUT) {
                total += tile.getInventory().getStack(manager.getSlotNum()).getCount();
            }
        }
        for (VERelationalTank tank : tile.getRelationalTanks()) {
            if (tank.getTankType() != TankType.OUTPUT) {
                total += tank.getTank().getFluidAmount();
            }
        }
        return total;
    }

    /**
     * Fills the 3 by 3 by 3 box that {@code MultiBlockRecipeProcessor} checks beside a machine.
     */
    private static void placeCasing(GameTestHelper helper, VETileEntity tile, Block casing) {
        int rawDirection = tile.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).get2DDataValue();
        int startX = rawDirection == 1 ? 1 : -1;
        int startZ = rawDirection < 2 ? -1 : 1;
        int endX = startX + (rawDirection == 3 ? -1 : 1) * 2;
        int endZ = startZ + (rawDirection == 0 || rawDirection == 3 ? -1 : 1) * 2;
        for (BlockPos pos : BlockPos.betweenClosed(MACHINE.offset(startX, 0, startZ), MACHINE.offset(endX, 2, endZ))) {
            helper.setBlock(pos, casing);
        }
    }

    private static void electricFurnace(GameTestHelper helper) {
        VETileEntity furnace = MachineKit.place(helper, MACHINE, VEBlocks.ELECTRIC_FURNACE.block().get());
        furnace.getInventory().setStack(0, new ItemStack(Items.RAW_IRON, 2));
        helper.onEachTick(() -> furnace.getEnergy().set(furnace.getEnergy().getCapacity()));
        helper.succeedWhen(() -> {
            helper.assertTrue(furnace.getInventory().getStack(1).is(Items.IRON_INGOT), "no iron ingot");
            helper.assertValueEqual(furnace.getInventory().getStack(0).getCount(), 1, "raw iron left");
            GameTestLog.note("recipe_electric_furnace", "");
        });
    }

    private static void gasFiredFurnace(GameTestHelper helper) {
        VETileEntity furnace = MachineKit.place(helper, MACHINE, VEBlocks.GAS_FIRED_FURNACE.block().get());
        FluidStack fuel = new FluidStack(CombustibleFluidsData.getAllCombustibleFluids().getFirst(), 4000);
        furnace.getRelationalTank(0).getTank().setFluid(fuel);
        furnace.getInventory().setStack(2, new ItemStack(Items.RAW_IRON, 2));
        helper.succeedWhen(() -> {
            helper.assertTrue(furnace.getInventory().getStack(3).is(Items.IRON_INGOT), "no iron ingot");
            helper.assertTrue(furnace.getFluidStackFromTank(0).getAmount() < 4000, "no fuel burned");
            GameTestLog.note("recipe_gas_fired_furnace", fuel.getFluid().toString());
        });
    }

    private static void airCompressor(GameTestHelper helper) {
        VETileEntity compressor = MachineKit.place(helper, MACHINE, VEBlocks.AIR_COMPRESSOR.block().get());
        helper.onEachTick(() -> compressor.getEnergy().set(compressor.getEnergy().getCapacity()));
        helper.succeedWhen(() -> {
            helper.assertTrue(compressor.getFluidStackFromTank(0).is(VEFluids.COMPRESSED_AIR_REG.get()), "no compressed air");
            GameTestLog.note("recipe_air_compressor", compressor.getFluidStackFromTank(0).getAmount() + " mB");
        });
    }

    private static void pump(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(4, 4, 4);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(1, 1, 1), new BlockPos(7, 3, 7))) {
            helper.setBlock(pos, Blocks.WATER);
        }
        VETileEntity pump = MachineKit.place(helper, pumpPos, VEBlocks.PUMP.block().get());
        helper.onEachTick(() -> pump.getEnergy().set(pump.getEnergy().getCapacity()));
        helper.succeedWhen(() -> {
            helper.assertTrue(pump.getFluidStackFromTank(0).is(Fluids.WATER), "no water pumped");
            GameTestLog.note("recipe_pump", pump.getFluidStackFromTank(0).getAmount() + " mB");
        });
    }

    private static void toolingStation(GameTestHelper helper) {
        VETileEntity station = MachineKit.place(helper, MACHINE, VEBlocks.TOOLING_STATION.block().get());
        FluidStack fuel = new FluidStack(VEFluids.GASOLINE_REG.get(), 3000);
        station.getRelationalTank(0).getTank().setFluid(fuel);
        station.getInventory().setStack(2, new ItemStack(VEMultitoolItems.MULTI_TOOL.get()));
        helper.succeedWhen(() -> {
            ItemStack multitool = station.getInventory().getStack(2);
            int stored = VEItemCapabilities.getFluidHandler(multitool).getAmountAsInt(0);
            helper.assertValueEqual(stored, 3000, "gasoline in the multitool");
            helper.assertTrue(station.getFluidStackFromTank(0).isEmpty(), "gasoline left in the station");
            GameTestLog.note("recipe_tooling_station", "");
        });
    }

    /**
     * T2.18: records whether any Hydroponic Incubator recipe makes a fluid, the case 26.2 lost
     * when the output tank was empty.
     */
    private static void hydroponicFluidResult(GameTestHelper helper) {
        long withFluid = VERecipe.getCachedRecipes(HydroponicIncubatorRecipe.RECIPE_TYPE).stream()
                .filter(recipe -> recipe.getOutputFluids().stream().anyMatch(fluid -> !fluid.isEmpty()))
                .count();
        GameTestLog.value("recipe_hydroponic_fluid_result", "recipes_with_fluid_results", withFluid);
        GameTestLog.pass(helper, "recipe_hydroponic_fluid_result", withFluid == 0 ? "no recipe has a fluid result" : withFluid + " recipes");
    }

    /**
     * The Stone Gear pattern of Cobblestone, and of Stone, crafts a Stone Gear.
     */
    private static void stoneGearCraftsFromCobblestoneAndStone(GameTestHelper helper) {
        for (Item material : List.of(Items.COBBLESTONE, Items.STONE)) {
            ItemStack block = new ItemStack(material);
            CraftingInput input = CraftingInput.of(3, 3, List.of(
                    ItemStack.EMPTY, block, ItemStack.EMPTY,
                    block, ItemStack.EMPTY, block,
                    ItemStack.EMPTY, block, ItemStack.EMPTY));
            ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                    .map(recipe -> recipe.value().assemble(input))
                    .orElse(ItemStack.EMPTY);
            helper.assertTrue(result.is(VEItems.STONE_GEAR.get()), "the pattern of " + material + " crafts " + result + " instead of a Stone Gear");
        }
        GameTestLog.pass(helper, "recipe_stone_gear_crafts_from_cobblestone_and_stone", "");
    }

    /**
     * Every loaded dimensional lasing recipe encodes without throwing and decodes back to the same
     * region fluid, amounts, and climate ranges, with each climate range written under its own name.
     */
    private static void lasingCodecRoundTrip(GameTestHelper helper) {
        RegistryOps<JsonElement> ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        Codec<DimensionalLaserRecipe> codec = DimensionalLaserRecipe.VE_RECIPE_CODEC.codec();
        List<RecipeHolder<?>> recipes = helper.getLevel().getServer().getRecipeManager().getRecipes().stream()
                .filter(holder -> holder.value() instanceof DimensionalLaserRecipe)
                .toList();
        helper.assertFalse(recipes.isEmpty(), "no dimensional lasing recipes loaded");

        for (RecipeHolder<?> holder : recipes) {
            DimensionalLaserRecipe loaded = (DimensionalLaserRecipe) holder.value();
            JsonElement encoded = codec.encodeStart(ops, loaded).getOrThrow();
            DimensionalLaserRecipe decoded = codec.parse(ops, encoded).getOrThrow();
            Identifier id = holder.id().identifier();
            assertSameLasing(helper, id, loaded, decoded);

            if (id.equals(PLAINS_LASING)) {
                JsonObject climate = encoded.getAsJsonObject().getAsJsonObject("climate");
                assertRange(helper, climate, "erosion", -0.5F, 0.25F);
                assertRange(helper, climate, "humidity", -0.3F, -0.15F);
                assertRange(helper, climate, "temperature", -0.15F, 0.05F);
            }
        }
        GameTestLog.pass(helper, "recipe_lasing_codec_round_trip", "recipes=" + recipes.size());
    }

    /**
     * A fluid's heat comes from the fluid temperature data map, which a datapack can set: the test
     * datapack makes Tree Sap 1000 K.
     */
    private static void blastingDataMapHeatsFluid(GameTestHelper helper) {
        Fluid treeSap = VEFluids.TREE_SAP_REG.get();
        helper.assertValueEqual(IndustrialBlastingRecipe.getTemperature(treeSap), 1000, "temperature from the data map");
        helper.assertValueEqual(IndustrialBlastingRecipe.getTemperature(VEFluids.CRUDE_OIL_REG.get()), 300, "temperature without an entry");
        helper.assertTrue(blastingAt(900).getHotEnoughFluids().contains(treeSap), "the heated fluid is not a heat source at 900 K");
        helper.assertFalse(blastingAt(1100).getHotEnoughFluids().contains(treeSap), "the heated fluid is a heat source above its temperature");
        GameTestLog.pass(helper, "recipe_blasting_data_map_heats_fluid", "");
    }

    /**
     * Each blasting recipe lists the fluids hot enough for its own minimum heat, whichever recipe is
     * asked first, and a fluid exactly at the minimum heat counts.
     */
    private static void blastingHeatFluidsPerRecipe(GameTestHelper helper) {
        int lavaTemperature = IndustrialBlastingRecipe.getTemperature(Fluids.LAVA);
        helper.assertValueEqual(lavaTemperature, 1300, "lava temperature");
        GameTestLog.value("recipe_blasting_heat_fluids_per_recipe", "lava_temperature", lavaTemperature);

        List<Fluid> steelHeat = blastingAt(900).getHotEnoughFluids();
        List<Fluid> hotterHeat = blastingAt(lavaTemperature + 200).getHotEnoughFluids();
        List<Fluid> lavaHeat = blastingAt(lavaTemperature).getHotEnoughFluids();

        helper.assertTrue(steelHeat.contains(Fluids.LAVA), "lava missing from the 900 K recipe");
        helper.assertFalse(hotterHeat.contains(Fluids.LAVA), "lava listed for a recipe hotter than lava");
        helper.assertTrue(lavaHeat.contains(Fluids.LAVA), "lava missing from a recipe at lava's own temperature");
        GameTestLog.pass(helper, "recipe_blasting_heat_fluids_per_recipe", "");
    }

    /**
     * The shipped steel recipe needs at least its 50 mB heat-source amount in the Blast Furnace's heat
     * tank and drains exactly that amount when it completes.
     */
    private static void blastingHeatSourceDrain(GameTestHelper helper) {
        Optional<RecipeHolder<?>> steelHolder = helper.getLevel().recipeAccess().byKey(STEEL_BLASTING);
        helper.assertTrue(steelHolder.isPresent(), "steel blasting recipe not loaded");
        IndustrialBlastingRecipe steel = (IndustrialBlastingRecipe) steelHolder.get().value();
        int consumption = steel.getHeatSourceConsumption();
        helper.assertValueEqual(consumption, 50, "steel heat source consumption");
        BasicParser parser = steel.getParser();

        VETileEntity furnace = MachineKit.place(helper, MACHINE, VEBlocks.BLAST_FURNACE.block().get());
        helper.runAfterDelay(2, () -> {
            loadBlastingIngredients(furnace, steel);

            furnace.getRelationalTank(0).getTank().setFluid(new FluidStack(Fluids.LAVA, consumption - 10));
            helper.assertFalse(parser.isCompleteRecipe(furnace), "steel started with less lava than one operation consumes");

            furnace.getRelationalTank(0).getTank().setFluid(new FluidStack(Fluids.LAVA, 1000));
            helper.assertTrue(parser.isCompleteRecipe(furnace), "steel did not start with 1000 mB of lava");
            parser.completeRecipe(furnace);
            GameTestLog.assertEqual(helper, furnace.getFluidStackFromTank(0).getAmount(), 1000 - consumption, "lava left after one operation");
            GameTestLog.pass(helper, "recipe_blasting_heat_source_drain", "consumption=" + consumption);
        });
    }

    /**
     * Blasting JSON without a heat-source consumption, or with 0, needs a hot-enough fluid in the tank
     * but drains none of it; 250 needs and drains 250 mB and survives the trip to a client; a negative
     * amount fails to decode.
     */
    private static void blastingHeatSourceCodec(GameTestHelper helper) {
        RegistryOps<JsonElement> ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        IndustrialBlastingRecipe omitted = parseBlasting(ops, null);
        IndustrialBlastingRecipe zero = parseBlasting(ops, 0);
        IndustrialBlastingRecipe costly = parseBlasting(ops, 250);
        helper.assertValueEqual(omitted.getHeatSourceConsumption(), 0, "consumption with the field omitted");
        helper.assertValueEqual(zero.getHeatSourceConsumption(), 0, "consumption with the field at 0");
        helper.assertValueEqual(costly.getHeatSourceConsumption(), 250, "consumption with the field at 250");
        helper.assertTrue(IndustrialBlastingRecipe.VE_RECIPE_CODEC.codec().parse(ops, blastingJson(-1)).error().isPresent(), "negative heat source consumption decoded");
        IndustrialBlastingRecipe received = (IndustrialBlastingRecipe) sendToClient(costly.getSerializer(), costly, helper.getLevel().registryAccess());
        helper.assertValueEqual(received.getHeatSourceConsumption(), 250, "consumption after sending to a client");
        helper.assertValueEqual(received.getMinimumHeat(), 900, "minimum heat after sending to a client");

        VETileEntity furnace = MachineKit.place(helper, MACHINE, VEBlocks.BLAST_FURNACE.block().get());
        helper.runAfterDelay(2, () -> {
            assertDrainsNoHeat(helper, furnace, omitted, "omitted");
            assertDrainsNoHeat(helper, furnace, zero, "zero");

            BasicParser parser = costly.getParser();
            loadBlastingIngredients(furnace, costly);
            furnace.getRelationalTank(0).getTank().setFluid(new FluidStack(Fluids.LAVA, 200));
            helper.assertFalse(parser.isCompleteRecipe(furnace), "250 mB recipe started with 200 mB of lava");
            furnace.getRelationalTank(0).getTank().setFluid(new FluidStack(Fluids.LAVA, 1000));
            helper.assertTrue(parser.isCompleteRecipe(furnace), "250 mB recipe did not start with 1000 mB of lava");
            parser.completeRecipe(furnace);
            helper.assertValueEqual(furnace.getFluidStackFromTank(0).getAmount(), 750, "lava left after a 250 mB operation");
            GameTestLog.pass(helper, "recipe_blasting_heat_source_codec", "");
        });
    }

    /**
     * A Primitive Blast Furnace holding one item fewer than a charring recipe needs stays idle past
     * the recipe's process time, and one more item lets it consume the whole count for a single fuel.
     */
    private static void primitiveCharringCounts(GameTestHelper helper) {
        VETileEntity caneFurnace = MachineKit.place(helper, CANE_FURNACE, VEBlocks.PRIMITIVE_BLAST_FURNACE.block().get());
        VETileEntity cactusFurnace = MachineKit.place(helper, CACTUS_FURNACE, VEBlocks.PRIMITIVE_BLAST_FURNACE.block().get());
        helper.runAfterDelay(2, () -> {
            caneFurnace.getInventory().setStack(0, new ItemStack(Items.SUGAR_CANE, 15));
            cactusFurnace.getInventory().setStack(0, new ItemStack(Items.CACTUS, 2));
        });
        helper.runAfterDelay(CHARRING_TICKS + 12, () -> {
            assertIdle(helper, caneFurnace, 15, "sugar cane");
            assertIdle(helper, cactusFurnace, 2, "cactus");
            caneFurnace.getInventory().setStack(0, new ItemStack(Items.SUGAR_CANE, 16));
            cactusFurnace.getInventory().setStack(0, new ItemStack(Items.CACTUS, 3));
            helper.succeedWhen(() -> {
                assertCharred(helper, caneFurnace, VEItems.CANE_CHARCOAL.get(), "16 sugar cane");
                assertCharred(helper, cactusFurnace, VEItems.CACTCHAR.get(), "3 cactus");
                GameTestLog.note("recipe_primitive_charring_counts", "");
            });
        });
    }

    /**
     * The log charring recipe takes burnable logs and wood, not nether stems, and runs for 800 ticks.
     */
    private static void primitiveCharringLogs(GameTestHelper helper) {
        Optional<RecipeHolder<?>> logHolder = helper.getLevel().recipeAccess().byKey(LOG_CHARRING);
        helper.assertTrue(logHolder.isPresent(), "log charring recipe not loaded");
        VERecipe logCharring = (VERecipe) logHolder.get().value();
        Ingredient logs = logCharring.getIngredient(0);

        helper.assertTrue(logs.test(new ItemStack(Items.OAK_LOG)), "oak log not accepted");
        helper.assertTrue(logs.test(new ItemStack(Items.STRIPPED_BIRCH_WOOD)), "stripped birch wood not accepted");
        helper.assertFalse(logs.test(new ItemStack(Items.CRIMSON_STEM)), "crimson stem accepted");
        helper.assertValueEqual(logCharring.getProcessTime(), 800, "log charring process time");
        helper.assertTrue(logCharring.getResult(0).is(Items.CHARCOAL), "log charring does not give charcoal");
        GameTestLog.pass(helper, "recipe_primitive_charring_logs", "");
    }

    /**
     * Every Voluminous Energy torch and soul torch recipe gives one torch per 400 ticks of its fuel's
     * burn time, and at least one.
     */
    private static void torchYieldMatchesBurnTime(GameTestHelper helper) {
        Map<Item, Integer> torchYields = new HashMap<>();
        Map<Item, Integer> soulTorchYields = new HashMap<>();
        helper.setBlock(FUEL_FURNACE, Blocks.FURNACE);
        AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(FUEL_FURNACE, AbstractFurnaceBlockEntity.class);
        int checked = 0;

        for (RecipeHolder<?> holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
            Identifier id = holder.id().identifier();
            if (!id.getNamespace().equals(VoluminousEnergy.MODID) || !id.getPath().startsWith(TORCH_RECIPE_PATH)) {
                continue;
            }
            ShapedRecipe recipe = (ShapedRecipe) holder.value();
            ItemStack result = recipe.assemble(CraftingInput.EMPTY);
            Map<Item, Integer> yields = result.is(Items.SOUL_TORCH) ? soulTorchYields : torchYields;

            for (Item fuel : recipe.getIngredients().getFirst().orElseThrow().items().map(Holder::value).toList()) {
                int expected = Math.max(1, furnaceBurnTicks(helper, furnace, fuel) / TICKS_PER_TORCH);
                helper.assertValueEqual(result.getCount(), expected, id + " yield for " + fuel);
                yields.put(fuel, result.getCount());
                checked++;
            }
        }

        for (Map<Item, Integer> yields : List.of(torchYields, soulTorchYields)) {
            assertTorchYield(helper, yields, VEItems.CACTCHAR.get(), 4);
            assertTorchYield(helper, yields, VEItems.CANE_CHARCOAL.get(), 4);
            assertTorchYield(helper, yields, VEItems.COALCOKE.get(), 8);
            assertTorchYield(helper, yields, VEItems.PETCOKE.get(), 10);
        }
        GameTestLog.pass(helper, "recipe_torch_yield_matches_burn_time", "fuels=" + checked);
    }

    private static int furnaceBurnTicks(GameTestHelper helper, AbstractFurnaceBlockEntity furnace, Item fuel) {
        try {
            Method burnDuration = AbstractFurnaceBlockEntity.class.getDeclaredMethod("getBurnDuration", ServerLevel.class, ItemStack.class);
            burnDuration.setAccessible(true);
            return (int) burnDuration.invoke(furnace, helper.getLevel(), new ItemStack(fuel));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Every Voluminous Energy machine recipe keeps each ingredient's count when sent to a client, so a
     * single-player world, whose client copies replace the server's, still needs the full count.
     */
    private static void ingredientCountsSurviveNetwork(GameTestHelper helper) {
        RegistryAccess registryAccess = helper.getLevel().registryAccess();
        List<String> mismatches = new ArrayList<>();
        int checked = 0;

        for (RecipeHolder<?> holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
            if (!(holder.value() instanceof VERecipe loaded)) {
                continue;
            }
            VERecipe received = (VERecipe) sendToClient(loaded.getSerializer(), loaded, registryAccess);
            for (int ingredient = 0; loaded.hasIngredient(ingredient); ingredient++) {
                int expected = loaded.getIngredientCount(ingredient);
                int actual = received.getIngredientCount(ingredient);
                if (actual != expected) {
                    mismatches.add(holder.id().identifier() + " ingredient " + ingredient + ": " + actual + " instead of " + expected);
                }
                checked++;
            }
        }
        helper.assertTrue(mismatches.isEmpty(), mismatches.size() + " ingredient counts changed over the network, first: " + mismatches.stream().findFirst().orElse(""));
        GameTestLog.pass(helper, "recipe_ingredient_counts_survive_network", "ingredients=" + checked);
    }

    /**
     * The Electrolyzer and Centrifugal Separator refuse a recipe one item short of any ingredient's
     * count and consume exactly that count, both with the server's recipe and with the copy a client
     * receives, which a single-player world runs its machines on.
     */
    private static void ingredientCountsEnforced(GameTestHelper helper) {
        VETileEntity electrolyzer = MachineKit.place(helper, ELECTROLYZER, VEBlocks.ELECTROLYZER.block().get());
        VETileEntity separator = MachineKit.place(helper, SEPARATOR, VEBlocks.CENTRIFUGAL_SEPARATOR.block().get());
        helper.runAfterDelay(2, () -> {
            assertCountEnforced(helper, electrolyzer, "electrolyzing/bauxite", 0,
                    new ItemStack(VEItems.BAUXITE_DUST.get(), 12));
            assertCountEnforced(helper, electrolyzer, "electrolyzing/copper_carbonate", 1,
                    new ItemStack(VEItems.COPPER_CARBONATE_DUST.get()), new ItemStack(Items.BUCKET, 2));
            assertCountEnforced(helper, separator, "centrifugal_separation/basalt_dust", 0,
                    new ItemStack(VEItems.BASALT_DUST.get(), 16));
            GameTestLog.pass(helper, "recipe_ingredient_counts_enforced", "");
        });
    }

    /**
     * Shift-clicking the missing items onto a partial input stack in an open Electrolyzer menu makes
     * the machine pick up the now complete recipe, as placing them by hand does.
     */
    private static void shiftClickTopUpStartsRecipe(GameTestHelper helper) {
        VETileEntity electrolyzer = MachineKit.place(helper, ELECTROLYZER, VEBlocks.ELECTROLYZER.block().get());
        BasicProcessor processor = (BasicProcessor) electrolyzer.getRecipeProcessor();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AbstractContainerMenu[] menu = new AbstractContainerMenu[1];
        helper.runAfterDelay(2, () -> {
            electrolyzer.getInventory().setStack(0, new ItemStack(VEItems.BAUXITE_DUST.get(), 10));
            menu[0] = electrolyzer.createMenu(1, player.getInventory(), player);
        });
        helper.runAfterDelay(4, () -> {
            helper.assertFalse(processor.isRecipeReady(), "electrolyzer started with 10 bauxite dust");
            ItemStack topUp = new ItemStack(VEItems.BAUXITE_DUST.get(), 2);
            player.getInventory().setItem(9, topUp);
            int menuSlot = menuSlotHolding(menu[0], topUp);
            helper.assertTrue(menuSlot > electrolyzer.getSlotManagers().size(), "player inventory slot not found in the menu");
            menu[0].quickMoveStack(player, menuSlot);
            helper.assertValueEqual(electrolyzer.getInventory().getStack(0).getCount(), 12, "bauxite dust after the shift-click");
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(processor.isRecipeReady(), "electrolyzer did not start after 2 bauxite dust were shift-clicked onto 10");
            GameTestLog.pass(helper, "recipe_shift_click_top_up_starts_recipe", "");
        });
    }

    /**
     * Every loaded dimensional lasing recipe yields crude oil or Natural Gas, the two Natural Gas
     * recipes carry their 125 to 155 mB deposit, and the light fuel recipes they replaced are gone.
     */
    private static void lasingRegionFluids(GameTestHelper helper) {
        for (ResourceKey<Recipe<?>> key : NATURAL_GAS_LASING) {
            Identifier id = key.identifier();
            Optional<RecipeHolder<?>> holder = helper.getLevel().recipeAccess().byKey(key);
            helper.assertTrue(holder.isPresent(), id + " not loaded");
            DimensionalLaserRecipe recipe = (DimensionalLaserRecipe) holder.get().value();
            helper.assertTrue(recipe.getRegionFluid() == NaturalGas.NATURAL_GAS, id + " does not yield natural gas");
            GameTestLog.assertEqual(helper, recipe.getMinimumAmount(), 125, id + " minimum amount");
            GameTestLog.assertEqual(helper, recipe.getMaximumAmount(), 155, id + " maximum amount");
        }
        for (ResourceKey<Recipe<?>> key : REMOVED_LIGHT_FUEL_LASING) {
            helper.assertFalse(helper.getLevel().recipeAccess().byKey(key).isPresent(), key.identifier() + " is still loaded");
        }

        List<RecipeHolder<?>> recipes = helper.getLevel().getServer().getRecipeManager().getRecipes().stream()
                .filter(holder -> holder.value() instanceof DimensionalLaserRecipe)
                .toList();
        for (RecipeHolder<?> holder : recipes) {
            Fluid regionFluid = ((DimensionalLaserRecipe) holder.value()).getRegionFluid();
            helper.assertTrue(regionFluid == CrudeOil.CRUDE_OIL || regionFluid == NaturalGas.NATURAL_GAS,
                    holder.id().identifier() + " yields " + BuiltInRegistries.FLUID.getKey(regionFluid) + ", not raw petroleum");
        }
        GameTestLog.pass(helper, "recipe_lasing_region_fluids", "recipes=" + recipes.size());
    }

    /**
     * Every loaded recipe with fluid ingredients encodes and decodes back to the same fluid ingredients,
     * each written with its own amount.
     */
    private static void fluidIngredientCodecRoundTrip(GameTestHelper helper) {
        RegistryOps<JsonElement> ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        int checked = 0;
        for (RecipeHolder<?> holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
            if (!(holder.value() instanceof VERecipe loaded) || loaded.registryFluidIngredients == null || loaded.registryFluidIngredients.isEmpty()) {
                continue;
            }
            JsonElement encoded = Recipe.DIRECT_CODEC.encodeStart(ops, loaded).getOrThrow(message -> new IllegalStateException(holder.id().identifier() + ": " + message));
            VERecipe decoded = (VERecipe) Recipe.DIRECT_CODEC.parse(ops, encoded).getOrThrow(message -> new IllegalStateException(holder.id().identifier() + ": " + message));
            helper.assertValueEqual(decoded.registryFluidIngredients, loaded.registryFluidIngredients, holder.id().identifier() + " fluid ingredients");

            if (holder.id().equals(CRUDE_OIL_DISTILLING)) {
                JsonObject crudeOil = encoded.getAsJsonObject().getAsJsonArray("fluid_ingredients").get(0).getAsJsonObject();
                helper.assertValueEqual(crudeOil.get("amount").getAsInt(), 250, CRUDE_OIL_DISTILLING.identifier() + " encoded crude oil amount");
            }
            checked++;
        }
        helper.assertTrue(checked > 0, "no recipes with fluid ingredients loaded");
        GameTestLog.pass(helper, "recipe_fluid_ingredient_codec_round_trip", "recipes=" + checked);
    }

    /**
     * Every shipped combustion fuel entry encodes and decodes back to the same tag or fluid and FE/t.
     */
    private static void combustionFuelCodecRoundTrip(GameTestHelper helper) {
        Map<Identifier, Resource> entries = helper.getLevel().getServer().getResourceManager()
                .listResources(COMBUSTION_FUEL_DATA, path -> path.getPath().endsWith(".json"));
        helper.assertFalse(entries.isEmpty(), "no combustion fuel data loaded");

        for (Map.Entry<Identifier, Resource> entry : entries.entrySet()) {
            Identifier id = entry.getKey();
            VERecipeCodecs.RegistryFluidValue loaded = VERecipeCodecs.REGISTRY_COMBUSTION_FLUID_CODEC.parse(JsonOps.INSTANCE, readJson(id, entry.getValue()))
                    .getOrThrow(message -> new IllegalStateException(id + ": " + message));
            JsonElement encoded = VERecipeCodecs.REGISTRY_COMBUSTION_FLUID_CODEC.encodeStart(JsonOps.INSTANCE, loaded).getOrThrow();
            VERecipeCodecs.RegistryFluidValue decoded = VERecipeCodecs.REGISTRY_COMBUSTION_FLUID_CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
            helper.assertValueEqual(decoded, loaded, id + " after encoding");

            if (id.equals(DIESEL_FUEL)) {
                helper.assertValueEqual(encoded.getAsJsonObject().get("energy_per_tick").getAsFloat(), 160.0F, id + " encoded energy per tick");
            }
        }
        GameTestLog.pass(helper, "recipe_combustion_fuel_codec_round_trip", "fuels=" + entries.size());
    }

    /**
     * Decoding a distilling recipe from JSON and from its network form leaves the distilling recipes
     * that machines look up unchanged.
     */
    private static void decodingLeavesCacheUnchanged(GameTestHelper helper) {
        RegistryAccess registryAccess = helper.getLevel().registryAccess();
        RegistryOps<JsonElement> ops = registryAccess.createSerializationContext(JsonOps.INSTANCE);
        Optional<RecipeHolder<?>> holder = helper.getLevel().recipeAccess().byKey(CRUDE_OIL_DISTILLING);
        helper.assertTrue(holder.isPresent(), CRUDE_OIL_DISTILLING.identifier() + " not loaded");
        List<VERecipe> cachedBefore = List.copyOf(VERecipe.getCachedRecipes(DistillationRecipe.RECIPE_TYPE));
        helper.assertTrue(cachedBefore.contains(holder.get().value()), CRUDE_OIL_DISTILLING.identifier() + " missing from the recipe cache");

        JsonElement encoded = Recipe.DIRECT_CODEC.encodeStart(ops, holder.get().value()).getOrThrow();
        Recipe<?> decoded = Recipe.DIRECT_CODEC.parse(ops, encoded).getOrThrow();
        sendToClient(decoded.getSerializer(), decoded, registryAccess);
        helper.assertValueEqual(VERecipe.getCachedRecipes(DistillationRecipe.RECIPE_TYPE), cachedBefore, "cached distilling recipes after decoding one");
        GameTestLog.pass(helper, "recipe_decoding_leaves_cache_unchanged", "recipes=" + cachedBefore.size());
    }

    /**
     * Recipes decoded through their network {@code streamCodec} preserve {@code registryIngredients}
     * so {@link VERecipe#namesItem(int)} works on remote clients without throwing, and an empty
     * recipe with null {@code registryIngredients} safely returns {@code false}.
     */
    private static void networkSyncNamesItem(GameTestHelper helper) {
        RegistryAccess registryAccess = helper.getLevel().registryAccess();

        VERecipe riceCrushing = (VERecipe) helper.getLevel().recipeAccess()
                .byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "crushing/organics/rice_grain")))
                .orElseThrow().value();
        VERecipe decodedRice = (VERecipe) sendToClient(riceCrushing.getSerializer(), riceCrushing, registryAccess);
        helper.assertTrue(decodedRice.namesItem(0), "network-synced Rice Grain crushing recipe lost namesItem(0)");

        VERecipe seedsCrushing = (VERecipe) helper.getLevel().recipeAccess()
                .byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "crushing/organics/seeds")))
                .orElseThrow().value();
        VERecipe decodedSeeds = (VERecipe) sendToClient(seedsCrushing.getSerializer(), seedsCrushing, registryAccess);
        helper.assertFalse(decodedSeeds.namesItem(0), "network-synced seeds tag recipe reported namesItem(0) == true");

        VERecipe aqueoulizing = VERecipe.getCachedRecipes(AqueoulizerRecipe.RECIPE_TYPE).getFirst();
        VERecipe decodedAqueoulizing = (VERecipe) sendToClient(aqueoulizing.getSerializer(), aqueoulizing, registryAccess);
        helper.assertValueEqual(decodedAqueoulizing.namesItem(0), aqueoulizing.namesItem(0), "network-synced Aqueoulizer namesItem(0)");

        CrusherRecipe blank = new CrusherRecipe();
        helper.assertFalse(blank.namesItem(0), "uninitialized recipe threw or returned true on namesItem(0)");
        GameTestLog.pass(helper, "recipe_network_sync_names_item", "");
    }

    /**
     * {@code SawmillParser.canCompleteRecipe} handles non-log inputs without NPE, {@code canInsertItem}
     * rejects all slots when generic log sawing is disabled, and {@code BasicParser}/{@code RNGBasicParser}
     * refuse to merge outputs onto renamed items.
     */
    private static void sawmillAndParserEdgeCases(GameTestHelper helper) {
        VETileEntity sawmill = MachineKit.place(helper, MACHINE, VEBlocks.SAWMILL.block().get());
        SawmillRecipe logRecipe = (SawmillRecipe) VERecipe.getCachedRecipes(SawmillRecipe.RECIPE_TYPE).stream()
                .filter(recipe -> recipe instanceof SawmillRecipe sawmillRecipe && sawmillRecipe.isLogRecipe())
                .findFirst().orElseThrow();
        BasicParser sawmillParser = logRecipe.getParser();

        sawmill.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE));
        helper.assertFalse(sawmillParser.canCompleteRecipe(sawmill), "SawmillParser.canCompleteRecipe accepted cobblestone");

        boolean previous = Config.SAWMILL_ALLOW_NON_SAWMILL_RECIPE_LOGS_TO_BE_SAWED.get();
        try {
            Config.SAWMILL_ALLOW_NON_SAWMILL_RECIPE_LOGS_TO_BE_SAWED.set(false);
            helper.assertFalse(sawmillParser.canInsertItem(0, new ItemStack(Items.BIRCH_LOG)), "disabled generic sawmill accepted log in slot 0");
            helper.assertFalse(sawmillParser.canInsertItem(1, new ItemStack(Items.OAK_PLANKS)), "disabled generic sawmill fell through on slot 1");
            helper.assertFalse(sawmillParser.canInsertItem(2, new ItemStack(VEItems.SAW_DUST.get())), "disabled generic sawmill fell through on slot 2");
        } finally {
            Config.SAWMILL_ALLOW_NON_SAWMILL_RECIPE_LOGS_TO_BE_SAWED.set(previous);
        }

        // BasicParser and RNGBasicParser must check DataComponents before merging into output slots.
        VETileEntity crusher = MachineKit.place(helper, ELECTROLYZER, VEBlocks.CRUSHER.block().get());
        VERecipe riceRecipe = (VERecipe) helper.getLevel().recipeAccess()
                .byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "crushing/organics/rice_grain")))
                .orElseThrow().value();
        crusher.getInventory().setStack(0, new ItemStack(VEItems.RICE_GRAIN.get()));
        ItemStack renamedBiomass = new ItemStack(VEItems.SHREDDED_BIOMASS.get());
        renamedBiomass.set(DataComponents.CUSTOM_NAME, Component.literal("Renamed"));
        crusher.getInventory().setStack(1, renamedBiomass);
        helper.assertFalse(riceRecipe.getParser().canCompleteRecipe(crusher),
                "RNGBasicParser allowed merging into a renamed primary output stack");
        GameTestLog.pass(helper, "recipe_sawmill_and_parser_edge_cases", "");
    }

    private static int menuSlotHolding(AbstractContainerMenu menu, ItemStack stack) {
        for (int slot = 0; slot < menu.slots.size(); slot++) {
            if (menu.slots.get(slot).getItem() == stack) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * Loads {@code inputs} into the machine's first slots, one short in {@code shortSlot}, and checks
     * the recipe only completes with the full count and then leaves every input slot empty.
     */
    private static void assertCountEnforced(GameTestHelper helper, VETileEntity machine, String recipePath, int shortSlot, ItemStack... inputs) {
        Optional<RecipeHolder<?>> holder = helper.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, recipePath)));
        helper.assertTrue(holder.isPresent(), recipePath + " not loaded");
        VERecipe loaded = (VERecipe) holder.get().value();
        VERecipe received = (VERecipe) sendToClient(loaded.getSerializer(), loaded, helper.getLevel().registryAccess());

        for (VERecipe recipe : List.of(loaded, received)) {
            String label = recipePath + (recipe == loaded ? " on the server" : " as a client receives it");
            BasicParser parser = recipe.getParser();
            loadInputs(machine, inputs);
            ItemStack shortStack = inputs[shortSlot].copyWithCount(inputs[shortSlot].getCount() - 1);
            machine.getInventory().setStack(shortSlot, shortStack);
            helper.assertFalse(parser.isCompleteRecipe(machine), label + " started with " + shortStack);

            loadInputs(machine, inputs);
            helper.assertTrue(parser.isCompleteRecipe(machine), label + " did not start with its full inputs");
            parser.completeRecipe(machine);
            for (int slot = 0; slot < inputs.length; slot++) {
                ItemStack left = machine.getInventory().getStack(slot);
                helper.assertTrue(left.isEmpty(), label + " left " + left + " in slot " + slot);
            }
        }
    }

    private static void loadInputs(VETileEntity machine, ItemStack... inputs) {
        VEItemStackHandler inventory = machine.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            inventory.setStack(slot, slot < inputs.length ? inputs[slot].copy() : ItemStack.EMPTY);
        }
    }

    @SuppressWarnings({"unchecked", "deprecation"})
    private static <T extends Recipe<?>> T sendToClient(RecipeSerializer<T> serializer, Recipe<?> recipe, RegistryAccess registryAccess) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        serializer.streamCodec().encode(buffer, (T) recipe);
        return serializer.streamCodec().decode(buffer);
    }

    private static void assertIdle(GameTestHelper helper, VETileEntity furnace, int inputCount, String input) {
        helper.assertValueEqual(furnace.getInventory().getStack(0).getCount(), inputCount, input + " left with too few to char");
        helper.assertTrue(furnace.getInventory().getStack(1).isEmpty(), "charred with only " + inputCount + " " + input);
    }

    private static void assertCharred(GameTestHelper helper, VETileEntity furnace, Item fuel, String input) {
        ItemStack output = furnace.getInventory().getStack(1);
        helper.assertTrue(furnace.getInventory().getStack(0).isEmpty(), input + " not fully consumed");
        helper.assertTrue(output.is(fuel) && output.getCount() == 1, input + " gave " + output + " instead of 1 " + fuel);
    }

    private static void assertTorchYield(GameTestHelper helper, Map<Item, Integer> yields, Item fuel, int expected) {
        helper.assertValueEqual(yields.get(fuel), expected, "torch recipe yield for " + fuel);
    }

    private static IndustrialBlastingRecipe blastingAt(int minimumHeat) {
        IndustrialBlastingRecipe recipe = new IndustrialBlastingRecipe();
        recipe.setMinimumHeat(minimumHeat);
        return recipe;
    }

    private static void assertDrainsNoHeat(GameTestHelper helper, VETileEntity furnace, IndustrialBlastingRecipe recipe, String label) {
        BasicParser parser = recipe.getParser();
        helper.assertTrue(recipe.getFluidIngredient(0).test(new FluidStack(Fluids.LAVA, 1)), label + ": heat fluid ingredient rejects lava");

        loadBlastingIngredients(furnace, recipe);
        furnace.getRelationalTank(0).getTank().setFluid(FluidStack.EMPTY);
        helper.assertFalse(parser.isCompleteRecipe(furnace), label + ": started with an empty heat tank");
        furnace.getRelationalTank(0).getTank().setFluid(new FluidStack(Fluids.LAVA, 10));
        helper.assertTrue(parser.isCompleteRecipe(furnace), label + ": did not start with 10 mB of lava");
        parser.completeRecipe(furnace);
        helper.assertValueEqual(furnace.getFluidStackFromTank(0).getAmount(), 10, label + ": lava left after an operation");
    }

    private static IndustrialBlastingRecipe parseBlasting(RegistryOps<JsonElement> ops, @Nullable Integer heatSourceConsumption) {
        return IndustrialBlastingRecipe.VE_RECIPE_CODEC.codec().parse(ops, blastingJson(heatSourceConsumption)).getOrThrow();
    }

    private static JsonObject blastingJson(@Nullable Integer heatSourceConsumption) {
        JsonObject json = JsonParser.parseString("""
                {
                  "type": "voluminousenergy:industrial_blasting",
                  "ingredients": [{"tag": "c:ingots/iron", "count": 1}, {"tag": "c:ingots/carbon", "count": 1}],
                  "process_time": 200,
                  "item_results": [{"item": "voluminousenergy:steel_ingot", "count": 1}],
                  "minimum_heat_kelvin": 900
                }
                """).getAsJsonObject();
        if (heatSourceConsumption != null) {
            json.addProperty("heat_source_consumption", heatSourceConsumption);
        }
        return json;
    }

    private static void loadBlastingIngredients(VETileEntity furnace, VERecipe recipe) {
        furnace.getInventory().setStack(2, ingredientStack(recipe, 0));
        furnace.getInventory().setStack(3, ingredientStack(recipe, 1));
    }

    private static ItemStack ingredientStack(VERecipe recipe, int index) {
        return new ItemStack(recipe.getIngredient(index).items().findFirst().orElseThrow(), recipe.getIngredientCount(index));
    }

    private static void assertSameLasing(GameTestHelper helper, Identifier id, DimensionalLaserRecipe expected, DimensionalLaserRecipe actual) {
        GameTestLog.assertEqual(helper, actual.getRegionFluid(), expected.getRegionFluid(), id + " region fluid");
        GameTestLog.assertEqual(helper, actual.getMinimumAmount(), expected.getMinimumAmount(), id + " minimum amount");
        GameTestLog.assertEqual(helper, actual.getMaximumAmount(), expected.getMaximumAmount(), id + " maximum amount");
        GameTestLog.assertEqual(helper, actual.getContinentalnessMin(), expected.getContinentalnessMin(), id + " continentalness minimum");
        GameTestLog.assertEqual(helper, actual.getContinentalnessMax(), expected.getContinentalnessMax(), id + " continentalness maximum");
        GameTestLog.assertEqual(helper, actual.getErosionMin(), expected.getErosionMin(), id + " erosion minimum");
        GameTestLog.assertEqual(helper, actual.getErosionMax(), expected.getErosionMax(), id + " erosion maximum");
        GameTestLog.assertEqual(helper, actual.getHumidityMin(), expected.getHumidityMin(), id + " humidity minimum");
        GameTestLog.assertEqual(helper, actual.getHumidityMax(), expected.getHumidityMax(), id + " humidity maximum");
        GameTestLog.assertEqual(helper, actual.getTemperatureMin(), expected.getTemperatureMin(), id + " temperature minimum");
        GameTestLog.assertEqual(helper, actual.getTemperatureMax(), expected.getTemperatureMax(), id + " temperature maximum");
    }

    private static JsonElement readJson(Identifier id, Resource resource) {
        try (BufferedReader reader = resource.openAsReader()) {
            return JsonParser.parseReader(reader);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read " + id, e);
        }
    }

    private static void assertRange(GameTestHelper helper, JsonObject climate, String name, float minimum, float maximum) {
        JsonObject range = climate.getAsJsonObject(name);
        GameTestLog.assertEqual(helper, range.get("minimum").getAsFloat(), minimum, PLAINS_LASING + " encoded " + name + " minimum");
        GameTestLog.assertEqual(helper, range.get("maximum").getAsFloat(), maximum, PLAINS_LASING + " encoded " + name + " maximum");
    }
}
