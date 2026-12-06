package com.veteam.voluminousenergy.util;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.recipe.processor.BasicProcessor;
import com.veteam.voluminousenergy.tools.Config;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.List;

/**
 * The view of a machine's tanks from one side. Only enabled tanks fill or drain, output tanks refuse
 * filling, and input tanks drain only when {@code Allow Extraction from Input Tanks} is on. A fill
 * without a tank index goes only to the first tank that accepts it, so one fluid never overflows into
 * a second input tank, while a drain without a tank index spans every tank holding the fluid.
 */
public class MultiFluidSlotWrapper implements ResourceHandler<FluidResource> {
    List<VERelationalTank> tanks;
    VETileEntity tileEntity;
    private final SnapshotJournal<Boolean> changeJournal = new SnapshotJournal<>() {
        @Override
        protected Boolean createSnapshot() {
            return Boolean.FALSE;
        }

        @Override
        protected void revertToSnapshot(Boolean snapshot) {
        }

        @Override
        protected void onRootCommit(Boolean originalState) {
            onTanksChanged();
        }
    };

    public MultiFluidSlotWrapper(List<VERelationalTank> tanks, VETileEntity tileEntity) {
        this.tanks = tanks;
        this.tileEntity = tileEntity;
    }

    @Override
    public int size() {
        return tanks.size();
    }

    @Override
    public FluidResource getResource(int tank) {
        if (tank < 0 || tank >= tanks.size())
            return FluidResource.EMPTY;
        return tanks.get(tank).getTank().getResource(0);
    }

    @Override
    public long getAmountAsLong(int tank) {
        if (tank < 0 || tank >= tanks.size())
            return 0;
        return tanks.get(tank).getTank().getFluidAmount();
    }

    @Override
    public long getCapacityAsLong(int tank, FluidResource resource) {
        if (tank < 0 || tank >= tanks.size())
            return 0;
        return this.tanks.get(tank).getTank().getCapacity();
    }

    @Override
    public boolean isValid(int tank, FluidResource resource) {
        if (tank < 0 || tank >= tanks.size()) {
            return false;
        }
        VERelationalTank relationalTank = tanks.get(tank);
        return isSideEnabled(relationalTank) && acceptsFluid(tileEntity, relationalTank, resource.toStack(1));
    }

    /**
     * Whether a pipe or a bucket may put the fluid into the tank: never into an output tank, and into
     * a recipe-driven tank only when a recipe the machine could run takes the fluid there.
     */
    public static boolean acceptsFluid(VETileEntity tileEntity, VERelationalTank relationalTank, FluidStack stack) {
        if (relationalTank.getTankType() == TankType.OUTPUT) {
            return false;
        }
        if (relationalTank.isAllowAny()) {
            return true;
        }
        if (relationalTank.getValidator() != null) {
            return relationalTank.getValidator().validateFluid(stack, tileEntity);
        }
        FluidResource resource = FluidResource.of(stack);
        if (!(tileEntity.getRecipeProcessor() instanceof BasicProcessor basicProcessor)) {
            return relationalTank.getTank().isValid(0, resource);
        }

        int recipePos = relationalTank.getRecipePos();
        List<VERecipe> recipes = basicProcessor.getPotentialRecipes();
        if (basicProcessor.isRecipeDirty() || recipes.isEmpty()) {
            recipes = VERecipe.getPotentialRecipes(tileEntity);
        }
        for (VERecipe recipe : recipes) {
            if (recipePos < recipe.getFluidIngredients().size() && recipe.getFluidIngredient(recipePos).test(stack)) {
                return true;
            }
        }
        // A tank that no recipe has a fluid ingredient for, such as the Combustion Generator's oxidizer
        // tank, accepts whatever the tank itself accepts.
        for (VERecipe recipe : VERecipe.getCachedRecipes(tileEntity.getRecipeType())) {
            if (recipePos < recipe.getFluidIngredients().size()) {
                return false;
            }
        }
        return relationalTank.getTank().isValid(0, resource);
    }

    @Override
    public int insert(int tank, FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (!canFill(tank, resource)) {
            return 0;
        }
        int inserted = tanks.get(tank).getTank().insert(0, resource, amount, transaction);
        if (inserted > 0) {
            changeJournal.updateSnapshots(transaction);
        }
        return inserted;
    }

    @Override
    public int insert(FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        for (int tank = 0; tank < tanks.size(); tank++) {
            if (canFill(tank, resource)) {
                return insert(tank, resource, amount, transaction);
            }
        }
        return 0;
    }

    @Override
    public int extract(int tank, FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (!canDrain(tank, resource)) {
            return 0;
        }
        int extracted = tanks.get(tank).getTank().extract(0, resource, amount, transaction);
        if (extracted > 0) {
            changeJournal.updateSnapshots(transaction);
        }
        return extracted;
    }

    private boolean canFill(int tank, FluidResource resource) {
        if (tank < 0 || tank >= tanks.size()) {
            return false;
        }
        VERelationalTank relationalTank = tanks.get(tank);
        if (!isSideEnabled(relationalTank) || !acceptsFluid(tileEntity, relationalTank, resource.toStack(1))) {
            return false;
        }
        VEFluidTank fluidTank = relationalTank.getTank();
        return fluidTank.isEmpty() || resource.equals(fluidTank.getResource(0));
    }

    private boolean canDrain(int tank, FluidResource resource) {
        if (tank < 0 || tank >= tanks.size()) {
            return false;
        }
        VERelationalTank relationalTank = tanks.get(tank);
        if (!isSideEnabled(relationalTank) || !canDrainFrom(relationalTank)) {
            return false;
        }
        return resource.equals(relationalTank.getTank().getResource(0));
    }

    private static boolean isSideEnabled(VERelationalTank tank) {
        return tank.getSideStatus() || tank.isIgnoreDirection();
    }

    private static boolean canDrainFrom(VERelationalTank tank) {
        return Config.ALLOW_EXTRACTION_FROM_INPUT_TANKS.get() || tank.getTankType() == TankType.OUTPUT || tank.getTankType() == TankType.BOTH;
    }

    void onTanksChanged() {
        if (tileEntity.getRecipeProcessor() instanceof BasicProcessor basicProcessor) {
            basicProcessor.markRecipeDirty();
        }
        tileEntity.markFluidInputDirty();
        tileEntity.setChanged();
    }

    public void addRelationalTank(VERelationalTank tank) {
        tanks.add(tank);
    }

    public void removeRelationalTank(VERelationalTank tank) {
        tanks.remove(tank);
    }
}
