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

public class NaturalGas {
    public static final Identifier NATURAL_GAS_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/natural_gas_still");
    public static final Identifier NATURAL_GAS_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/natural_gas_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid().noSound();

    public static FlowingFluid NATURAL_GAS;
    public static VEFlowingFluidBlock NATURAL_GAS_BLOCK;
    public static Item NATURAL_GAS_BUCKET;

    public static FlowingFluid NaturalGasFluid() {
        NATURAL_GAS = new VEFlowingGasFluid(NaturalGas.properties, () -> NATURAL_GAS_BLOCK, NaturalGas.traits, 4);
        return NATURAL_GAS;
    }

    public static VEFlowingFluidBlock FlowingNaturalGasBlock() {
        NATURAL_GAS_BLOCK = new VEFlowingFluidBlock(NATURAL_GAS, stdProp.setId(VERegistryHelper.currentBlockId()));
        return NATURAL_GAS_BLOCK;
    }

    public static Item NaturalGasBucket() {
        NATURAL_GAS_BUCKET = new BucketItem(NATURAL_GAS, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return NATURAL_GAS_BUCKET;
    }

    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.GAS, -1, 0x7F3596, NATURAL_GAS_STILL_TEXTURE, NATURAL_GAS_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("natural_gas")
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
