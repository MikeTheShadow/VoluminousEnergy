package com.veteam.voluminousenergy.blocks.containers.iolisteners;

import com.veteam.voluminousenergy.blocks.tiles.inventory.VEItemStackHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface SlotWithIOListener {

    void onRemoved(VEItemStackHandler handler, int slot, int amount, boolean isClientSide);

    void onTake(VEItemStackHandler handler, ItemStack stack, boolean isClientSide, Player player);

    /**
     *
     * @param stack The item that is currently **attempting** to be inserted. Note that a failure still results in this function
     *              being called.
     * @param slot The slot number that the item is attempting to be inserted into.
     * @param handler The inventory of the screen
     * @param isClientSide If we're on the client
     */
    void onSet(ItemStack stack, int slot, VEItemStackHandler handler, boolean isClientSide);

    void preQuickMoveStack(VEItemStackHandler h, ItemStack multitool, boolean isClientSide);

    /**
     * Called when a shift-click out of the slot moved nothing, after {@link #preQuickMoveStack} ran, so
     * the listener can undo what it did there.
     */
    default void quickMoveStackFailed(VEItemStackHandler h, ItemStack stack, boolean isClientSide) {
    }

    /**
     * Called before any click on the slot is handled, while the stack the click will move is still only
     * in the handler. Slots hand out copies, so this is the last point a listener can change that stack.
     */
    default void beforeClick(VEItemStackHandler handler, int slot, boolean isClientSide) {
    }

    /**
     * Called after every click on the menu holding the slot, whichever slot was clicked.
     */
    default void afterClick(VEItemStackHandler handler, boolean isClientSide) {
    }
}
