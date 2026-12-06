package com.veteam.voluminousenergy.recipe.processor;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.blocks.tiles.inventory.VEItemStackHandler;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.recipe.parser.BasicParser;
import com.veteam.voluminousenergy.sounds.VESounds;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.tools.energy.VEEnergyStorage;
import com.veteam.voluminousenergy.util.VEAttachments;
import com.veteam.voluminousenergy.util.VEDataComponents;
import com.veteam.voluminousenergy.util.records.CounterLength;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class BasicProcessor implements AbstractRecipeProcessor {

    private static final float[] QUARTZ_MULTIPLIER_RATIOS = {0.775F, 0.55F, 0.325F, 0.025F};

    SoundEvent soundEvent = VESounds.GENERAL_MACHINE_NOISE;

    VERecipe selectedRecipe = null;
    List<VERecipe> potentialRecipes = new ArrayList<>();

    private boolean isRecipeDirty = true;
    private boolean isRecipeReady = false;

    public BasicProcessor() {

    }

    public BasicProcessor(SoundEvent event) {
        soundEvent = event;
    }

    @Override
    public void tick(VETileEntity tile) {

        if (isRecipeDirty()) {
            if (validateRecipe(tile))
                this.setRecipeReady(true);
            this.isRecipeDirty = false;
        }

        if (!isRecipeReady())
            return;

        CounterLength currentTick = tile.getData(VEAttachments.COUNTER_LENGTH);

        if (currentTick.counter() > 1) {
            if (processRecipe(tile)) {
                tickCounter(tile, currentTick);
            }
        } else if (canCompleteFinalTick(tile) && completeRecipe(tile)) {
            tile.consumeEnergy();
            this.markRecipeDirty();
            this.setRecipeReady(false);
            tile.markFluidInputDirty();
            tickCounter(tile, currentTick);
        } else {
            onFinalTickStalled(tile);
        }
    }

    protected boolean canCompleteFinalTick(VETileEntity tile) {
        return tile.canConsumeEnergy();
    }

    protected void onFinalTickStalled(VETileEntity tile) {
        tile.setLit(false);
    }

    void tickCounter(VETileEntity tile,CounterLength currentTick) {
        CounterLength nextTick = new CounterLength(currentTick.counter() - 1, currentTick.length());
        tile.setData(VEAttachments.COUNTER_LENGTH, nextTick);
        tile.setChanged();
    }

    public boolean validateRecipe(VETileEntity tile) {
        this.potentialRecipes = VERecipe.getPotentialRecipes(tile);

        if (this.potentialRecipes.size() != 1) {
            tile.setLit(false);
            CounterLength counterLength = new CounterLength(0, 0);
            tile.setData(VEAttachments.COUNTER_LENGTH, counterLength);
            this.selectedRecipe = null;
            this.setRecipeReady(false);
            return false;
        }

        VERecipe newRecipe = VERecipe.getCompleteRecipe(tile);
        if (newRecipe == null) {
            tile.setLit(false);
            CounterLength counterLength = new CounterLength(0, 0);
            tile.setData(VEAttachments.COUNTER_LENGTH, counterLength);
            this.selectedRecipe = null;
            this.setRecipeReady(false);
            return false;
        }
        tile.setLit(true);
        updateCounter(newRecipe,tile);
        return true;
    }

    public boolean processRecipe(VETileEntity tile) {
        boolean powered = tile.consumeEnergy();
        tile.setLit(powered);
        if (!powered)
            return false;
        int soundTick = tile.getData(VEAttachments.SOUND_TICK);
        if (++soundTick == 19) {
            soundTick = 0;
            tile.getLevel().playSound(null, tile.getBlockPos(), soundEvent, SoundSource.BLOCKS, 1.0F,
                    1.0F);
        }
        tile.setData(VEAttachments.SOUND_TICK, soundTick);
        return true;
    }

    public boolean completeRecipe(VETileEntity tile) {
        BasicParser parser = selectedRecipe.getParser();
        if (!parser.canCompleteRecipe(tile)) {
            tile.setData(VEAttachments.IS_RECIPE_AWAITING_COMPLETE, true);
            return false;
        }
        tile.setData(VEAttachments.IS_RECIPE_AWAITING_COMPLETE, false);
        parser.completeRecipe(tile);
        return true;
    }


    private void updateCounter(VERecipe recipe,VETileEntity tile) {
        int length;
        VEItemStackHandler handler = tile.getInventory();
        VEEnergyStorage energy = tile.getEnergy();
        if (energy != null && handler != null && energy.getUpgradeSlotId() != -1) {
            length = calculateCounter(recipe.getProcessTime(),
                handler.getStack(energy.getUpgradeSlotId()));
        } else {
            length = calculateCounter(recipe.getProcessTime(), ItemStack.EMPTY);
        }

        CounterLength newLength = new CounterLength(length, length);
        CounterLength oldLength = tile.getData(VEAttachments.COUNTER_LENGTH);
        boolean recipeChanged = selectedRecipe != null && selectedRecipe != recipe;
        selectedRecipe = recipe;
        if (recipeChanged || oldLength.counter() <= 0 || oldLength.length() <= 0) {
            // Keep newLength for a new or restarted craft.
        } else if (oldLength.length() == newLength.length()) {
            newLength = oldLength;
        } else {
            float difference = (float) oldLength.length() / (float) newLength.length();
            int newCurrentCount = Math.max(1, Math.round(oldLength.counter() / difference));
            newLength = new CounterLength(newCurrentCount, newLength.length());
        }
        tile.setData(VEAttachments.COUNTER_LENGTH, newLength);
        tile.setChanged();
    }

    private static int calculateCounter(int processTime, ItemStack upgradeStack) {
        float multiplier = upgradeStack.getOrDefault(VEDataComponents.MULTIPLIER_DATA, 0.0F);

        if (upgradeStack.getItem() == VEItems.QUARTZ_MULTIPLIER.get() && upgradeStack.getCount() > 0) {
            int ratioIndex = Math.min(upgradeStack.getCount(), QUARTZ_MULTIPLIER_RATIOS.length) - 1;
            return Math.max(1, Math.round(processTime * QUARTZ_MULTIPLIER_RATIOS[ratioIndex]));
        } else if (multiplier > 0.0F) {
            return Math.max(1, Math.round(processTime * multiplier));
        }
        return Math.max(1, processTime);
    }

    /**
     * This updates the counter and takes into account an upgrade slot if
     * it exists.
     *
     * @param defaultProcessTime The base processing time in ticks.
     * @return The new length. Only need to use this if you potentially overwrite
     *         the changes here (this.setData("length") for example)
     */
    public static int updateCounter(int defaultProcessTime, VETileEntity tile) {
        int newLength;
        VEItemStackHandler handler = tile.getInventory();
        VEEnergyStorage energy = tile.getEnergy();
        if (energy != null && handler != null && energy.getUpgradeSlotId() != -1) {
            newLength = calculateCounter(defaultProcessTime,
                handler.getStack(energy.getUpgradeSlotId()));
        } else {
            newLength = calculateCounter(defaultProcessTime, ItemStack.EMPTY);
        }

        CounterLength counterLength = tile.getData(VEAttachments.COUNTER_LENGTH);
        int newCounterValue;
        if (counterLength.counter() <= 0 || counterLength.length() <= 0) {
            newCounterValue = newLength;
        } else if (counterLength.length() == newLength) {
            newCounterValue = counterLength.counter();
        } else {
            double ratio = (double) counterLength.length() / (double) newLength;
            newCounterValue = Math.max(1, (int) Math.round(counterLength.counter() / ratio));
        }

        CounterLength newCounter = new CounterLength(newCounterValue, newLength);
        tile.setData(VEAttachments.COUNTER_LENGTH, newCounter);
        tile.setChanged();
        return newLength;
    }

    @Override
    public AbstractRecipeProcessor copy() {
        return new BasicProcessor(soundEvent);
    }

    public boolean isRecipeDirty() {
        return isRecipeDirty;
    }

    public boolean isRecipeReady() {
        return isRecipeReady;
    }

    public VERecipe getSelectedRecipe() {
        return selectedRecipe;
    }

    public List<VERecipe> getPotentialRecipes() {
        return potentialRecipes;
    }

    public void markRecipeDirty() {
        this.isRecipeDirty = true;
    }

    public void setRecipeDirty(boolean status) {
        this.isRecipeDirty = status;
    }

    public void setRecipeReady(boolean status) {
        this.isRecipeReady = status;
    }
}
