package com.veteam.voluminousenergy.util;

import com.veteam.voluminousenergy.tools.Config;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

public class ToolUtil {

    public static void SolariumTooltipAppend(ItemStack stack, Consumer<Component> tooltip) {
        int bonus = solariumSheath(stack);

        Component translatedComponent = TextUtil.translateString("text.voluminousenergy.protective_sheath");
        String translatedString = translatedComponent.getString();
        Component textComponent = Component.nullToEmpty(translatedString + ": " + bonus);
        tooltip.accept(textComponent);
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
