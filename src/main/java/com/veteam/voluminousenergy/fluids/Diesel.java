package com.veteam.voluminousenergy.fluids;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.fluids.flowingFluidBlocks.VEFlowingFluidBlock;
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

public class Diesel {
    public static final Identifier DIESEL_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/diesel_still");
    public static final Identifier DIESEL_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/diesel_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();

    public static FlowingFluid DIESEL;
    public static VEFlowingFluidBlock DIESEL_BLOCK;
    public static Item DIESEL_BUCKET;

    public static FlowingFluid DieselFluid() {
        DIESEL = new VEFlowingFluid(Diesel.properties, () -> DIESEL_BLOCK, Diesel.traits);
        return DIESEL;
    }

    public static VEFlowingFluidBlock FlowingDieselBlock() {
        DIESEL_BLOCK = new VEFlowingFluidBlock(DIESEL, stdProp.setId(VERegistryHelper.currentBlockId()));
        return DIESEL_BLOCK;
    }

    public static Item DieselBucket() {
        DIESEL_BUCKET = new BucketItem(DIESEL, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return DIESEL_BUCKET;
    }


    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.WATERY, 840, 0xCC933E, DIESEL_STILL_TEXTURE, DIESEL_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("diesel")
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

