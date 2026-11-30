package com.veteam.voluminousenergy.util;

import com.veteam.voluminousenergy.sounds.VESounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class VEClientSide {

    // Beam sounds come from the server, so the client keeps the instances it was told to play in order
    // to stop one laser's sounds without silencing the rest.
    private static final Map<BlockPos, List<SoundInstance>> LASER_SOUNDS = new HashMap<>();

    public static Level getClientWorld() {
        return Minecraft.getInstance().level;
    }

    public static Player getPlayer() {
        return Minecraft.getInstance().player;
    }

    /**
     * Records a Dimensional Laser beam sound starting to play, so {@link #stopLaserSounds} can stop it.
     */
    public static void trackLaserSound(SoundInstance sound) {
        if (!sound.getLocation().equals(VESounds.ENERGY_BEAM_ACTIVATE.getLocation())
                && !sound.getLocation().equals(VESounds.ENERGY_BEAM_FIRED.getLocation())) {
            return;
        }
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        LASER_SOUNDS.entrySet().removeIf(entry -> {
            entry.getValue().removeIf(playing -> !manager.isActive(playing));
            return entry.getValue().isEmpty();
        });
        List<SoundInstance> sounds = LASER_SOUNDS.computeIfAbsent(BlockPos.containing(sound.getX(), sound.getY(), sound.getZ()), pos -> new ArrayList<>());
        sounds.add(sound);
    }

    /**
     * Stops the beam sounds of the Dimensional Laser at the position.
     */
    public static void stopLaserSounds(BlockPos pos) {
        List<SoundInstance> sounds = LASER_SOUNDS.remove(pos);
        if (sounds != null) {
            sounds.forEach(Minecraft.getInstance().getSoundManager()::stop);
        }
    }

    /**
     * Stops and forgets every tracked Dimensional Laser beam sound, for level unload and disconnect.
     */
    public static void clearLaserSounds() {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        for (List<SoundInstance> sounds : LASER_SOUNDS.values()) {
            sounds.forEach(manager::stop);
        }
        LASER_SOUNDS.clear();
    }

}
