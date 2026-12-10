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

public class TreeSap {
    public static final Identifier TREE_SAP_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/tree_sap_still");
    public static final Identifier TREE_SAP_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/tree_sap_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();

    public static FlowingFluid TREE_SAP;
    public static VEFlowingFluidBlock TREE_SAP_BLOCK;
    public static Item TREE_SAP_BUCKET;

    public static FlowingFluid TreeSapFluid() {
        TREE_SAP = new VEFlowingFluid(TreeSap.properties, () -> TREE_SAP_BLOCK, TreeSap.traits);
        return TREE_SAP;
    }

    public static VEFlowingFluidBlock FlowingTreeSapBlock() {
        TREE_SAP_BLOCK = new VEFlowingFluidBlock(TREE_SAP, stdProp.setId(VERegistryHelper.currentBlockId()));
        return TREE_SAP_BLOCK;
    }

    public static Item TreeSapBucket() {
        TREE_SAP_BUCKET = new BucketItem(TREE_SAP, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return TREE_SAP_BUCKET;
    }


    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.STICKY, 1050, 0x5D430F, TREE_SAP_STILL_TEXTURE, TREE_SAP_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("tree_sap")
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