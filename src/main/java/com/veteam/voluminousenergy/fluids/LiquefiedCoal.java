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

public class LiquefiedCoal {
    public static final Identifier LIQUEFIED_COAL_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/liquefied_coal_still");
    public static final Identifier LIQUEFIED_COAL_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/liquefied_coal_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();

    public static FlowingFluid LIQUEFIED_COAL;
    public static VEFlowingFluidBlock LIQUEFIED_COAL_BLOCK;
    public static Item LIQUEFIED_COAL_BUCKET;

    public static FlowingFluid LiquefiedCoalFluid() {
        LIQUEFIED_COAL = new VEFlowingFluid(LiquefiedCoal.properties, () -> LIQUEFIED_COAL_BLOCK, LiquefiedCoal.traits);
        return LIQUEFIED_COAL;
    }

    public static VEFlowingFluidBlock FlowingLiquefiedCoalBlock() {
        LIQUEFIED_COAL_BLOCK = new VEFlowingFluidBlock(LIQUEFIED_COAL, stdProp.setId(VERegistryHelper.currentBlockId()));
        return LIQUEFIED_COAL_BLOCK;
    }

    public static Item LiquefiedCoalBucket() {
        LIQUEFIED_COAL_BUCKET = new BucketItem(LIQUEFIED_COAL, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return LIQUEFIED_COAL_BUCKET;
    }


    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.STICKY, 1200, 0x272727, LIQUEFIED_COAL_STILL_TEXTURE, LIQUEFIED_COAL_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("liquefied_coal")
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

