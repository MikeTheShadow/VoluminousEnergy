package com.veteam.voluminousenergy.events;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.client.renderers.fluid.GaseousFluidRenderer;
import com.veteam.voluminousenergy.fluids.*;
import com.veteam.voluminousenergy.items.tools.multitool.Multitool;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.util.VEClientSide;
import com.veteam.voluminousenergy.util.extensions.VEFluidClientExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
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
        event.registerFluidType(Oxygen.OXYGEN_FLUID_TYPE.getFluidClientExtension(), VEFluids.OXYGEN_FLUID_TYPE_REG.get());
        event.registerFluidType(CrudeOil.CRUDE_OIL_FLUID_TYPE.getFluidClientExtension(), VEFluids.CRUDE_OIL_FLUID_TYPE_REG.get());
        event.registerFluidType(Naphtha.NAPHTHA_FLUID_TYPE.getFluidClientExtension(), VEFluids.NAPHTHA_FLUID_TYPE_REG.get());
        event.registerFluidType(RedFumingNitricAcid.RFNA_FLUID_TYPE.getFluidClientExtension(), VEFluids.RFNA_FLUID_TYPE_REG.get());
        event.registerFluidType(WhiteFumingNitricAcid.WFNA_FLUID_TYPE.getFluidClientExtension(), VEFluids.WFNA_FLUID_TYPE_REG.get());
        event.registerFluidType(Mercury.MERCURY_FLUID_TYPE.getFluidClientExtension(), VEFluids.MERCURY_FLUID_TYPE_REG.get());
        event.registerFluidType(SulfuricAcid.SULFURIC_ACID_FLUID_TYPE.getFluidClientExtension(), VEFluids.SULFURIC_ACID_FLUID_TYPE_REG.get());
        event.registerFluidType(DinitrogenTetroxide.DINITROGEN_TETROXIDE_FLUID_TYPE.getFluidClientExtension(), VEFluids.DINITROGEN_TETROXIDE_FLUID_TYPE_REG.get());
        event.registerFluidType(CompressedAir.COMPRESSED_AIR_FLUID_TYPE.getFluidClientExtension(), VEFluids.COMPRESSED_AIR_FLUID_TYPE_REG.get());
        event.registerFluidType(Nitrogen.NITROGEN_FLUID_TYPE.getFluidClientExtension(), VEFluids.NITROGEN_FLUID_TYPE_REG.get());
        event.registerFluidType(Biofuel.BIOFUEL_FLUID_TYPE.getFluidClientExtension(), VEFluids.BIOFUEL_FLUID_TYPE_REG.get());
        event.registerFluidType(Diesel.DIESEL_FLUID_TYPE.getFluidClientExtension(), VEFluids.DIESEL_FLUID_TYPE_REG.get());
        event.registerFluidType(Gasoline.GASOLINE_FLUID_TYPE.getFluidClientExtension(), VEFluids.GASOLINE_FLUID_TYPE_REG.get());
        event.registerFluidType(Nitroglycerin.NITROGLYCERIN_FLUID_TYPE.getFluidClientExtension(), VEFluids.NITROGLYCERIN_FLUID_TYPE_REG.get());
        event.registerFluidType(LightFuel.LIGHT_FUEL_FLUID_TYPE.getFluidClientExtension(), VEFluids.LIGHT_FUEL_FLUID_TYPE_REG.get());
        event.registerFluidType(LiquefiedCoal.LIQUEFIED_COAL_FLUID_TYPE.getFluidClientExtension(), VEFluids.LIQUEFIED_COAL_TYPE_REG.get());
        event.registerFluidType(LiquefiedCoke.LIQUEFIED_COKE_FLUID_TYPE.getFluidClientExtension(), VEFluids.LIQUEFIED_COKE_FLUID_TYPE_REG.get());
        event.registerFluidType(TreeSap.TREE_SAP_FLUID_TYPE.getFluidClientExtension(), VEFluids.TREE_SAP_FLUID_TYPE_REG.get());
        event.registerFluidType(Treethanol.TREETHANOL_FLUID_TYPE.getFluidClientExtension(), VEFluids.TREETHANOL_FLUID_TYPE_REG.get());
        event.registerFluidType(Ammonia.AMMONIA_FLUID_TYPE.getFluidClientExtension(), VEFluids.AMMONIA_FLUID_TYPE_REG.get());
        event.registerFluidType(AmmoniumNitrateSolution.AMMONIUM_NITRATE_SOLUTION_FLUID_TYPE.getFluidClientExtension(), VEFluids.AMMONIUM_NITRATE_SOLUTION_FLUID_TYPE_REG.get());
        event.registerFluidType(Hydrogen.HYDROGEN_FLUID_TYPE.getFluidClientExtension(), VEFluids.HYDROGEN_FLUID_TYPE_REG.get());
        event.registerFluidType(NaturalGas.NATURAL_GAS_FLUID_TYPE.getFluidClientExtension(), VEFluids.NATURAL_GAS_FLUID_TYPE_REG.get());
    }

    @SubscribeEvent
    public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        CustomFluidRenderer gaseousFluidRenderer = new GaseousFluidRenderer();
        for (DeferredHolder<Fluid, ? extends Fluid> holder : VEFluids.VE_FLUIDS.getEntries()) {
            Fluid fluid = holder.get();
            if (fluid.getFluidType() instanceof VEFluidType veFluidType) {
                VEFluidClientExtension ext = veFluidType.getFluidClientExtension();
                Material stillMaterial = new Material(ext.getStillTexture());
                Material flowingMaterial = new Material(ext.getFlowingTexture());
                Identifier overlay = ext.getOverlayTexture();
                Material overlayMaterial = overlay != null ? new Material(overlay) : null;
                FluidTintSource tintSource = fluidState -> ext.getTintColor();
                CustomFluidRenderer customRenderer = fluid instanceof VEFlowingGasFluid ? gaseousFluidRenderer : null;
                event.register(new FluidModel.Unbaked(stillMaterial, flowingMaterial, overlayMaterial, tintSource, customRenderer), fluid);
            }
        }
    }
}
