package com.vxaddon.addon.modules.vxdebug.scanner;

import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;
import com.vxaddon.addon.modules.vxdebug.data.DetectionType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.level.Level;

public class LlamaScanner {

    public DetectionResult scan(Level world, int chunkX, int chunkZ) {
        DetectionResult result = new DetectionResult();

        if (world == null) return result;

        for (Entity entity : world.entitiesForRendering()) {
            if (!(entity instanceof Llama)) continue;

            int entityChunkX = entity.chunkPosition().x;
            int entityChunkZ = entity.chunkPosition().z;

            if (entityChunkX != chunkX || entityChunkZ != chunkZ) {
                continue;
            }

            result.add(
                DetectionType.LLAMA,
                BlockPos.containing(entity.position())
            );
        }

        return result;
    }
}
