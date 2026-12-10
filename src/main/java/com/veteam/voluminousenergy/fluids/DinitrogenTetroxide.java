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

public class DinitrogenTetroxide {
    public static final Identifier DINITROGEN_TETROXIDE_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/dinitrogen_tetroxide_still");
    public static final Identifier DINITROGEN_TETROXIDE_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/dinitrogen_tetroxide_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();

    public static FlowingFluid DINITROGEN_TETROXIDE;
    public static VEFlowingFluidBlock DINITROGEN_TETROXIDE_BLOCK;
    public static Item DINITROGEN_TETROXIDE_BUCKET;

    public static FlowingFluid DinitrogenTetroxideFluid() {
        DINITROGEN_TETROXIDE = new VEFlowingFluid(DinitrogenTetroxide.properties, () -> DINITROGEN_TETROXIDE_BLOCK, DinitrogenTetroxide.traits);
        return DINITROGEN_TETROXIDE;
    }

    public static VEFlowingFluidBlock FlowingDinitrogenTetroxideBlock() {
        DINITROGEN_TETROXIDE_BLOCK = new VEFlowingFluidBlock(DINITROGEN_TETROXIDE, stdProp.setId(VERegistryHelper.currentBlockId()));
        return DINITROGEN_TETROXIDE_BLOCK;
    }

    public static Item DinitrogenTetroxideBucket() {
        DINITROGEN_TETROXIDE_BUCKET = new BucketItem(DINITROGEN_TETROXIDE, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return DINITROGEN_TETROXIDE_BUCKET;
    }


    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.THIN, 1440, 0x8496E9, DINITROGEN_TETROXIDE_STILL_TEXTURE, DINITROGEN_TETROXIDE_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("dinitrogen_tetroxide")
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
