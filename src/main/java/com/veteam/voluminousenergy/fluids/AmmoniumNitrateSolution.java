package com.veteam.voluminousenergy.fluids;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.fluids.flowingFluidBlocks.VEFlowingFluidBlock;
import com.veteam.voluminousenergy.items.AmmoniumNitrateBucket;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundActions;

public class AmmoniumNitrateSolution {
    public static final Identifier AMMONIUM_NITRATE_SOLUTION_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/ammonium_nitrate_solution_still");
    public static final Identifier AMMONIUM_NITRATE_SOLUTION_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/ammonium_nitrate_solution_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();

    public static FlowingFluid AMMONIUM_NITRATE_SOLUTION;
    public static VEFlowingFluidBlock AMMONIUM_NITRATE_SOLUTION_BLOCK;
    public static Item AMMONIUM_NITRATE_SOLUTION_BUCKET;

    public static FlowingFluid AmmoniumNitrateSolutionFluid() {
        AMMONIUM_NITRATE_SOLUTION = new VEFlowingFluid(AmmoniumNitrateSolution.PROPERTIES, () -> AMMONIUM_NITRATE_SOLUTION_BLOCK, AmmoniumNitrateSolution.TRAITS);
        return AMMONIUM_NITRATE_SOLUTION;
    }

    public static VEFlowingFluidBlock FlowingAmmoniumNitrateSolutionBlock() {
        AMMONIUM_NITRATE_SOLUTION_BLOCK = new VEFlowingFluidBlock(AMMONIUM_NITRATE_SOLUTION, stdProp.setId(VERegistryHelper.currentBlockId()));
        return AMMONIUM_NITRATE_SOLUTION_BLOCK;
    }

    public static Item AmmoniumNitrateSolutionBucket() {
        AMMONIUM_NITRATE_SOLUTION_BUCKET = new AmmoniumNitrateBucket( AMMONIUM_NITRATE_SOLUTION, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return AMMONIUM_NITRATE_SOLUTION_BUCKET;
    }

    public static final VEFluidTraits TRAITS = new VEFluidTraits(VEFluidPhysics.WATERY, 1230, 0x7F71DB, AMMONIUM_NITRATE_SOLUTION_STILL_TEXTURE, AMMONIUM_NITRATE_SOLUTION_FLOWING_TEXTURE);

    public static final Fluid.Properties PROPERTIES = VEFlowingFluid.properties("ammonium_nitrate_solution")
            .adjacentPathType(PathType.WATER)
            .canDrown(true)
            .canExtinguish(false)
            .canHydrate(false)
            .canPushEntity(false)
            .lightEmission(0)
            .fallDistanceMultiplier(0)
            .rarity(Rarity.COMMON)
            .supportsBoating(false)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY);
}
