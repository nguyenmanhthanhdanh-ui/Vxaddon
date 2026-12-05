package com.vxaddon.addon.modules.vxdebug.scanner;

import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;
import com.vxaddon.addon.modules.vxdebug.data.DetectionType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.level.Level;

public class PillagerScanner {

    public DetectionResult scan(Level world, int chunkX, int chunkZ) {
        DetectionResult result = new DetectionResult();

        if (world == null) return result;

        for (Entity entity : world.entitiesForRendering()) {
            if (!(entity instanceof Pillager)) continue;

            if (entity.chunkPosition().x != chunkX
                || entity.chunkPosition().z != chunkZ) {
                continue;
            }

            result.add(
                DetectionType.PILLAGER,
                BlockPos.containing(entity.position())
            );
        }

        return result;
    }
}
