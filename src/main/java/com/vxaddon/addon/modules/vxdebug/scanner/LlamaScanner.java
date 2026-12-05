package com.vxaddon.addon.modules.vxdebug.scanner;

import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;
import com.vxaddon.addon.modules.vxdebug.data.DetectionType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class LlamaScanner {

    public DetectionResult scan(Level world, int chunkX, int chunkZ) {
        DetectionResult result = new DetectionResult();

        if (world == null) return result;

        int minX = chunkX << 4;
        int minZ = chunkZ << 4;

        AABB area = new AABB(
            minX, world.getMinY(), minZ,
            minX + 16, world.getMaxY(), minZ + 16
        );

        for (Entity entity : world.getEntitiesOfClass(Entity.class, area)) {
            EntityType<?> type = entity.getType();

            if (type != EntityType.LLAMA
                && type != EntityType.TRADER_LLAMA) {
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
