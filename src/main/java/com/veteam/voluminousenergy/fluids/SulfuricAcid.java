package com.veteam.voluminousenergy.fluids;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.fluids.flowingFluidBlocks.AcidFlowingFluidBlock;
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

public class SulfuricAcid {
    public static final Identifier SULFURIC_ACID_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/sulfuric_acid_still");
    public static final Identifier SULFURIC_ACID_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/sulfuric_acid_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();
    public static final float ACID_STRENGTH = 1.0F;

    public static FlowingFluid SULFURIC_ACID;
    public static AcidFlowingFluidBlock SULFURIC_ACID_BLOCK;
    public static Item SULFURIC_ACID_BUCKET;

    public static FlowingFluid SulfuricAcidFluid() {
        SULFURIC_ACID = new VEFlowingFluid(SulfuricAcid.properties, () -> SULFURIC_ACID_BLOCK, SulfuricAcid.traits);
        return SULFURIC_ACID;
    }

    public static AcidFlowingFluidBlock FlowingSulfuricAcidBlock() {
        SULFURIC_ACID_BLOCK = new AcidFlowingFluidBlock(SULFURIC_ACID, stdProp.setId(VERegistryHelper.currentBlockId()), ACID_STRENGTH);
        return SULFURIC_ACID_BLOCK;
    }

    public static Item SulfuricAcidBucket() {
        SULFURIC_ACID_BUCKET = new BucketItem(SULFURIC_ACID, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return SULFURIC_ACID_BUCKET;
    }


    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.SYRUPY, 1830, 0xDDDE9A, SULFURIC_ACID_STILL_TEXTURE, SULFURIC_ACID_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("sulfuric_acid")
            .adjacentPathType(PathType.FIRE)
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