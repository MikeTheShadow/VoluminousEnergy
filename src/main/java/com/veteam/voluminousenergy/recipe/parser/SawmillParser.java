package com.veteam.voluminousenergy.recipe.parser;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.recipe.SawmillRecipe;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.util.RegistryLookups;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SawmillParser extends BasicParser {
    private static final String LOG_SUFFIX = "_log";
    private static final String PLANKS_SUFFIX = "_planks";
    private static final String STRIPPED_PREFIX = "stripped_";

    // Published atomically as an immutable map so integrated server and client/JEI threads never race.
    private volatile Map<ResourceLocation, LogPlank> cache;
    private final SawmillRecipe recipe;

    public SawmillParser(VERecipe recipe) {
        super(recipe);
        this.recipe = (SawmillRecipe) recipe;
    }

    private boolean sawsLogs() {
        return recipe.isLogRecipe() && Config.SAWMILL_ALLOW_NON_SAWMILL_RECIPE_LOGS_TO_BE_SAWED.get();
    }

    @Override
    public boolean isPartialRecipe(VETileEntity tile) {
        if (recipe.isLogRecipe()) {
            ItemStack stack = tile.getInventory().getStackInSlot(0);
            if (!sawsLogs()) return false;
            if (stack.isEmpty()) return true;
            return getPlankFromLog(stack) != null && !hasOwnRecipe(stack);
        }
        return super.isPartialRecipe(tile);
    }

    @Override
    public boolean isCompleteRecipe(VETileEntity tile) {
        if (recipe.isLogRecipe()) {
            ItemStack stack = tile.getInventory().getStackInSlot(0);
            return sawsLogs() && stack.getCount() >= Config.SAWMILL_LOG_CONSUMPTION_RATE.get()
                    && getPlankFromLog(stack) != null && !hasOwnRecipe(stack);
        }
        return super.isCompleteRecipe(tile);
    }

    /**
     * The planks a log saws into: those with the log's id minus {@code _log} plus {@code _planks}, or
     * null when the stack is not such a log. A stripped log saws into the planks of the log it was
     * stripped from.
     */
    @Nullable
    ItemStack getPlankFromLog(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ResourceLocation id = RegistryLookups.lookupItem(stack);
        if (!id.getPath().endsWith(LOG_SUFFIX)) return null;
        LogPlank logPlank = getCache().get(woodName(id));
        if (logPlank == null || !logPlank.isLog(stack)) return null;
        return logPlank.plank;
    }

    /**
     * Whether another Sawmill recipe names this log. That recipe runs instead of the generic one, which
     * would otherwise match too and leave the machine with two candidates.
     */
    private boolean hasOwnRecipe(ItemStack stack) {
        for (VERecipe other : VERecipe.getCachedRecipes(recipe.getType())) {
            if (other instanceof SawmillRecipe sawmillRecipe && !sawmillRecipe.isLogRecipe()
                    && !sawmillRecipe.getIngredients().isEmpty() && sawmillRecipe.getIngredient(0).test(stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canCompleteRecipe(VETileEntity tile) {
        if (recipe.isLogRecipe()) {
            ItemStack plank = getPlankFromLog(tile.getInventory().getStackInSlot(0));
            if (plank == null) {
                return false;
            }
            ItemStack plankOutput = tile.getInventory().getStackInSlot(1);
            ItemStack dustOutput = tile.getInventory().getStackInSlot(2);
            boolean plankValid = plankOutput.isEmpty() ||
                    (ItemStack.isSameItemSameComponents(plank, plankOutput) && plankOutput.getCount() + plank.getCount() <= plankOutput.getMaxStackSize());
            boolean dustValid = dustOutput.isEmpty() ||
                    (ItemStack.isSameItemSameComponents(dustOutput, recipe.getResult(0)) && dustOutput.getCount() + recipe.getResultCount(0) <= dustOutput.getMaxStackSize());

            boolean fluidValid = recipe.getOutputFluids().isEmpty()
                    || tile.getRelationalTank(0).canInsertOutputFluid(recipe, 0);

            return plankValid && dustValid && fluidValid;
        }
        return super.canCompleteRecipe(tile);
    }

    @Override
    public void completeRecipe(VETileEntity tile) {
        if (recipe.isLogRecipe()) {
            ItemStack plank = getPlankFromLog(tile.getInventory().getStackInSlot(0));
            if (plank == null) {
                return;
            }
            ItemStack dust = recipe.getResult(0);
            tile.getInventory().extractItem(0, Config.SAWMILL_LOG_CONSUMPTION_RATE.get(), false);
            tile.getInventory().insertItem(1, plank.copy(), false);
            tile.getInventory().insertItem(2, dust.copy(), false);
            if (!recipe.getOutputFluids().isEmpty()) {
                FluidStack stack = recipe.getOutputFluid(0);
                tile.getRelationalTank(0).fillTank(stack.copy());
            }
            return;
        }
        super.completeRecipe(tile);
    }

    /**
     * For generic log sawing, the input slot takes logs with matching planks, and the output slots take
     * only the planks and sawdust the Sawmill puts there itself.
     */
    @Override
    public boolean canInsertItem(int slot, ItemStack stack) {
        if (recipe.isLogRecipe()) {
            if (!sawsLogs()) {
                return false;
            }
            return switch (slot) {
                case 0 -> getPlankFromLog(stack) != null;
                case 1 -> isPlank(stack);
                case 2 -> stack.is(recipe.getResult(0).getItem());
                default -> false;
            };
        }
        return super.canInsertItem(slot, stack);
    }

    /**
     * A log that generic sawing takes and the planks it makes.
     */
    public record LogAndPlank(ItemStack log, ItemStack plank) {
    }

    /**
     * Every log generic sawing takes, each with its planks, as JEI shows them.
     */
    public List<LogAndPlank> logsAndPlanks() {
        List<LogAndPlank> pairs = new ArrayList<>();
        for (LogPlank logPlank : getCache().values()) {
            if (logPlank.plank == null) {
                continue;
            }
            for (ItemStack log : logPlank.logs()) {
                if (!hasOwnRecipe(log)) {
                    pairs.add(new LogAndPlank(log, logPlank.plank));
                }
            }
        }
        return pairs;
    }

    private boolean isPlank(ItemStack stack) {
        for (LogPlank logPlank : getCache().values()) {
            if (logPlank.plank != null && logPlank.plank.is(stack.getItem())) {
                return true;
            }
        }
        return false;
    }

    Map<ResourceLocation, LogPlank> getCache() {
        Map<ResourceLocation, LogPlank> current = cache;
        if (current == null) {
            current = buildCache();
            cache = current;
        }
        return current;
    }

    Map<ResourceLocation, LogPlank> buildCache() {
        HashMap<ResourceLocation, LogPlank> built = new HashMap<>();
        BuiltInRegistries.ITEM.forEach(registeredItem -> {
            ResourceLocation id = RegistryLookups.lookupItem(registeredItem);
            String path = id.getPath();
            if (path.endsWith(LOG_SUFFIX)) {
                LogPlank logPlank = built.computeIfAbsent(woodName(id), key -> new LogPlank());
                ItemStack log = new ItemStack(registeredItem, Config.SAWMILL_LOG_CONSUMPTION_RATE.get());
                if (path.startsWith(STRIPPED_PREFIX)) {
                    logPlank.strippedLog = log;
                } else {
                    logPlank.log = log;
                }
            } else if (path.endsWith(PLANKS_SUFFIX)) {
                built.computeIfAbsent(withoutSuffix(id, PLANKS_SUFFIX), key -> new LogPlank()).plank =
                        new ItemStack(registeredItem, Config.SAWMILL_PRIMARY_OUTPUT_COUNT.get());
            }
        });
        return Map.copyOf(built);
    }

    private static ResourceLocation withoutSuffix(ResourceLocation id, String suffix) {
        return id.withPath(id.getPath().substring(0, id.getPath().length() - suffix.length()));
    }

    /**
     * The wood a log id names, shared by its stripped form: {@code minecraft:oak} for both
     * {@code minecraft:oak_log} and {@code minecraft:stripped_oak_log}.
     */
    private static ResourceLocation woodName(ResourceLocation logId) {
        ResourceLocation wood = withoutSuffix(logId, LOG_SUFFIX);
        if (!wood.getPath().startsWith(STRIPPED_PREFIX)) {
            return wood;
        }
        return wood.withPath(wood.getPath().substring(STRIPPED_PREFIX.length()));
    }

    private static class LogPlank {
        ItemStack log;
        ItemStack strippedLog;
        ItemStack plank;

        boolean isLog(ItemStack stack) {
            return (log != null && log.is(stack.getItem())) || (strippedLog != null && strippedLog.is(stack.getItem()));
        }

        List<ItemStack> logs() {
            List<ItemStack> logs = new ArrayList<>();
            if (log != null) {
                logs.add(log);
            }
            if (strippedLog != null) {
                logs.add(strippedLog);
            }
            return logs;
        }

        public LogPlank() {
        }

        public ItemStack getLog() {
            return log;
        }

        public void setLog(ItemStack log) {
            this.log = log;
        }

        public ItemStack getPlank() {
            return plank;
        }

        public void setPlank(ItemStack plank) {
            this.plank = plank;
        }
    }
}
