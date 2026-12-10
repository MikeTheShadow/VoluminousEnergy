package com.veteam.voluminousenergy.recipe.processor;

import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

public class SolarPanelProcessor implements AbstractRecipeProcessor {

    int generationAmount;

    public SolarPanelProcessor(int generationAmount) {
        this.generationAmount = generationAmount;
    }

    @Override
    public void tick(VETileEntity tile) {
        int generation = (int) (generationAmount * solarIntensity(tile.getLevel(), tile.getBlockPos()));

        if (generation != tile.getEnergy().getProduction()) {
            tile.getEnergy().setProduction(generation);
            tile.setLit(generation > 0);
            tile.setChanged();
        }

        if (generation > 0 && !tile.getEnergy().isFullyCharged()) {
            tile.getEnergy().addEnergy(generation);
            tile.setChanged();
        }
    }

    /**
     * Cosine curve based off the location of the Sun(? I think, at least it looks
     * like that)
     * Noon is the Zenith, hence why we use a cosine curve, since cosine curves
     * start at a max
     * amplitude, which of course is Noon/Zenith. We do manipulate the curve a bit
     * to make it more "reasonable"
     */
    protected float solarIntensity(Level level, BlockPos pos) {
        // In 26.1 The End sets hasSkyLight for End flashes; only OVERWORLD skyboxes have a sun.
        if (!level.dimensionType().hasSkyLight()
                || level.dimensionType().skybox() != DimensionType.Skybox.OVERWORLD
                || !level.canSeeSky(pos.above()))
            return 0.0f;

        float celestialAngle = (float) Math.toRadians(level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, pos)); // Zenith = 0rad

        if (celestialAngle > Math.PI)
            celestialAngle = (2 * ((float) Math.PI) - celestialAngle);

        float intensity = Mth.cos(0.2f + (celestialAngle / 1.2f));
        intensity = Math.clamp(intensity, 0.0F, 1.0F);

        if (intensity > 0.1f) {
            intensity = intensity * 1.5f;
            if (intensity > 1f)
                intensity = 1f;
        }

        if (intensity > 0) {
            if (level.isThundering())
                return intensity * 0.2f;
            if (level.isRaining())
                return intensity * 0.6f;
        }

        return intensity;
    }

    @Override
    public AbstractRecipeProcessor copy() {
        return new SolarPanelProcessor(generationAmount);
    }
}
