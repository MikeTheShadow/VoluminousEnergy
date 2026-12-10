package com.veteam.voluminousenergy.fluids.flowingFluidSource;

import com.veteam.voluminousenergy.fluids.VEFlowingFluid;
import com.veteam.voluminousenergy.fluids.VEFluidTraits;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;

import java.util.function.Supplier;

public class CrudeOilFlowingFluid extends VEFlowingFluid {
    public CrudeOilFlowingFluid(Fluid.Properties properties, Supplier<? extends LiquidBlock> block, VEFluidTraits traits) {
        super(properties, block, traits);
    }

    @Override
    public int getTickDelay(LevelReader worldReader) {
        return 20;
    }
}
