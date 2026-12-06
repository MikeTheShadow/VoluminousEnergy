package com.veteam.voluminousenergy.recipe.processor;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.sounds.VESounds;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.util.VEAttachments;
import com.veteam.voluminousenergy.util.VERelationalTank;
import com.veteam.voluminousenergy.util.records.FluidPumpData;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.Optional;

import static com.veteam.voluminousenergy.blocks.tiles.VETileEntity.DEFAULT_TANK_CAPACITY;

public class PumpTileProcessor implements AbstractRecipeProcessor {

    int lX;
    int lY;
    int lZ;
    boolean init = false;
    Fluid pumpingFluid;

    @Override
    public void tick(VETileEntity tile) {
        Level level = tile.getLevel();
        if (!init && !start(tile, level)) {
            tile.setLit(false);
            return;
        }

        if (tile.getBlockPos().getY() + lY < level.getMinBuildHeight()) {
            tile.setLit(false);
            return;
        }

        if (!tile.canConsumeEnergy()) {
            tile.setLit(false);
            return;
        }
        VERelationalTank fluidTank = tile.getRelationalTank(0);
        FluidStack currentTankFluid = fluidTank.getTank().getFluid();
        boolean tankCanAccept = fluidTank.getTank().getFluidAmount() + 1000 <= DEFAULT_TANK_CAPACITY
                && (currentTankFluid.isEmpty() || pumpingFluid.isSame(currentTankFluid.getFluid()));

        if (tankCanAccept) {
            tile.setLit(true);
            for (int i = 0; i < Config.PUMP_CHECK_CYCLES_PER_TICK.get(); i++) {
                if (fluidPumpMethod(tile)) {
                    tile.consumeEnergy();
                    break;
                }
                if (tile.getBlockPos().getY() + lY < level.getMinBuildHeight()) {
                    tile.setLit(false);
                    break;
                }
            }
            tile.setChanged();

            int soundTick = tile.getData(VEAttachments.SOUND_TICK);
            if (++soundTick == 19) {
                soundTick = 0;
                tile.getLevel().playSound(null,
                        tile.getBlockPos(), VESounds.AIR_COMPRESSOR, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            tile.setData(VEAttachments.SOUND_TICK, soundTick);
        } else {
            tile.setLit(false);
        }
    }

    /**
     * Resumes the saved scan, or starts one on the fluid source directly below the pump. Returns false
     * while there is nothing to pump yet, so a pump placed over air starts once a source appears.
     */
    private boolean start(VETileEntity tile, Level level) {
        Optional<FluidPumpData> data = tile.getExistingData(VEAttachments.FLUID_PUMP);
        if (data.isPresent() && data.get().fluid() != Fluids.EMPTY) {
            FluidPumpData saved = data.get();
            this.pumpingFluid = saved.fluid();
            this.lX = saved.x();
            this.lY = saved.y();
            this.lZ = saved.z();
        } else {
            BlockState belowState = level.getBlockState(tile.getBlockPos().below());
            FluidState below = belowState.getFluidState();
            if (!(belowState.getBlock() instanceof LiquidBlock) || !below.isSource()) {
                return false;
            }
            this.pumpingFluid = below.getType();
            tile.setData(VEAttachments.FLUID_PUMP, new FluidPumpData(0, 0, 0, this.pumpingFluid));
        }
        this.init = true;
        return true;
    }

    public boolean fluidPumpMethod(VETileEntity tile) {
        Level level = tile.getLevel();
        if (lX < 22) {
            lX++;
        } else if (lZ < 22) {
            lZ++;
            lX = -22;
        } else if (tile.getBlockPos().offset(0, lY, 0).getY() > level.getMinBuildHeight()) {
            lY--;
            lX = -22;
            lZ = -22;
        } else {
            lY--;
            tile.setData(VEAttachments.FLUID_PUMP, new FluidPumpData(lX, lY, lZ, pumpingFluid));
            return false;
        }
        return pumpAt(tile, level, tile.getBlockPos().offset(lX, lY, lZ));
    }

    /**
     * Pumps a source block of the pumped fluid. Waterlogged blocks are left alone, because removing
     * their water would replace the whole block.
     */
    private boolean pumpAt(VETileEntity tile, Level level, BlockPos checkPos) {
        if (!level.isLoaded(checkPos)) {
            return false;
        }
        BlockState state = level.getBlockState(checkPos);
        FluidState fluidState = state.getFluidState();
        if (!(state.getBlock() instanceof LiquidBlock) || !fluidState.isSource() || !pumpingFluid.isSame(fluidState.getType())) {
            return false;
        }
        addFluidToTank(tile, pumpingFluid);
        return true;
    }

    void addFluidToTank(VETileEntity tile, Fluid fluid) {
        tile.getLevel().setBlockAndUpdate(tile.getBlockPos().offset(lX, lY, lZ), Blocks.AIR.defaultBlockState());
        tile.getRelationalTank(0).getTank()
            .fill(new FluidStack(fluid, 1000), IFluidHandler.FluidAction.EXECUTE);
        tile.setData(VEAttachments.FLUID_PUMP, new FluidPumpData(lX, lY, lZ, fluid));
        tile.setChanged();
        tile.markFluidInputDirty();
    }

    @Override
    public AbstractRecipeProcessor copy() {
        return new PumpTileProcessor();
    }
}
