package com.veteam.voluminousenergy.recipe.processor;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.blocks.tiles.inventory.VEItemStackHandler;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.items.data.CombustibleFluidsData;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.sounds.VESounds;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.util.VEAttachments;
import com.veteam.voluminousenergy.util.VEDataComponents;
import com.veteam.voluminousenergy.util.records.CounterLength;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public class GasFiredFurnaceProcessor extends BasicProcessor {

    private RecipeHolder<SmeltingRecipe> furnaceRecipe;
    private RecipeHolder<BlastingRecipe> blastingRecipe;
    private boolean fueledThisTick;

    @Override
    public void tick(VETileEntity tile) {
        if (isRecipeDirty()) {
            if (validateRecipe(tile))
                this.setRecipeReady(true);
            this.setRecipeDirty(false);
        }

        CounterLength fuelCounterLength = tile.getData(VEAttachments.FUEL_COUNTER_LENGTH);
        int fuelCounter = fuelCounterLength.counter();
        this.fueledThisTick = fuelCounter > 0;
        if (fuelCounter > 0) {
            fuelCounter--;
            tile.setData(VEAttachments.FUEL_COUNTER_LENGTH, new CounterLength(fuelCounter, fuelCounterLength.length()));
        }

        tile.setLit(fuelCounter > 0);

        if (!isRecipeReady())
            return;

        super.tick(tile);
    }

    @Override
    protected boolean canCompleteFinalTick(VETileEntity tile) {
        return fueledThisTick || processRecipe(tile);
    }

    @Override
    protected void onFinalTickStalled(VETileEntity tile) {
        tile.setLit(tile.getData(VEAttachments.FUEL_COUNTER_LENGTH).counter() > 0);
    }

    @Override
    public boolean processRecipe(VETileEntity tile) {

        CounterLength fuelCounterLength = tile.getData(VEAttachments.FUEL_COUNTER_LENGTH);

        int fuelCounter = fuelCounterLength.counter();
        int fuelLength = fuelCounterLength.length();

        FluidStack fuel = tile.getFluidStackFromTank(0);

        // Gas processing
        if (fuelCounter <= 0) {
            if (!fuel.is(Fluids.EMPTY) && fuel.getAmount() >= 250) {
                // Read before draining, which empties this stack when 250 mB or less is left.
                int energyPerTick = CombustibleFluidsData.getEnergyPerTick(fuel);
                if (energyPerTick <= 0) {
                    return false;
                }
                tile.getRelationalTank(0).getTank().drain(250, IFluidHandler.FluidAction.EXECUTE);
                fuelCounter = 400 * energyPerTick / 4;
                VEItemStackHandler inventory = tile.getInventory();
                ItemStack upgradeItem = inventory.getStackInSlot(4);
                if (upgradeItem.getCount() > 0 && upgradeItem.getItem() == VEItems.QUARTZ_MULTIPLIER.get()) {
                    fuelCounter = fuelCounter / (upgradeItem.getCount() * upgradeItem.getCount());
                } else if (!upgradeItem.isEmpty() && upgradeItem.has(VEDataComponents.MULTIPLIER_DATA)) {
                    Float multiplier = upgradeItem.get(VEDataComponents.MULTIPLIER_DATA);
                    multiplier = multiplier / 0.5F > 1 ? 1 : multiplier / 0.5F;
                    fuelCounter = (int) (fuelCounter * multiplier);
                }
                fuelCounter = Math.max(1, fuelCounter);
                fuelLength = fuelCounter;
                tile.setData(VEAttachments.FUEL_COUNTER_LENGTH, new CounterLength(fuelCounter, fuelLength));
                tile.setLit(true);
                tile.setChanged();
            } else {
                return false;
            }
        }

        int soundTick = tile.getData(VEAttachments.SOUND_TICK);
        if (++soundTick == 19) {
            soundTick = 0;
            tile.getLevel().playSound(null, tile.getBlockPos(), VESounds.GENERAL_MACHINE_NOISE,
                    SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        tile.setData(VEAttachments.SOUND_TICK, soundTick);
        return true;
    }

    @Override
    public boolean validateRecipe(VETileEntity tile) {
        Level level = tile.getLevel();
        SingleRecipeInput input = new SingleRecipeInput(tile.getInventory().getStackInSlot(2).copy());
        RecipeHolder<?> previous = blastingRecipe != null ? blastingRecipe : furnaceRecipe;
        blastingRecipe = ((ServerLevel) level).recipeAccess().getRecipeFor(RecipeType.BLASTING, input, level).orElse(null);
        furnaceRecipe = blastingRecipe != null ? null : ((ServerLevel) level).recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level).orElse(null);
        RecipeHolder<?> current = blastingRecipe != null ? blastingRecipe : furnaceRecipe;

        if (current == null) {
            tile.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(0, 0));
            tile.setLit(tile.getData(VEAttachments.FUEL_COUNTER_LENGTH).counter() > 0);
            this.setRecipeReady(false);
            return false;
        }
        // A different input starts over; a processor freshly loaded from a save has no previous recipe
        // and keeps the saved progress.
        if (previous != null && !previous.id().equals(current.id())) {
            tile.setData(VEAttachments.COUNTER_LENGTH, new CounterLength(0, 0));
        }
        // Blasting results take as long as in a vanilla furnace, twice the blasting recipe's time.
        int cookTime = blastingRecipe != null ? 2 * blastingRecipe.value().cookingTime() : furnaceRecipe.value().cookingTime();
        updateCounter(cookTime, tile);
        return true;
    }

    @Override
    public boolean completeRecipe(VETileEntity tile) {
        if (blastingRecipe != null) {
            boolean completed = createOutput(tile, blastingRecipe);
            if (completed) tile.recordRecipeUsed(blastingRecipe);
            return completed;
        } else if (furnaceRecipe != null) {
            boolean completed = createOutput(tile, furnaceRecipe);
            if (completed) tile.recordRecipeUsed(furnaceRecipe);
            return completed;
        }
        throw new IllegalStateException("Unable to complete a recipe as none were selected");
    }

    private boolean createOutput(VETileEntity tile, RecipeHolder<? extends Recipe<SingleRecipeInput>> recipeHolder) {
        Recipe<SingleRecipeInput> recipe = recipeHolder.value();
        SingleRecipeInput input = new SingleRecipeInput(tile.getInventory().getStackInSlot(2).copy());
        if (!canInsertIntoResult(recipe, input, tile.getInventory().getStackInSlot(3))) {
            return false;
        }
        tile.getInventory().extractItem(2, 1, false);
        ItemStack output = recipe.assemble(input).copy();
        tile.getInventory().insertItem(3, output, false);
        return true;
    }

    boolean canInsertIntoResult(Recipe<SingleRecipeInput> recipe, SingleRecipeInput input, ItemStack currentStack) {
        ItemStack result = recipe.assemble(input);
        if (!currentStack.isEmpty() && !ItemStack.isSameItemSameComponents(result, currentStack))
            return false;
        return result.getCount() + currentStack.getCount() <= result.getMaxStackSize();
    }

    @Override
    public AbstractRecipeProcessor copy() {
        return new GasFiredFurnaceProcessor();
    }
}
