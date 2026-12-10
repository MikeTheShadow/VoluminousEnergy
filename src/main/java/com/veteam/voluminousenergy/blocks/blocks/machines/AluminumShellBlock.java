package com.veteam.voluminousenergy.blocks.blocks.machines;

import com.veteam.voluminousenergy.blocks.blocks.VEBlock;
import com.veteam.voluminousenergy.datagen.VETagDataGenerator;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

public class AluminumShellBlock extends VEBlock {
    public AluminumShellBlock() {
        super(Properties.of()
                .setId(VERegistryHelper.currentBlockId())
                .sound(BlockSoundSets.METAL)
                .strength(2.0f)
                .requiresCorrectToolForDrops()
        );
        setRName("aluminum_shell");
        VETagDataGenerator.setRequiresPickaxe(this);
        VETagDataGenerator.setRequiresStoneAndBlacklistLowerTiers(this);
    }
}
