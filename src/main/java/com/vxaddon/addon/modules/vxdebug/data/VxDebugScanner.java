package com.vxaddon.addon.modules.vxdebug.scanner;

import com.vxaddon.addon.modules.vxdebug.data.ChunkCache;
import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;
import com.vxaddon.addon.modules.vxdebug.data.DetectionType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BeehiveBlock;

import java.util.*;

public class VxDebugScanner {
    private static final int BLOCKS_PER_TICK = 4096;

    private final ChunkCache cache = new ChunkCache();
    private final Queue<ScanTask> queue = new ArrayDeque<>();
    private final Set<Long> queued = new HashSet<>();

    public void queueChunk(ChunkPos chunk) {
        if (cache.contains(chunk) || queued.contains(chunk.toLong())) return;

        queue.add(new ScanTask(chunk));
        queued.add(chunk.toLong());
    }

    public void tick(Level world) {
        if (world == null) return;

        int budget = BLOCKS_PER_TICK;

        while (budget > 0 && !queue.isEmpty()) {
            ScanTask task = queue.peek();

            if (!world.hasChunk(task.chunk.x, task.chunk.z)) {
                queue.poll();
                queued.remove(task.chunk.toLong());
                continue;
            }

            int used = task.scan(world, budget);
            budget -= used;

            if (task.finished()) {
                cache.update(task.chunk, task.result);
                queue.poll();
                queued.remove(task.chunk.toLong());
            } else if (used == 0) {
                break;
            }
        }
    }

    public void invalidate(ChunkPos chunk) {
        cache.remove(chunk);
        queued.remove(chunk.toLong());
        queue.removeIf(task -> task.chunk.equals(chunk));
    }

    public void clear() {
        cache.clear();
        queue.clear();
        queued.clear();
    }

    public DetectionResult getResult(ChunkPos chunk) {
        return cache.get(chunk);
    }

    public ChunkCache getCache() {
        return cache;
    }

    private static class ScanTask {
        private final ChunkPos chunk;
        private final int minY;
        private final int maxY;
        private final DetectionResult result = new DetectionResult();
        private int index;

        private ScanTask(ChunkPos chunk) {
            this.chunk = chunk;
            this.minY = -64;
            this.maxY = 320;
        }

        private int scan(Level world, int budget) {
            int used = 0;

            while (used < budget && !finished()) {
                int x = chunk.getMinBlockX() + (index & 15);
                int z = chunk.getMinBlockZ() + ((index >> 4) & 15);
                int y = minY + (index >> 8);

                BlockPos pos = new BlockPos(x, y, z);
                var state = world.getBlockState(pos);

                if (state.is(Blocks.VINE))
                    result.add(DetectionType.VINE, pos);

                if (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT))
                    result.add(DetectionType.KELP, pos);

                if ((state.is(Blocks.BEEHIVE) || state.is(Blocks.BEE_NEST))
                    && state.getValue(BeehiveBlock.HONEY_LEVEL) == 5)
                    result.add(DetectionType.BEEHIVE, pos);

                if (state.is(Blocks.POINTED_DRIPSTONE))
                    result.add(DetectionType.DRIPSTONE, pos);

                index++;
                used++;
            }

            return used;
        }

        private boolean finished() {
            return index >= 256 * (maxY - minY);
        }
    }
}
