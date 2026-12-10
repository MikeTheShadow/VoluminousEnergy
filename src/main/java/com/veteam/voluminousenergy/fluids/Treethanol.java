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

public class Treethanol {
    public static final Identifier TREETHANOL_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/treethanol_still");
    public static final Identifier TREETHANOL_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/treethanol_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();

    public static FlowingFluid TREETHANOL;
    public static VEFlowingFluidBlock TREETHANOL_BLOCK;
    public static Item TREETHANOL_BUCKET;

    public static FlowingFluid TreethanolFluid() {
        TREETHANOL = new VEFlowingFluid(Treethanol.properties, () -> TREETHANOL_BLOCK, Treethanol.traits);
        return TREETHANOL;
    }

    public static VEFlowingFluidBlock FlowingTreethanolBlock() {
        TREETHANOL_BLOCK = new VEFlowingFluidBlock(TREETHANOL, stdProp.setId(VERegistryHelper.currentBlockId()));
        return TREETHANOL_BLOCK;
    }

    public static Item TreethanolBucket() {
        TREETHANOL_BUCKET = new BucketItem(TREETHANOL, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return TREETHANOL_BUCKET;
    }

    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.THIN, 789, 0xBB9962, TREETHANOL_STILL_TEXTURE, TREETHANOL_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("treethanol")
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