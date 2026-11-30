package com.veteam.voluminousenergy.recipe.parser;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.blocks.tiles.inventory.VEItemStackHandler;
import com.veteam.voluminousenergy.recipe.VERNGRecipe;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.recipe.parser.AbstractRecipeParser.SlotAndRecipePos;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static net.minecraft.util.Mth.abs;

public class RNGBasicParser extends BasicParser {
    public RNGBasicParser(VERecipe recipe) {
        super(recipe);
    }

    List<SlotAndRecipePos> randomItemResultPositions = new ArrayList<>();

    public RNGBasicParser addChancedItemResult(int tilePos, int recipePos) {
        this.randomItemResultPositions.add(new SlotAndRecipePos(tilePos, recipePos));
        return this;
    }

    @Override
    public boolean canCompleteRecipe(VETileEntity tile) {
        for (SlotAndRecipePos pos : randomItemResultPositions) {
            ItemStack stack = tile.getInventory().getStackInSlot(pos.tilePos());
            ItemStack result = recipe.getResult(pos.recipePos());
            if (stack.isEmpty() || result.isEmpty()) continue;
            if (!ItemStack.isSameItemSameComponents(stack, result) || result.getCount() + stack.getCount() > result.getMaxStackSize())
                return false;
        }
        return super.canCompleteRecipe(tile);
    }

    @Override
    public void completeRecipe(VETileEntity tile) {

        VEItemStackHandler handler = tile.getInventory();

        Random randomInstance = new Random();

        // Insert the rng results
        for (SlotAndRecipePos pos : randomItemResultPositions) {

            VERNGRecipe rngRecipe = (VERNGRecipe) recipe;
            float randomness = rngRecipe.getOutputChance(pos.recipePos());
            ItemStack result = rngRecipe.getResult(pos.recipePos());
            if (result == ItemStack.EMPTY) continue;
            if (randomness != 1) {
                float random = abs(0 + randomInstance.nextFloat() * (-1));
                if (random > randomness) continue;
                handler.insertItem(pos.tilePos(), result.copy(), false);
            } else {
                handler.insertItem(pos.tilePos(), result.copy(), false);
            }
        }

        super.completeRecipe(tile);
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack) {
        for (SlotAndRecipePos pos : randomItemResultPositions) {
            if (pos.tilePos() == slot) {
                ItemStack itemStack = recipe.getResult(pos.recipePos());
                return itemStack.is(stack.getItem());
            }
        }
        return super.canInsertItem(slot, stack);
    }
}
