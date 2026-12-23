package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.sounds.SoundEvents;

import java.util.*;

public class SusChunkFinder extends Module {
    private static final int RESCAN_INTERVAL = 100;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render");

    // ==================== DETECTION ====================
    private final Setting<Boolean> amethyst = sgGeneral.add(
        new BoolSetting.Builder()
            .name("amethyst")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> beeNest = sgGeneral.add(
        new BoolSetting.Builder()
            .name("bee-nest")
            .defaultValue(false)
            .build()
    );

    private final Setting<Boolean> kelp = sgGeneral.add(
        new BoolSetting.Builder()
            .name("kelp")
            .defaultValue(false)
            .build()
    );

    private final Setting<Boolean> vine = sgGeneral.add(
        new BoolSetting.Builder()
            .name("vine")
            .defaultValue(true)
            .build()
    );

    // ✅ Min 28, max vô hạn (ẩn slider max)
    private final Setting<Integer> vineLength = sgGeneral.add(
        new IntSetting.Builder()
            .name("vine-length")
            .description("Minimum connected vertical vine length.")
            .defaultValue(28)
            .min(28)
            .max(Integer.MAX_VALUE)
            .sliderMin(28)
            .sliderMax(64)
            .visible(vine::get)
            .build()
    );

    private final Setting<Boolean> storage = sgGeneral.add(
        new BoolSetting.Builder()
            .name("storage")
            .defaultValue(false)
            .build()
    );

    private final Setting<Boolean> suspiciousTerrain = sgGeneral.add(
        new BoolSetting.Builder()
            .name("suspicious-terrain")
            .defaultValue(false)
            .build()
    );

    // ✅ Hidden thresholds — không hiện trên GUI
    private final Setting<Integer> minAmethyst = sgGeneral.add(
        new IntSetting.Builder()
            .name("min-amethyst")
            .defaultValue(4)
            .min(1)
            .max(1024)
            .visible(() -> false)
            .build()
    );

    private final Setting<Integer> minChest = sgGeneral.add(
        new IntSetting.Builder()
            .name("min-chest")
            .defaultValue(17)
            .min(1)
            .max(1024)
            .visible(() -> false)
            .build()
    );

    private final Setting<Integer> minEnderChest = sgGeneral.add(
        new IntSetting.Builder()
            .name("min-ender-chest")
            .defaultValue(5)
            .min(1)
            .max(1024)
            .visible(() -> false)
            .build()
    );

    private final Setting<Integer> minShulker = sgGeneral.add(
        new IntSetting.Builder()
            .name("min-shulker")
            .defaultValue(5)
            .min(1)
            .max(1024)
            .visible(() -> false)
            .build()
    );

    private final Setting<Integer> distance = sgGeneral.add(
        new IntSetting.Builder()
            .name("distance")
            .defaultValue(8)
            .min(1)
            .max(32)
            .sliderMin(1)
            .sliderMax(32)
            .build()
    );

    private final Setting<Integer> sensitivity = sgGeneral.add(
        new IntSetting.Builder()
            .name("sensitivity")
            .defaultValue(3)
            .min(1)
            .max(10)
            .sliderMin(1)
            .sliderMax(10)
            .build()
    );

    private final Setting<Integer> scanSpeed = sgGeneral.add(
        new IntSetting.Builder()
            .name("scan-speed")
            .defaultValue(24000)
            .min(1000)
            .max(100000)
            .sliderMin(1000)
            .sliderMax(50000)
            .build()
    );

    private final Setting<Boolean> chatFeedback = sgGeneral.add(
        new BoolSetting.Builder()
            .name("chat-feedback")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> feedbackSound = sgGeneral.add(
        new BoolSetting.Builder()
            .name("feedback-sound")
            .defaultValue(true)
            .visible(chatFeedback::get)
            .build()
    );

    // ==================== RENDER ====================
    private final Setting<Boolean> showChunk = sgRender.add(
        new BoolSetting.Builder()
            .name("show-chunk")
            .defaultValue(true)
            .build()
    );

    private final Setting<Integer> showChunkHeight = sgRender.add(
        new IntSetting.Builder()
            .name("show-chunk-height")
            .defaultValue(100)
            .min(-64)
            .max(320)
            .sliderMin(-64)
            .sliderMax(320)
            .visible(showChunk::get)
            .build()
    );

    private final Setting<Boolean> tracers = sgRender.add(
        new BoolSetting.Builder()
            .name("tracers")
            .defaultValue(true)
            .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(
        new EnumSetting.Builder<ShapeMode>()
            .name("shape-mode")
            .defaultValue(ShapeMode.Both)
            .visible(showChunk::get)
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
            .visible(showChunk::get)
            .build()
    );

    private final Setting<SettingColor> color = sgRender.add(
        new ColorSetting.Builder()
            .name("color")
            .defaultValue(new SettingColor(255, 60, 60))
            .build()
    );

    // ==================== STATE ====================
    private final Map<ChunkPos, Detection> cache = new HashMap<>();
    private final Map<ChunkPos, Long> lastScanTime = new HashMap<>();
    private final List<ScanTask> scanQueue = new ArrayList<>();
    private final Set<ChunkPos> queuedChunks = new HashSet<>();

    /** ✅ Chunk đã báo chat rồi (tránh spam) */
    private final Set<ChunkPos> alertedChunks = new HashSet<>();

    private ClientLevel lastLevel;
    private int lastSettingsHash = Integer.MIN_VALUE;
    private long worldTick;

    public SusChunkFinder() {
        super(
            VxAddon.CATEGORY,
            "sus-chunk-finder",
            "Finds suspicious chunks."
        );
    }

    @Override
    public void onActivate() {
        clearAllData();
        lastLevel = null;
        lastSettingsHash = Integer.MIN_VALUE;
        worldTick = 0;
    }

    @Override
    public void onDeactivate() {
        clearAllData();
        lastLevel = null;
    }

    private void clearAllData() {
        cache.clear();
        lastScanTime.clear();
        scanQueue.clear();
        queuedChunks.clear();
        alertedChunks.clear();
    }

    private int getScanSettingsHash() {
        return Objects.hash(
            amethyst.get(),
            beeNest.get(),
            kelp.get(),
            vine.get(),
            vineLength.get(),
            storage.get(),
            suspiciousTerrain.get(),
            sensitivity.get(),
            minAmethyst.get(),
            minChest.get(),
            minEnderChest.get(),
            minShulker.get()
        );
    }

    // ==================== TICK ====================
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

        ChunkPos playerChunk = new ChunkPos(
            mc.player.blockPosition()
        );

        removeChunksOutsideRange(playerChunk);
        removeUnloadedChunks();
        queueNearbyChunks(playerChunk);
        scanLoadedChunks(playerChunk);
    }

    // ==================== RANGE ====================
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

    private void removeChunksOutsideRange(ChunkPos center) {
        cache.keySet().removeIf(
            chunk -> !isWithinRange(chunk, center)
        );
        lastScanTime.keySet().removeIf(
            chunk -> !isWithinRange(chunk, center)
        );
        alertedChunks.removeIf(
            chunk -> !isWithinRange(chunk, center)
        );
        scanQueue.removeIf(
            task -> !isWithinRange(task.chunk, center)
        );
        rebuildQueuedChunks();
    }

    private void removeUnloadedChunks() {
        cache.keySet().removeIf(
            chunk -> !isChunkLoaded(chunk)
        );
        lastScanTime.keySet().removeIf(
            chunk -> !isChunkLoaded(chunk)
        );
        scanQueue.removeIf(
            task -> !isChunkLoaded(task.chunk)
        );
        rebuildQueuedChunks();
    }

    private void rebuildQueuedChunks() {
        queuedChunks.clear();

        for (ScanTask task : scanQueue) {
            queuedChunks.add(task.chunk);
        }
    }

    private boolean isChunkLoaded(ChunkPos pos) {
        if (mc.level == null) return false;

        return mc.level.hasChunkAt(
            new BlockPos(
                pos.getMinBlockX(),
                mc.level.getMinY(),
                pos.getMinBlockZ()
            )
        );
    }

    // ==================== QUEUE ====================
    private void queueNearbyChunks(ChunkPos center) {
        int range = distance.get();

        List<ChunkPos> candidates = new ArrayList<>();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                ChunkPos pos = new ChunkPos(
                    center.x + x,
                    center.z + z
                );

                if (queuedChunks.contains(pos)) continue;
                if (!isChunkLoaded(pos)) continue;

                Long lastScan = lastScanTime.get(pos);

                if (
                    lastScan != null
                        && worldTick - lastScan < RESCAN_INTERVAL
                ) {
                    continue;
                }

                candidates.add(pos);
            }
        }

        candidates.sort(
            Comparator.comparingLong(
                pos -> getChunkDistanceSquared(pos, center)
            )
        );

        for (ChunkPos pos : candidates) {
            if (queuedChunks.contains(pos)) continue;

            scanQueue.add(
                new ScanTask(
                    pos,
                    mc.level.getMinY(),
                    mc.level.getMaxY()
                )
            );

            queuedChunks.add(pos);
        }
    }

