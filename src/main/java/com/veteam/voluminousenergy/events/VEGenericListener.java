package com.veteam.voluminousenergy.events;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.client.renderers.entity.LaserBlockEntityRenderer;
import com.veteam.voluminousenergy.fluids.VEFluidType;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.items.batteries.VEEnergyItem;
import com.veteam.voluminousenergy.items.data.CombustibleFluidsData;
import com.veteam.voluminousenergy.items.tools.multitool.VEMultitoolItems;
import com.veteam.voluminousenergy.recipe.VERecipes;
import com.veteam.voluminousenergy.tools.energy.VEEnergyStorage;
import com.veteam.voluminousenergy.tools.networking.packets.*;
import com.veteam.voluminousenergy.util.CapabilityAdapters;
import com.veteam.voluminousenergy.util.MultiFluidSlotWrapper;
import com.veteam.voluminousenergy.util.VEDamageTypes;
import com.veteam.voluminousenergy.util.VEDataComponents;
import com.veteam.voluminousenergy.world.feature.VEFluidReservoirFeature;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingDrownEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.ItemAccessFluidHandler;

import java.util.List;
import java.util.Optional;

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
                        Capabilities.Item.BLOCK,
                        (level, pos, state, be, side) -> {
                            if (!(be instanceof VETileEntity tile)) {
                                return null;
                            }
                            IItemHandlerModifiable itemHandler = tile.getCapabilityMap().getItemStackHandler(side, be);
                            return itemHandler == null ? null : CapabilityAdapters.toResourceHandler(itemHandler);
                        },
                        block);
            }

            if (b.hasEnergy()) {
                event.registerBlock(
                        Capabilities.Energy.BLOCK,
                        (level, pos, state, be, side) -> {
                            if (!(be instanceof VETileEntity tile)) {
                                return null;
                            }
                            VEEnergyStorage energyStorage = tile.getCapabilityMap().getEnergyStorage();
                            return energyStorage == null ? null : CapabilityAdapters.toEnergyHandler(energyStorage);
                        },
                        block);
            }

            if (b.hasFluids()) {
                event.registerBlock(
                        Capabilities.Fluid.BLOCK,
                        (level, pos, state, be, side) -> {
                            if (!(be instanceof VETileEntity tile)) {
                                return null;
                            }
                            MultiFluidSlotWrapper fluidHandler = tile.getCapabilityMap().getFluidHandler(side, be);
                            return fluidHandler == null ? null : CapabilityAdapters.toResourceHandler(fluidHandler);
                        },
                        block);
            }
        }

        VEItems.VE_ITEM_REGISTRY.getEntries().forEach(itemDeferredHolder -> {
            Item item = itemDeferredHolder.get();
            if (item instanceof VEEnergyItem) {
                event.registerItem(Capabilities.Energy.ITEM, (stack, itemAccess) -> {
                    VEEnergyItem energyItem = (VEEnergyItem) stack.getItem();
                    return new ItemAccessEnergyHandler(itemAccess, VEDataComponents.ENERGY.get(), energyItem.getMaxEnergy(), energyItem.getMaxTransfer());
                }, item);
            }
        });

        event.registerItem(Capabilities.Fluid.ITEM, (stack, itemAccess) ->
                new ItemAccessFluidHandler(itemAccess, VEDataComponents.SIMPLE_FLUID_DATA_TYPE.get(), VETileEntity.DEFAULT_TANK_CAPACITY) {
                    @Override
                    public boolean isValid(int index, FluidResource resource) {
                        return super.isValid(index, resource) && CombustibleFluidsData.isCombustible(resource.getFluid());
                    }
                },
                VEMultitoolItems.MULTI_TOOL.get());
    }

    @SubscribeEvent
    public static void onRegistry(final RegisterEvent blockRegistryEvent) {
        VoluminousEnergy.LOGGER.info("Running: " + blockRegistryEvent.getRegistryKey()); // If you delete this you have to fix it
    }

    // Clients receive only the recipe types sent here. On a remote server's client, JEI reads the
    // VERecipe cache the client fills from them.
    @SubscribeEvent
    public static void onDataPackSync(OnDatapackSyncEvent event) {
        List<RecipeType<?>> recipeTypes = VERecipes.VERecipeTypes.VE_RECIPE_TYPES_REGISTRY.getEntries().stream()
                .<RecipeType<?>>map(DeferredHolder::get)
                .toList();
        event.sendRecipes(recipeTypes);
    }

    @SubscribeEvent
    private static void setup(final FMLCommonSetupEvent event) {
        VoluminousEnergy.setup.init();
    }

    // Vanilla skips the loot table for babies, and every size 1 Sulfur Cube is a baby, so the roll is
    // repeated here to let the raw sulfur loot modifier reach them.
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof SulfurCube sulfurCube) || !sulfurCube.isBaby()) {
            return;
        }
        if (!(sulfurCube.level() instanceof ServerLevel level) || !level.getGameRules().get(GameRules.MOB_DROPS)) {
            return;
        }
        Optional<ResourceKey<LootTable>> lootTableKey = sulfurCube.getLootTable();
        if (lootTableKey.isEmpty()) {
            return;
        }

        DamageSource source = event.getSource();
        LootParams.Builder params = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, sulfurCube)
                .withParameter(LootContextParams.ORIGIN, sulfurCube.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, source.getEntity())
                .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, source.getDirectEntity());
        Player player = sulfurCube.getLastHurtByPlayer();
        if (event.isRecentlyHit() && player != null) {
            params = params.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player).withLuck(player.getLuck());
        }

        LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(lootTableKey.get());
        lootTable.getRandomItems(params.create(LootContextParamSets.ENTITY), sulfurCube.getLootTableSeed(), stack -> {
            ItemEntity drop = new ItemEntity(level, sulfurCube.getX(), sulfurCube.getY(), sulfurCube.getZ(), stack);
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
        });
    }

    @SubscribeEvent
    public static void onPayloadRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("ve_1");
        registrar.playToServer(BoolButtonPacket.BoolButtonPayload.TYPE, BoolButtonPacket.BoolButtonPayload.STREAM_CODEC,BoolButtonPacket::handle);
        registrar.playToServer(DirectionButtonPacket.DirectionButtonPayload.TYPE, DirectionButtonPacket.DirectionButtonPayload.STREAM_CODEC,DirectionButtonPacket::handle);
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
        if (!(entity.getFluidInteraction().getFirstEyeInFluid() instanceof VEFluidType fluidType) || !fluidType.getPhysics().isGas()) {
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
        if (!(entity.getFluidInteraction().getFirstEyeInFluid() instanceof VEFluidType fluidType) || !fluidType.getPhysics().isGas()) {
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
