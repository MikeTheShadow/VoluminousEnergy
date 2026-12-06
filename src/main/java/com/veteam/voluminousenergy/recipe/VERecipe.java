package com.veteam.voluminousenergy.recipe;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.recipe.parser.BasicParser;
import com.veteam.voluminousenergy.util.recipe.FluidIngredient;
import com.veteam.voluminousenergy.util.recipe.VERecipeCodecs;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import org.apache.commons.lang3.NotImplementedException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class VERecipe implements Recipe<RecipeInput> {

    List<VERecipeCodecs.RegistryIngredient> registryIngredients;
    private volatile List<FluidIngredient> fluidIngredientList = null;
    public List<VERecipeCodecs.RegistryFluidIngredient> registryFluidIngredients;
    public volatile List<FluidStack> fluidOutputList;
    // Replaced whole on each update so the client and an integrated server never see it half built.
    private static volatile Map<RecipeType<?>, List<VERecipe>> recipeCache = Map.of();

    private volatile NonNullList<Ingredient> ingredients = null;

    public int processTime;
    public volatile List<ItemStack> results = new ArrayList<>();

    private ResourceLocation id;

    public void setId(ResourceLocation id) {
        this.id = id;
    }

    public ResourceLocation id() {
        return id;
    }

    public VERecipe() {

    }

    public VERecipe(List<VERecipeCodecs.RegistryIngredient> ingredients,
            List<VERecipeCodecs.RegistryFluidIngredient> fluidIngredients, List<FluidStack> fluidResults,
            List<ItemStack> results, int processTime) {
        this.results = results;
        registryFluidIngredients = fluidIngredients;
        fluidOutputList = fluidResults;
        this.processTime = processTime;
        this.registryIngredients = NonNullList.create();
        this.registryIngredients.addAll(ingredients);
    }

    public Ingredient getIngredient(int id) {
        return id < this.getIngredients().size() ? getIngredients().get(id) : Ingredient.EMPTY;
    }

    /**
     * Whether the ingredient names an item rather than a tag.
     */
    public boolean namesItem(int id) {
        return this.registryIngredients != null
                && id >= 0
                && id < this.registryIngredients.size()
                && !this.registryIngredients.get(id).item().isBlank();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        throw new NotImplementedException("Class" + this.getClass().getName() + " missing assemble impl!");
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    public ItemStack getResult(int id) {
        if (id >= this.getResults().size()) {
            return ItemStack.EMPTY;
        }
        return this.getResults().get(id);
    }

    /**
     * A variable list of results of variable length that can change depending on
     * the recipe requirements
     * Should only be used in serialization
     *
     * @return the raw results
     */
    public List<ItemStack> getResults() {
        return this.results;
    }

    @Override
    public @NotNull RecipeType<? extends Recipe<?>> getType() {
        throw new NotImplementedException("Unable to get type for recipe: " + this.getClass().getName());
    }

    @Override
    public @NotNull ItemStack getToastSymbol() {
        throw new NotImplementedException("Class" + this.getClass().getName() + " missing getToastSymbol impl!");
    }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull HolderLookup.Provider pRegistries) {
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        throw new NotImplementedException("Missing serializer impl for " + this.getClass().getName());
    }

    public int getResultCount(int slot) {
        if (slot >= this.getResults().size()) {
            return 0;
        }
        return this.results.get(slot).getCount();
    }

    public int getIngredientCount(int slot) {
        if (slot >= this.getIngredients().size()) {
            return 0;
        }
        return this.getIngredients().get(slot).getItems().length > 0
                ? this.ingredients.get(slot).getItems()[0].getCount()
                : 0;
    }

    public int getProcessTime() {
        return processTime;
    }

    public void setProcessTime(int processTime) {
        this.processTime = processTime;
    }

    public void setResults(List<ItemStack> results) {
        this.results = results;
    }

    public List<FluidStack> getOutputFluids() {
        return this.fluidOutputList;
    }

    public FluidStack getOutputFluid(int slot) {
        return this.getOutputFluids().get(slot).copy();
    }

    public List<FluidIngredient> getFluidIngredients() {
        List<FluidIngredient> cached = this.fluidIngredientList;
        if (cached == null) {
            List<FluidIngredient> built = new ArrayList<>();
            for (VERecipeCodecs.RegistryFluidIngredient ingredient : registryFluidIngredients) {
                built.add(ingredient.getIngredient());
            }
            cached = List.copyOf(built);
            this.fluidIngredientList = cached;
        }
        return cached;
    }

    public FluidIngredient getFluidIngredient(int slot) {
        return getFluidIngredients().get(slot);
    }

    public int getFluidIngredientAmount(int slot) {
        return getFluidIngredients().get(slot).getFluids()[0].getAmount();
    }

    public void setFluidOutputList(List<FluidStack> fluidOutputList) {
        this.fluidOutputList = fluidOutputList;
    }

    public void setFluidIngredientList(List<FluidIngredient> fluidIngredientList) {
        this.fluidIngredientList = fluidIngredientList;
    }

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> cached = this.ingredients;
        if (cached == null) {
            NonNullList<Ingredient> built = NonNullList.create();
            for (VERecipeCodecs.RegistryIngredient ingredient : registryIngredients) {
                built.add(ingredient.getIngredient());
            }
            this.ingredients = built;
            cached = built;
        }
        return cached;
    }

    public void setIngredients(NonNullList<Ingredient> ingredients) {
        this.ingredients = ingredients;
    }

    public List<VERecipeCodecs.RegistryIngredient> getRegistryIngredients() {
        return this.registryIngredients != null ? this.registryIngredients : List.of();
    }

    public void setRegistryIngredients(List<VERecipeCodecs.RegistryIngredient> registryIngredients) {
        this.registryIngredients = registryIngredients;
        this.ingredients = null;
    }

    public static List<VERecipe> getCachedRecipes(@Nullable RecipeType<?> recipeType) {
        if (recipeType == null) {
            return List.of();
        }
        return recipeCache.getOrDefault(recipeType, List.of());
    }

    public static void updateCache(RecipeManager recipeManager) {
        Map<RecipeType<?>, List<VERecipe>> cache = new HashMap<>();
        for (RecipeHolder<?> holder : recipeManager.getRecipes()) {
            if (holder.value() instanceof VERecipe veRecipe) {
                veRecipe.setId(holder.id());
                cache.computeIfAbsent(veRecipe.getType(), k -> new ArrayList<>()).add(veRecipe);
            }
        }
        cache.replaceAll((type, recipes) -> List.copyOf(recipes));
        recipeCache = Map.copyOf(cache);
    }

    public static List<VERecipe> getPotentialRecipes(VETileEntity tile) {
        List<VERecipe> recipes = new ArrayList<>();
        for (VERecipe recipe : getCachedRecipes(tile.getRecipeType())) {
            if (recipe.getParser().isPartialRecipe(tile))
                recipes.add(recipe);
        }
        return preferNamedItems(recipes, tile);
    }

    @Nullable
    public static VERecipe getCompleteRecipe(VETileEntity tile) {
        List<VERecipe> recipes = new ArrayList<>();
        for (VERecipe recipe : getCachedRecipes(tile.getRecipeType())) {
            if (recipe.getParser().isCompleteRecipe(tile))
                recipes.add(recipe);
        }
        List<VERecipe> preferred = preferNamedItems(recipes, tile);
        return preferred.isEmpty() ? null : preferred.getFirst();
    }

    /**
     * Drops the recipes that match the machine's inputs only through a tag when another recipe names
     * the input items themselves, so an item's own recipe overrides a broad tag recipe instead of
     * leaving the machine with two candidates.
     */
    private static List<VERecipe> preferNamedItems(List<VERecipe> recipes, VETileEntity tile) {
        if (recipes.size() < 2) {
            return recipes;
        }
        List<VERecipe> named = new ArrayList<>();
        for (VERecipe recipe : recipes) {
            if (recipe.getParser().namesInputItems(tile)) {
                named.add(recipe);
            }
        }
        return named.isEmpty() ? recipes : named;
    }

    public abstract BasicParser getParser();
}
