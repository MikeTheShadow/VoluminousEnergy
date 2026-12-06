package com.veteam.voluminousenergy.recipe.processor;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.fluids.VEFluids;
import com.veteam.voluminousenergy.sounds.VESounds;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.util.VEAttachments;
import com.veteam.voluminousenergy.util.VERelationalTank;
import com.veteam.voluminousenergy.util.records.CounterLength;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public class AirCompressorProcessor implements AbstractRecipeProcessor {

    @Override
    public void tick(VETileEntity tile) {
        Level level = tile.getLevel();
        VERelationalTank tank = tile.getRelationalTank(0);
        int airMultiplier = countAirNeighbours(level, tile.getBlockPos());
        boolean working = tile.canConsumeEnergy() && airMultiplier > 0
                && tank.getTank().getFluidAmount() < tank.getTank().getCapacity();
        tile.setLit(working);
        if (!working) {
            return;
        }

        tile.consumeEnergy();
        int soundTick = tile.getData(VEAttachments.SOUND_TICK);
        if (++soundTick == 19) {
            soundTick = 0;
            level.playSound(null, tile.getBlockPos(), VESounds.AIR_COMPRESSOR, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        tile.setData(VEAttachments.SOUND_TICK, soundTick);

        CounterLength counterLength = tile.getData(VEAttachments.COUNTER_LENGTH);
        if (counterLength.counter() <= 0) {
            BasicProcessor.updateCounter(20, tile);
            counterLength = tile.getData(VEAttachments.COUNTER_LENGTH);
        }
        if (counterLength.counter() > 1) {
            tile.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(counterLength.counter() - 1, counterLength.length()));
            return;
        }

        addAirToTank(airMultiplier, tank);
        tile.markFluidInputDirty();
        tile.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(0, counterLength.length()));
        BasicProcessor.updateCounter(20, tile);
        tile.setChanged();
    }

    /**
     * The number of faces open to air of any kind, cave air and void air included.
     */
    private static int countAirNeighbours(Level level, BlockPos pos) {
        int airNeighbours = 0;
        for (Direction side : Direction.values()) {
            if (level.getBlockState(pos.relative(side)).isAir()) {
                airNeighbours++;
            }
        }
        return airNeighbours;
    }

    public void addAirToTank(int multiplier, VERelationalTank tank) {
        int amountToFill = Math.min(25 * multiplier, tank.getTank().getCapacity() - tank.getTank().getFluidAmount());
        tank.getTank().fill(new FluidStack(VEFluids.COMPRESSED_AIR_REG.get(), amountToFill),
                IFluidHandler.FluidAction.EXECUTE);
    }

    @Override
    public AbstractRecipeProcessor copy() {
        return new AirCompressorProcessor();
    }
}