    // ==================== SCANNER ====================
    private void scanLoadedChunks(ChunkPos playerChunk) {
        int budget = scanSpeed.get();

        scanQueue.sort(
            Comparator.comparingLong(
                task -> getChunkDistanceSquared(
                    task.chunk,
                    playerChunk
                )
            )
        );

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

                if (pos != null) {
                    checkBlock(task, pos);
                }

                processed++;
            }

            budget -= processed;

            if (task.finished()) {
                finishScan(task);
            } else {
                scanQueue.add(task);
            }
        }
    }

    // ==================== FINISH ====================
    private void finishScan(ScanTask task) {
        Detection previous = cache.get(task.chunk);
        Detection detection = task.finish(
            sensitivity.get(),
            minAmethyst.get(),
            minChest.get(),
            minEnderChest.get(),
            minShulker.get()
        );

        // Kelp growth check (giữ nguyên)
        boolean kelpGrowth = kelp.get()
            && previous != null
            && detection.kelpCount > previous.kelpCount;

        if (kelpGrowth && detection.firstKelpPos != null) {
            detection.found.add(
                new Found("Kelp", detection.firstKelpPos)
            );
        } else if (
            previous != null
                && previous.getFound("Kelp") != null
                && detection.kelpCount > 0
        ) {
            detection.found.add(previous.getFound("Kelp"));
        }

        cache.put(task.chunk, detection);
        lastScanTime.put(task.chunk, worldTick);
        queuedChunks.remove(task.chunk);

        if (kelpGrowth && chatFeedback.get()) {
            info(
                "Kelp grew in chunk %d, %d (%d -> %d)",
                task.chunk.x,
                task.chunk.z,
                previous.kelpCount,
                detection.kelpCount
            );
            playFeedbackSound();
        }

        // ✅ Alert 1 lần cho mỗi chunk khi có tín hiệu
        if (!detection.found.isEmpty()) {
            if (!alertedChunks.contains(task.chunk)) {
                alertedChunks.add(task.chunk);
                sendFeedback(task.chunk, detection);
            }
        } else {
            // Không còn tín hiệu → cho phép alert lại nếu xuất hiện
            alertedChunks.remove(task.chunk);
        }
    }

    // ==================== BLOCK CHECKS ====================
    private void checkBlock(ScanTask task, BlockPos pos) {
        BlockState state = mc.level.getBlockState(pos);

        // ✅ Amethyst: đếm tổng, không add ngay
        if (amethyst.get() && (
            state.is(Blocks.AMETHYST_CLUSTER)
                || state.is(Blocks.LARGE_AMETHYST_BUD)
                || state.is(Blocks.MEDIUM_AMETHYST_BUD)
                || state.is(Blocks.SMALL_AMETHYST_BUD)
                || state.is(Blocks.BUDDING_AMETHYST)
        )) {
            task.addAmethyst(pos);
        }

        if (
            beeNest.get()
                && (
                    state.is(Blocks.BEE_NEST)
                        || state.is(Blocks.BEEHIVE)
                )
        ) {
            int honeyLevel = state.getValue(
                BeehiveBlock.HONEY_LEVEL
            );

            if (honeyLevel == 5) {
                task.add("Bee Nest", pos);
            }
        }

        if (kelp.get() && (
            state.is(Blocks.KELP)
                || state.is(Blocks.KELP_PLANT)
        )) {
            task.addKelp(pos);
        }

        // ✅ Vine: chỉ check khi là block trên cùng của cột
        if (vine.get() && state.is(Blocks.VINE)) {
            BlockState above = mc.level.getBlockState(pos.above());
            if (!above.is(Blocks.VINE)) {
                int colLen = countVineColumn(pos);
                if (colLen >= vineLength.get()) {
                    task.add("Long Vine", pos);
                }
            }
        }

        // ✅ Storage: đếm riêng từng loại
        if (storage.get()) {
            if (state.is(Blocks.CHEST)
                || state.is(Blocks.TRAPPED_CHEST)
                || state.is(Blocks.BARREL)) {
                task.chestCount++;
                if (task.firstChestPos == null) task.firstChestPos = pos.immutable();
            } else if (state.is(Blocks.ENDER_CHEST)) {
                task.enderChestCount++;
                if (task.firstEnderPos == null) task.firstEnderPos = pos.immutable();
            } else if (state.getBlock() instanceof ShulkerBoxBlock) {
                task.shulkerCount++;
                if (task.firstShulkerPos == null) task.firstShulkerPos = pos.immutable();
            }
        }

        if (
            suspiciousTerrain.get()
                && isSuspiciousTerrain(state)
        ) {
            task.add("Suspicious Terrain", pos);
        }
    }

    /** ✅ Đếm cột vine dọc (đi xuống tối đa 512, không giới hạn bởi setting) */
    private int countVineColumn(BlockPos topPos) {
        int len = 1;
        int guard = 0;

        while (guard < 512) {
            BlockPos check = topPos.below(len);
            if (!mc.level.getBlockState(check).is(Blocks.VINE)) break;
            len++;
            guard++;
        }

        return len;
    }

    // ==================== SUSPICIOUS TERRAIN ====================
    private boolean isSuspiciousTerrain(BlockState state) {
        return state.is(Blocks.COBBLESTONE)
            || state.is(Blocks.MOSSY_COBBLESTONE)
            || state.is(Blocks.STONE_BRICKS)
            || state.is(Blocks.CRACKED_STONE_BRICKS)
            || state.is(Blocks.MOSSY_STONE_BRICKS)
            || state.is(Blocks.OAK_PLANKS)
            || state.is(Blocks.SPRUCE_PLANKS)
            || state.is(Blocks.BIRCH_PLANKS)
            || state.is(Blocks.JUNGLE_PLANKS)
            || state.is(Blocks.ACACIA_PLANKS)
            || state.is(Blocks.DARK_OAK_PLANKS)
            || state.is(Blocks.MANGROVE_PLANKS)
            || state.is(Blocks.CHERRY_PLANKS)
            || state.is(Blocks.BAMBOO_PLANKS)
            || state.is(Blocks.GLASS)
            || state.is(Blocks.TORCH)
            || state.is(Blocks.LANTERN)
            || state.is(Blocks.LADDER)
            || state.is(Blocks.IRON_BARS)
            || state.is(Blocks.RAIL)
            || state.is(Blocks.POWERED_RAIL);
    }

    // ==================== FEEDBACK ====================
    private void sendFeedback(ChunkPos chunk, Detection detection) {
        if (!chatFeedback.get() || detection.found.isEmpty()) return;

        // Lấy tọa độ block đầu tiên
        Found first = detection.found.get(0);
        BlockPos p = first.pos;

        // ✅ Format thống nhất: chỉ báo 1 lần/chunk, không phân biệt loại
        info(
            "[Vx SusChunkFinder] SusChunkFinder X:%d Y:%d Z:%d",
            p.getX(),
            p.getY(),
            p.getZ()
        );

        playFeedbackSound();
    }

    private void playFeedbackSound() {
        if (!feedbackSound.get() || mc.player == null) return;

        mc.player.playSound(
            SoundEvents.NOTE_BLOCK_PLING.value(),
            0.8f,
            1.4f
        );
    }

    // ==================== RENDER ====================
    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null) return;

        SettingColor base = color.get();
        SettingColor fill = new SettingColor(
            base.r,
            base.g,
            base.b,
            opacity.get()
        );

        ChunkPos playerChunk = new ChunkPos(
            mc.player.blockPosition()
        );

        Vec3 camera = mc.gameRenderer
            .getMainCamera()
            .position();

        for (Map.Entry<ChunkPos, Detection> entry : cache.entrySet()) {
            ChunkPos chunk = entry.getKey();
            Detection detection = entry.getValue();

            if (detection.found.isEmpty()) continue;
            if (!isWithinRange(chunk, playerChunk)) continue;
            if (!isChunkLoaded(chunk)) continue;

            int x = chunk.getMinBlockX();
            int z = chunk.getMinBlockZ();
            int y = showChunkHeight.get();

            if (showChunk.get()) {
                event.renderer.box(
                    x, y, z,
                    x + 16, y + 0.02, z + 16,
                    fill,
                    base,
                    shapeMode.get(),
                    0
                );
            }

            if (tracers.get()) {
                event.renderer.line(
                    camera.x,
                    camera.y,
                    camera.z,
                    x + 8,
                    y,
                    z + 8,
                    base
                );
            }
        }
    }

    // ==================== DATA ====================
    private static class Detection {
        private final List<Found> found = new ArrayList<>();
        private int kelpCount;
        private BlockPos firstKelpPos;

        private Found getFound(String name) {
            for (Found item : found) {
                if (item.name.equals(name)) return item;
            }
            return null;
        }
    }

    private static class Found {
        private final String name;
        private final BlockPos pos;

        private Found(String name, BlockPos pos) {
            this.name = name;
            this.pos = pos.immutable();
        }
    }

    private static class ScanTask {
        private final ChunkPos chunk;
        private final int minY;
        private final int maxY;

        private int index;

        private final Map<String, Integer> counts = new LinkedHashMap<>();
        private final Map<String, BlockPos> firstPositions = new LinkedHashMap<>();

        private int kelpCount;
        private BlockPos firstKelpPos;

        // ✅ Amethyst counter
        private int amethystCount;
        private BlockPos firstAmethystPos;

        // ✅ Storage counters
        private int chestCount;
        private int enderChestCount;
        private int shulkerCount;
        private BlockPos firstChestPos;
        private BlockPos firstEnderPos;
        private BlockPos firstShulkerPos;

        private ScanTask(ChunkPos chunk, int minY, int maxY) {
            this.chunk = chunk;
            this.minY = minY;
            this.maxY = maxY;
            this.index = 0;
        }

        private boolean finished() {
            return index >= 256 * (maxY - minY);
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

        private void add(String name, BlockPos pos) {
            counts.merge(name, 1, Integer::sum);
            firstPositions.putIfAbsent(name, pos.immutable());
        }

        private void addKelp(BlockPos pos) {
            kelpCount++;
            if (firstKelpPos == null) firstKelpPos = pos.immutable();
        }

        private void addAmethyst(BlockPos pos) {
            amethystCount++;
            if (firstAmethystPos == null) firstAmethystPos = pos.immutable();
        }

        private Detection finish(int sensitivity, int minAmethyst,
                                 int minChest, int minEnderChest, int minShulker) {
            Detection detection = new Detection();
            detection.kelpCount = kelpCount;
            detection.firstKelpPos = firstKelpPos;

            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                if (entry.getValue() >= sensitivity) {
                    BlockPos pos = firstPositions.get(entry.getKey());
                    if (pos != null) {
                        detection.found.add(new Found(entry.getKey(), pos));
                    }
                }
            }

            // ✅ Amethyst: chỉ báo nếu >= minAmethyst (default 4)
            if (amethystCount >= minAmethyst && firstAmethystPos != null) {
                detection.found.add(new Found("Amethyst", firstAmethystPos));
            }

            // ✅ Storage: chỉ báo nếu >= ngưỡng (tránh chunk ảo)
            if (storageCount >= minChest && firstChestPos != null) {
                detection.found.add(new Found("Storage", firstChestPos));
            }
            if (enderChestCount >= minEnderChest && firstEnderPos != null) {
                detection.found.add(new Found("Storage", firstEnderPos));
            }
            if (shulkerCount >= minShulker && firstShulkerPos != null) {
                detection.found.add(new Found("Storage", firstShulkerPos));
            }

            return detection;
        }

        // Helper — tổng storage (chest + barrel + trapped)
        private int storageCount() {
            return chestCount;
        }
    }
}