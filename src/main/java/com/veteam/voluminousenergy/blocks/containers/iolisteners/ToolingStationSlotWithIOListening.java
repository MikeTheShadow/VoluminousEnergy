package com.veteam.voluminousenergy.blocks.containers.iolisteners;

import com.veteam.voluminousenergy.blocks.tiles.inventory.VEItemStackHandler;
import com.veteam.voluminousenergy.items.tools.multitool.Multitool;
import com.veteam.voluminousenergy.items.tools.multitool.bits.BitItem;
import com.veteam.voluminousenergy.util.VEDataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the bits of the Multitool in Tooling Station slot 2 in bit slots 3 to 6. Mounting moves the
 * Multitool's bits into the bit slots, and unmounting moves every bit back onto it once, on whichever
 * path takes it out of slot 2, so each bit is always in exactly one place.
 */
public class ToolingStationSlotWithIOListening implements SlotWithIOListener {
    private static final int MULTITOOL_SLOT = 2;
    private static final int FIRST_BIT_SLOT = 3;
    private static final int LAST_BIT_SLOT = 6;

    @Override
    public void onRemoved(IItemHandler h, int slot, int amount, boolean isClientSide) {
        unmount(h, h.getStackInSlot(slot), isClientSide);
    }

    @Override
    public void onTake(IItemHandler h, ItemStack multitool, boolean isClientSide, Player player) {
    }

    @Override
    public void onSet(ItemStack stack, int slot, IItemHandler h, boolean isClientSide) {
        if (slot != MULTITOOL_SLOT) {
            return;
        }
        ItemStack outgoing = h.getStackInSlot(slot);
        if (outgoing != stack) {
            unmount(h, outgoing, isClientSide);
        }
        mount(h, stack, isClientSide);
    }

    @Override
    public void preQuickMoveStack(IItemHandler h, ItemStack multitool, boolean isClientSide) {
        unmount(h, multitool, isClientSide);
    }

    @Override
    public void quickMoveStackFailed(IItemHandler h, ItemStack multitool, boolean isClientSide) {
        mount(h, multitool, isClientSide);
    }

    private static void unmount(IItemHandler h, ItemStack multitool, boolean isClientSide) {
        if (!(multitool.getItem() instanceof Multitool)) {
            return;
        }
        multitool.set(VEDataComponents.TOOL_TYPE, 0);
        multitool.set(VEDataComponents.TOOL_TIER, 0);
        if (isClientSide) {
            return;
        }
        VEItemStackHandler handler = (VEItemStackHandler) h;
        List<ItemStack> bits = new ArrayList<>(multitool.getOrDefault(VEDataComponents.ITEM_STACK_LIST_COMPONENT, List.of()));
        for (int slot = FIRST_BIT_SLOT; slot <= LAST_BIT_SLOT; slot++) {
            ItemStack bitStack = handler.getStackInSlot(slot);
            if (bitStack.getItem() instanceof BitItem) {
                bits.add(bitStack.copyWithCount(1));
                handler.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        multitool.set(VEDataComponents.ITEM_STACK_LIST_COMPONENT, bits);
    }

    /**
     * Moves the Multitool's bits into the empty bit slots. A bit with no empty slot left stays on the
     * Multitool, and unmounting adds it back with the rest.
     */
    private static void mount(IItemHandler h, ItemStack multitool, boolean isClientSide) {
        if (isClientSide || !(multitool.getItem() instanceof Multitool)) {
            return;
        }
        VEItemStackHandler handler = (VEItemStackHandler) h;
        List<ItemStack> leftover = new ArrayList<>();
        int slot = FIRST_BIT_SLOT;
        for (ItemStack bit : multitool.getOrDefault(VEDataComponents.ITEM_STACK_LIST_COMPONENT, List.<ItemStack>of())) {
            while (slot <= LAST_BIT_SLOT && !handler.getStackInSlot(slot).isEmpty()) {
                slot++;
            }
            if (slot > LAST_BIT_SLOT) {
                leftover.add(bit);
            } else {
                handler.setStackInSlot(slot, bit.copy());
            }
        }
        multitool.set(VEDataComponents.ITEM_STACK_LIST_COMPONENT, leftover);
    }
}
