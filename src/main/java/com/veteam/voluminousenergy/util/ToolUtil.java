package com.veteam.voluminousenergy.util;

import com.veteam.voluminousenergy.tools.Config;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ToolUtil {

    public static void SolariumTooltipAppend(ItemStack stack, List<Component> tooltip) {
        int bonus = solariumSheath(stack);

        Component translatedComponent = TextUtil.translateString("text.voluminousenergy.protective_sheath");
        String translatedString = translatedComponent.getString();
        Component textComponent = Component.nullToEmpty(translatedString + ": " + bonus);
        tooltip.add(textComponent);
    }

    /**
     * The damage value a Solarium tool stores when its damage changes to {@code newDamage}: the
     * protective sheath absorbs as much of an increase as it has hits left, and a repair passes
     * straight through.
     */
    public static int absorbSolariumDamage(ItemStack stack, int currentDamage, int newDamage) {
        int increase = newDamage - currentDamage;
        if (increase <= 0) {
            return newDamage;
        }
        return currentDamage + absorbSolariumDamageAmount(stack, increase);
    }

    /**
     * Reduces incoming {@code hurtAndBreak} durability loss by the tool's protective sheath before
     * vanilla checks whether the stack breaks, skipping absorption for creative-mode holders.
     */
    public static int damageSolariumItem(ItemStack stack, int amount, @Nullable LivingEntity entity) {
        if (amount <= 0 || !stack.isDamageableItem()
                || (entity != null && (entity.hasInfiniteMaterials() || (entity instanceof Player player && player.isCreative())))) {
            return amount;
        }
        return absorbSolariumDamageAmount(stack, amount);
    }

    private static int absorbSolariumDamageAmount(ItemStack stack, int amount) {
        int sheath = solariumSheath(stack);
        int absorbed = Math.min(sheath, amount);
        if (absorbed > 0 || !stack.has(VEDataComponents.SOLARIUM_DURABILITY_BONUS)) {
            stack.set(VEDataComponents.SOLARIUM_DURABILITY_BONUS, sheath - absorbed);
        }
        return amount - absorbed;
    }

    private static int solariumSheath(ItemStack stack) {
        return stack.getOrDefault(VEDataComponents.SOLARIUM_DURABILITY_BONUS, Config.SOLARIUM_PROTECTIVE_SHEATH_HITS.get());
    }

}
