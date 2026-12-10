package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.blocks.crops.VEWaterCrop;
import com.veteam.voluminousenergy.items.VEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Crops and ores: rice and its water, ore experience, and block drops (spec blocks/crops-and-ores).
 */
public class BlockTests {
    private static final BlockPos WATER = new BlockPos(2, 1, 2);
    private static final BlockPos ORE = new BlockPos(2, 1, 2);
    private static final int ROLLS = 50;

    private BlockTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        tests.add(GameTestDefinition.of("block_rice_upper_half_holds_no_water", 20, BlockTests::riceUpperHalfHoldsNoWater));
        tests.add(GameTestDefinition.of("block_rice_breaking_leaves_water", 20, BlockTests::riceBreakingLeavesWater));
        tests.add(GameTestDefinition.of("block_ore_experience", 20, BlockTests::oreExperience));
        tests.add(GameTestDefinition.of("block_loot_fortune_and_self_drops", 20, BlockTests::lootFortuneAndSelfDrops));
        tests.add(GameTestDefinition.of("block_loot_enchantment_predicates", 20, BlockTests::lootEnchantmentPredicates));
        tests.add(GameTestDefinition.of("block_dimensional_laser_broken_server_side", 20, BlockTests::dimensionalLaserBrokenServerSide));
    }

    /**
     * An empty bucket used on the upper half of a planted Rice Crop gets no water.
     */
    private static void riceUpperHalfHoldsNoWater(GameTestHelper helper) {
        BlockPos upper = plantRice(helper);
        BlockPos absUpper = helper.absolutePos(upper);
        BlockState upperState = helper.getBlockState(upper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        helper.assertTrue(upperState.getFluidState().isEmpty(), "the upper half holds " + upperState.getFluidState());
        helper.assertFalse(((LiquidBlockContainer) upperState.getBlock()).canPlaceLiquid(player, helper.getLevel(), absUpper, upperState, Fluids.WATER.getSource()),
                "the upper half accepted waterlogging");
        helper.assertFalse(((LiquidBlockContainer) upperState.getBlock()).placeLiquid(helper.getLevel(), absUpper, upperState, Fluids.WATER.getSource()),
                "the upper half allowed direct placeLiquid");
        helper.assertTrue(helper.getBlockState(upper).getFluidState().isEmpty(),
                "placeLiquid waterlogged the upper half");
        ItemStack scooped = ((BucketPickup) upperState.getBlock()).pickupBlock(player,
                helper.getLevel(), absUpper, upperState);
        helper.assertTrue(scooped.isEmpty(), "the upper half gave " + scooped);
        GameTestLog.pass(helper, "block_rice_upper_half_holds_no_water", "");
    }

    /**
     * Breaking the upper half of a Rice Crop planted in water leaves the water source where the lower
     * half stood.
     */
    private static void riceBreakingLeavesWater(GameTestHelper helper) {
        BlockPos upper = plantRice(helper);

        helper.getLevel().destroyBlock(helper.absolutePos(upper), true);
        helper.assertTrue(helper.getBlockState(WATER).is(Blocks.WATER) && helper.getBlockState(WATER).getFluidState().isSource(),
                "the lower half left " + helper.getBlockState(WATER));
        GameTestLog.pass(helper, "block_rice_breaking_leaves_water", "");
    }

    /**
     * Ores drop 1 to 5 experience times one more than the Fortune level, none with Silk Touch, and
     * {@code spawnAfterBreak} does not spawn extra experience orbs directly.
     */
    private static void oreExperience(GameTestHelper helper) {
        ItemStack silkTouchShovel = enchanted(helper, Items.DIAMOND_SHOVEL, Enchantments.SILK_TOUCH, 1);
        ItemStack fortuneTwoShovel = enchanted(helper, Items.DIAMOND_SHOVEL, Enchantments.FORTUNE, 2);
        ItemStack plainShovel = new ItemStack(Items.DIAMOND_SHOVEL);
        ItemStack silkTouchPickaxe = enchanted(helper, Items.DIAMOND_PICKAXE, Enchantments.SILK_TOUCH, 1);
        ItemStack fortuneTwoPickaxe = enchanted(helper, Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 2);
        ItemStack plainPickaxe = new ItemStack(Items.DIAMOND_PICKAXE);

        BlockPos absOre = helper.absolutePos(ORE);
        AABB orbBox = new AABB(absOre).inflate(3.0D);
        BlockState saltpeterState = VEBlocks.SALTPETER_ORE.get().defaultBlockState();
        helper.setBlock(ORE, saltpeterState);
        saltpeterState.spawnAfterBreak(helper.getLevel(), absOre, silkTouchShovel, true, null);
        saltpeterState.spawnAfterBreak(helper.getLevel(), absOre, plainShovel, true, null);
        List<ExperienceOrb> spawnedOrbs = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, orbBox);
        helper.assertTrue(spawnedOrbs.isEmpty(), "SaltpeterOre.spawnAfterBreak directly spawned " + spawnedOrbs.size() + " experience orb(s)");

        for (int roll = 0; roll < ROLLS; roll++) {
            helper.assertValueEqual(experience(helper, VEBlocks.SALTPETER_ORE.get(), silkTouchShovel), 0, "Saltpeter Ore experience with Silk Touch");
            int saltpeterPlain = experience(helper, VEBlocks.SALTPETER_ORE.get(), plainShovel);
            helper.assertTrue(saltpeterPlain >= 1 && saltpeterPlain <= 5, "Saltpeter Ore dropped " + saltpeterPlain + " experience with a plain shovel");
            int saltpeterFortune = experience(helper, VEBlocks.SALTPETER_ORE.get(), fortuneTwoShovel);
            helper.assertTrue(saltpeterFortune >= 3 && saltpeterFortune <= 15 && saltpeterFortune % 3 == 0,
                    "Saltpeter Ore dropped " + saltpeterFortune + " experience with Fortune II");

            helper.assertValueEqual(experience(helper, VEBlocks.GALENA_ORE.get(), silkTouchPickaxe), 0, "Galena Ore experience with Silk Touch");
            int plain = experience(helper, VEBlocks.GALENA_ORE.get(), plainPickaxe);
            helper.assertTrue(plain >= 1 && plain <= 5, "Galena Ore dropped " + plain + " experience with a plain pickaxe");
            int fortune = experience(helper, VEBlocks.GALENA_ORE.get(), fortuneTwoPickaxe);
            helper.assertTrue(fortune >= 3 && fortune <= 15 && fortune % 3 == 0, "Galena Ore dropped " + fortune + " experience with Fortune II");
        }
        GameTestLog.pass(helper, "block_ore_experience", "");
    }

    /**
     * A Fortune III pickaxe mines Bauxite Ore into Raw Bauxite rather than the ore block, and the Laser
     * Pylon and Carbon Shielded Aluminum Machine Frame drop themselves.
     */
    private static void lootFortuneAndSelfDrops(GameTestHelper helper) {
        ItemStack fortunePickaxe = enchanted(helper, Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 3);
        List<ItemStack> bauxite = drops(helper, VEBlocks.BAUXITE_ORE.get(), fortunePickaxe);
        helper.assertTrue(bauxite.stream().anyMatch(stack -> stack.is(VEItems.RAW_BAUXITE.get())), "Bauxite Ore with Fortune III dropped " + bauxite);
        helper.assertFalse(bauxite.stream().anyMatch(stack -> stack.is(VEBlocks.BAUXITE_ORE.get().asItem())), "Bauxite Ore with Fortune III dropped itself");

        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        for (Block block : List.of(VEBlocks.DIMENSIONAL_LASER_PYLON.get(), VEBlocks.CARBON_SHIELDED_ALUMINUM_MACHINE_FRAME.get())) {
            List<ItemStack> dropped = drops(helper, block, pickaxe);
            helper.assertTrue(dropped.size() == 1 && dropped.getFirst().is(block.asItem()), block + " dropped " + dropped);
        }
        GameTestLog.pass(helper, "block_loot_fortune_and_self_drops", "");
    }

    /**
     * Every block whose loot table checks for Silk Touch drops itself only to Silk Touch, not to a
     * pickaxe with another enchantment, and the Galena and Cinnabar Ores give their Raw Sulfur bonus
     * only to Fortune.
     */
    private static void lootEnchantmentPredicates(GameTestHelper helper) {
        ItemStack silkTouchPickaxe = enchanted(helper, Items.DIAMOND_PICKAXE, Enchantments.SILK_TOUCH, 1);
        ItemStack efficiencyPickaxe = enchanted(helper, Items.DIAMOND_PICKAXE, Enchantments.EFFICIENCY, 5);
        ItemStack fortunePickaxe = enchanted(helper, Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, 3);
        List<Block> silkTouchBlocks = List.of(
                VEBlocks.SALTPETER_ORE.get(), VEBlocks.BAUXITE_ORE.get(), VEBlocks.CINNABAR_ORE.get(), VEBlocks.RUTILE_ORE.get(),
                VEBlocks.GALENA_ORE.get(), VEBlocks.EIGHZO_ORE.get(), VEBlocks.DEEPSLATE_BAUXITE_ORE.get(), VEBlocks.DEEPSLATE_CINNABAR_ORE.get(),
                VEBlocks.DEEPSLATE_RUTILE_ORE.get(), VEBlocks.DEEPSLATE_GALENA_ORE.get(), VEBlocks.RED_SALTPETER_ORE.get(),
                VEBlocks.BITUMINOUS_GRAVEL.get(), VEBlocks.BITUMINOUS_SAND.get(), VEBlocks.BITUMINOUS_RED_SAND.get());
        for (Block block : silkTouchBlocks) {
            helper.assertTrue(drops(helper, block, silkTouchPickaxe).stream().anyMatch(stack -> stack.is(block.asItem())), block + " did not drop itself to Silk Touch");
            helper.assertFalse(drops(helper, block, efficiencyPickaxe).stream().anyMatch(stack -> stack.is(block.asItem())), block + " dropped itself to an Efficiency pickaxe");
        }

        // Each break rolls 0 to 2 Raw Sulfur when the bonus applies, so 50 breaks settle both checks.
        ItemStack silkAndFortunePickaxe = enchanted(helper, Items.DIAMOND_PICKAXE, Enchantments.SILK_TOUCH, 1);
        silkAndFortunePickaxe.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 3);
        for (Block ore : List.of(VEBlocks.GALENA_ORE.get(), VEBlocks.DEEPSLATE_GALENA_ORE.get(), VEBlocks.CINNABAR_ORE.get(), VEBlocks.DEEPSLATE_CINNABAR_ORE.get())) {
            boolean sulfurWithFortune = false;
            for (int roll = 0; roll < ROLLS; roll++) {
                helper.assertFalse(drops(helper, ore, efficiencyPickaxe).stream().anyMatch(stack -> stack.is(VEItems.RAW_SULFUR.get())), ore + " dropped Raw Sulfur to an Efficiency pickaxe");
                helper.assertFalse(drops(helper, ore, silkAndFortunePickaxe).stream().anyMatch(stack -> stack.is(VEItems.RAW_SULFUR.get())), ore + " dropped Raw Sulfur to a Silk Touch + Fortune pickaxe");
                sulfurWithFortune |= drops(helper, ore, fortunePickaxe).stream().anyMatch(stack -> stack.is(VEItems.RAW_SULFUR.get()));
            }
            helper.assertTrue(sulfurWithFortune, ore + " never dropped Raw Sulfur with Fortune III");
        }
        GameTestLog.pass(helper, "block_loot_enchantment_predicates", "");
    }

    /**
     * Breaking or replacing a Dimensional Laser server-side completes cleanly without touching
     * client-only classes.
     */
    private static void dimensionalLaserBrokenServerSide(GameTestHelper helper) {
        BlockPos absPos = helper.absolutePos(ORE);
        helper.setBlock(ORE, VEBlocks.DIMENSIONAL_LASER.block().get());
        helper.getLevel().destroyBlock(absPos, false);
        helper.assertBlockPresent(Blocks.AIR, ORE);

        helper.setBlock(ORE, VEBlocks.DIMENSIONAL_LASER.block().get());
        helper.getLevel().setBlock(absPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertBlockPresent(Blocks.AIR, ORE);
        GameTestLog.pass(helper, "block_dimensional_laser_broken_server_side", "");
    }

    private static List<ItemStack> drops(GameTestHelper helper, Block block, ItemStack tool) {
        return Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(ORE), null, null, tool);
    }

    /**
     * Plants a Rice Crop in a water source over a stone floor and returns its upper half.
     */
    private static BlockPos plantRice(GameTestHelper helper) {
        helper.setBlock(WATER.below(), Blocks.STONE);
        helper.setBlock(WATER, Blocks.WATER);
        BlockPos upper = WATER.above();
        ((VEWaterCrop) VEBlocks.RICE_CROP.get()).place(helper.getLevel(), helper.absolutePos(upper), Block.UPDATE_ALL);
        helper.assertTrue(helper.getBlockState(upper).is(VEBlocks.RICE_CROP.get()), "the Rice Crop was not planted");
        return upper;
    }

    private static int experience(GameTestHelper helper, Block ore, ItemStack tool) {
        return ore.defaultBlockState().getExpDrop(helper.getLevel(), helper.absolutePos(ORE), null, null, tool);
    }

    private static ItemStack enchanted(GameTestHelper helper, Item item, ResourceKey<Enchantment> enchantment, int level) {
        Holder<Enchantment> holder = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment);
        ItemStack tool = new ItemStack(item);
        tool.enchant(holder, level);
        return tool;
    }
}
