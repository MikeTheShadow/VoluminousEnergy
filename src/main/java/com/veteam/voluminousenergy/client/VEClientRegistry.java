package com.veteam.voluminousenergy.client;

import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.containers.VEContainer;
import com.veteam.voluminousenergy.blocks.screens.AirCompressorScreen;
import com.veteam.voluminousenergy.blocks.screens.AqueoulizerScreen;
import com.veteam.voluminousenergy.blocks.screens.BatteryBoxScreen;
import com.veteam.voluminousenergy.blocks.screens.BlastFurnaceScreen;
import com.veteam.voluminousenergy.blocks.screens.CentrifugalAgitatorScreen;
import com.veteam.voluminousenergy.blocks.screens.CentrifugalSeparatorScreen;
import com.veteam.voluminousenergy.blocks.screens.CombustionGeneratorScreen;
import com.veteam.voluminousenergy.blocks.screens.CompressorScreen;
import com.veteam.voluminousenergy.blocks.screens.CrusherScreen;
import com.veteam.voluminousenergy.blocks.screens.DimensionalLaserScreen;
import com.veteam.voluminousenergy.blocks.screens.DistillationUnitScreen;
import com.veteam.voluminousenergy.blocks.screens.ElectricFurnaceScreen;
import com.veteam.voluminousenergy.blocks.screens.ElectrolyzerScreen;
import com.veteam.voluminousenergy.blocks.screens.FluidElectrolyzerScreen;
import com.veteam.voluminousenergy.blocks.screens.FluidMixerScreen;
import com.veteam.voluminousenergy.blocks.screens.GasFiredFurnaceScreen;
import com.veteam.voluminousenergy.blocks.screens.HydroponicIncubatorScreen;
import com.veteam.voluminousenergy.blocks.screens.ImplosionCompressorScreen;
import com.veteam.voluminousenergy.blocks.screens.PrimitiveBlastFurnaceScreen;
import com.veteam.voluminousenergy.blocks.screens.PrimitiveSolarPanelScreen;
import com.veteam.voluminousenergy.blocks.screens.PrimitiveStirlingGeneratorScreen;
import com.veteam.voluminousenergy.blocks.screens.PumpScreen;
import com.veteam.voluminousenergy.blocks.screens.SawmillScreen;
import com.veteam.voluminousenergy.blocks.screens.SolarPanelScreen;
import com.veteam.voluminousenergy.blocks.screens.StirlingGeneratorScreen;
import com.veteam.voluminousenergy.blocks.screens.ToolingStationScreen;
import com.veteam.voluminousenergy.blocks.screens.tank.AluminumTankScreen;
import com.veteam.voluminousenergy.blocks.screens.tank.EighzoTankScreen;
import com.veteam.voluminousenergy.blocks.screens.tank.NetheriteTankScreen;
import com.veteam.voluminousenergy.blocks.screens.tank.NighaliteTankScreen;
import com.veteam.voluminousenergy.blocks.screens.tank.SolariumTankScreen;
import com.veteam.voluminousenergy.blocks.screens.tank.TitaniumTankScreen;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.client.renderers.entity.LaserBlockEntityRenderer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Fills the client registries, whose entries are found under the id of the menu type or block entity
 * type they belong to.
 */
public class VEClientRegistry {

    private VEClientRegistry() {
    }

    public static void registerMenuScreens(RegisterEvent.RegisterHelper<MenuScreens.ScreenConstructor<?, ?>> helper) {
        screen(helper, VEBlocks.PRIMITIVE_BLAST_FURNACE, PrimitiveBlastFurnaceScreen::new);
        screen(helper, VEBlocks.PRIMITIVE_STIRLING_GENERATOR, PrimitiveStirlingGeneratorScreen::new);
        screen(helper, VEBlocks.CRUSHER, CrusherScreen::new);
        screen(helper, VEBlocks.ELECTROLYZER, ElectrolyzerScreen::new);
        screen(helper, VEBlocks.CENTRIFUGAL_AGITATOR, CentrifugalAgitatorScreen::new);
        screen(helper, VEBlocks.COMPRESSOR, CompressorScreen::new);
        screen(helper, VEBlocks.STIRLING_GENERATOR, StirlingGeneratorScreen::new);
        screen(helper, VEBlocks.COMBUSTION_GENERATOR, CombustionGeneratorScreen::new);
        screen(helper, VEBlocks.AQUEOULIZER, AqueoulizerScreen::new);
        screen(helper, VEBlocks.AIR_COMPRESSOR, AirCompressorScreen::new);
        screen(helper, VEBlocks.DISTILLATION_UNIT, DistillationUnitScreen::new);
        screen(helper, VEBlocks.PUMP, PumpScreen::new);
        screen(helper, VEBlocks.GAS_FIRED_FURNACE, GasFiredFurnaceScreen::new);
        screen(helper, VEBlocks.ELECTRIC_FURNACE, ElectricFurnaceScreen::new);
        screen(helper, VEBlocks.BATTERY_BOX, BatteryBoxScreen::new);
        screen(helper, VEBlocks.PRIMITIVE_SOLAR_PANEL, PrimitiveSolarPanelScreen::new);
        screen(helper, VEBlocks.SOLAR_PANEL, SolarPanelScreen::new);
        screen(helper, VEBlocks.CENTRIFUGAL_SEPARATOR, CentrifugalSeparatorScreen::new);
        screen(helper, VEBlocks.IMPLOSION_COMPRESSOR, ImplosionCompressorScreen::new);
        screen(helper, VEBlocks.BLAST_FURNACE, BlastFurnaceScreen::new);
        screen(helper, VEBlocks.TOOLING_STATION, ToolingStationScreen::new);
        screen(helper, VEBlocks.SAWMILL, SawmillScreen::new);
        screen(helper, VEBlocks.ALUMINUM_TANK, AluminumTankScreen::new);
        screen(helper, VEBlocks.TITANIUM_TANK, TitaniumTankScreen::new);
        screen(helper, VEBlocks.NETHERITE_TANK, NetheriteTankScreen::new);
        screen(helper, VEBlocks.NIGHALITE_TANK, NighaliteTankScreen::new);
        screen(helper, VEBlocks.EIGHZO_TANK, EighzoTankScreen::new);
        screen(helper, VEBlocks.SOLARIUM_TANK, SolariumTankScreen::new);
        screen(helper, VEBlocks.DIMENSIONAL_LASER, DimensionalLaserScreen::new);
        screen(helper, VEBlocks.FLUID_ELECTROLYZER, FluidElectrolyzerScreen::new);
        screen(helper, VEBlocks.FLUID_MIXER, FluidMixerScreen::new);
        screen(helper, VEBlocks.HYDROPONIC_INCUBATOR, HydroponicIncubatorScreen::new);
    }

    public static void registerBlockEntityRenderers(RegisterEvent.RegisterHelper<BlockEntityRendererProvider<?, ?>> helper) {
        BlockEntityRendererProvider<VETileEntity, LaserBlockEntityRenderer.LaserRenderState> laser = LaserBlockEntityRenderer::new;
        helper.register(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(VEBlocks.DIMENSIONAL_LASER.tile().get()), laser);
    }

    private static <S extends Screen & MenuAccess<VEContainer>> void screen(RegisterEvent.RegisterHelper<MenuScreens.ScreenConstructor<?, ?>> helper,
                                                                            VEBlocks.BlockTileMenuRegistry machine,
                                                                            MenuScreens.ScreenConstructor<VEContainer, S> constructor) {
        helper.register(BuiltInRegistries.MENU.getKey(machine.container().get()), constructor);
    }
}
