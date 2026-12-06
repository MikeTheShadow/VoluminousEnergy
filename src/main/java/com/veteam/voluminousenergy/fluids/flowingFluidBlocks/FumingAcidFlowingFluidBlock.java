package com.veteam.voluminousenergy.fluids.flowingFluidBlocks;

import com.veteam.voluminousenergy.tools.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * An acid that is also a strong oxidizer: besides its acid damage it sets entities in it on fire.
 */
public class FumingAcidFlowingFluidBlock extends AcidFlowingFluidBlock {
    private static final int REFRESH_MARGIN_TICKS = 20;

    public FumingAcidFlowingFluidBlock(FlowingFluid flowingFluid, Properties properties, float acidStrength) {
        super(flowingFluid, properties, acidStrength);
    }

    @Override
    protected void entityInside(BlockState state, Level worldIn, BlockPos pos, Entity entityIn, InsideBlockEffectApplier insideBlockEffectApplier, boolean movingBlock) {
        super.entityInside(state, worldIn, pos, entityIn, insideBlockEffectApplier, movingBlock);
        int duration = Config.ACID_FIRE_DURATION.get();
        if (worldIn.isClientSide() || duration <= 0 || entityIn.fireImmune() || !entityIn.isAlive()) {
            return;
        }
        // Keep fire ticks off multiples of 20 while inside the acid so Entity.baseTick() does not
        // deal onFire damage on the tick invulnerability expires and replace the acid death message.
        int targetTicks = duration % REFRESH_MARGIN_TICKS == 0
                ? (duration == REFRESH_MARGIN_TICKS ? duration + 1 : duration - 1)
                : duration;
        int current = entityIn.getRemainingFireTicks();
        if (current >= targetTicks) {
            if (current % REFRESH_MARGIN_TICKS == 0) {
                entityIn.setRemainingFireTicks(current - 1);
            }
        } else if (current <= 0 || current % REFRESH_MARGIN_TICKS == 0
                || current <= targetTicks - REFRESH_MARGIN_TICKS) {
            entityIn.setRemainingFireTicks(targetTicks);
        }
    }

    public void animateTick(BlockState stateIn, Level worldIn, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0) {
            worldIn.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, (double) pos.getX() + 0.5D + random.nextDouble() / 3.0D * (double) (random.nextBoolean() ? 1 : -1), (double) pos.getY() + random.nextDouble() + random.nextDouble(), (double) pos.getZ() + 0.5D + random.nextDouble() / 3.0D * (double) (random.nextBoolean() ? 1 : -1), 0.0D, 0.07D, 0.0D);
        }
    }
}
