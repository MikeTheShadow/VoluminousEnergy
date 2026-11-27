package com.veteam.voluminousenergy.sounds;

import com.veteam.voluminousenergy.VoluminousEnergy;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public class VESounds {

    public static final DeferredRegister<SoundEvent> VE_SOUNDS_REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, VoluminousEnergy.MODID);

    public static SoundEvent ENERGY_BEAM_ACTIVATE = register("energy_beam_activate");
    public static SoundEvent ENERGY_BEAM_FIRED = register("energy_beam_fired");
    public static SoundEvent AIR_COMPRESSOR = register("air_compressor_active");
    public static SoundEvent AQUEOULIZER = register("aqueoulizer_active");
    public static SoundEvent COMPRESSOR = register("compressor_active");
    public static SoundEvent CRUSHER = register("crusher_active");
    public static SoundEvent FURNACE = register("furnace_active");
    public static SoundEvent GENERAL_MACHINE_NOISE = register("general_machine_noise");
    public static SoundEvent IMPLOSION_COMPRESSOR = register("implosion_compressor_active");
    // TODO decide what a distillation unit sounds like. I think a hissing sound as it involves water/liquid moving through it

    private static SoundEvent register(String name) {
        SoundEvent sound = SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(VoluminousEnergy.MODID, name));
        VE_SOUNDS_REGISTRY.register(name, () -> sound);
        return sound;
    }
}
