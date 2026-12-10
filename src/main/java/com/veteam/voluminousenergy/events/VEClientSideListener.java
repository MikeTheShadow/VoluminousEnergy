package com.veteam.voluminousenergy.events;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.client.renderers.fluid.GaseousFluidRenderer;
import com.veteam.voluminousenergy.fluids.VEFlowingFluid;
import com.veteam.voluminousenergy.fluids.VEFlowingGasFluid;
import com.veteam.voluminousenergy.fluids.VEFluids;
import com.veteam.voluminousenergy.items.tools.multitool.Multitool;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.util.VEClientSide;
import com.veteam.voluminousenergy.util.extensions.VEFluidClientExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.fluid.CustomFluidRenderer;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

@EventBusSubscriber(modid = VoluminousEnergy.MODID, value = Dist.CLIENT)
public class VEClientSideListener {
    private static final int UNTINTED = 0xFFFFFFFF;

    /**
     * Fills the recipe cache from a remote server's recipes. A server running in this game, singleplayer
     * or opened to LAN, fills the shared cache itself.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDataPackSync(RecipesReceivedEvent event) {
        if (Minecraft.getInstance().getSingleplayerServer() == null) {
            VERecipe.updateCache(event.getRecipeMap().values());
        }
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        VETileEntity.setOnLaserRemoved(VEClientSide::stopLaserSounds);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlaySound(PlaySoundEvent event) {
        if (event.getSound() != null) {
            VEClientSide.trackLaserSound(event.getSound());
        }
    }

    @SubscribeEvent
    public static void onClientLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            VEClientSide.clearLaserSounds();
        }
    }

    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        VEClientSide.clearLaserSounds();
    }

    private static Block lastBlockCache = null;
    private static ItemStack lastToolCache = ItemStack.EMPTY;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerHighlightBlock(ExtractBlockOutlineRenderStateEvent renderEvent) {
        Player player = Minecraft.getInstance().player;
        ItemStack mainHand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!(mainHand.getItem() instanceof Multitool multitool)) {
            return;
        }

        BlockState block = renderEvent.getBlockState();
        if (block.getBlock() == lastBlockCache && ItemStack.matches(mainHand, lastToolCache)) {
            return;
        }
        multitool.setToolState(mainHand, block);
        lastBlockCache = block.getBlock();
        lastToolCache = mainHand.copy();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        for (DeferredHolder<Fluid, ? extends Fluid> holder : VEFluids.VE_FLUIDS.getEntries()) {
            if (holder.get() instanceof VEFlowingFluid fluid) {
                event.registerFluid(new VEFluidClientExtension(fluid.getTraits().physics(), fluid.getTraits().overlayColour()), fluid);
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        CustomFluidRenderer gaseousFluidRenderer = new GaseousFluidRenderer();
        FluidTintSource tintSource = fluidState -> UNTINTED;
        for (DeferredHolder<Fluid, ? extends Fluid> holder : VEFluids.VE_FLUIDS.getEntries()) {
            if (holder.get() instanceof VEFlowingFluid fluid) {
                Material stillMaterial = new Material(fluid.getTraits().stillTexture());
                Material flowingMaterial = new Material(fluid.getTraits().flowingTexture());
                CustomFluidRenderer customRenderer = fluid instanceof VEFlowingGasFluid ? gaseousFluidRenderer : null;
                event.register(fluid, new FluidModel.Unbaked(stillMaterial, flowingMaterial, null, tintSource, customRenderer));
            }
        }
    }
}
