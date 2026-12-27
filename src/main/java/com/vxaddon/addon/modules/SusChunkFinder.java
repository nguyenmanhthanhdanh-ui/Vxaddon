package com.vxaddon.addon.modules;

import com.mojang.blaze3d.systems.RenderSystem;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import com.vxaddon.addon.VxAddon;

import java.util.*;

public class SusChunkFinder extends Module {

    // ===== SETTINGS: DETECTION =====
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> amethyst = sgGeneral.add(new BoolSetting.Builder()
            .name("amethyst").description("Detect amethyst clusters").defaultValue(true).build());

    private final Setting<Boolean> beeNest = sgGeneral.add(new BoolSetting.Builder()
            .name("bee-nest").description("Detect beehives").defaultValue(true).build());

    private final Setting<Boolean> kelp = sgGeneral.add(new BoolSetting.Builder()
            .name("kelp").description("Detect kelp").defaultValue(false).build());

    private final Setting<Boolean> vine = sgGeneral.add(new BoolSetting.Builder()
            .name("vine").description("Detect vines").defaultValue(true).build());

    private final Setting<Boolean> bamboo = sgGeneral.add(new BoolSetting.Builder()
            .name("bamboo").description("Detect bamboo").defaultValue(true).build());

    private final Setting<Boolean> spawner = sgGeneral.add(new BoolSetting.Builder()
            .name("spawner").description("Detect spawners").defaultValue(true).build());

    private final Setting<Boolean> suspiciousTerrain = sgGeneral.add(new BoolSetting.Builder()
            .name("suspicious-terrain").description("Detect player-made terrain").defaultValue(true).build());

    private final Setting<Boolean> blockEntityScan = sgGeneral.add(new BoolSetting.Builder()
            .name("block-entity-scan").description("Scan block entities (chests, shulkers, etc)").defaultValue(true).build());

    // ===== HIDDEN THRESHOLDS =====
    private final Setting<Integer> minAmethyst = sgGeneral.add(new IntSetting.Builder()
            .name("min-amethyst").description("Min amethyst blocks").defaultValue(1).visible(() -> false).build());

    private final Setting<Integer> minKelp = sgGeneral.add(new IntSetting.Builder()
            .name("min-kelp").description("Min kelp blocks").defaultValue(12).visible(() -> false).build());

    private final Setting<Integer> minVine = sgGeneral.add(new IntSetting.Builder()
            .name("min-vine").description("Min vine length").defaultValue(28).visible(() -> false).build());

    private final Setting<Integer> minBamboo = sgGeneral.add(new IntSetting.Builder()
            .name("min-bamboo").description("Min bamboo blocks").defaultValue(11).sliderRange(11, 3000).build());

    // ===== SETTINGS: RENDER =====
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<Boolean> showChunk = sgRender.add(new BoolSetting.Builder()
            .name("show-chunk").description("Show detected chunks").defaultValue(true).build());

    private final Setting<Integer> showChunkHeight = sgRender.add(new IntSetting.Builder()
            .name("show-chunk-height").description("Height of chunk highlight").defaultValue(100).sliderRange(-64, 320).build());

