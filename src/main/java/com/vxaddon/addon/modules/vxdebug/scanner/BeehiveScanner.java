
package com.vxaddon.addon.modules.vxdebug.scanner;

import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;
import com.vxaddon.addon.modules.vxdebug.data.DetectionType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;

public class BeehiveScanner {

    public DetectionResult scan(Level world, int chunkX, int chunkZ) {
        DetectionResult result = new DetectionResult();

        if (world == null) return result;

        int minX = chunkX << 4;
        int minZ = chunkZ << 4;

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                for (int y = world.getMinY(); y < world.getMaxY(); y++) {

                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = world.getBlockState(pos);

                    if (!state.is(Blocks.BEEHIVE)
                        && !state.is(Blocks.BEE_NEST)) {
                        continue;
                    }

                    if (world.getBlockEntity(pos) instanceof BeehiveBlockEntity beehive
                        && beehive.getHoneyLevel(state) == 5) {

                        result.add(DetectionType.BEEHIVE, pos);
                    }
                }
            }
        }

        return result;
    }
}
