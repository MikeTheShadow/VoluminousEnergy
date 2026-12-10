package com.veteam.voluminousenergy.items.tools.multitool.bits;

import com.veteam.voluminousenergy.items.VEItem;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Tool;

import java.util.List;

public class BitItem extends VEItem {
    private final BitItemData bitItemData;

    public BitItem(BitItemData bit, String registryName, Item.Properties itemProperties) {
        super(itemProperties.setId(VERegistryHelper.currentItemId()));
        this.bitItemData = bit;
        setRegistryName(registryName);
    }

    public BitItemData getBitItemData() {
        return this.bitItemData;
    }

    /**
     * Returns the rule set {@code ToolMaterial.applyToolProperties} gives a tool of this tier. It is
     * built on each call because the mineable tag is only bound once a world's tags load.
     */
    public Tool getTool() {
        return new Tool(
                List.of(Tool.Rule.minesAndDrops(BuiltInRegistries.BLOCK.getOrThrow(bitItemData.getMineableBlocks()), bitItemData.getTier().speed())),
                1.0F,
                1,
                true
        );
    }

}
