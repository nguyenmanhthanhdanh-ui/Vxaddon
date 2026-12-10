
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

    // Detection settings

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

    private final Setting<Integer> vineLength = sgGeneral.add(
        new IntSetting.Builder()
            .name("vine-length")
            .description("Minimum connected vertical vine length.")
            .defaultValue(28)
            .min(28)
            .max(64)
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
            .description("Count heuristic suspicious terrain blocks.")
            .defaultValue(true)
            .build()
    );

    private final Setting<Integer> suspiciousBlockThreshold = sgGeneral.add(
        new IntSetting.Builder()
            .name("suspicious-block-threshold")
            .description("Minimum suspicious blocks required per chunk.")
            .defaultValue(35)
            .min(15)
            .max(35)
            .sliderMin(15)
            .sliderMax(35)
            .build()
    );

    private final Setting<Integer> scanRadius = sgGeneral.add(
        new IntSetting.Builder()
            .name("scan-radius")
            .description("Maximum scan radius in blocks.")
            .defaultValue(255)
            .min(16)
            .max(255)
            .sliderMin(16)
            .sliderMax(255)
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

    // Render settings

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

    // Scan data

    private final Map<ChunkPos, Detection> cache = new HashMap<>();
    private final Map<ChunkPos, Long> lastScanTime = new HashMap<>();

    private final List<ScanTask> scanQueue = new ArrayList<>();
    private final Set<ChunkPos> queuedChunks = new HashSet<>();

    private net.minecraft.client.multiplayer.ClientLevel lastLevel;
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
            suspiciousBlockThreshold.get()
        );
    }

    // Tick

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
            // Preserve old findings, but rescan using new settings.
            lastScanTime.clear();
            scanQueue.clear();
            queuedChunks.clear();
            lastSettingsHash = settingsHash;
        }

        ChunkPos playerChunk = new ChunkPos(
            mc.player.blockPosition()
        );

        queueNearbyChunks(playerChunk);
        scanLoadedChunks(playerChunk);
    }

    // Chunk range

    private boolean isWithinRange(ChunkPos chunk, ChunkPos center) {
        double radius = scanRadius.get();

        double centerX = center.getMinBlockX() + 8.0;
        double centerZ = center.getMinBlockZ() + 8.0;

        double chunkX = chunk.getMinBlockX() + 8.0;
        double chunkZ = chunk.getMinBlockZ() + 8.0;

        double dx = chunkX - centerX;
        double dz = chunkZ - centerZ;

        return dx * dx + dz * dz <= radius * radius;
    }

    private long getChunkDistanceSquared(ChunkPos a, ChunkPos b) {
        long dx = (long) a.x - b.x;
        long dz = (long) a.z - b.z;

        return dx * dx + dz * dz;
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

    // Queue

    private void queueNearbyChunks(ChunkPos center) {
        int range = (scanRadius.get() + 15) / 16;

        List<ChunkPos> candidates = new ArrayList<>();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                ChunkPos pos = new ChunkPos(
                    center.x + x,
                    center.z + z
                );

                if (!isWithinRange(pos, center)) continue;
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

        int minY = mc.level.getMinY();
        int maxY = Math.min(-29, mc.level.getMaxY());

        if (minY >= maxY) return;

        for (ChunkPos pos : candidates) {
            if (queuedChunks.contains(pos)) continue;

            scanQueue.add(new ScanTask(pos, minY, maxY));
            queuedChunks.add(pos);
        }
    }

    // Scanner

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

    // Detection result

    private void finishScan(ScanTask task) {
        Detection previous = cache.get(task.chunk);

        Detection detection = task.finish(
            sensitivity.get(),
            suspiciousBlockThreshold.get()
        );

        boolean kelpGrowth = kelp.get()
            && previous != null
            && detection.kelpCount > previous.kelpCount;

        if (kelpGrowth) {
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

        if (previous != null) {
            for (Found old : previous.found) {
                if (!detection.contains(old)) {
                    detection.found.add(old);
                }
            }

            detection.suspiciousBlockCount = Math.max(
                detection.suspiciousBlockCount,
                previous.suspiciousBlockCount
            );

            detection.suspicion = Math.max(
                detection.suspicion,
                previous.suspicion
            );
        }

        List<Found> newFindings = new ArrayList<>();

        for (Found found : detection.found) {
            if (found.name.equals("Kelp")) continue;

            if (previous == null || !previous.contains(found)) {
                newFindings.add(found);
            }
        }

        boolean newSuspicion = detection.suspicion > 0
            && (
                previous == null
                    || detection.suspicion > previous.suspicion
            );

        cache.put(task.chunk, detection);
        lastScanTime.put(task.chunk, worldTick);
        queuedChunks.remove(task.chunk);

        if (newSuspicion && chatFeedback.get()) {
            info(
                "SUS %d%% | %d suspicious blocks | Chunk %d, %d",
                detection.suspicion,
                detection.suspiciousBlockCount,
                task.chunk.x,
                task.chunk.z
            );

            playFeedbackSound();
        }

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

        if (!newFindings.isEmpty()) {
            sendFeedback(newFindings);
        }
    }

    // Block checks

    private void checkBlock(ScanTask task, BlockPos pos) {
        BlockState state = mc.level.getBlockState(pos);

        if (amethyst.get() && (
            state.is(Blocks.AMETHYST_CLUSTER)
                || state.is(Blocks.LARGE_AMETHYST_BUD)
        )) {
            task.add("Amethyst", pos);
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

        if (
            vine.get()
                && state.is(Blocks.VINE)
                && isLongVine(pos)
        ) {
            task.add("Long Vine", pos);
        }

        if (storage.get() && isStorage(state)) {
            task.add("Storage", pos);
        }

        if (
            suspiciousTerrain.get()
                && isSuspiciousTerrain(state)
        ) {
            task.add("Suspicious Terrain", pos);
            task.markSuspicious(pos);
        }
    }

    // Vine detection

    private boolean isLongVine(BlockPos pos) {
        int length = 1;
        int requiredLength = vineLength.get();

        for (int y = 1; y < requiredLength; y++) {
            if (!mc.level.getBlockState(pos.below(y)).is(Blocks.VINE)) {
                break;
            }

            length++;
        }

        for (int y = 1; y < requiredLength; y++) {
            if (!mc.level.getBlockState(pos.above(y)).is(Blocks.VINE)) {
                break;
            }

            length++;
        }

        return length >= requiredLength;
    }

    // Storage detection

    private boolean isStorage(BlockState state) {
        Block block = state.getBlock();

        return state.is(Blocks.CHEST)
            || state.is(Blocks.TRAPPED_CHEST)
            || state.is(Blocks.BARREL)
            || state.is(Blocks.ENDER_CHEST)
            || block instanceof ShulkerBoxBlock;
    }

    // Terrain heuristic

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

    // SUS score

    private static int calculateSuspicion(int count) {
        if (count < 15) return 0;

        if (count <= 19) {
            return 40 + Math.round((count - 15) * 9.0f / 4.0f);
        }

        if (count <= 24) {
            return 50 + Math.round((count - 20) * 9.0f / 4.0f);
        }

        if (count <= 29) {
            return 60 + Math.round((count - 25) * 9.0f / 4.0f);
        }

        if (count <= 34) {
            return 70 + Math.round((count - 30) * 9.0f / 4.0f);
        }

        if (count <= 44) {
            return 80 + count - 35;
        }

        return Math.min(99, 90 + count - 45);
    }

    // Feedback

    private void sendFeedback(List<Found> findings) {
        if (!chatFeedback.get() || findings.isEmpty()) return;

        for (Found found : findings) {
            info(
                "%s: X:%d Y:%d Z:%d",
                found.name,
                found.pos.getX(),
                found.pos.getY(),
                found.pos.getZ()
            );
        }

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

    // Rendering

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

        Vec3 camera = mc.gameRenderer
            .getMainCamera()
            .position();

        for (Map.Entry<ChunkPos, Detection> entry : cache.entrySet()) {
            ChunkPos chunk = entry.getKey();
            Detection detection = entry.getValue();

            if (
                detection.found.isEmpty()
                    && detection.suspicion == 0
            ) {
                continue;
            }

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
                )            }

            if (tracers.get()) {
                event.renderer.line(
                    camera.x, camera.y, camera.z,
                    x + 8, y, z + 8,
                    base
                );
            }
        }
    }

    // Detection data

    private static class Found {
        public final String name;
        public final BlockPos pos;

        public Found(String name, BlockPos pos) {
            this.name = name;
            this.pos = pos.immutable();
        }
    }

    private static class Detection {
        public final List<Found> found = new ArrayList<>();
        public final Set<BlockPos> suspiciousPositions = new HashSet<>();

        public int suspiciousBlockCount;
        public int suspicion;
        public int kelpCount;
        public BlockPos firstKelpPos;

        public boolean contains(Found target) {
            for (Found entry : found) {
                if (
                    entry.name.equals(target.name)
                        && entry.pos.equals(target.pos)
                ) {
                    return true;
                }
            }

            return false;
        }

        public Found getFound(String name) {
            for (Found entry : found) {
                if (entry.name.equals(name)) {
                    return entry;
                }
            }

            return null;
        }
    }

    // Scan task

    private class ScanTask {
        public final ChunkPos chunk;
        private final int minY;
        private final int maxY;

        private int x;
        private int y;
        private int z;

        private final Detection detection = new Detection();

        public ScanTask(
            ChunkPos chunk,
            int minY,
            int maxY
        ) {
            this.chunk = chunk;
            this.minY = minY;
            this.maxY = maxY;

            this.x = 0;
            this.y = minY;
            this.z = 0;
        }

        public boolean finished() {
            return y >= maxY;
        }

        public BlockPos nextPosition() {
            if (finished()) return null;

            BlockPos pos = new BlockPos(
                chunk.getMinBlockX() + x,
                y,
                chunk.getMinBlockZ() + z
            );

            x++;

            if (x >= 16) {
                x = 0;
                z++;
            }

            if (z >= 16) {
                z = 0;
                y++;
            }

            return pos;
        }

        public void add(String name, BlockPos pos) {
            for (Found entry : detection.found) {
                if (
                    entry.name.equals(name)
                        && entry.pos.equals(pos)
                ) {
                    return;
                }
            }

            detection.found.add(
                new Found(name, pos)
            );
        }

        public void addKelp(BlockPos pos) {
            detection.kelpCount++;

            if (detection.firstKelpPos == null) {
                detection.firstKelpPos = pos.immutable();
            }
        }

        public void markSuspicious(BlockPos pos) {
            detection.suspiciousPositions.add(pos.immutable());
        }

        public Detection finish(
            int sensitivity,
            int threshold
        ) {
            detection.suspiciousBlockCount =
                detection.suspiciousPositions.size();

            if (detection.suspiciousBlockCount >= threshold) {
                detection.suspicion = calculateSuspicion(
                    detection.suspiciousBlockCount
                );
            }

            return detection;
        }
    }
}