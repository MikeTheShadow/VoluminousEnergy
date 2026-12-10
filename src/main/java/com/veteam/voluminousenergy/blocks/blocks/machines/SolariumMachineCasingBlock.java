package com.veteam.voluminousenergy.blocks.blocks.machines;

import com.veteam.voluminousenergy.datagen.VETagDataGenerator;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

public class SolariumMachineCasingBlock extends Block {
    public SolariumMachineCasingBlock() {
        super(Block.Properties.of().setId(VERegistryHelper.currentBlockId())
                .sound(BlockSoundSets.METAL)
                .strength(25.0F, 1200.0F)
                .requiresCorrectToolForDrops()
        );
        VETagDataGenerator.setRequiresPickaxe(this);
        VETagDataGenerator.setRequiresSolariumAndBlacklistLowerTiers(this);
    }
}
