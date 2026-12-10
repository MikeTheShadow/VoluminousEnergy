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

public class Naphtha {
    public static final Identifier NAPHTHA_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/naphtha_still");
    public static final Identifier NAPHTHA_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/naphtha_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();


    public static FlowingFluid NAPHTHA;
    public static VEFlowingFluidBlock NAPHTHA_BLOCK;
    public static Item NAPHTHA_BUCKET;

    public static FlowingFluid NaphthaFluid() {
        NAPHTHA = new VEFlowingFluid(Naphtha.properties, () -> NAPHTHA_BLOCK, Naphtha.traits);
        return NAPHTHA;
    }

    public static VEFlowingFluidBlock FlowingNaphthaBlock() {
        NAPHTHA_BLOCK = new VEFlowingFluidBlock(NAPHTHA, stdProp.setId(VERegistryHelper.currentBlockId()));
        return NAPHTHA_BLOCK;
    }

    public static Item NaphthaBucket() {
        NAPHTHA_BUCKET = new BucketItem(NAPHTHA, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return NAPHTHA_BUCKET;
    }


    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.THIN, 720, 0xAFAF6D, NAPHTHA_STILL_TEXTURE, NAPHTHA_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("naphtha")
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
