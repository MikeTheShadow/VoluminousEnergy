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

public class Ammonia {
    public static final Identifier AMMONIA_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/ammonia_still");
    public static final Identifier AMMONIA_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/ammonia_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid().noSound();

    public static FlowingFluid AMMONIA;
    public static VEFlowingFluidBlock AMMONIA_BLOCK;
    public static Item AMMONIA_BUCKET;

    public static FlowingFluid AmmoniaFluid() {
        AMMONIA = new VEFlowingGasFluid(Ammonia.PROPERTIES, () -> AMMONIA_BLOCK, Ammonia.TRAITS, 4);
        return AMMONIA;
    }

    public static VEFlowingFluidBlock FlowingAmmoniaBlock() {
        AMMONIA_BLOCK = new VEFlowingFluidBlock(AMMONIA, stdProp.setId(VERegistryHelper.currentBlockId()));
        return AMMONIA_BLOCK;
    }

    public static Item AmmoniaBucket() {
        AMMONIA_BUCKET = new BucketItem(AMMONIA, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return AMMONIA_BUCKET;
    }

    public static final VEFluidTraits TRAITS = new VEFluidTraits(VEFluidPhysics.GAS, -1, 0x00AFD6, AMMONIA_STILL_TEXTURE, AMMONIA_FLOWING_TEXTURE);

    public static final Fluid.Properties PROPERTIES = VEFlowingFluid.properties("ammonia")
            .adjacentPathType(PathType.WATER)
            .canDrown(true)
            .canExtinguish(false)
            .canHydrate(false)
            .canPushEntity(false)
            .lightEmission(0)
            .fallDistanceMultiplier(1.0F)
            .rarity(Rarity.COMMON)
            .supportsBoating(false)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY);
}
