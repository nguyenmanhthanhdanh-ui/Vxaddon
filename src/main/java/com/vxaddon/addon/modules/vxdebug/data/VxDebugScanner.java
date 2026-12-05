
package com.vxaddon.addon.modules.vxdebug.scanner;

import com.vxaddon.addon.modules.vxdebug.data.ChunkCache;
import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;
import com.vxaddon.addon.modules.vxdebug.data.DetectionType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.*;

public class VxDebugScanner {
    // Ngân sách quét mỗi tick: chế độ Balanced.
    private static final int BLOCKS_PER_TICK = 4096;

    private final ChunkCache cache = new ChunkCache();
    private final Queue<ScanTask> queue = new ArrayDeque<>();
    private final Set<Long> queued = new HashSet<>();
    private final Map<Long, DetectionResult> previous = new LinkedHashMap<>();
    private final Queue<String> alerts = new ArrayDeque<>();

    public void queueChunk(ChunkPos chunk) {
        if (chunk == null) return;

        long key = chunk.toLong();

        if (cache.contains(chunk) || queued.contains(key)) return;

        queue.add(new ScanTask(chunk));
        queued.add(key);
    }

    public void tick(Level world) {
        if (world == null) return;

        int budget = BLOCKS_PER_TICK;

        while (budget > 0 && !queue.isEmpty()) {
            ScanTask task = queue.peek();
            long key = task.chunk.toLong();

            if (!world.hasChunk(task.chunk.x, task.chunk.z)) {
                queue.poll();
                queued.remove(key);
                continue;
            }

            int used = task.scan(world, budget);
            budget -= used;

            if (task.finished()) {
                task.scanEntities(world);

                DetectionResult old = previous.remove(key);
                if (old == null) old = cache.get(task.chunk);

                compare(old, task.result, task.chunk);
                cache.update(task.chunk, task.result);

                queue.poll();
                queued.remove(key);
            } else if (used == 0) {
                break;
            }
        }
    }

    private void compare(
        DetectionResult old,
        DetectionResult current,
        ChunkPos chunk
    ) {
        if (current == null) return;

        if (old == null || old.isEmpty()) {
            if (!current.isEmpty()) {
                alerts.add("VxDebug: Phát hiện mới tại chunk "
                    + chunk.x + ", " + chunk.z
                    + " (" + current.getTotalCount() + " vị trí)");
            }
            return;
        }

        List<String> changes = new ArrayList<>();

        for (DetectionType type : DetectionType.values()) {
            Set<BlockPos> before = old.getPositions(type);
            Set<BlockPos> after = current.getPositions(type);

            int added = 0;
            int removed = 0;

            for (BlockPos pos : after) {
                if (!before.contains(pos)) added++;
            }

            for (BlockPos pos : before) {
                if (!after.contains(pos)) removed++;
            }

            if (added > 0) changes.add("+" + added + " " + type);
            if (removed > 0) changes.add("-" + removed + " " + type);
        }

        if (!changes.isEmpty()) {
            alerts.add("VxDebug: Chunk "
                + chunk.x + ", " + chunk.z
                + " thay đổi: " + String.join(", ", changes));
        }

        while (alerts.size() > 100) alerts.poll();
    }

    public List<String> pollAlerts() {
        List<String> result = new ArrayList<>(alerts);
        alerts.clear();
        return result;
    }

    public void removeOutside(Set<Long> activeChunks) {
        if (activeChunks == null) return;

        for (long key : cache.getCachedChunks()) {
            if (activeChunks.contains(key)) continue;

            ChunkPos chunk = new ChunkPos(key);
            DetectionResult result = cache.get(chunk);

            if (result != null) previous.put(key, result.copy());

            cache.remove(chunk);
        }

        queue.removeIf(task -> {
            if (activeChunks.contains(task.chunk.toLong())) return false;

            queued.remove(task.chunk.toLong());
            return true;
        });

        while (previous.size() > 256) {
            Iterator<Long> iterator = previous.keySet().iterator();
            iterator.next();
            iterator.remove();
        }
    }

    public void invalidate(ChunkPos chunk) {
        if (chunk == null) return;

        long key = chunk.toLong();
        DetectionResult old = cache.get(chunk);

        if (old != null) previous.put(key, old.copy());

        cache.remove(chunk);
        queued.remove(key);
        queue.removeIf(task -> task.chunk.equals(chunk));
    }

    public void clear() {
        cache.clear();
        queue.clear();
        queued.clear();
        previous.clear();
        alerts.clear();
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

                if (state.is(Blocks.VINE)) {
                    result.add(DetectionType.VINE, pos);
                }

                if (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT)) {
                    result.add(DetectionType.KELP, pos);
                }

                if ((state.is(Blocks.BEEHIVE) || state.is(Blocks.BEE_NEST))
                    && state.getValue(BeehiveBlock.HONEY_LEVEL) == 5) {
                    result.add(DetectionType.BEEHIVE, pos);
                }

                if (state.is(Blocks.POINTED_DRIPSTONE)) {
                    result.add(DetectionType.DRIPSTONE, pos);
                }

                index++;
                used++;
            }

            return used;
        }

        private void scanEntities(Level world) {
            int minX = chunk.getMinBlockX();
            int minZ = chunk.getMinBlockZ();

            AABB area = new AABB(
                minX, world.getMinY(), minZ,
                minX + 16, world.getMaxY(), minZ + 16
            );

            for (Entity entity : world.getEntitiesOfClass(Entity.class, area)) {
                EntityType<?> type = entity.getType();

                if (type == EntityType.LLAMA
                    || type == EntityType.TRADER_LLAMA) {
                    result.add(
                        DetectionType.LLAMA,
                        BlockPos.containing(entity.position())
                    );
                }

                if (type == EntityType.PILLAGER) {
                    result.add(
                        DetectionType.PILLAGER,
                        BlockPos.containing(entity.position())
                    );
                }
            }
        }

        private boolean finished() {
            return index >= 256 * (maxY - minY);
        }
    }
                }
