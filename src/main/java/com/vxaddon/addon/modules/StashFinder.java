package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class StashFinder extends Module {
    // Full vertical scan range. Both endpoints are included.
    private static final int SCAN_MIN_Y = -58;
    private static final int SCAN_MAX_Y = 320;
    private static final int RESCAN_INTERVAL = 100;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgBlocks = settings.createGroup("Storage Types");
    private final SettingGroup sgAlerts = settings.createGroup("Alerts");
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<Integer> distance = sgGeneral.add(
        new IntSetting.Builder()
            .name("distance")
            .description("Số chunk tối đa cần quét quanh người chơi.")
            .defaultValue(8)
            .min(1)
            .max(32)
            .sliderMin(1)
            .sliderMax(32)
            .build()
    );

    private final Setting<Integer> minStorage = sgGeneral.add(
        new IntSetting.Builder()
            .name("min-storage")
            .description("Số storage tối thiểu trong một chunk để đánh dấu stash.")
            .defaultValue(4)
            .min(2)
            .max(64)
            .sliderMin(2)
            .sliderMax(32)
            .build()
    );

    private final Setting<Integer> scanSpeed = sgGeneral.add(
        new IntSetting.Builder()
            .name("scan-speed")
            .description("Số block tối đa được kiểm tra mỗi tick.")
            .defaultValue(24000)
            .min(1000)
            .max(100000)
            .sliderMin(1000)
            .sliderMax(50000)
            .build()
    );

    private final Setting<Boolean> chests = sgBlocks.add(
        new BoolSetting.Builder()
            .name("chests")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> trappedChests = sgBlocks.add(
        new BoolSetting.Builder()
            .name("trapped-chests")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> barrels = sgBlocks.add(
        new BoolSetting.Builder()
            .name("barrels")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> shulkers = sgBlocks.add(
        new BoolSetting.Builder()
            .name("shulker-boxes")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> enderChests = sgBlocks.add(
        new BoolSetting.Builder()
            .name("ender-chests")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> chatFeedback = sgAlerts.add(
        new BoolSetting.Builder()
            .name("chat-feedback")
            .description("Báo chunk stash, số lượng và tọa độ trong chat.")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> feedbackSound = sgAlerts.add(
        new BoolSetting.Builder()
            .name("feedback-sound")
            .defaultValue(true)
            .visible(chatFeedback::get)
            .build()
    );

    private final Setting<Boolean> showChunk = sgRender.add(
        new BoolSetting.Builder()
            .name("show-chunk")
            .description("Tô dấu chunk có stash đạt ngưỡng.")
            .defaultValue(true)
            .build()
    );

    private final Setting<Integer> showChunkHeight = sgRender.add(
        new IntSetting.Builder()
            .name("show-chunk-height")
            .defaultValue(100)
            .min(SCAN_MIN_Y)
            .max(SCAN_MAX_Y)
            .sliderMin(SCAN_MIN_Y)
            .sliderMax(SCAN_MAX_Y)
            .visible(showChunk::get)
            .build()
    );

    private final Setting<Boolean> showStorageBlocks = sgRender.add(
        new BoolSetting.Builder()
            .name("show-storage-blocks")
            .description("Vẽ ESP lên từng storage trong chunk stash.")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> tracers = sgRender.add(
        new BoolSetting.Builder()
            .name("tracers")
            .description("Vẽ tracer tới vị trí storage đầu tiên trong mỗi chunk stash.")
            .defaultValue(true)
            .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(
        new EnumSetting.Builder<ShapeMode>()
            .name("shape-mode")
            .defaultValue(ShapeMode.Both)
            .build()
    );

    private final Setting<Integer> opacity = sgRender.add(
        new IntSetting.Builder()
            .name("fill-opacity")
            .defaultValue(35)
            .min(0)
            .max(255)
            .sliderMin(0)
            .sliderMax(255)
            .build()
    );

    private final Setting<SettingColor> color = sgRender.add(
        new ColorSetting.Builder()
            .name("color")
            .defaultValue(new SettingColor(255, 170, 40, 255))
            .build()
    );

    private final Map<ChunkPos, Detection> cache = new HashMap<>();
    private final Map<ChunkPos, Long> lastScanTime = new HashMap<>();
    private final List<ScanTask> scanQueue = new ArrayList<>();
    private final Set<ChunkPos> queuedChunks = new HashSet<>();

    private net.minecraft.client.multiplayer.ClientLevel lastLevel;
    private int lastSettingsHash = Integer.MIN_VALUE;
    private long worldTick;
    private int stashChunkCount;

    public StashFinder() {
        super(
            VxAddon.CATEGORY,
            "stash-finder",
            "Finds dense storage clusters by scanning loaded chunks through the full vertical range."
        );
    }

    @Override
    public void onActivate() {
        clearAllData();
        lastLevel = null;
        lastSettingsHash = Integer.MIN_VALUE;
        worldTick = 0;
        stashChunkCount = 0;
    }

    @Override
    public void onDeactivate() {
        clearAllData();
        lastLevel = null;
        stashChunkCount = 0;
    }

    @Override
    public String getInfoString() {
        return Integer.toString(stashChunkCount);
    }

    private void clearAllData() {
        cache.clear();
        lastScanTime.clear();
        scanQueue.clear();
        queuedChunks.clear();
    }

    private int getScanSettingsHash() {
        return Objects.hash(
            chests.get(),
            trappedChests.get(),
            barrels.get(),
            shulkers.get(),
            enderChests.get()
        );
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

        worldTick++;

        if (lastLevel != mc.level) {
            clearAllData();
            lastLevel = mc.level;
            lastSettingsHash = Integer.MIN_VALUE;
        }

        int settingsHash = getScanSettingsHash();
        if (settingsHash != lastSettingsHash) {
            clearAllData();
            lastSettingsHash = settingsHash;
        }

        ChunkPos playerChunk = new ChunkPos(mc.player.blockPosition());
        removeChunksOutsideRange(playerChunk);
        removeUnloadedChunks();
        queueNearbyChunks(playerChunk);
        scanLoadedChunks(playerChunk);
    }

    private boolean isWithinRange(ChunkPos chunk, ChunkPos center) {
        int range = distance.get();
        return Math.abs(chunk.x - center.x) <= range
            && Math.abs(chunk.z - center.z) <= range;
    }

    private long getChunkDistanceSquared(ChunkPos a, ChunkPos b) {
        long dx = (long) a.x - b.x;
        long dz = (long) a.z - b.z;
        return dx * dx + dz * dz;
    }

    private boolean isChunkLoaded(ChunkPos pos) {
        if (mc.level == null) return false;
        return mc.level.hasChunkAt(new BlockPos(
            pos.getMinBlockX(),
            SCAN_MIN_Y,
            pos.getMinBlockZ()
        ));
    }

    private void removeChunksOutsideRange(ChunkPos center) {
        cache.keySet().removeIf(chunk -> !isWithinRange(chunk, center));
        lastScanTime.keySet().removeIf(chunk -> !isWithinRange(chunk, center));
        scanQueue.removeIf(task -> !isWithinRange(task.chunk, center));
        rebuildQueuedChunks();
    }

    private void removeUnloadedChunks() {
        cache.keySet().removeIf(chunk -> !isChunkLoaded(chunk));
        lastScanTime.keySet().removeIf(chunk -> !isChunkLoaded(chunk));
        scanQueue.removeIf(task -> !isChunkLoaded(task.chunk));
        rebuildQueuedChunks();
    }

    private void rebuildQueuedChunks() {
        queuedChunks.clear();
        for (ScanTask task : scanQueue) queuedChunks.add(task.chunk);
    }

    private void queueNearbyChunks(ChunkPos center) {
        int range = distance.get();
        List<ChunkPos> candidates = new ArrayList<>();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                ChunkPos pos = new ChunkPos(center.x + x, center.z + z);
                if (queuedChunks.contains(pos) || !isChunkLoaded(pos)) continue;

                Long lastScan = lastScanTime.get(pos);
                if (lastScan != null && worldTick - lastScan < RESCAN_INTERVAL) continue;
                candidates.add(pos);
            }
        }

        candidates.sort(Comparator.comparingLong(pos -> getChunkDistanceSquared(pos, center)));
        for (ChunkPos pos : candidates) {
            if (queuedChunks.add(pos)) {
                scanQueue.add(new ScanTask(pos, SCAN_MIN_Y, SCAN_MAX_Y));
            }
        }
    }

    private void scanLoadedChunks(ChunkPos playerChunk) {
        int budget = scanSpeed.get();
        scanQueue.sort(Comparator.comparingLong(
            task -> getChunkDistanceSquared(task.chunk, playerChunk)
        ));

        while (budget > 0 && !scanQueue.isEmpty()) {
            ScanTask task = scanQueue.remove(0);

            if (!isChunkLoaded(task.chunk)) {
                queuedChunks.remove(task.chunk);
                cache.remove(task.chunk);
                lastScanTime.remove(task.chunk);
                continue;
            }

            int processed = 0;
            while (!task.finished() && processed < budget) {
                BlockPos pos = task.nextPosition();
                if (pos != null) checkBlock(task, pos);
                processed++;
            }

            budget -= processed;
            if (task.finished()) finishScan(task);
            else scanQueue.add(task);
        }
    }

    private void checkBlock(ScanTask task, BlockPos pos) {
        BlockState state = mc.level.getBlockState(pos);
        Block block = state.getBlock();

        if (chests.get() && state.is(Blocks.CHEST)) {
            task.add("Chest", pos);
        } else if (trappedChests.get() && state.is(Blocks.TRAPPED_CHEST)) {
            task.add("Trapped Chest", pos);
        } else if (barrels.get() && state.is(Blocks.BARREL)) {
            task.add("Barrel", pos);
        } else if (enderChests.get() && state.is(Blocks.ENDER_CHEST)) {
            task.add("Ender Chest", pos);
        } else if (shulkers.get() && block instanceof ShulkerBoxBlock) {
            task.add("Shulker Box", pos);
        }
    }

    private void finishScan(ScanTask task) {
        Detection previous = cache.get(task.chunk);
        Detection detection = task.finish();
        cache.put(task.chunk, detection);
        lastScanTime.put(task.chunk, worldTick);
        queuedChunks.remove(task.chunk);

        int threshold = minStorage.get();
        boolean isStash = detection.total >= threshold;
        boolean wasStash = previous != null && previous.total >= threshold;
        boolean increased = previous == null || detection.total > previous.total;

        if (isStash && (!wasStash || increased)) {
            reportStash(task.chunk, detection);
        }
    }

    private void reportStash(ChunkPos chunk, Detection detection) {
        if (!chatFeedback.get() || detection.firstPosition == null) return;

        BlockPos pos = detection.firstPosition;
        info(
            "Stash found: chunk %d, %d | %d storage | X:%d Y:%d Z:%d | %s",
            chunk.x,
            chunk.z,
            detection.total,
            pos.getX(),
            pos.getY(),
            pos.getZ(),
            detection.getBreakdown()
        );

        if (feedbackSound.get() && mc.player != null) {
            mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f, 1.4f);
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null) return;

        ChunkPos playerChunk = new ChunkPos(mc.player.blockPosition());
        Vec3 camera = mc.gameRenderer.getMainCamera().position();
        SettingColor base = color.get();
        SettingColor fill = new SettingColor(base.r, base.g, base.b, opacity.get());
        stashChunkCount = 0;

        for (Map.Entry<ChunkPos, Detection> entry : cache.entrySet()) {
            ChunkPos chunk = entry.getKey();
            Detection detection = entry.getValue();

            if (detection.total < minStorage.get()) continue;
            if (!isWithinRange(chunk, playerChunk) || !isChunkLoaded(chunk)) continue;
            stashChunkCount++;

            int minX = chunk.getMinBlockX();
            int minZ = chunk.getMinBlockZ();
            int markerY = showChunkHeight.get();

            if (showChunk.get()) {
                event.renderer.box(
                    minX, markerY, minZ,
                    minX + 16, markerY + 0.04, minZ + 16,
                    fill, base, shapeMode.get(), 0
                );
            }

            if (tracers.get() && detection.firstPosition != null) {
                BlockPos target = detection.firstPosition;
                event.renderer.line(
                    camera.x, camera.y, camera.z,
                    target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5,
                    base
                );
            }

            if (showStorageBlocks.get()) {
                for (StorageEntry storage : detection.positions) {
                    BlockPos pos = storage.pos;
                    event.renderer.box(
                        pos.getX(), pos.getY(), pos.getZ(),
                        pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1,
                        fill, base, shapeMode.get(), 0
                    );
                }
            }
        }
    }

    private static class Detection {
        private final List<StorageEntry> positions = new ArrayList<>();
        private final Map<String, Integer> counts = new HashMap<>();
        private BlockPos firstPosition;
        private int total;

        private void add(String type, BlockPos pos) {
            total++;
            counts.merge(type, 1, Integer::sum);
            positions.add(new StorageEntry(type, pos.immutable()));
            if (firstPosition == null) firstPosition = pos.immutable();
        }

        private String getBreakdown() {
            StringBuilder result = new StringBuilder();
            appendCount(result, "Chest", counts.get("Chest"));
            appendCount(result, "Trapped", counts.get("Trapped Chest"));
            appendCount(result, "Barrel", counts.get("Barrel"));
            appendCount(result, "Shulker", counts.get("Shulker Box"));
            appendCount(result, "Ender", counts.get("Ender Chest"));
            return result.length() == 0 ? "none" : result.toString();
        }

        private static void appendCount(StringBuilder result, String label, Integer value) {
            if (value == null || value == 0) return;
            if (result.length() > 0) result.append(", ");
            result.append(label).append(':').append(value);
        }
    }

    private static class StorageEntry {
        private final String type;
        private final BlockPos pos;

        private StorageEntry(String type, BlockPos pos) {
            this.type = type;
            this.pos = pos;
        }
    }

    private static class ScanTask {
        private final ChunkPos chunk;
        private final int minY;
        private final int maxY;
        private int index;
        private final Detection detection = new Detection();

        private ScanTask(ChunkPos chunk, int minY, int maxY) {
            this.chunk = chunk;
            this.minY = minY;
            this.maxY = maxY;
        }

        private boolean finished() {
            return index >= 256 * (maxY - minY + 1);
        }

        private BlockPos nextPosition() {
            if (finished()) return null;

            int localX = index % 16;
            int localZ = (index / 16) % 16;
            int y = minY + index / 256;
            index++;

            return new BlockPos(
                chunk.getMinBlockX() + localX,
                y,
                chunk.getMinBlockZ() + localZ
            );
        }

        private void add(String type, BlockPos pos) {
            detection.add(type, pos);
        }

        private Detection finish() {
            return detection;
        }
    }
}
