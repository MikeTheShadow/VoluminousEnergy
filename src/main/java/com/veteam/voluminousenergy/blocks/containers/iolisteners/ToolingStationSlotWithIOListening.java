package com.veteam.voluminousenergy.blocks.containers.iolisteners;

import com.veteam.voluminousenergy.blocks.tiles.inventory.VEItemStackHandler;
import com.veteam.voluminousenergy.items.tools.multitool.Multitool;
import com.veteam.voluminousenergy.items.tools.multitool.bits.BitItem;
import com.veteam.voluminousenergy.util.VEDataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the bits of the Multitool in Tooling Station slot 2 in bit slots 3 to 6. Slots hand out copies
 * of their stacks, so a click on slot 2 first moves every bit back onto the stored Multitool, and once
 * the click is done the Multitool left in slot 2 moves its bits out again, so each bit is always in
 * exactly one place.
 */
public class ToolingStationSlotWithIOListening implements SlotWithIOListener {
    private static final int MULTITOOL_SLOT = 2;
    private static final int FIRST_BIT_SLOT = 3;
    private static final int LAST_BIT_SLOT = 6;

    @Override
    public void onRemoved(VEItemStackHandler handler, int slot, int amount, boolean isClientSide) {
    }

    @Override
    public void onTake(VEItemStackHandler handler, ItemStack multitool, boolean isClientSide, Player player) {
    }

    @Override
    public void onSet(ItemStack stack, int slot, VEItemStackHandler handler, boolean isClientSide) {
    }

    @Override
    public void preQuickMoveStack(VEItemStackHandler handler, ItemStack multitool, boolean isClientSide) {
    }

    @Override
    public void beforeClick(VEItemStackHandler handler, int slot, boolean isClientSide) {
        if (isClientSide || slot != MULTITOOL_SLOT) {
            return;
        }
        ItemStack multitool = handler.getStack(MULTITOOL_SLOT);
        if (!(multitool.getItem() instanceof Multitool)) {
            return;
        }
        unmount(handler, multitool);
        handler.setStack(MULTITOOL_SLOT, multitool);
    }

    @Override
    public void afterClick(VEItemStackHandler handler, boolean isClientSide) {
        if (isClientSide) {
            return;
        }
        ItemStack multitool = handler.getStack(MULTITOOL_SLOT);
        if (!(multitool.getItem() instanceof Multitool)
                || multitool.getOrDefault(VEDataComponents.ITEM_STACK_LIST_COMPONENT, List.<ItemStack>of()).isEmpty()) {
            return;
        }
        mount(handler, multitool);
        handler.setStack(MULTITOOL_SLOT, multitool);
    }

    private static void unmount(VEItemStackHandler handler, ItemStack multitool) {
        multitool.set(VEDataComponents.TOOL_TYPE, 0);
        multitool.set(VEDataComponents.TOOL_TIER, 0);
        List<ItemStack> bits = new ArrayList<>(multitool.getOrDefault(VEDataComponents.ITEM_STACK_LIST_COMPONENT, List.of()));
        for (int slot = FIRST_BIT_SLOT; slot <= LAST_BIT_SLOT; slot++) {
            if (handler.getResource(slot).getItem() instanceof BitItem bitItem) {
                bits.add(new ItemStack(bitItem, 1));
                handler.setStack(slot, ItemStack.EMPTY);
            }
        }
        multitool.set(VEDataComponents.ITEM_STACK_LIST_COMPONENT, bits);
    }

    /**
     * Moves the Multitool's bits into the empty bit slots. A bit with no empty slot left stays on the
     * Multitool, and unmounting adds it back with the rest.
     */
    private static void mount(VEItemStackHandler handler, ItemStack multitool) {
        List<ItemStack> leftover = new ArrayList<>();
        int slot = FIRST_BIT_SLOT;
        for (ItemStack bit : multitool.getOrDefault(VEDataComponents.ITEM_STACK_LIST_COMPONENT, List.<ItemStack>of())) {
            while (slot <= LAST_BIT_SLOT && !handler.getStack(slot).isEmpty()) {
                slot++;
            }
            if (slot > LAST_BIT_SLOT) {
                leftover.add(bit);
            } else {
                handler.setStack(slot, bit.copy());
            }
        }
        multitool.set(VEDataComponents.ITEM_STACK_LIST_COMPONENT, leftover);
    }
}
