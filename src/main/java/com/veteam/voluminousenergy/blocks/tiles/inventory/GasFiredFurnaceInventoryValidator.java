package com.veteam.voluminousenergy.blocks.tiles.inventory;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.items.data.CombustibleFluidsData;
import com.veteam.voluminousenergy.util.TagUtil;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;

public class GasFiredFurnaceInventoryValidator extends FurnaceInventoryValidator {

    @Override
    public boolean allowItemInsertion(int slot, ItemStack stack, VETileEntity tile) {
        if (tile.getEnergy() != null && tile.getEnergy().getUpgradeSlotId() == slot)
            return TagUtil.isTaggedMachineUpgradeItem(stack);

        if (slot == 0) {
            if (stack.getItem() instanceof BucketItem item) {
                return item.getContent() == Fluids.EMPTY || CombustibleFluidsData.isCombustible(item.getContent());
            }
            return false;
        }

        if (slot == 1) return stack.getItem() instanceof BucketItem;

        if (slot == 2) {
            return isSmeltable(tile.getLevel(), stack);
        }
        return true;
    }

}
