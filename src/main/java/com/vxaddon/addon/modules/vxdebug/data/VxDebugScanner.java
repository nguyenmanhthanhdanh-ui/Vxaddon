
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
    private final ChunkCache cache = new ChunkCache();
    private final Queue<ScanTask> queue = new ArrayDeque<>();
    private final Set<Long> queued = new HashSet<>();
    private final Map<Long, DetectionResult> previous = new LinkedHashMap<>();
    private final Queue<String> alerts = new ArrayDeque<>();

    private static final int MAX_ALERTS = 100;
    private static final int MAX_PREVIOUS = 256;

    public void queueChunk(ChunkPos chunk) {
        if (chunk == null) return;

        long key = chunk.toLong();

        if (cache.contains(chunk) || queued.contains(key)) return;

        queue.add(new ScanTask(chunk));
        queued.add(key);
    }

    public void tick(Level world, int blocksPerTick) {
        if (world == null) return;

        int budget = Math.max(1, blocksPerTick);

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

        if (old == null) {
            if (!current.isEmpty()) {
                addAlert("VxDebug: New detection in chunk "
                    + chunk.x + ", " + chunk.z);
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
            addAlert("VxDebug: Chunk " + chunk.x + ", "
                + chunk.z + " changed: " + String.join(", ", changes));
        }
    }

    private void addAlert(String message) {
        alerts.add(message);

        while (alerts.size() > MAX_ALERTS) {
            alerts.poll();
        }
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
            DetectionResult old = cache.get(chunk);

            if (old != null) {
                previous.put(key, old.copy());
            }

            cache.remove(chunk);
        }

        queue.removeIf(task -> {
            long key = task.chunk.toLong();

            if (activeChunks.contains(key)) return false;

            queued.remove(key);
            return true;
        });

        trimPrevious();
    }

    public void invalidate(ChunkPos chunk) {
        if (chunk == null) return;

        long key = chunk.toLong();
        DetectionResult old = cache.get(chunk);

        if (old != null) {
            previous.put(key, old.copy());
        }

        cache.remove(chunk);

        queue.removeIf(task -> task.chunk.equals(chunk));
        queued.remove(key);

        trimPrevious();
    }

    private void trimPrevious() {
        while (previous.size() > MAX_PREVIOUS) {
            Iterator<Long> iterator = previous.keySet().iterator();

            if (!iterator.hasNext()) break;

            iterator.next();
            iterator.remove();
        }
    }

    public DetectionResult getResult(ChunkPos chunk) {
        return cache.get(chunk);
    }

    public ChunkCache getCache() {
        return cache;
    }

    public void clear() {
        cache.clear();
        queue.clear();
        queued.clear();
        previous.clear();
        alerts.clear();
    }

    private static class ScanTask {
        private final ChunkPos chunk;
        private int minY;
        private int maxY;
        private boolean initialized;
        private final DetectionResult result = new DetectionResult();
        private int index;

        private ScanTask(ChunkPos chunk) {
            this.chunk = chunk;
        }

        private int scan(Level world, int budget) {
            if (!initialized) {
                minY = world.getMinY();
                maxY = world.getMaxY();
                initialized = true;
            }

            int used = 0;
            int total = 256 * (maxY - minY);

            while (used < budget && index < total) {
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
            AABB area = new AABB(
                chunk.getMinBlockX(), world.getMinY(), chunk.getMinBlockZ(),
                chunk.getMinBlockX() + 16, world.getMaxY(),
                chunk.getMinBlockZ() + 16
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
            return initialized
                && index >= 256 * (maxY - minY);
        }
    }
                        }