    private final Setting<Boolean> tracers = sgRender.add(new BoolSetting.Builder()
            .name("tracers").description("Show tracers").defaultValue(true).build());

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
            .name("shape-mode").defaultValue(ShapeMode.Both).build());

    private final Setting<Integer> fillOpacity = sgRender.add(new IntSetting.Builder()
            .name("fill-opacity").defaultValue(35).sliderRange(0, 255).build());

    private final Setting<SettingColor> susColor = sgRender.add(new ColorSetting.Builder()
            .name("sus-color").defaultValue(new SettingColor(255, 64, 220, 255)).build());

    private final Setting<SettingColor> debugColor = sgRender.add(new ColorSetting.Builder()
            .name("debug-color").defaultValue(new SettingColor(220, 100, 255, 255)).build());

    private final Setting<Boolean> showDebugChunks = sgRender.add(new BoolSetting.Builder()
            .name("show-debug-chunks").defaultValue(true).build());

    private final Setting<Boolean> debugTracers = sgRender.add(new BoolSetting.Builder()
            .name("debug-tracers").defaultValue(true).build());

    // ===== SETTINGS: CHAT FEEDBACK =====
    private final Setting<Boolean> chatFeedback = sgGeneral.add(new BoolSetting.Builder()
            .name("chat-feedback").description("Send chat message on detection").defaultValue(true).build());

    private final Setting<Boolean> feedbackSound = sgGeneral.add(new BoolSetting.Builder()
            .name("feedback-sound").description("Play sound on detection").defaultValue(true).build());

    // ===== SETTINGS: BYPASS =====
    private final Setting<Integer> scanSpeed = sgGeneral.add(new IntSetting.Builder()
            .name("scan-speed").description("Blocks scanned per tick").defaultValue(24000).visible(() -> false).build());

    private final Setting<Integer> tickDelayMs = sgGeneral.add(new IntSetting.Builder()
            .name("tick-delay-ms").description("Delay between ticks (ms)").defaultValue(0).sliderRange(0, 50).build());

    private final Setting<Integer> jitterMs = sgGeneral.add(new IntSetting.Builder()
            .name("jitter-ms").description("Random jitter (ms)").defaultValue(2).sliderRange(0, 10).build());

    private final Setting<Integer> maxActiveChunks = sgGeneral.add(new IntSetting.Builder()
            .name("max-active-chunks").description("Max chunks scanned simultaneously").defaultValue(2).sliderRange(1, 8).build());

    private final Setting<Boolean> strictLoaded = sgGeneral.add(new BoolSetting.Builder()
            .name("strict-loaded").description("Only scan fully loaded chunks").defaultValue(true).build());

    private final Setting<Boolean> skipUnvisited = sgGeneral.add(new BoolSetting.Builder()
            .name("skip-unvisited").description("Skip chunks never rendered").defaultValue(true).build());

    // ===== SETTINGS: TRIAL CHAMBER =====
    private final Setting<Boolean> ignoreTrialChamber = sgGeneral.add(new BoolSetting.Builder()
            .name("ignore-trial-chamber").description("Ignore trial chambers").defaultValue(true).build());

    private final Setting<Integer> trialChamberRadius = sgGeneral.add(new IntSetting.Builder()
            .name("trial-chamber-radius").defaultValue(16).sliderRange(0, 64).build());

    // ===== SETTINGS: DISTANCE =====
    private final Setting<Integer> distance = sgGeneral.add(new IntSetting.Builder()
            .name("distance").description("Scan distance in chunks").defaultValue(8).sliderRange(1, 32).build());

    private final Setting<Integer> sensitivity = sgGeneral.add(new IntSetting.Builder()
            .name("sensitivity").description("Detection sensitivity").defaultValue(3).sliderRange(1, 30).build());

    // ===== SETTINGS: DEEP SCAN =====
    private final Setting<Boolean> deepScan = sgGeneral.add(new BoolSetting.Builder()
            .name("deep-scan").description("Scan underground").defaultValue(true).build());

    private final Setting<Integer> deepMinY = sgGeneral.add(new IntSetting.Builder()
            .name("deep-min-y").description("Min Y for deep scan").defaultValue(-64).sliderRange(-128, 0).build());

    private final Setting<Integer> deepMaxY = sgGeneral.add(new IntSetting.Builder()
            .name("deep-max-y").description("Max Y for deep scan").defaultValue(320).sliderRange(0, 320).build());

    private final Setting<Integer> minBlockY = sgGeneral.add(new IntSetting.Builder()
            .name("min-block-y").description("Minimum Y to scan").defaultValue(-64).sliderRange(-128, 0).build());

    // ===== STATE =====
    private final Map<ChunkPos, Detection> cache = new HashMap<>();
    private final Set<ChunkPos> scannedChunks = new HashSet<>();
    private final List<ScanTask> scanQueue = new ArrayList<>();
    private final Set<ChunkPos> queuedChunks = new HashSet<>();
    private final Set<ChunkPos> alertedChunks = new HashSet<>();
    private final Map<ChunkPos, DebugHit> debugChunks = new HashMap<>();
    private ClientLevel lastLevel;
    private int lastSettingsHash;
    private int lastScanTick = -1;
    private int tickCounter = 0;
    private final List<ScanTask> activeTasks = new ArrayList<>();

    private static final int RESCAN_INTERVAL = 100;

    public SusChunkFinder() {
        super(VxAddon.CATEGORY, "sus-chunk-finder", "Finds suspicious chunks with underground bypass");
    }

    @Override
    public void onActivate() {
        cache.clear();
        scannedChunks.clear();
        scanQueue.clear();
        queuedChunks.clear();
        alertedChunks.clear();
        debugChunks.clear();
        activeTasks.clear();
        lastScanTick = -1;
    }

    @Override
    public void onDeactivate() {
        activeTasks.clear();
        scanQueue.clear();
    }

    // ===== TICK EVENT =====
    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null || mc.player == null) return;
        if (mc.level != lastLevel) {
            onActivate();
            lastLevel = mc.level;
        }

        int hash = computeSettingsHash();
        if (hash != lastSettingsHash) {
            onActivate();
            lastSettingsHash = hash;
        }

        int currentTick = ++tickCounter;
        if (currentTick == lastScanTick) return;
        lastScanTick = currentTick;

        // Apply tick delay for anti-cheat bypass
        if (tickDelayMs.get() > 0 && currentTick % 2 == 0) return;

        scanLoadedChunks();
        processScanQueue();
    }

    // ===== SCAN LOADED CHUNKS =====
    private void scanLoadedChunks() {
        if (mc.player == null) return;

        Vec3 playerPos = mc.player.position();
        int dist = distance.get();
        int playerChunkX = (int) Math.floor(playerPos.x) >> 4;
        int playerChunkZ = (int) Math.floor(playerPos.z) >> 4;

        for (int cx = playerChunkX - dist; cx <= playerChunkX + dist; cx++) {
            for (int cz = playerChunkZ - dist; cz <= playerChunkZ + dist; cz++) {
                ChunkPos pos = new ChunkPos(cx, cz);

                if (queuedChunks.contains(pos)) continue;
                if (strictLoaded.get() && !isChunkFullyLoaded(pos)) continue;

                int minY = deepScan.get() ? deepMinY.get() : mc.level.getMinY();
                int maxY = deepScan.get() ? deepMaxY.get() : mc.level.getMaxY();

                ScanTask task = new ScanTask(pos, minY, maxY);
                scanQueue.add(task);
                queuedChunks.add(pos);
            }
        }
    }

    // ===== PROCESS SCAN QUEUE =====
    private void processScanQueue() {
        // Remove completed tasks
        activeTasks.removeIf(t -> t.isDone);

        // Add new tasks up to max
        while (activeTasks.size() < maxActiveChunks.get() && !scanQueue.isEmpty()) {
            ScanTask task = scanQueue.remove(0);
            activeTasks.add(task);
        }

        // Process active tasks
        int budget = scanSpeed.get();
        for (ScanTask task : activeTasks) {
            if (budget <= 0) break;
            task.process(budget);
            budget -= task.processedThisTick;
        }
    }

    // ===== SCAN TASK =====
    private class ScanTask {
        final ChunkPos chunkPos;
        final int minY, maxY;
        int index = 0;
        boolean isDone = false;
        int processedThisTick = 0;

        final Map<String, Integer> counts = new HashMap<>();
        final Map<String, BlockPos> positions = new HashMap<>();
        final Set<String> distinctFeatures = new HashSet<>();
        boolean trialChamberChecked = false;
        boolean isTrialChamberChunk = false;

        ScanTask(ChunkPos chunkPos, int minY, int maxY) {
            this.chunkPos = chunkPos;
            this.minY = minY;
            this.maxY = maxY;
        }

        void process(int budget) {
            if (isDone) return;

            int total = 256 * (maxY - minY);
            int processed = 0;
            processedThisTick = 0;

            while (index < total && processed < budget) {
                int localX = index % 16;
                int localZ = (index / 16) % 16;
                int y = index / 256;

                BlockPos pos = new BlockPos(
                        chunkPos.x * 16 + localX,
                        minY + y,
                        chunkPos.z * 16 + localZ
                );

                if (!mc.level.hasChunkAt(pos)) break;

                checkBlock(pos);
                index++;
                processed++;
                processedThisTick++;
            }

            if (index >= total) {
                finish();
                isDone = true;
            }
        }

        void checkBlock(BlockPos pos) {
            BlockState state = mc.level.getBlockState(pos);
            if (state.isAir()) return;

            // Amethyst
            if (amethyst.get() && isAmethyst(state)) {
                addCount("amethyst", pos);
            }

            // Bee nest
            if (beeNest.get() && isBeeNest(state)) {
                addCount("bee_nest", pos);
            }

            // Kelp
            if (kelp.get() && state.is(Blocks.KELP)) {
                addCount("kelp", pos);
            }

            // Vine - column scan
            if (vine.get() && state.is(Blocks.VINE)) {
                if (!counts.containsKey("vine")) {
                    int vineLength = scanVineColumn(pos);
                    if (vineLength >= minVine.get()) {
                        addCount("vine", pos);
                    }
                }
            }

            // Bamboo
            if (bamboo.get() && state.is(Blocks.BAMBOO)) {
                addCount("bamboo", pos);
            }

            // Spawner
            if (spawner.get() && state.is(Blocks.SPAWNER)) {
                addCount("spawner", pos);
            }

            // Suspicious terrain
            if (suspiciousTerrain.get() && isSuspiciousTerrain(state)) {
                addCount("suspicious_terrain", pos);
            }
        }

        int scanVineColumn(BlockPos pos) {
            int count = 0;
            BlockPos current = pos;
            while (current.getY() >= minY && current.getY() <= maxY && count < 512) {
                BlockState state = mc.level.getBlockState(current);
                if (state.is(Blocks.VINE)) {
                    count++;
                    current = current.below();
                } else {
                    break;
                }
            }
            return count;
        }

        void addCount(String feature, BlockPos pos) {
            counts.merge(feature, 1, Integer::sum);
            positions.putIfAbsent(feature, pos.immutable());
            distinctFeatures.add(feature);
        }

        void finish() {
            int total = 0;

            total += counts.getOrDefault("amethyst", 0);
            total += counts.getOrDefault("bee_nest", 0);
            total += counts.getOrDefault("kelp", 0) >= minKelp.get() ? 1 : 0;
            total += counts.getOrDefault("vine", 0);
            total += counts.getOrDefault("bamboo", 0) >= minBamboo.get() ? 1.5 : 0;
            total += counts.getOrDefault("spawner", 0) * 2;
            total += counts.getOrDefault("suspicious_terrain", 0);

            // Block entity scan at chunk level
            if (blockEntityScan.get()) {
                total += scanBlockEntities();
            }

            // Amethyst special: >= 4 → signal even in anti-chest zone
            int amethystCount = counts.getOrDefault("amethyst", 0);
            if (amethystCount >= minAmethyst.get()) {
                total = Math.max(total, minAmethyst.get());
            }

            if (total >= sensitivity.get()) {
                Detection detection = new Detection(chunkPos, total, positions);
                cache.put(chunkPos, detection);
                scannedChunks.add(chunkPos);

                // Chat feedback - only once per chunk
                if (chatFeedback.get() && !alertedChunks.contains(chunkPos)) {
                    alertedChunks.add(chunkPos);
                    String msg = String.format("[Vx SusChunkFinder] SusChunkFinder X:%d Y:%d Z:%d",
                            chunkPos.x * 16, 64, chunkPos.z * 16);
                    info(msg);
                }

                // Feedback sound
                if (feedbackSound.get()) {
                    mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.5f);
                }

                // Debug hit
                if (showDebugChunks.get()) {
                    debugChunks.put(chunkPos, new DebugHit(chunkPos));
                }
            }

            // Remove from queued
            queuedChunks.remove(chunkPos);
        }

        // Block entity scan - called separately, NOT in checkBlock
        int scanBlockEntities() {
            if (mc.level == null) return 0;
            int count = 0;
            ChunkPos cp = chunkPos;
            BlockPos minPos = new BlockPos(cp.getMinBlockX(), minY, cp.getMinBlockZ());
            BlockPos maxPos = new BlockPos(cp.getMaxBlockX(), maxY, cp.getMaxBlockZ());

            // Use level's block entity iterator for the chunk
            for (BlockPos pos : BlockPos.betweenClosed(minPos, maxPos)) {
                if (mc.level.getBlockEntity(pos) != null) {
                    count++;
                }
            }
            return count;
        }
    }

    // ===== BLOCK TYPE CHECKS =====
    private boolean isAmethyst(BlockState state) {
        return state.is(Blocks.AMETHYST_BLOCK)
                || state.is(Blocks.BUDDING_AMETHYST)
                || state.is(Blocks.SMALL_AMETHYST_BUD)
                || state.is(Blocks.MEDIUM_AMETHYST_BUD)
                || state.is(Blocks.LARGE_AMETHYST_BUD)
                || state.is(Blocks.AMETHYST_CLUSTER);
    }

    private boolean isBeeNest(BlockState state) {
        return state.is(Blocks.BEE_NEST) || state.is(Blocks.BEEHIVE);
    }

    private boolean isSuspiciousTerrain(BlockState state) {
        // Standard player-made blocks
        if (state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.MOSSY_COBBLESTONE)
                || state.is(Blocks.STONE_BRICKS)
                || state.is(Blocks.CRACKED_STONE_BRICKS)
                || state.is(Blocks.MOSSY_STONE_BRICKS)) {
            return true;
        }
        // Fix 4: Deepslate variants - bypass underground bases
        if (state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.COBBLED_DEEPSLATE)
                || state.is(Blocks.POLISHED_DEEPSLATE)
                || state.is(Blocks.DEEPSLATE_BRICKS)
                || state.is(Blocks.CRACKED_DEEPSLATE_BRICKS)
                || state.is(Blocks.DEEPSLATE_TILES)
                || state.is(Blocks.CRACKED_DEEPSLATE_TILES)) {
            return true;
        }
        // Other player-made blocks
        if (state.is(Blocks.QUARTZ_BRICKS)
                || state.is(Blocks.PRISMARINE)
                || state.is(Blocks.PRISMARINE_BRICKS)
                || state.is(Blocks.DARK_PRISMARINE)
                || state.is(Blocks.PURPUR_BLOCK)
                || state.is(Blocks.RED_SANDSTONE)
                || state.is(Blocks.SANDSTONE)
                || state.is(Blocks.NETHER_BRICKS)
                || state.is(Blocks.RED_NETHER_BRICKS)) {
            return true;
        }
        return false;
    }

    // ===== CHUNK UTILITIES =====
    private boolean isChunkFullyLoaded(ChunkPos pos) {
        if (mc.level == null) return false;
        BlockPos check = new BlockPos(pos.getMinBlockX(), mc.level.getMinY(), pos.getMinBlockZ());
        return mc.level.hasChunkAt(check);
    }

    // ===== SETTINGS HASH =====
    private int computeSettingsHash() {
        int hash = 1;
        hash = 31 * hash + (amethyst.get() ? 1 : 0);
        hash = 31 * hash + (beeNest.get() ? 1 : 0);
        hash = 31 * hash + (kelp.get() ? 1 : 0);
        hash = 31 * hash + (vine.get() ? 1 : 0);
        hash = 31 * hash + (bamboo.get() ? 1 : 0);
        hash = 31 * hash + (spawner.get() ? 1 : 0);
        hash = 31 * hash + (suspiciousTerrain.get() ? 1 : 0);
        hash = 31 * hash + (blockEntityScan.get() ? 1 : 0);
        hash = 31 * hash + (deepScan.get() ? 1 : 0);
        hash = 31 * hash + sensitivity.get();
        hash = 31 * hash + distance.get();
        hash = 31 * hash + scanSpeed.get();
        hash = 31 * hash + maxActiveChunks.get();
        hash = 31 * hash + deepMinY.get();
        hash = 31 * hash + deepMaxY.get();
        return hash;
    }

    // ===== RENDER EVENT =====
    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.gameRenderer.getMainCamera() == null) return;

        Vec3 camPos = mc.gameRenderer.getMainCamera().position();

        // Render suspected chunks
        if (showChunk.get()) {
            for (Map.Entry<ChunkPos, Detection> entry : cache.entrySet()) {
                ChunkPos pos = entry.getKey();
                Detection det = entry.getValue();

                int x = pos.x * 16;
                int z = pos.z * 16;
                double dist = Math.sqrt(Math.pow(x + 8 - camPos.x, 2) + Math.pow(z + 8 - camPos.z, 2));

                if (dist > distance.get() * 16.0) continue;

                int minY = (int) camPos.y - showChunkHeight.get() / 2;
                int maxY = minY + showChunkHeight.get();

                event.renderer.box(
                        x, minY, z,
                        x + 16, maxY, z + 16,
                        susColor.get(), susColor.get(),
                        shapeMode.get(), fillOpacity.get()
                );

                // Tracers
                if (tracers.get()) {
                    event.renderer.line(
                            camPos.x, camPos.y, camPos.z,
                            x + 8, maxY, z + 8,
                            susColor.get()
                    );
                }
            }
        }

        // Render debug chunks
        if (showDebugChunks.get()) {
            for (Map.Entry<ChunkPos, DebugHit> entry : debugChunks.entrySet()) {
                ChunkPos pos = entry.getKey();
                int x = pos.x * 16;
                int z = pos.z * 16;

                event.renderer.box(
                        x, -64, z,
                        x + 16, 320, z + 16,
                        debugColor.get(), debugColor.get(),
                        ShapeMode.Lines, fillOpacity.get()
                );
            }
        }
    }

    // ===== DATA CLASSES =====
    private static class Detection {
        final ChunkPos chunkPos;
        final double score;
        final Map<String, BlockPos> positions;

        Detection(ChunkPos chunkPos, double score, Map<String, BlockPos> positions) {
            this.chunkPos = chunkPos;
            this.score = score;
            this.positions = new HashMap<>(positions);
        }
    }

    private static class DebugHit {
        final ChunkPos chunkPos;

        DebugHit(ChunkPos chunkPos) {
            this.chunkPos = chunkPos;
        }
    }
}
