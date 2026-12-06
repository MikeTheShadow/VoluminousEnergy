package com.veteam.voluminousenergy.util.tiles;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.blocks.tiles.inventory.VEItemStackHandler;
import com.veteam.voluminousenergy.tools.energy.VEEnergyStorage;
import com.veteam.voluminousenergy.tools.sidemanager.VESlotManager;
import com.veteam.voluminousenergy.util.IntToDirection;
import com.veteam.voluminousenergy.util.MultiFluidSlotWrapper;
import com.veteam.voluminousenergy.util.MultiSlotWrapper;
import com.veteam.voluminousenergy.util.VERelationalTank;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class CapabilityMap {

    private final HashMap<Direction, MultiSlotWrapper> itemMap = new HashMap<>();
    private final HashMap<Direction, MultiFluidSlotWrapper> fluidMap = new HashMap<>();
    @Nullable
    private final VEItemStackHandler inventory;
    @Nullable
    private final VEEnergyStorage energyStorage;

    public CapabilityMap(@Nullable VEItemStackHandler inventory, List<VESlotManager> managerList, List<VERelationalTank> tanks,@Nullable VEEnergyStorage energy, @Nullable VETileEntity tileEntity) {
        this.inventory = inventory;
        this.energyStorage = energy;
        for (Direction direction : Direction.values()) {
            if (inventory != null) itemMap.put(direction, new MultiSlotWrapper(inventory, new ArrayList<>()));
            if (tileEntity != null) fluidMap.put(direction, new MultiFluidSlotWrapper(new ArrayList<>(), tileEntity));
        }

        for (VESlotManager manager : managerList) {
            MultiSlotWrapper wrapper = itemMap.get(manager.getDirection());
            wrapper.addSlotManager(manager);
        }

        for (VERelationalTank tank : tanks) {
            if(tank.isIgnoreDirection()) {
                for(MultiFluidSlotWrapper wrapper : fluidMap.values()) {
                    wrapper.addRelationalTank(tank);
                }
            } else {
                MultiFluidSlotWrapper wrapper = fluidMap.get(tank.getSideDirection());
                wrapper.addRelationalTank(tank);
            }
        }
    }


    public void moveSlotManagerPos(VESlotManager manager, int direction) {
        Direction newDir = IntToDirection.IntegerToDirection(direction);
        Direction oldDir = manager.getDirection();
        itemMap.get(oldDir).removeSlotManager(manager);
        manager.setDirection(newDir);
        itemMap.get(manager.getDirection()).addSlotManager(manager);
    }

    public void moveFluidSlotManagerPos(VERelationalTank tank, Direction direction) {
        if (tank.isIgnoreDirection()) {
            return;
        }
        Direction oldDirection = tank.getSideDirection();
        fluidMap.get(oldDirection).removeRelationalTank(tank);
        tank.setSideDirection(direction);
        fluidMap.get(direction).addRelationalTank(tank);
    }

    @Nullable
    public ResourceHandler<ItemResource> getItemStackHandler(@Nullable Direction side, BlockEntity tileEntity) {
        if (side == null) return this.inventory;

        Direction normalizedSide = normalizeDirection(side, tileEntity);
        return this.itemMap.get(normalizedSide);
    }

    @Nullable
    public VEEnergyStorage getEnergyStorage() {
        return this.energyStorage;
    }

    @Nullable
    public MultiFluidSlotWrapper getFluidHandler(@Nullable Direction side, BlockEntity tileEntity) {
        if(side == null) return null;
        Direction normalizedSide = normalizeDirection(side, tileEntity);
        return this.fluidMap.get(normalizedSide);
    }

    private static Direction normalizeDirection(Direction direction, BlockEntity tileEntity) {
        Direction currentDirection = tileEntity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        int directionInt = direction.get3DDataValue();
        if (directionInt == 0 || directionInt == 1) return direction;
        Direction rotated = currentDirection;
        for (int i = 0; i < 4; i++) {
            rotated = rotated.getClockWise();
            direction = direction.getClockWise();
            if (rotated.get3DDataValue() == 2) break;
        }
        return direction.getClockWise().getClockWise();
    }
}
