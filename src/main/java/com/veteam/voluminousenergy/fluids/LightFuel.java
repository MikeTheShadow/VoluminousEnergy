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

public class LightFuel {
    public static final Identifier LIGHT_FUEL_STILL_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/light_fuel_still");
    public static final Identifier LIGHT_FUEL_FLOWING_TEXTURE = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "block/fluids/light_fuel_flowing");

    public static Block.Properties stdProp = Block.Properties.of().setId(VERegistryHelper.currentBlockId()).noCollision().strength(100.0F).noLootTable().replaceable().pushReaction(PushReaction.POPPED).liquid().noSound();

    public static FlowingFluid LIGHT_FUEL;
    public static VEFlowingFluidBlock LIGHT_FUEL_BLOCK;
    public static Item LIGHT_FUEL_BUCKET;

    public static FlowingFluid LightFuelFluid() {
        LIGHT_FUEL = new VEFlowingGasFluid(LightFuel.properties, () -> LIGHT_FUEL_BLOCK, LightFuel.traits, 4);
        return LIGHT_FUEL;
    }

    public static VEFlowingFluidBlock FlowingLightFuelBlock() {
        LIGHT_FUEL_BLOCK = new VEFlowingFluidBlock(LIGHT_FUEL, stdProp.setId(VERegistryHelper.currentBlockId()));
        return LIGHT_FUEL_BLOCK;
    }

    public static Item LightFuelBucket() {
        LIGHT_FUEL_BUCKET = new BucketItem(LIGHT_FUEL, new Item.Properties().setId(VERegistryHelper.currentItemId()).craftRemainder(Items.BUCKET).stacksTo(1));
        return LIGHT_FUEL_BUCKET;
    }


    public static final VEFluidTraits traits = new VEFluidTraits(VEFluidPhysics.GAS, 0, 0xAFB05A, LIGHT_FUEL_STILL_TEXTURE, LIGHT_FUEL_FLOWING_TEXTURE);

    public static final Fluid.Properties properties = VEFlowingFluid.properties("light_fuel")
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

