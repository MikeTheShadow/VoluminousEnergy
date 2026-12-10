package com.veteam.voluminousenergy.blocks.blocks.ores.deepslate;

import com.veteam.voluminousenergy.blocks.blocks.ores.VEOreBlock;
import com.veteam.voluminousenergy.datagen.MaterialConstants;
import com.veteam.voluminousenergy.datagen.VETagDataGenerator;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

public class DeepslateGalenaOre extends VEOreBlock {
    public DeepslateGalenaOre() {
        super(Properties.of().setId(VERegistryHelper.currentBlockId())
                .sound(BlockSoundSets.STONE)
                .lightLevel(l -> Config.GALENA_ORE_BLOCK_LIGHT_LEVEL.get())
                .requiresCorrectToolForDrops()
                .strength(2.0f)
        );
        setRName("deepslate_galena_ore");
        VETagDataGenerator.setRequiresPickaxe(this);
        MaterialConstants.setGalenaTier(this);
    }

    @Override
    protected int xpOnDrop(RandomSource rand) {
        return 0;
    }
}
