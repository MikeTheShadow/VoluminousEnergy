package com.veteam.voluminousenergy.tools.energy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.energy.EnergyStorage;


public class VEEnergyStorage extends EnergyStorage implements INBTSerializable<Tag> {

    private int production;
    private int consumption;
    private int upgradeSlotId = -1;

    public VEEnergyStorage(int capacity, int maxTransfer) {
        super(capacity, maxTransfer);
    }

    public VEEnergyStorage(int capacity, int maxTransfer, int production, int consumption, int upgradeSlotId) {
        super(capacity, maxTransfer);
        this.production = production;
        this.consumption = consumption;
        this.upgradeSlotId = upgradeSlotId;
    }

    public void setEnergy(int energy) {
        this.energy = energy;
    }

    public void addEnergy(int energy) {
        this.energy = (int) Mth.clamp((long) this.energy + energy, 0, capacity);
    }

    public void consumeEnergy(int energy) {
        this.energy -= energy;
        if (this.energy < 0) {
            this.energy = 0;
        }
    }

    public void serializeNBT(CompoundTag tag) {
        tag.putInt("energy", getEnergyStored());
        tag.putInt("energy_production", production);
    }

    /**
     * Loads the stored energy and the production of a burn in progress. Consumption and the upgrade
     * slot always come from the machine's factory and config, so they are not loaded.
     */
    public void deserializeNBT(CompoundTag tag) {
        setEnergy(Mth.clamp(tag.getInt("energy"), 0, capacity));
        this.production = tag.getInt("energy_production");
    }

    public VEEnergyStorage copy() {
        return new VEEnergyStorage(capacity, maxReceive, production, consumption, upgradeSlotId);
    }

    public void setConsumption(int consumption) {
        this.consumption = consumption;
    }

    public void setProduction(int production) {
        this.production = production;
    }

    public void setUpgradeSlotId(int upgradeSlotId) {
        this.upgradeSlotId = upgradeSlotId;
    }

    public int getProduction() {
        return production;
    }

    public int getConsumption() {
        return consumption;
    }

    public int getUpgradeSlotId() {
        return this.upgradeSlotId;
    }

    public int getMaxExtract() {
        return maxExtract;
    }

    /**
     * How much energy can be stored
     *
     * @return the int value of the capacity
     */
    public int getCapacity() {
        return capacity;
    }

    public boolean isFullyCharged() {
        return this.capacity == this.energy;
    }

}
