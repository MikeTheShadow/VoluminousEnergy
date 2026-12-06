package com.veteam.voluminousenergy.recipe;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.recipe.parser.BasicParser;
import com.veteam.voluminousenergy.util.recipe.FluidIngredient;
import com.veteam.voluminousenergy.util.recipe.IngredientUtil;
import com.veteam.voluminousenergy.util.recipe.VERecipeCodecs;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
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
    public volatile List<FluidStack> fluidOutputList = new ArrayList<>();
    // Built into fluidOutputList on first access, for the same reason as resultTemplates.
    public List<FluidStackTemplate> fluidOutputTemplates = null;
    // Replaced whole on each update so the client and an integrated server never see it half built.
    private static volatile Map<RecipeType<?>, List<VERecipe>> recipeCache = Map.of();

    private volatile NonNullList<Ingredient> ingredients = null;

    public int processTime;
    public volatile List<ItemStack> results = new ArrayList<>();
    // Built into results on first access, since item data components are unbound while recipes decode.
    public List<ItemStackTemplate> resultTemplates = null;

    private Identifier id;

    public void setId(Identifier id) {
        this.id = id;
    }

    public Identifier id() {
        return id;
    }

    public VERecipe() {

    }

    public VERecipe(List<VERecipeCodecs.RegistryIngredient> ingredients,
            List<VERecipeCodecs.RegistryFluidIngredient> fluidIngredients, List<FluidStackTemplate> fluidResultTemplates,
            List<ItemStackTemplate> resultTemplates, int processTime) {
        this.resultTemplates = resultTemplates;
        registryFluidIngredients = fluidIngredients;
        this.fluidOutputTemplates = fluidResultTemplates;
        this.processTime = processTime;
        this.registryIngredients = NonNullList.create();
        this.registryIngredients.addAll(ingredients);
    }

    public boolean hasIngredient(int id) {
        return id >= 0 && id < this.getIngredients().size();
    }

    @Nullable
    public Ingredient getIngredient(int id) {
        return hasIngredient(id) ? getIngredients().get(id) : null;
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
    public ItemStack assemble(RecipeInput input) {
        throw new NotImplementedException("Class" + this.getClass().getName() + " missing assemble impl!");
    }

    @Override
    public boolean showNotification() {
        return true;
    }

    @Override
    public @NotNull String group() {
        return "";
    }

    // Machine recipes never go through the recipe book; marking them special stops RecipeManager
    // warning that each NOT_PLACEABLE recipe cannot be placed.
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public @NotNull PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public @NotNull RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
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
        if (this.results.isEmpty() && this.resultTemplates != null && !this.resultTemplates.isEmpty()) {
            this.results = this.resultTemplates.stream().map(ItemStackTemplate::create).toList();
        }
        return this.results;
    }

    @Override
    public @NotNull RecipeType<? extends Recipe<RecipeInput>> getType() {
        throw new NotImplementedException("Unable to get type for recipe: " + this.getClass().getName());
    }

    public @NotNull ItemStack getToastSymbol() {
        throw new NotImplementedException("Class" + this.getClass().getName() + " missing getToastSymbol impl!");
    }

    @Override
    public @NotNull RecipeSerializer<? extends Recipe<RecipeInput>> getSerializer() {
        throw new NotImplementedException("Missing serializer impl for " + this.getClass().getName());
    }

    public int getResultCount(int slot) {
        if (slot >= this.getResults().size()) {
            return 0;
        }
        return this.results.get(slot).getCount();
    }

    /**
     * Returns one stack per item the ingredient at {@code slot} matches, each sized to the count the
     * recipe needs.
     */
    public ItemStack[] getIngredientStacks(int slot) {
        ItemStack[] stacks = IngredientUtil.getItems(this.getIngredient(slot));
        for (ItemStack stack : stacks) {
            stack.setCount(this.getIngredientCount(slot));
        }
        return stacks;
    }

    public int getIngredientCount(int slot) {
        if (slot >= this.getIngredients().size()) {
            return 0;
        }
        // Ingredients hold item holders without stack sizes, so the count lives only on the registry
        // ingredient.
        return this.registryIngredients.get(slot).count();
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
        if (this.fluidOutputList.isEmpty() && this.fluidOutputTemplates != null && !this.fluidOutputTemplates.isEmpty()) {
            this.fluidOutputList = this.fluidOutputTemplates.stream().map(FluidStackTemplate::create).toList();
        }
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

    public static void updateCache(Iterable<RecipeHolder<?>> recipes) {
        Map<RecipeType<?>, List<VERecipe>> cache = new HashMap<>();
        for (RecipeHolder<?> holder : recipes) {
            if (holder.value() instanceof VERecipe veRecipe) {
                veRecipe.setId(holder.id().identifier());
                cache.computeIfAbsent(veRecipe.getType(), k -> new ArrayList<>()).add(veRecipe);
            }
        }
        cache.replaceAll((type, typeRecipes) -> List.copyOf(typeRecipes));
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
