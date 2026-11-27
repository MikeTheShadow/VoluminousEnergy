package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.fluids.VEFluids;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.items.tools.VETools;
import com.veteam.voluminousenergy.items.tools.multitool.VEMultitoolItems;
import com.veteam.voluminousenergy.util.VEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Items: solid fuel burn times in vanilla furnaces (spec items/solid-fuels), animal fat drops and tool
 * tiers (spec items/tools-and-loot), and Multitool fuel (spec items/multitool).
 */
public class ItemTests {
    private static final int FURNACES_PER_ROW = 5;
    private static final int COWS = 20;

    private ItemTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        tests.add(GameTestDefinition.of("item_solid_fuel_burn_times", 20, ItemTests::solidFuelBurnTimes));
        tests.add(GameTestDefinition.of("item_animal_fat_from_fall_deaths", 20, ItemTests::animalFatFromFallDeaths));
        tests.add(GameTestDefinition.of("item_solarium_sheath_absorbs_new_damage", 20, ItemTests::solariumSheathAbsorbsNewDamage));
        tests.add(GameTestDefinition.of("item_tool_tiers_limit_harvests", 20, ItemTests::toolTiersLimitHarvests));
        tests.add(GameTestDefinition.of("item_multitool_takes_only_combustible_fuel", 20, ItemTests::multitoolTakesOnlyCombustibleFuel));
        tests.add(GameTestDefinition.of("item_multitool_energy_never_negative", 20, ItemTests::multitoolEnergyNeverNegative));
    }

    /**
     * A Solarium Pickaxe at 500 damage with one sheath hit left spends the sheath on the next damage and
     * takes the one after, and a repair passes straight through.
     */
    private static void solariumSheathAbsorbsNewDamage(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(VETools.SOLARIUM_PICKAXE.get());
        pickaxe.setDamageValue(500);
        pickaxe.set(VEDataComponents.SOLARIUM_DURABILITY_BONUS, 1);

        pickaxe.setDamageValue(501);
        helper.assertValueEqual(pickaxe.getDamageValue(), 500, "damage after the sheath took the hit");
        helper.assertValueEqual(pickaxe.get(VEDataComponents.SOLARIUM_DURABILITY_BONUS), 0, "sheath hits left");
        pickaxe.setDamageValue(501);
        helper.assertValueEqual(pickaxe.getDamageValue(), 501, "damage after the sheath ran out");
        pickaxe.setDamageValue(100);
        helper.assertValueEqual(pickaxe.getDamageValue(), 100, "damage after a repair");
        GameTestLog.pass(helper, "item_solarium_sheath_absorbs_new_damage", "");
    }

    /**
     * Aluminum Pickaxes cannot harvest Obsidian, Carbon Pickaxes cannot harvest Diamond Ore, Tungsten
     * Pickaxes cannot harvest Eighzo Ore, and any pickaxe harvests a Laser Pylon.
     */
    private static void toolTiersLimitHarvests(GameTestHelper helper) {
        helper.assertFalse(new ItemStack(VETools.ALUMINUM_PICKAXE.get()).isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "an Aluminum Pickaxe harvests Obsidian");
        helper.assertTrue(new ItemStack(VETools.ALUMINUM_PICKAXE.get()).isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "an Aluminum Pickaxe cannot harvest Diamond Ore");
        helper.assertFalse(new ItemStack(VETools.CARBON_PICKAXE.get()).isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "a Carbon Pickaxe harvests Diamond Ore");
        helper.assertFalse(new ItemStack(VETools.TUNGSTEN_PICKAXE.get()).isCorrectToolForDrops(VEBlocks.EIGHZO_ORE.get().defaultBlockState()), "a Tungsten Pickaxe harvests Eighzo Ore");
        helper.assertTrue(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(VEBlocks.DIMENSIONAL_LASER_PYLON.get().defaultBlockState()), "a pickaxe cannot harvest a Laser Pylon");
        GameTestLog.pass(helper, "item_tool_tiers_limit_harvests", "");
    }

    /**
     * A Multitool refuses Water and takes Diesel.
     */
    private static void multitoolTakesOnlyCombustibleFuel(GameTestHelper helper) {
        IFluidHandlerItem tank = new ItemStack(VEMultitoolItems.MULTI_TOOL.get()).getCapability(Capabilities.FluidHandler.ITEM);
        helper.assertValueEqual(tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE), 0, "Water taken by a Multitool");
        helper.assertValueEqual(tank.fill(new FluidStack(VEFluids.DIESEL_REG.get(), 1000), IFluidHandler.FluidAction.EXECUTE), 1000, "Diesel taken by a Multitool");
        GameTestLog.pass(helper, "item_multitool_takes_only_combustible_fuel", "");
    }

    /**
     * An empty Multitool breaking blocks stays at 0 energy, and asking a fueled one for its mining
     * speed uses no fuel.
     */
    private static void multitoolEnergyNeverNegative(GameTestHelper helper) {
        ItemStack multitool = new ItemStack(VEMultitoolItems.MULTI_TOOL.get());
        for (int block = 0; block < 20; block++) {
            multitool.mineBlock(helper.getLevel(), Blocks.SHORT_GRASS.defaultBlockState(), helper.absolutePos(BlockPos.ZERO), helper.makeMockPlayer(GameType.SURVIVAL));
        }
        helper.assertValueEqual(multitool.getOrDefault(VEDataComponents.MULTI_TOOL_ENERGY, 0), 0, "energy after breaking grass without fuel");

        IFluidHandlerItem tank = multitool.getCapability(Capabilities.FluidHandler.ITEM);
        tank.fill(new FluidStack(VEFluids.DIESEL_REG.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
        multitool.getDestroySpeed(Blocks.STONE.defaultBlockState());
        helper.assertValueEqual(tank.getFluidInTank(0).getAmount(), 1000, "Diesel left after asking for the mining speed");
        GameTestLog.pass(helper, "item_multitool_energy_never_negative", "");
    }

    /**
     * Cows killed by fall damage, with no attacker, drop their loot without crashing. Each rolls animal
     * fat half the time, so at least one of 20 drops some.
     */
    private static void animalFatFromFallDeaths(GameTestHelper helper) {
        for (int index = 0; index < COWS; index++) {
            Cow cow = helper.spawn(EntityType.COW, new BlockPos(2, 2, 2));
            cow.hurt(helper.getLevel().damageSources().fall(), Float.MAX_VALUE);
        }
        helper.runAfterDelay(1, () -> {
            helper.assertItemEntityPresent(VEItems.ANIMAL_FAT.get());
            GameTestLog.pass(helper, "item_animal_fat_from_fall_deaths", "");
        });
    }

    private static Map<Supplier<? extends Item>, Integer> fuels() {
        Map<Supplier<? extends Item>, Integer> fuels = new LinkedHashMap<>();
        fuels.put(VEItems.PETCOKE, 4000);
        fuels.put(VEItems.COALCOKE, 3200);
        fuels.put(VEItems.ROSIN, 800);
        fuels.put(VEItems.ANIMAL_FAT, 200);
        fuels.put(VEItems.TINY_COAL, 200);
        fuels.put(VEItems.TINY_CHARCOAL, 200);
        fuels.put(VEItems.TINY_COAL_COKE, 200);
        fuels.put(VEItems.TINY_PETCOKE, 200);
        fuels.put(VEItems.TINY_ROSIN, 200);
        fuels.put(VEItems.CACTCHAR, 1600);
        fuels.put(VEItems.CANE_CHARCOAL, 1600);
        fuels.put(VEItems.TINY_CACTCHAR, 200);
        fuels.put(VEItems.TINY_CANE_CHARCOAL, 200);
        return fuels;
    }

    /**
     * Each solid fuel burns for its fixed time in a furnace and half of it in a blast furnace.
     */
    private static void solidFuelBurnTimes(GameTestHelper helper) {
        Map<BlockPos, Integer> expected = new LinkedHashMap<>();
        int column = 0;
        for (Map.Entry<Supplier<? extends Item>, Integer> fuel : fuels().entrySet()) {
            BlockPos furnacePos = new BlockPos(column % FURNACES_PER_ROW, 1, column / FURNACES_PER_ROW);
            BlockPos blastPos = furnacePos.above();
            light(helper, furnacePos, Blocks.FURNACE, fuel.getKey().get());
            light(helper, blastPos, Blocks.BLAST_FURNACE, fuel.getKey().get());
            expected.put(furnacePos, fuel.getValue());
            expected.put(blastPos, fuel.getValue() / 2);
            ++column;
        }
        helper.runAfterDelay(3, () -> {
            for (Map.Entry<BlockPos, Integer> entry : expected.entrySet()) {
                AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(entry.getKey());
                helper.assertValueEqual(litDuration(furnace), entry.getValue(), helper.getBlockState(entry.getKey()).getBlock() + " burn ticks at " + entry.getKey());
            }
            GameTestLog.pass(helper, "item_solid_fuel_burn_times", expected.size() + " furnaces");
        });
    }

    private static void light(GameTestHelper helper, BlockPos pos, Block furnaceBlock, Item fuel) {
        helper.setBlock(pos, furnaceBlock);
        AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(pos);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON, 20));
        furnace.setItem(1, new ItemStack(fuel));
    }

    private static int litDuration(AbstractFurnaceBlockEntity furnace) {
        try {
            Field field = AbstractFurnaceBlockEntity.class.getDeclaredField("litDuration");
            field.setAccessible(true);
            return field.getInt(furnace);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
