package com.veteam.voluminousenergy.util;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.recipe.processor.BasicProcessor;
import com.veteam.voluminousenergy.tools.Config;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import java.util.List;

public class MultiFluidSlotWrapper implements IFluidHandler {
    List<VERelationalTank> tanks;
    VETileEntity tileEntity;

    public MultiFluidSlotWrapper(List<VERelationalTank> tanks, VETileEntity tileEntity) {
        this.tanks = tanks;
        this.tileEntity = tileEntity;
    }

    @Override
    public int getTanks() {
        return tanks.size();
    }

    @Nonnull
    @Override
    public FluidStack getFluidInTank(int tank) {

        if (tank < 0 || tank >= tanks.size())
            return FluidStack.EMPTY;
        return tanks.get(tank).getTank().getFluid();
    }

    @Override
    public int getTankCapacity(int tank) {
        if (tank < 0 || tank >= tanks.size())
            return 0;
        return this.tanks.get(tank).getTank().getCapacity();
    }

    @Override
    public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
        if (tank < 0 || tank >= tanks.size()) {
            return false;
        }
        VERelationalTank relationalTank = tanks.get(tank);
        return isSideEnabled(relationalTank) && acceptsFluid(tileEntity, relationalTank, stack);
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
        if (!(tileEntity.getRecipeProcessor() instanceof BasicProcessor basicProcessor)) {
            return relationalTank.getTank().isFluidValid(stack);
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
        return relationalTank.getTank().isFluidValid(stack);
    }

    @Override
    public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
        for (int tank = 0; tank < tanks.size(); tank++) {
            if (canFill(tank, resource)) {
                return fill(tank, resource, action);
            }
        }
        return 0;
    }

    /**
     * Fills only the given tank, following the same rules as {@link #fill(FluidStack, FluidAction)}.
     */
    public int fill(int tank, FluidStack resource, FluidAction action) {
        if (!canFill(tank, resource)) {
            return 0;
        }
        int filled = tanks.get(tank).getTank().fill(resource.copy(), action);
        if (action.execute() && filled > 0) {
            onTanksChanged();
        }
        return filled;
    }

    @Nonnull
    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        for (int tank = 0; tank < tanks.size(); tank++) {
            if (canDrain(tank, resource)) {
                return drain(tank, resource, action);
            }
        }
        return FluidStack.EMPTY;
    }

    /**
     * Drains only the given tank, following the same rules as {@link #drain(FluidStack, FluidAction)}.
     */
    public FluidStack drain(int tank, FluidStack resource, FluidAction action) {
        if (!canDrain(tank, resource)) {
            return FluidStack.EMPTY;
        }
        FluidStack drained = tanks.get(tank).getTank().drain(resource.copy(), action);
        if (action.execute() && !drained.isEmpty()) {
            onTanksChanged();
        }
        return drained;
    }

    @Nonnull
    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (VERelationalTank tank : tanks) {
            if (!isSideEnabled(tank) || !canDrainFrom(tank)) {
                continue;
            }
            if (tank.getTank().getFluidAmount() > 0) {
                FluidStack drained = tank.getTank().drain(maxDrain, action);
                if (action.execute() && !drained.isEmpty()) {
                    onTanksChanged();
                }
                return drained;
            }
        }
        return FluidStack.EMPTY;
    }

    /**
     * Fills only the given tank without notifying the tile, for transactional adapters that defer
     * notifications until root commit.
     */
    int fillWithoutNotify(int tank, FluidStack resource) {
        if (!canFill(tank, resource)) {
            return 0;
        }
        return tanks.get(tank).getTank().fill(resource.copy(), FluidAction.EXECUTE);
    }

    int fillWithoutNotify(FluidStack resource) {
        for (int tank = 0; tank < tanks.size(); tank++) {
            if (canFill(tank, resource)) {
                return fillWithoutNotify(tank, resource);
            }
        }
        return 0;
    }

    FluidStack drainWithoutNotify(int tank, FluidStack resource) {
        if (!canDrain(tank, resource)) {
            return FluidStack.EMPTY;
        }
        return tanks.get(tank).getTank().drain(resource.copy(), FluidAction.EXECUTE);
    }

    /**
     * Replaces the contents of the given tank without any checks, for restoring a snapshot.
     */
    public void setFluidInTank(int tank, FluidStack stack) {
        tanks.get(tank).getTank().setFluid(stack);
    }

    private boolean canFill(int tank, FluidStack resource) {
        if (tank < 0 || tank >= tanks.size()) {
            return false;
        }
        VERelationalTank relationalTank = tanks.get(tank);
        if (!isSideEnabled(relationalTank) || !acceptsFluid(tileEntity, relationalTank, resource)) {
            return false;
        }
        return relationalTank.getTank().isEmpty() || resource.is(relationalTank.getTank().getFluid().getFluid());
    }

    private boolean canDrain(int tank, FluidStack resource) {
        if (resource.isEmpty() || tank < 0 || tank >= tanks.size()) {
            return false;
        }
        VERelationalTank relationalTank = tanks.get(tank);
        if (!isSideEnabled(relationalTank) || !canDrainFrom(relationalTank)) {
            return false;
        }
        return resource.is(relationalTank.getTank().getFluid().getFluid());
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
