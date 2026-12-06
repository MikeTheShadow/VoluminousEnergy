package com.veteam.voluminousenergy.fluids;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.fluids.flowingFluidBlocks.VEFlowingFluidBlock;
import com.veteam.voluminousenergy.fluids.flowingFluidSource.CrudeOilFlowingFluidSource;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

public class CrudeOil {
    public static final Identifier CRUDE_OIL_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/crude_oil_still");
    public static final Identifier CRUDE_OIL_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/crude_oil_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.DESTROY).liquid();

    public static FlowingFluid CRUDE_OIL;
    public static FlowingFluid FLOWING_CRUDE_OIL;
    public static VEFlowingFluidBlock CRUDE_OIL_BLOCK;
    public static Item CRUDE_OIL_BUCKET;

    public static FlowingFluid CrudeOilFluid() { // Create custom source here to adjust tick rate for spread speed
        CRUDE_OIL = new CrudeOilFlowingFluidSource(CrudeOil.properties);
        return CRUDE_OIL;
    }

    public static FlowingFluid FlowingCrudeOilFluid() {
        FLOWING_CRUDE_OIL = new BaseFlowingFluid.Flowing(CrudeOil.properties);
        return FLOWING_CRUDE_OIL;
    }

    public static VEFlowingFluidBlock FlowingCrudeOilBlock() { // Create a custom block here for block modifications
        CRUDE_OIL_BLOCK = new VEFlowingFluidBlock(CRUDE_OIL, stdProp.setId(VERegistryHelper.currentBlockId()));
        return CRUDE_OIL_BLOCK;
    }

    public static Item CrudeOilBucket() {
        CRUDE_OIL_BUCKET = new BucketItem(CRUDE_OIL, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return CRUDE_OIL_BUCKET;
    }

    public static final VEFluidType CRUDE_OIL_FLUID_TYPE = new VEFluidType(FluidType.Properties.create()
            .adjacentPathType(PathType.WATER)
            .canConvertToSource(false)
            .canDrown(true)
            .canExtinguish(false)
            .canHydrate(false)
            .canPushEntity(false)
            .canConvertToSource(false)
            .canSwim(false)
            .lightLevel(0)
            .density(900)
            .temperature(300)
            .viscosity(5000000)
            .motionScale(0)
            .fallDistanceModifier(0)
            .rarity(Rarity.COMMON)
            .supportsBoating(false)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
            .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.GENERIC_EXPLODE.value()),
            VEFluidPhysics.STICKY,
            0x08040E,
            CRUDE_OIL_STILL_TEXTURE,
            CRUDE_OIL_FLOWING_TEXTURE
    );

    public static final BaseFlowingFluid.Properties properties = new BaseFlowingFluid.Properties(() -> CRUDE_OIL_FLUID_TYPE, () -> CRUDE_OIL, () -> FLOWING_CRUDE_OIL)
            .block(() -> CRUDE_OIL_BLOCK).bucket(() -> CRUDE_OIL_BUCKET).tickRate(20);
}
