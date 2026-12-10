package com.veteam.voluminousenergy.fluids;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.fluids.flowingFluidBlocks.FumingAcidFlowingFluidBlock;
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

public class WhiteFumingNitricAcid {
    public static final Identifier WFNA_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/wfna_still");
    public static final Identifier WFNA_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/wfna_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid();
    public static final float ACID_STRENGTH = 1.25F;
    ;

    public static FlowingFluid WHITE_FUMING_NITRIC_ACID;
    public static FumingAcidFlowingFluidBlock WHITE_FUMING_NITRIC_ACID_BLOCK;
    public static Item WHITE_FUMING_NITRIC_ACID_BUCKET;

    public static FlowingFluid WhiteFumingNitricAcidFluid() {
        WHITE_FUMING_NITRIC_ACID = new VEFlowingFluid(WhiteFumingNitricAcid.properties, () -> WHITE_FUMING_NITRIC_ACID_BLOCK, WhiteFumingNitricAcid.traits);
        return WHITE_FUMING_NITRIC_ACID;
    }

    public static FumingAcidFlowingFluidBlock FlowingWhiteFumingNitricAcidBlock() {
        WHITE_FUMING_NITRIC_ACID_BLOCK = new FumingAcidFlowingFluidBlock(WHITE_FUMING_NITRIC_ACID, stdProp.setId(VERegistryHelper.currentBlockId()), ACID_STRENGTH);
        return WHITE_FUMING_NITRIC_ACID_BLOCK;
    }

    public static Item WhiteFumingNitricAcidBucket() {
        WHITE_FUMING_NITRIC_ACID_BUCKET = new BucketItem(WHITE_FUMING_NITRIC_ACID, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return WHITE_FUMING_NITRIC_ACID_BUCKET;
    }


    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.WATERY, 1510, 0xC7C7C7, WFNA_STILL_TEXTURE, WFNA_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("white_fuming_nitric_acid")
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