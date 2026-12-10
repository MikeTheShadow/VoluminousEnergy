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

public class Hydrogen {
    public static final Identifier HYDROGEN_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/hydrogen_still");
    public static final Identifier HYDROGEN_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/hydrogen_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid().noSound();

    public static FlowingFluid HYDROGEN;
    public static VEFlowingFluidBlock HYDROGEN_BLOCK;
    public static Item HYDROGEN_BUCKET;

    public static FlowingFluid HydrogenFluid() {
        HYDROGEN = new VEFlowingGasFluid(Hydrogen.properties, () -> HYDROGEN_BLOCK, Hydrogen.traits, 4);
        return HYDROGEN;
    }

    public static VEFlowingFluidBlock FlowingHydrogenBlock() {
        HYDROGEN_BLOCK = new VEFlowingFluidBlock(HYDROGEN, stdProp.setId(VERegistryHelper.currentBlockId()));
        return HYDROGEN_BLOCK;
    }

    public static Item HydrogenBucket() {
        HYDROGEN_BUCKET = new BucketItem(HYDROGEN, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return HYDROGEN_BUCKET;
    }

    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.GAS, -1, 0x07237E, HYDROGEN_STILL_TEXTURE, HYDROGEN_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("hydrogen")
            .adjacentPathType(PathType.LAVA)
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
