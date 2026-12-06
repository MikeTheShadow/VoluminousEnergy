package com.veteam.voluminousenergy.blocks.blocks.ores;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.LevelAccessor;

/**
 * The experience Voluminous Energy ores drop: 1 to 5 points multiplied by one more than the tool's
 * Fortune level, and none when the tool has Silk Touch.
 */
public class OreExperience {

    private OreExperience() {
    }

    public static int roll(LevelAccessor level, ItemStack tool) {
        Registry<Enchantment> enchantments = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        if (EnchantmentHelper.getItemEnchantmentLevel(enchantments.getHolderOrThrow(Enchantments.SILK_TOUCH), tool) > 0) {
            return 0;
        }
        int fortune = EnchantmentHelper.getItemEnchantmentLevel(enchantments.getHolderOrThrow(Enchantments.FORTUNE), tool);
        return Mth.nextInt(level.getRandom(), 1, 5) * (1 + fortune);
    }
}
