package com.veteam.voluminousenergy.blocks.blocks.machines.tanks;

import com.veteam.voluminousenergy.blocks.blocks.machines.VEFaceableMachineBlock;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.util.NumberUtil;
import com.veteam.voluminousenergy.util.TextUtil;
import com.veteam.voluminousenergy.util.VEDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import org.jetbrains.annotations.NotNull;

import java.text.DecimalFormat;
import java.util.function.Consumer;

public abstract class TankBlock extends VEFaceableMachineBlock {

    private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("###,###");

    public TankBlock(Properties properties) {
        super(properties);
    }

    public void appendHoverText(@NotNull ItemStack stack, Item.@NotNull TooltipContext tooltipContext, @NotNull TooltipDisplay tooltipDisplay, @NotNull Consumer<Component> tooltip, @NotNull TooltipFlag flag) {
        SimpleFluidContent content = stack.get(VEDataComponents.FLUID_STACK_DATA);

        if (content == null || content.isEmpty()) {
            return;
        }
        FluidStack fluid = content.copy();

        int tankCapacity = this.getTankCapacity() * 1000;

        if (Config.VE_CLIENT_CONFIG.isLoaded() && Config.SHORTEN_ITEM_TOOLTIP_VALUES.get()) {
            tooltip.accept(
                    TextUtil.translateString(fluid.getHoverName().getString()).copy()
                            .append(": ")
                            .append(NumberUtil.numberToString4Fluids(fluid.getAmount()))
                            .append(" / ")
                            .append(NumberUtil.numberToString4Fluids(tankCapacity)
                            ));
        } else {
            String amount = String.format("%s mB", DECIMAL_FORMAT.format(fluid.getAmount()));
            String capacity = String.format("%s mB", DECIMAL_FORMAT.format(tankCapacity));
            tooltip.accept(TextUtil.translateString(fluid.getHoverName().getString()).copy().append(": " + amount + " / " + capacity));
        }
    }

    public abstract int getTankCapacity();
}
