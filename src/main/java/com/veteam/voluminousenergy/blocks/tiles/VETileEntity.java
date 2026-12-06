package com.veteam.voluminousenergy.blocks.tiles;

import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.blocks.machines.tanks.TankBlock;
import com.veteam.voluminousenergy.blocks.tiles.inventory.VEItemStackHandler;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.items.upgrades.MysteriousMultiplier;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.recipe.processor.AbstractRecipeProcessor;
import com.veteam.voluminousenergy.recipe.processor.BasicProcessor;
import com.veteam.voluminousenergy.tools.energy.VEEnergyStorage;
import com.veteam.voluminousenergy.tools.sidemanager.VESlotManager;
import com.veteam.voluminousenergy.util.*;
import com.veteam.voluminousenergy.util.records.CounterLength;
import com.veteam.voluminousenergy.util.tiles.CapabilityMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import org.apache.commons.lang3.NotImplementedException;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public abstract class VETileEntity extends BlockEntity implements MenuProvider {

    private static volatile Consumer<BlockPos> onLaserRemoved = pos -> {};

    public static void setOnLaserRemoved(Consumer<BlockPos> listener) {
        onLaserRemoved = listener != null ? listener : pos -> {};
    }

    public static void notifyLaserRemoved(BlockPos pos) {
        onLaserRemoved.accept(pos);
    }

    VEItemStackHandler inventory;
    private final RecipeType<? extends Recipe<?>> recipeType;

    final List<VERelationalTank> tanks = new ArrayList<>();
    final List<VESlotManager> managers = new ArrayList<>();
    AbstractRecipeProcessor recipeProcessor;
    boolean sendsOutPower;

    public static final int DEFAULT_TANK_CAPACITY = 4000;
    boolean fluidInputDirty = true;

    private final Object2IntOpenHashMap<Identifier> recipesUsed = new Object2IntOpenHashMap<>();

    public Object2IntOpenHashMap<Identifier> getRecipesUsed() {
        return recipesUsed;
    }

    public VETileEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
            RecipeType<? extends Recipe<?>> recipeType) {
        super(type, pos, state);
        this.recipeType = recipeType;
    }

    /**
     * Nullable VEEnergyStorage.
     */
    VEEnergyStorage energy;

    public static void serverTick(Level level, BlockPos pos, BlockState state, VETileEntity voluminousTile) {
        voluminousTile.tick();
    }

    public void inputFluid(VERelationalTank tank, int slot1, int slot2) {
        ItemStack input = tank.getInput().copy();
        ItemStack output = tank.getOutput().copy();
        FluidTank inputTank = tank.getTank();
        ItemStackHandler handler = getInventory();
        if (input.getItem() instanceof BucketItem && input.getItem() != Items.BUCKET) {
            if ((output.getItem() == Items.BUCKET && output.getCount() < 16)
                    || checkOutputSlotForEmptyOrBucket(output)) {
                Fluid fluid = ((BucketItem) input.getItem()).content;

                if (inputTank.isEmpty()
                        || FluidStack.isSameFluidSameComponents(inputTank.getFluid(), new FluidStack(fluid, 1000))
                                && inputTank.getFluidAmount() + 1000 <= inputTank.getTankCapacity(0)) {

                    FluidStack fluidStack = new FluidStack(fluid, 1000);
                    if (tank.getValidator() != null && !tank.getValidator().validateFluid(fluidStack, this))
                        return;
                    inputTank.fill(fluidStack, IFluidHandler.FluidAction.EXECUTE);
                    handler.extractItem(slot1, 1, false);
                    handler.insertItem(slot2, new ItemStack(Items.BUCKET, 1), false);
                    if(this.recipeProcessor instanceof BasicProcessor processor)
                        processor.markRecipeDirty();
                }
            }
        }
    }

    // use for when the input and output slot are different
    public void outputFluid(VERelationalTank tank, int slot1, int slot2) {
        ItemStack inputSlot = tank.getInput();
        ItemStack outputSlot = tank.getOutput();
        FluidTank outputTank = tank.getTank();
        ItemStackHandler handler = getInventory();
        Item bucket = outputTank.getFluid().getFluid().getBucket();
        if (inputSlot.getItem() == Items.BUCKET && outputTank.getFluidAmount() >= 1000 && inputSlot.getCount() > 0
                && outputSlot.copy() == ItemStack.EMPTY && bucket != Items.AIR) {

            ItemStack bucketStack = new ItemStack(bucket, 1);
            outputTank.drain(1000, IFluidHandler.FluidAction.EXECUTE);
            handler.extractItem(slot1, 1, false);
            handler.insertItem(slot2, bucketStack, false);
            if(this.recipeProcessor instanceof BasicProcessor processor)
                processor.markRecipeDirty();
        }
    }

    public void updateTankPacketFromGui(boolean status, int id) {
        for (VERelationalTank tank : getRelationalTanks()) {
            if (id == tank.getSlotNum())
                tank.setSideStatus(status);
        }
    }

    public void updateTankPacketFromGui(int direction, int id) {
        for (VERelationalTank tank : getRelationalTanks()) {
            if (id == tank.getSlotNum()) {
                this.getCapabilityMap().moveFluidSlotManagerPos(tank, IntToDirection.IntegerToDirection(direction));
            }
        }
    }

    public @Nonnull List<VERelationalTank> getRelationalTanks() {
        return tanks;
    }

    public static boolean checkOutputSlotForEmptyOrBucket(ItemStack slotStack) {
        return slotStack.copy() == ItemStack.EMPTY
                || ((slotStack.copy().getItem() == Items.BUCKET) && slotStack.copy().getCount() < 16);
    }

    public void markFluidInputDirty() {
        this.fluidInputDirty = true;
    }

    protected void processFluidIO() {
        if (!fluidInputDirty)
            return;
        fluidInputDirty = false;
        for (VESlotManager manager : this.getSlotManagers()) {
            ItemStackHandler inventory = this.getInventory();
            if (manager.getSlotType() == SlotType.FLUID_INPUT) {

                VERelationalTank tank = this.getRelationalTanks().get(manager.getTankId());
                tank.setInput(inventory.getStackInSlot(manager.getSlotNum()));
                tank.setOutput(inventory.getStackInSlot(manager.getOutputSlotId()));
                if (tank.getTankType() == TankType.INPUT || tank.getTankType() == TankType.BOTH)
                    inputFluid(tank, manager.getSlotNum(), manager.getOutputSlotId());
                outputFluid(tank, manager.getSlotNum(), manager.getOutputSlotId());
            }
        }
    }

    public FluidStack getFluidStackFromTank(int num) {
        if (num >= getRelationalTanks().size() || num < 0) {
            return FluidStack.EMPTY;
        }
        return getRelationalTanks().get(num).getTank().getFluid();
    }

    // END OF FLUID STUFF

    public void tick() {
        processFluidIO();
        if(this.recipeProcessor != null)
            recipeProcessor.tick(this);

        if (this.sendsOutPower)
            sendOutPower();

        if (needsClientSync()) {
            updateClients();
        }
    }

    /**
     * Whether anything the client shows has changed since the last sync: anything that called
     * {@link #setChanged()}, the stored energy, or a tank's contents. Energy and tanks are compared
     * because cables, pipes, and processors change them without marking the tile.
     */
    private boolean needsClientSync() {
        int energyStored = energy == null ? 0 : energy.getEnergyStored();
        boolean changed = clientSyncDirty || energyStored != syncedEnergy || syncedFluids.size() != tanks.size();
        for (int tank = 0; !changed && tank < tanks.size(); tank++) {
            changed = !FluidStack.matches(syncedFluids.get(tank), tanks.get(tank).getTank().getFluid());
        }
        if (!changed) {
            return false;
        }
        clientSyncDirty = false;
        syncedEnergy = energyStored;
        syncedFluids.clear();
        for (VERelationalTank tank : tanks) {
            syncedFluids.add(tank.getTank().getFluid().copy());
        }
        return true;
    }

    public void setLit(boolean lit) {
        BlockState state = this.getBlockState();
        if (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT) != lit) {
            this.level.setBlock(this.worldPosition, state.setValue(BlockStateProperties.LIT, lit), 3);
        }
    }

    /**
     * Call this method whenever something in the tile entity has been updated.
     * If the server and client are seeing something different this is why
     * Note calling this only updates the clients and doesn't save anything to file
     * if you wish to save to file call setChanged();
     */
    public void updateClients() {
        if (level == null)
            return;
        level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
    }

    public int getEnergyCostMultiplier() {
        return this.consumptionMultiplier(this.energy.getConsumption(), this.energy.getUpgradeSlotId());
    }

    protected int consumptionMultiplier(int consumption, int slot) {
        ItemStack upgradeStack = slot == -1 ? ItemStack.EMPTY : getInventory().getStackInSlot(slot);

        float upgradeMulti = upgradeStack.getOrDefault(VEDataComponents.MULTIPLIER_DATA, 0.0f);

        if (upgradeStack.getItem() == VEItems.QUARTZ_MULTIPLIER.get()) {
            int count = upgradeStack.getCount();
            if (count == 4) {
                return consumption * 16;
            } else if (count == 3) {
                return consumption * 8;
            } else if (count == 2) {
                return consumption * 4;
            } else if (count == 1) {
                return consumption * 2;
            }
        } else if (upgradeMulti != 0) {
            MysteriousMultiplier.QualityTier qualityTier = MysteriousMultiplier.getQualityTier(upgradeMulti);
            return (int) switch (qualityTier) {
                case NULL -> consumption;
                case BASIC -> consumption * 1.15;
                case GRAND -> consumption * 1.25;
                case RARE -> consumption * 1.5;
                case ARCANE -> consumption * 2;
                case HEROIC -> consumption * 4;
                case UNIQUE -> consumption * 6;
                case CELESTIAL -> consumption * 8;
                case DIVINE -> consumption * 10;
                case EPIC -> consumption * 12;
                case LEGENDARY -> consumption * 14;
                case MYTHIC -> consumption * 16;
            };
        }
        return consumption;
    }

    @Nonnull
    @Override
    public CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registry) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registry);
        this.saveAdditional(output);
        return output.buildResult();
    }

    @Override
    public void setComponents(DataComponentMap pComponents) {
        super.setComponents(pComponents);
    }

    @Override
    public DataComponentMap components() {
        return super.components();
    }

    /**
     * Loads inventory, energy, slot managers, counter, and length.
     *
     * @param in ValueInput
     */
    @Override
    public void loadAdditional(ValueInput in) {
        ItemStackHandler handler = getInventory();

        if (handler != null) {
            in.child("inv").ifPresent(handler::deserialize);
        }
        if (energy != null) {
            in.child("energy").ifPresent(energy::deserialize);
        }

        CompoundTag slotState = in.read("slot_state", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        for (VESlotManager manager : getSlotManagers()) {
            manager.read(slotState);
        }

        for (VERelationalTank relationalTank : getRelationalTanks()) {
            in.child(relationalTank.getTankName()).ifPresent(relationalTank.getTank()::deserialize);
            relationalTank.readGuiProperties(slotState);
        }

        this.sendsOutPower = in.getBooleanOr("sends_out_power", false);

        in.read("recipes_used", CompoundTag.CODEC).ifPresent(recipesTag -> {
            for (String s : recipesTag.keySet()) {
                this.recipesUsed.put(Identifier.parse(s), recipesTag.getIntOr(s, 0));
            }
        });

        super.loadAdditional(in);

        // The map sorts slots and tanks by the side each one faces, which the load can change.
        this.capabilityMap = null;
        if (this.level != null) {
            this.level.invalidateCapabilities(this.worldPosition);
        }
    }

    /**
     * Saves inventory, energy, slot managers, counter, and length.
     * To save the tile call setChanged();
     *
     * @param out ValueOutput
     */
    @Override
    public void saveAdditional(@NotNull ValueOutput out) {
        ItemStackHandler handler = getInventory();
        if (handler != null) {
            handler.serialize(out.child("inv"));
        }

        if (energy != null)
            energy.serialize(out.child("energy"));

        CompoundTag slotState = new CompoundTag();
        for (VESlotManager manager : getSlotManagers()) {
            manager.write(slotState);
        }

        for (VERelationalTank relationalTank : getRelationalTanks()) {
            relationalTank.getTank().serialize(out.child(relationalTank.getTankName()));
            relationalTank.writeGuiProperties(slotState);
        }
        if (!slotState.isEmpty()) {
            out.store("slot_state", CompoundTag.CODEC, slotState);
        }

        out.putBoolean("sends_out_power", sendsOutPower);

        if (!this.recipesUsed.isEmpty()) {
            CompoundTag recipesTag = new CompoundTag();
            this.recipesUsed.forEach((id, count) -> recipesTag.putInt(id.toString(), count));
            out.store("recipes_used", CompoundTag.CODEC, recipesTag);
        }

        super.saveAdditional(out);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);

        if (this.level != null) {
            CompoundTag customDataTag = this.saveCustomOnly(this.level.registryAccess());

            if (!customDataTag.isEmpty()) {
                components.set(DataComponents.CUSTOM_DATA, CustomData.of(customDataTag));
            }
        }

        if (this.getBlockState().getBlock() instanceof TankBlock && !this.tanks.isEmpty()) {
            FluidStack fluid = this.tanks.getFirst().getTank().getFluid();
            if (!fluid.isEmpty()) {
                components.set(VEDataComponents.FLUID_STACK_DATA, SimpleFluidContent.copyOf(fluid));
            }
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter componentInput) {
        // Read so the tooltip copy is not kept as a stored component; the tank contents load from the
        // custom data.
        componentInput.get(VEDataComponents.FLUID_STACK_DATA);
        CustomData customData = componentInput.get(DataComponents.CUSTOM_DATA);

        if (customData == null) {
            return;
        }
        if (this.level == null) {
            this.pendingImplicitData = customData.copyTag();
            return;
        }
        loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, this.level.registryAccess(), customData.copyTag()));
    }

    @Override
    public void setLevel(@NotNull Level level) {
        super.setLevel(level);
        if (this.pendingImplicitData != null) {
            CompoundTag dataTag = this.pendingImplicitData;
            this.pendingImplicitData = null;
            loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), dataTag));
        }
    }

    public void recordRecipeUsed(VERecipe recipe) {
        if (recipe != null) {
            Identifier resourcelocation = recipe.id();

            if (resourcelocation != null) {
                this.recipesUsed.addTo(resourcelocation, 1);
            }
        }
    }

    public void recordRecipeUsed(RecipeHolder<?> recipe) {
        if (recipe != null) {
            this.recipesUsed.addTo(recipe.id().identifier(), 1);
        }
    }

    @Override
    public void setChanged() {
        super.setChanged();
        this.clientSyncDirty = true;
    }

    /**
     * Pushes energy into every neighbour exposing a block energy capability, up to this tile's own
     * transfer rate per neighbour.
     */
    void sendOutPower() {
        if (energy == null) {
            return;
        }
        for (Direction dir : Direction.values()) {
            if (energy.getEnergyStored() <= 0) {
                break;
            }
            BlockPos neighbourPos = worldPosition.relative(dir);
            EnergyHandler handler = level.getCapability(Capabilities.Energy.BLOCK, neighbourPos, dir.getOpposite());
            if (handler == null) {
                continue;
            }
            IEnergyStorage receiver = IEnergyStorage.of(handler);
            if (!receiver.canReceive()) {
                continue;
            }
            int received = receiver.receiveEnergy(Math.min(energy.getMaxExtract(), energy.getEnergyStored()), false);
            if (received <= 0) {
                continue;
            }
            energy.consumeEnergy(received);
            setChanged();
            BlockEntity neighbour = level.getBlockEntity(neighbourPos);
            if (neighbour != null) {
                neighbour.setChanged();
            }
        }
    }

    /**
     * @param status boolean status of the slot
     * @param slotId int id of the slot
     */
    public void updatePacketFromGui(boolean status, int slotId) {
        for (VESlotManager slot : getSlotManagers()) {
            if (slotId == slot.getSlotNum()) {
                slot.setStatus(status);
                return;
            }
        }
    }

    public void updatePacketFromGui(int direction, int slotId) {
        for (VESlotManager slot : getSlotManagers()) {
            if (slotId == slot.getSlotNum()) {
                this.getCapabilityMap().moveSlotManagerPos(slot, direction);
                return;
            }
        }
    }

    CapabilityMap capabilityMap = null;

    private boolean clientSyncDirty = true;
    private int syncedEnergy;
    private final List<FluidStack> syncedFluids = new ArrayList<>();

    @Nullable
    private CompoundTag pendingImplicitData;

    public CapabilityMap getCapabilityMap() {
        if (this.capabilityMap == null) {
            this.capabilityMap = new CapabilityMap(inventory, getSlotManagers(), getRelationalTanks(), energy, this);
        }
        return this.capabilityMap;
    }

    /**
     * Call this to consume energy.
     * Note that tiles now require an upgrade slot and thus an inventory to properly
     * function here.
     * If you need to consume energy WITHOUT an upgrade slot make a new method that
     * does not have this.
     * Throws an error if missing the power consumeEnergy IMPL
     */
    public boolean consumeEnergy() {
        if (this.energy == null || !this.canConsumeEnergy())
            return false;
        energy.consumeEnergy(this.consumptionMultiplier(energy.getConsumption(), energy.getUpgradeSlotId()));
        return true;
    }

    /**
     * @return True if the object has enough energy to be able to continue. Or the
     *         entity doesn't run on energy
     */
    public boolean canConsumeEnergy() {
        if (energy != null) {
            if (energy.getMaxEnergyStored() == 0)
                return true; // For tiles that do not consume power
            return energy.getEnergyStored() >= this.consumptionMultiplier(energy.getConsumption(),
                    energy.getUpgradeSlotId());
        }
        return true;
    }

    /**
     * Gets the display name and throws an NotImpl exception if missing registry
     *
     * @return Name component
     */
    @Override
    public @Nonnull Component getDisplayName() {
        Identifier name = RegistryLookups.getBlockEntityTypeKey(this);
        if (name == null)
            throw new NotImplementedException("Missing registry name for class: " + this.getClass().getName());
        return Component.nullToEmpty(name.getPath());
    }

    /**
     * Make this null if the item does not have a menu
     *
     * @param id              the ID
     * @param playerInventory inventory of the player
     * @param player          the player themselves
     * @return a new AbstractContainerMenu corresponding to this
     */
    @Nullable
    @Override
    public abstract AbstractContainerMenu createMenu(int id, @NotNull Inventory playerInventory,
            @NotNull Player player);

    /**
     * We do a null check on inventory so this can be null. Might change though
     * REMEMBER YOU NEED TO BUILD YOUR OWN INVENTORY HANDLER
     * USE EITHER A NEWLY CREATED ONE OR ONE OF THE createHandler's defined here
     *
     * @return a ItemStackHandler or null if the object lacks an inventory
     */
    public @Nullable VEItemStackHandler getInventory() {
        return this.inventory;
    }

    /**
     * Important note. If the entity has no slot managers return a new ArrayList
     * otherwise this will crash
     *
     * @return A not null List<VESlotManager> list
     */
    public @Nonnull List<VESlotManager> getSlotManagers() {
        return this.managers;
    }

    public int progressBurnCounterPX(int px) {

        CounterLength counterLength = this.getData(VEAttachments.COUNTER_LENGTH);

        int counter = counterLength.counter();
        int length = counterLength.length();
        if (counter != 0 && length != 0)
            return (px * (((counter * 100) / length))) / 100;
        return 0;
    }

    public int progressBurnCounterPX(int px, int counter, int length) {
        if (counter != 0 && length != 0)
            return (px * (((counter * 100) / length))) / 100;
        return 0;
    }

    public int progressProcessingCounterPX(int px) {
        CounterLength counterLength = this.getData(VEAttachments.COUNTER_LENGTH);
        int counter = counterLength.counter();
        int length = counterLength.length();
        if (counter != 0 && length != 0)
            return (px * (100 - ((counter * 100) / length))) / 100;
        return 0;
    }

    public int progressCounterPercent() {
        CounterLength counterLength = this.getData(VEAttachments.COUNTER_LENGTH);
        int counter = counterLength.counter();
        int length = counterLength.length();
        if (length != 0) {
            return (int) (100 - (((float) counter / (float) length) * 100));
        } else {
            return 0;
        }
    }

    public int progressCounterPercent(int counter, int length) {
        if (length != 0) {
            return (int) (100 - (((float) counter / (float) length) * 100));
        } else {
            return 0;
        }
    }

    public int ticksLeft() {
        return this.getData(VEAttachments.COUNTER_LENGTH).counter();
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Nullable
    public VEEnergyStorage getEnergy() {
        return energy;
    }

    public RecipeType<? extends Recipe<?>> getRecipeType() {
        return this.recipeType;
    }

    void addTanks(List<VERelationalTank> tanks) {
        this.tanks.addAll(tanks);
    }

    void addSlots(List<VESlotManager> managers) {
        this.managers.addAll(managers);
    }

    public List<VERelationalTank> getTanks() {
        return tanks;
    }

    public VERelationalTank getRelationalTank(int id) {
        return tanks.get(id);
    }

    public int getTankCapacity(int id) {
        return this.tanks.get(id).getTank().getCapacity();
    }

    public List<VESlotManager> getManagers() {
        return managers;
    }

    @Deprecated
    void processRecipe() {

    }

    @Deprecated
    void doExtraRecipeProcessing() {

    }

    @Deprecated
    public void validateRecipe() {
    }

    public boolean sendsOutPower() {
        return sendsOutPower;
    }

    public void setSendsOutPower(boolean sendsOutPower) {
        this.sendsOutPower = sendsOutPower;
        this.setChanged();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level != null && this.level.isClientSide()
                && this.getType() == VEBlocks.DIMENSIONAL_LASER.tile().get()) {
            notifyLaserRemoved(this.worldPosition);
        }
    }

    public AbstractRecipeProcessor getRecipeProcessor() {
        return recipeProcessor;
    }
}
