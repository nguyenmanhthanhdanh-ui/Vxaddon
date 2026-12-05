package com.vxaddon.addon.modules.vxdebug.scanner;

import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;
import com.vxaddon.addon.modules.vxdebug.data.DetectionType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public class DripstoneScanner {

    public DetectionResult scan(Level world, int chunkX, int chunkZ) {
        DetectionResult result = new DetectionResult();

        if (world == null) return result;

        int minX = chunkX << 4;
        int minZ = chunkZ << 4;

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                for (int y = world.getMinY(); y < world.getMaxY(); y++) {
                    BlockPos pos = new BlockPos(x, y, z);

                    if (world.getBlockState(pos).is(Blocks.POINTED_DRIPSTONE)) {
                        result.add(DetectionType.DRIPSTONE, pos);
                    }
                }
            }
        }

        return result;
    }
}
