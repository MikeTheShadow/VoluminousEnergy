package com.veteam.voluminousenergy.events;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.client.renderers.entity.LaserBlockEntityRenderer;
import com.veteam.voluminousenergy.fluids.VEFluidType;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.items.batteries.VEEnergyItem;
import com.veteam.voluminousenergy.items.tools.multitool.MuiltiToolFluidHandler;
import com.veteam.voluminousenergy.items.tools.multitool.VEMultitoolItems;
import com.veteam.voluminousenergy.tools.energy.VEEnergyItemStorage;
import com.veteam.voluminousenergy.tools.networking.packets.*;
import com.veteam.voluminousenergy.util.VEDamageTypes;
import com.veteam.voluminousenergy.util.VEDataComponents;
import com.veteam.voluminousenergy.world.feature.VEFluidReservoirFeature;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingDrownEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = VoluminousEnergy.MODID)
public class VEGenericListener {
    private static final int OPEN_AIR_REFILL_PER_TICK = 4;

    @SubscribeEvent
    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(VEBlocks.DIMENSIONAL_LASER.tile().get(), LaserBlockEntityRenderer::new);
    }

    @SubscribeEvent
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (VEBlocks.RegistryWithName b : VEBlocks.REGISTERED_BLOCKS) {

            Block block = b.block().get();

            if (b.hasInventory()) {
                event.registerBlock(
                        Capabilities.ItemHandler.BLOCK,
                        (level, pos, state, be, side) -> be instanceof VETileEntity tile ? tile.getCapabilityMap().getItemStackHandler(side, be) : null,
                        block);
            }

            if (b.hasEnergy()) {
                event.registerBlock(
                        Capabilities.EnergyStorage.BLOCK,
                        (level, pos, state, be, side) -> be instanceof VETileEntity tile ? tile.getCapabilityMap().getEnergyStorage() : null,
                        block);
            }

            if (b.hasFluids()) {
                event.registerBlock(
                        Capabilities.FluidHandler.BLOCK,
                        (level, pos, state, be, side) -> be instanceof VETileEntity tile ? tile.getCapabilityMap().getFluidHandler(side, be) : null,
                        block);
            }
        }

        VEItems.VE_ITEM_REGISTRY.getEntries().forEach(itemDeferredHolder -> {
            Item item = itemDeferredHolder.get();
            if (item instanceof VEEnergyItem) {
                event.registerItem(Capabilities.EnergyStorage.ITEM, (stack, provider) ->
                {
                    VEEnergyItem energyItem = (VEEnergyItem) stack.getItem();
                    return new VEEnergyItemStorage(stack, energyItem.getMaxEnergy(), energyItem.getMaxTransfer());
                }, item);
            }
        });

        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, provider) ->
                new MuiltiToolFluidHandler(
                        VEDataComponents.SIMPLE_FLUID_DATA_TYPE,
                        stack),
                VEMultitoolItems.MULTI_TOOL.get());
    }

    @SubscribeEvent
    public static void onRegistry(final RegisterEvent blockRegistryEvent) {
        VoluminousEnergy.LOGGER.info("Running: " + blockRegistryEvent.getRegistryKey()); // If you delete this you have to fix it
    }

    @SubscribeEvent
    private static void setup(final FMLCommonSetupEvent event) {
        VoluminousEnergy.setup.init();
    }

    @SubscribeEvent
    public static void onPayloadRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("ve_1");
        registrar.playBidirectional(BoolButtonPacket.BoolButtonPayload.TYPE, BoolButtonPacket.BoolButtonPayload.STREAM_CODEC,BoolButtonPacket::handle);
        registrar.playBidirectional(DirectionButtonPacket.DirectionButtonPayload.TYPE, DirectionButtonPacket.DirectionButtonPayload.STREAM_CODEC,DirectionButtonPacket::handle);
        registrar.playToServer(TankBoolPacket.TankBoolPacketPayload.TYPE, TankBoolPacket.TankBoolPacketPayload.STREAM_CODEC,TankBoolPacket::handle);
        registrar.playToServer(TankDirectionPacket.TankDirectionPayload.TYPE, TankDirectionPacket.TankDirectionPayload.STREAM_CODEC,TankDirectionPacket::handle);
        registrar.playToServer(BatteryBoxSendOutPowerPacket.BatteryBoxSendOutPowerPayload.TYPE, BatteryBoxSendOutPowerPacket.BatteryBoxSendOutPowerPayload.STREAM_CODEC,BatteryBoxSendOutPowerPacket::handle);
        registrar.playToClient(ClientBoundFluidDataPacket.ClientBoundFluidDataPayload.TYPE, ClientBoundFluidDataPacket.ClientBoundFluidDataPayload.STREAM_CODEC,ClientBoundFluidDataPacket::handle);
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        VEFluidReservoirFeature.forgetLevel(event.getLevel());
    }

    /**
     * Makes Voluminous Energy gases breathable or asphyxiating. An asphyxiant gas overrides the
     * protection NeoForge grants for Water Breathing and Conduit Power, and a breathable gas refills air
     * as open air does, which NeoForge withholds for every non-air fluid.
     */
    @SubscribeEvent
    public static void onLivingBreathe(LivingBreatheEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.getEyeInFluidType() instanceof VEFluidType fluidType) || !fluidType.getPhysics().isGas()) {
            return;
        }
        if (!entity.canDrownInFluidType(fluidType)) {
            event.setCanBreathe(true);
            event.setRefillAirAmount(OPEN_AIR_REFILL_PER_TICK);
            return;
        }
        if (entity instanceof Player player && player.getAbilities().invulnerable) {
            return;
        }
        event.setCanBreathe(false);
    }

    @SubscribeEvent
    public static void onLivingDrown(LivingDrownEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.getEyeInFluidType() instanceof VEFluidType fluidType) || !fluidType.getPhysics().isGas()) {
            return;
        }
        event.setBubbleCount(0);
        float damage = event.getDamageAmount();
        event.setDamageAmount(0.0F);
        if (event.isDrowning() && damage > 0.0F) {
            entity.hurt(VEDamageTypes.asphyxiation(entity.level()), damage);
        }
    }
}
