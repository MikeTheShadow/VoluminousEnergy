package com.veteam.voluminousenergy.fluids;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.fluids.flowingFluidBlocks.VEFlowingFluidBlock;
import com.veteam.voluminousenergy.fluids.flowingFluidSource.CrudeOilFlowingFluid;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundActions;

public class CrudeOil {
    public static final Identifier CRUDE_OIL_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/crude_oil_still");
    public static final Identifier CRUDE_OIL_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/crude_oil_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();

    public static FlowingFluid CRUDE_OIL;
    public static VEFlowingFluidBlock CRUDE_OIL_BLOCK;
    public static Item CRUDE_OIL_BUCKET;

    public static FlowingFluid CrudeOilFluid() { // Create custom source here to adjust tick rate for spread speed
        CRUDE_OIL = new CrudeOilFlowingFluid(CrudeOil.properties, () -> CRUDE_OIL_BLOCK, CrudeOil.traits);
        return CRUDE_OIL;
    }

    public static VEFlowingFluidBlock FlowingCrudeOilBlock() { // Create a custom block here for block modifications
        CRUDE_OIL_BLOCK = new VEFlowingFluidBlock(CRUDE_OIL, stdProp.setId(VERegistryHelper.currentBlockId()));
        return CRUDE_OIL_BLOCK;
    }

    public static Item CrudeOilBucket() {
        CRUDE_OIL_BUCKET = new BucketItem(CRUDE_OIL, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return CRUDE_OIL_BUCKET;
    }

    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.STICKY, 900, 0x08040E, CRUDE_OIL_STILL_TEXTURE, CRUDE_OIL_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("crude_oil")
            .adjacentPathType(PathType.WATER)
            .canDrown(true)
            .canExtinguish(false)
            .canHydrate(false)
            .canPushEntity(false)
            .lightEmission(0)
            .fallDistanceMultiplier(0)
            .rarity(Rarity.COMMON)
            .supportsBoating(false)
            .soundEvent(SoundEvents.BUCKET_FILL_LAVA)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
            .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.GENERIC_EXPLODE.value());
}
