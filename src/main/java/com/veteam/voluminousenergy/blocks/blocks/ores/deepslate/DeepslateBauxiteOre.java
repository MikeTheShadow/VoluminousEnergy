package com.veteam.voluminousenergy.blocks.blocks.ores.deepslate;

import com.veteam.voluminousenergy.blocks.blocks.ores.VEOreBlock;
import com.veteam.voluminousenergy.datagen.MaterialConstants;
import com.veteam.voluminousenergy.datagen.VETagDataGenerator;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

public class DeepslateBauxiteOre extends VEOreBlock {
    public DeepslateBauxiteOre() {
        super(Properties.of().setId(VERegistryHelper.currentBlockId())
                .sound(BlockSoundSets.STONE)
                .strength(2.0f)
                .requiresCorrectToolForDrops()
        );
        setRName("deepslate_bauxite_ore");
        VETagDataGenerator.setRequiresPickaxe(this);
        MaterialConstants.setBauxiteTier(this);
    }

    @Override
    protected int xpOnDrop(RandomSource rand) {
        return 0;
    }
}
