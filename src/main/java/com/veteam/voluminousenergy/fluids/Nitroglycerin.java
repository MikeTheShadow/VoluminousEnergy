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

public class Nitroglycerin {
    public static final Identifier NITROGLYCERIN_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/nitroglycerin_still");
    public static final Identifier NITROGLYCERIN_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/nitroglycerin_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();

    public static FlowingFluid NITROGLYCERIN;
    public static VEFlowingFluidBlock NITROGLYCERIN_BLOCK;
    public static Item NITROGLYCERIN_BUCKET;

    public static FlowingFluid NitroglycerinFluid() {
        NITROGLYCERIN = new VEFlowingFluid(Nitroglycerin.properties, () -> NITROGLYCERIN_BLOCK, Nitroglycerin.traits);
        return NITROGLYCERIN;
    }

    public static VEFlowingFluidBlock FlowingNitroglycerinBlock() {
        NITROGLYCERIN_BLOCK = new VEFlowingFluidBlock(NITROGLYCERIN, stdProp.setId(VERegistryHelper.currentBlockId()));
        return NITROGLYCERIN_BLOCK;
    }

    public static Item NitroglycerinBucket() {
        NITROGLYCERIN_BUCKET = new BucketItem(NITROGLYCERIN, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return NITROGLYCERIN_BUCKET;
    }


    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.SYRUPY, 1600, 0x544C75, NITROGLYCERIN_STILL_TEXTURE, NITROGLYCERIN_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("nitroglycerin")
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

