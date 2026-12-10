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

public class Oxygen {
    public static final Identifier OXYGEN_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/oxygen_still");
    public static final Identifier OXYGEN_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/oxygen_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid().noSound();

    public static FlowingFluid OXYGEN;
    public static VEFlowingFluidBlock OXYGEN_BLOCK;
    public static Item OXYGEN_BUCKET;

    public static FlowingFluid OxygenFluid() {
        OXYGEN = new VEFlowingGasFluid(Oxygen.properties, () -> OXYGEN_BLOCK, Oxygen.traits, 4);
        return OXYGEN;
    }

    public static VEFlowingFluidBlock FlowingOxygenBlock() {
        OXYGEN_BLOCK = new VEFlowingFluidBlock(OXYGEN, stdProp.setId(VERegistryHelper.currentBlockId()));
        return OXYGEN_BLOCK;
    }

    public static Item OxygenBucket() {
        OXYGEN_BUCKET = new BucketItem(OXYGEN, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return OXYGEN_BUCKET;
    }

    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.GAS, 0, 0xA5BCBC, OXYGEN_STILL_TEXTURE, OXYGEN_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("oxygen")
            .adjacentPathType(PathType.LAVA)
            .canDrown(false)
            .canExtinguish(false)
            .canHydrate(false)
            .canPushEntity(false)
            .lightEmission(0)
            .fallDistanceMultiplier(1.0F)
            .rarity(Rarity.COMMON)
            .supportsBoating(false)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY);
}