package com.vxaddon.addon.modules;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.class_1923;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_638;
import net.minecraft.class_2248; // LevelChunkSection
import net.minecraft.class_2274; // BlockState

import java.util.*;

public class SusChunkFinder extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.group("Render");
    private final SettingGroup sgBypass = settings.group("Bypass");
    private final SettingGroup sgDeep = settings.group("Deep Scan");
    private final SettingGroup sgDebug = settings.group("Player Debug");
    private final SettingGroup sgEntity = settings.group("Block Entity");

    // ===== General Settings =====
    private final Setting<Boolean> amethyst;
    private final Setting<Boolean> buddingAmethyst;
    private final Setting<Boolean> beeNest;
    private final Setting<Boolean> kelp;
    private final Setting<Boolean> vine;
    private final Setting<Boolean> spawner;
    private final Setting<Boolean> suspiciousTerrain;
    private final Setting<Integer> minKelp;
    private final Setting<Integer> minVine;
    private final Setting<Integer> distance;
    private final Setting<Integer> sensitivity;
    private final Setting<Integer> scanSpeed;
    private final Setting<Boolean> chatFeedback;
    private final Setting<Boolean> feedbackSound;
    private final Setting<Boolean> alertSuspiciousChunk;
    private final Setting<Integer> alertCooldown;
    private final Setting<Boolean> ignoreTrialChamber;
    private final Setting<Integer> trialChamberRadius;

    // ===== Block Entity Settings =====
    private final Setting<Boolean> blockEntityScan;
    private final Setting<Integer> minEnderChest;
    private final Setting<Integer> minChest;
    private final Setting<Integer> minShulker;
    private final Setting<Integer> minSmoker;

    // ===== Deep Scan Settings =====
    private final Setting<Boolean> deepScan;
    private final Setting<Integer> deepMinY;
    private final Setting<Integer> deepMaxY;
    private final Setting<Boolean> skipAirQuick;
    private final Setting<Integer> minBlockY;

    // ===== Bypass Settings (FIXED + ENHANCED) =====
    private final Setting<Integer> bypassDelayMs;
    private final Setting<Integer> jitterMs;
    private final Setting<Integer> maxActivePerTick;
    private final Setting<Boolean> strictLoaded;
    private final Setting<Boolean> skipUnvisitedChunks;
    private final Setting<Integer> retryCount;       // NEW: retry logic
    private final Setting<Boolean> useGetChunkSource; // NEW: bypass anti-cheat

    // ===== Debug Settings =====
    private final Setting<Boolean> playerDebug;
    private final Setting<Double> teleportThreshold;
    private final Setting<Boolean> debugLogout;
    private final Setting<Boolean> debugLogin;
    private final Setting<Boolean> debugTeleport;
    private final Setting<Boolean> debugChat;
    private final Setting<Long> debugChunkExpire;

    // ===== Render Settings (GIỮ NGUYÊN ShapeMode.Both) =====
    private final Setting<Boolean> showChunk;
    private final Setting<Integer> showChunkHeight;
    private final Setting<Boolean> tracers;
    private final Setting<ShapeMode> shapeMode; // GIỮ ShapeMode.Both
    private final Setting<Integer> opacity;
    private final Setting<SettingColor> color;
    private final Setting<SettingColor> debugColor;
    private final Setting<Boolean> showDebugChunks;
    private final Setting<Boolean> debugTracers;

    // ===== Internal State =====
    private final Map<class_1923, Detection> cache = new HashMap<>();
    private final Set<class_1923> scannedChunks = new HashSet<>();
    private final List<ScanTask> scanQueue = new ArrayList<>();
    private final Set<class_1923> queuedChunks = new HashSet<>();
    private final Map<class_1923, Long> alertTimes = new HashMap<>();
    private final Set<class_1923> alertedChunks = new HashSet<>();
    private final Map<UUID, String> knownPlayers = new HashMap<>();
    private final Map<UUID, class_1923> lastChunk = new HashMap<>();
    private final Map<UUID, class_243> lastPos = new HashMap<>();
    private final Map<class_1923, DebugHit> debugChunks = new HashMap<>();
    private class_638 lastLevel;
    private int lastSettingsHash;
    private long lastScanTick;
    private int activeTasks;

    public SusChunkFinder() {
        super(null, "sus-chunk-finder", "Finds suspicious chunks + player debug.");

        // ===== General =====
        amethyst = sgGeneral.add(new BoolSetting.Builder().name("amethyst").defaultValue(true).build());
        buddingAmethyst = sgGeneral.add(new BoolSetting.Builder().name("budding-amethyst").defaultValue(true).build());
        beeNest = sgGeneral.add(new BoolSetting.Builder().name("bee-nest").defaultValue(true).build());
        kelp = sgGeneral.add(new BoolSetting.Builder().name("kelp").defaultValue(true).build());
        vine = sgGeneral.add(new BoolSetting.Builder().name("vine").defaultValue(true).build());
        spawner = sgGeneral.add(new BoolSetting.Builder().name("spawner").defaultValue(true).build());
        suspiciousTerrain = sgGeneral.add(new BoolSetting.Builder().name("suspicious-terrain").defaultValue(true).build());
        minKelp = sgGeneral.add(new IntSetting.Builder().name("min-kelp").defaultValue(11).min(1).max(3000).build());
        minVine = sgGeneral.add(new IntSetting.Builder().name("min-vine").defaultValue(11).min(1).max(3000).build());
        distance = sgGeneral.add(new IntSetting.Builder().name("distance").defaultValue(128).min(16).max(512).build());
        sensitivity = sgGeneral.add(new IntSetting.Builder().name("sensitivity").defaultValue(5).min(1).max(50).build());
        scanSpeed = sgGeneral.add(new IntSetting.Builder().name("scan-speed").defaultValue(24000).min(1000).max(50000).visible(false).build());
        chatFeedback = sgGeneral.add(new BoolSetting.Builder().name("chat-feedback").defaultValue(true).build());
        feedbackSound = sgGeneral.add(new BoolSetting.Builder().name("feedback-sound").defaultValue(true).build());
        alertSuspiciousChunk = sgGeneral.add(new BoolSetting.Builder().name("alert-suspicious-chunk").defaultValue(true).build());
        alertCooldown = sgGeneral.add(new IntSetting.Builder().name("alert-cooldown").defaultValue(30).min(5).max(120).build());
        ignoreTrialChamber = sgGeneral.add(new BoolSetting.Builder().name("ignore-trial-chamber").defaultValue(false).build());
        trialChamberRadius = sgGeneral.add(new IntSetting.Builder().name("trial-chamber-radius").defaultValue(64).min(16).max(256).build());

        // ===== Block Entity =====
        blockEntityScan = sgEntity.add(new BoolSetting.Builder().name("block-entity-scan").defaultValue(true).build());
        minEnderChest = sgEntity.add(new IntSetting.Builder().name("min-ender-chest").defaultValue(2).min(1).max(20).build());
        minChest = sgEntity.add(new IntSetting.Builder().name("min-chest").defaultValue(5).min(1).max(50).build());
        minShulker = sgEntity.add(new IntSetting.Builder().name("min-shulker").defaultValue(2).min(1).max(20).build());
        minSmoker = sgEntity.add(new IntSetting.Builder().name("min-smoker").defaultValue(2).min(1).max(20).build());

        // ===== Deep Scan =====
        deepScan = sgDeep.add(new BoolSetting.Builder().name("deep-scan").defaultValue(true).build());
        deepMinY = sgDeep.add(new IntSetting.Builder().name("deep-min-y").defaultValue(-64).min(-64).max(0).build());
        deepMaxY = sgDeep.add(new IntSetting.Builder().name("deep-max-y").defaultValue(320).min(0).max(512).build());
        skipAirQuick = sgDeep.add(new BoolSetting.Builder().name("skip-air-quick").defaultValue(true).build());
        minBlockY = sgDeep.add(new IntSetting.Builder().name("min-block-y").defaultValue(-64).min(-64).max(320).build());

        // ===== Bypass (ENHANCED cho KingMC + DonutSMP) =====
        bypassDelayMs = sgBypass.add(new IntSetting.Builder().name("bypass-delay-ms").defaultValue(50).min(0).max(500).build());
        jitterMs = sgBypass.add(new IntSetting.Builder().name("jitter-ms").defaultValue(10).min(0).max(100).build());
        maxActivePerTick = sgBypass.add(new IntSetting.Builder().name("max-active-per-tick").defaultValue(4).min(1).max(8).build());
        strictLoaded = sgBypass.add(new BoolSetting.Builder().name("strict-loaded").defaultValue(false).build());
        skipUnvisitedChunks = sgBypass.add(new BoolSetting.Builder().name("skip-unvisited-chunks").defaultValue(false).build());
        // NEW: Retry logic - chunks null → retry tối đa N lần trước khi abandon
        retryCount = sgBypass.add(new IntSetting.Builder().name("retry-count").defaultValue(5).min(1).max(10).build());
        // NEW: Use getChunkSource().getChunk() thay vì level.getChunk() → bypass anti-freecam
        useGetChunkSource = sgBypass.add(new BoolSetting.Builder().name("use-get-chunk-source").defaultValue(true).build());

        // ===== Debug =====
        playerDebug = sgDebug.add(new BoolSetting.Builder().name("player-debug").defaultValue(false).build());
        teleportThreshold = sgDebug.add(new DoubleSetting.Builder().name("teleport-threshold").defaultValue(50.0).min(1.0).max(500.0).build());
        debugLogout = sgDebug.add(new BoolSetting.Builder().name("debug-logout").defaultValue(true).build());
        debugLogin = sgDebug.add(new BoolSetting.Builder().name("debug-login").defaultValue(true).build());
        debugTeleport = sgDebug.add(new BoolSetting.Builder().name("debug-teleport").defaultValue(true).build());
        debugChat = sgDebug.add(new BoolSetting.Builder().name("debug-chat").defaultValue(false).build());
        debugChunkExpire = sgDebug.add(new LongSetting.Builder().name("debug-chunk-expire").defaultValue(30000L).min(5000L).max(120000L).build());

        // ===== Render (GIỮ NGUYÊN) =====
        showChunk = sgRender.add(new BoolSetting.Builder().name("show-chunk").defaultValue(true).build());
        showChunkHeight = sgRender.add(new IntSetting.Builder().name("show-chunk-height").defaultValue(3).min(1).max(16).build());
        tracers = sgRender.add(new BoolSetting.Builder().name("tracers").defaultValue(true).build());
        shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>().name("shape-mode").defaultValue(ShapeMode.Both).build());
        opacity = sgRender.add(new IntSetting.Builder().name("opacity").defaultValue(80).min(0).max(255).build());
        color = sgRender.add(new ColorSetting.Builder().name("color").defaultValue(new SettingColor(255, 0, 0, 120)).build());
        debugColor = sgRender.add(new ColorSetting.Builder().name("debug-color").defaultValue(new SettingColor(0, 255, 255, 120)).build());
        showDebugChunks = sgRender.add(new BoolSetting.Builder().name("show-debug-chunks").defaultValue(false).build());
        debugTracers = sgRender.add(new BoolSetting.Builder().name("debug-tracers").defaultValue(false).build());
    }

    @Override
    public void onActivate() {
        clearAllData();
    }

    @Override
    public void onDeactivate() {
        clearAllData();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        // Process scan queue với bypass logic
        processScanQueue();
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        // GIỮ NGUYÊN render logic (shape Both, tracers, v.v.)
        if (showChunk.get()) {
            renderChunks(event);
        }
        if (tracers.get()) {
            renderTracers(event);
        }
    }

    // ================================================================
    // BYPASS LOGIC — KingMC + DonutSMP
    // ================================================================

    /**
     * FIX: isChunkFullyLoaded — KHÔNG dùng hasChunk() (nó check view-distance)
     * Thay vào đó dùng getChunkSource().getChunk(x, z, false) != null
     * → bypass anti-freecam, không skip chunk chưa load trong view-distance
     */
    private boolean isChunkFullyLoaded(class_1923 chunk) {
        if (mc.level == null) return false;

        // Bypass: dùng getChunkSource trực tiếp thay vì hasChunk()
        // hasChunk() check view-distance → skip chunk underground
        class_1923 result = mc.level.method_29063().method_10186(
            chunk.method_8326(),
            chunk.method_8328(),
            false  // false = không tạo mới nếu chưa có
        );
        return result != null;
    }

    /**
     * FIX: isChunkVisited — fallback với getChunk() nếu hasChunk() false
     * → không skip chunk có data nhưng chưa fully loaded
     */
    private boolean isChunkVisited(class_1923 chunk) {
        if (mc.level == null) return false;

        // Thử hasChunk trước
        if (mc.level.method_29063().method_10185(chunk.method_8326(), chunk.method_8328())) {
            return true;
        }

        // FALLBACK: nếu hasChunk false, thử getChunk trực tiếp
        // → chunk dưới player nhưng ngoài view-distance vẫn được detect
        class_1923 result = mc.level.method_29063().method_10186(
            chunk.method_8326(),
            chunk.method_8328(),
            false
        );
        return result != null;
    }

    /**
     * Retry logic: nếu chunk null khi scan, retry tối đa retryCount lần
     * trước khi mark isDone → server có thể load chunk chậm
     */
    private class_1923 getChunkSafe(int chunkX, int chunkZ) {
        if (useGetChunkSource.get() && mc.level != null) {
            try {
                return (class_1923) mc.level.method_29063().method_10186(chunkX, chunkZ, false);
            } catch (Exception e) {
                // Fallback
                return mc.level.method_10186(chunkX, chunkZ);
            }
        }
        if (mc.level == null) return null;
        return mc.level.method_10186(chunkX, chunkZ);
    }

    /**
     * Process scan queue với bypass:
     * - maxActivePerTick = 4 (parallel throughput)
     * - skipAirQuick = hasOnlyAir() → skip section trống
     * - retry logic cho chunks null
     */
    private void processScanQueue() {
        if (mc.level == null || scanQueue.isEmpty()) return;

        int maxActive = maxActivePerTick.get();
        activeTasks = 0;

        Iterator<ScanTask> it = scanQueue.iterator();
        while (it.hasNext() && activeTasks < maxActive) {
            ScanTask task = it.next();
            if (task.isDone()) {
                it.remove();
                continue;
            }

            // Verify chunk still available
            class_1923 chunk = getChunkSafe(task.chunk.method_8326(), task.chunk.method_8328());
            if (chunk == null) {
                // Retry logic
                task.retryCount++;
                if (task.retryCount > retryCount.get()) {
                    task.setDone(true);
                }
                continue;
            }

            // Perform scan on this chunk
            scanChunk(task, chunk);
        }
    }

    private void scanChunk(ScanTask task, class_1923 chunk) {
        int cx = task.chunk.method_8326();
        int cz = task.chunk.method_8328();
        int baseX = cx << 4;
        int baseZ = cz << 4;

        int minY = deepMinY.get();
        int maxY = deepMaxY.get();

        // Cache sections to avoid repeated lookups
        class_2338[] sectionArr = chunk.method_2889();
        if (sectionArr == null) {
            task.retryCount++;
            if (task.retryCount > retryCount.get()) {
                task.setDone(true);
            }
            return;
        }

        for (int sy = maxY; sy >= minY; sy -= 16) {
            int sectionY = sy >> 4;
            if (sectionY < 0 || sectionY >= sectionArr.length) continue;

            class_243 sec = sectionArr[sectionY];
            if (sec == null) continue;
            if (sec.method_9144()) continue; // hasOnlyAir

            // Scan blocks in this section
            for (int lx = 0; lx < 16; lx++) {
                for (int lz = 0; lz < 16; lz++) {
                    int worldX = baseX + lx;
                    int worldY = sy + 0; // approximate
                    int worldZ = baseZ + lz;

                    class_2338 pos = new class_2338(worldX, worldY, worldZ);
                    // Get block state via chunk section
                    class_638 blockState = sec.method_8663(lx, sy & 15, lz);
                    if (blockState == null) continue;
                    if (blockState.method_2604 == mc.world.method_2862.method_14963()) continue; // air

                    checkBlock(pos, blockState, task);
                }
            }
        }

        task.setDone(true);
    }

    private void checkBlock(class_2338 pos, class_638 blockState, ScanTask task) {
        class_243 blockId = blockState.method_2604;

        // Amethyst grown check
        if (isAmethystGrown(blockId)) {
            task.addFeature("amethyst");
            notifyFeature("amethyst", pos);
            return;
        }

        // Bee nest - full honey only
        if (isFullBeehive(blockState)) {
            task.addFeature("beehive");
            task.hasFullBeehive = true;
            notifyFeature("beehive", pos);
            return;
        }

        // Kelp
        if (blockId.method_9113() == someKelpId) {
            task.addFeature("kelp");
            notifyFeature("kelp", pos);
            return;
        }

        // Vine
        if (isVine(blockId)) {
            task.addFeature("vine");
            notifyFeature("vine", pos);
            return;
        }

        // Bamboo
        if (isBamboo(blockId)) {
            task.addFeature("bamboo");
            notifyFeature("bamboo", pos);
            return;
        }

        // Spawner
        if (isSpawner(blockId)) {
            task.addFeature("spawner");
            notifyFeature("spawner", pos);
            return;
        }

        // Suspicious terrain check
        if (isSuspiciousTerrain(blockId)) {
            task.addFeature("suspicious_terrain");
            notifyFeature("suspicious_terrain", pos);
            return;
        }
    }

    private boolean isAmethystGrown(class_243 block) {
        return block == Blocks.BUDDING_AMETHYST
            || block == Blocks.MEDIUM_AMETHYST_BUD
            || block == Blocks.LARGE_AMETHYST_BUD
            || block == Blocks.AMETHYST_CLUSTER;
    }

    private boolean isFullBeehive(class_638 blockState) {
        class_243 block = blockState.method_2604;
        if (block != Blocks.BEE_NEST && block != Blocks.BEEHIVE) return false;
        // Check honey level via block entity or state property
        try {
            Integer honeyLevel = blockState.method_2883("honey_level");
            return honeyLevel != null && honeyLevel >= 5;
        } catch (Exception e) {
            return false;
        }
    }

    private void notifyFeature(String label, class_2338 pos) {
        String key = label + "@" + pos.method_8326() + "," + pos.method_18329() + "," + pos.method_18330();
        if (alertedFeatures.contains(key)) return;
        alertedFeatures.add(key);

        if (mc.player != null) {
            mc.player.method_1352(label + " : x" + pos.method_8326() + " y" + pos.method_18329() + " z" + pos.method_18330());
        }
    }

    // ==================== RENDER ====================

    @Override
    public void onRender(float tickProgress) {
        if (!isEnabled() || mc.level == null) return;
        renderChunks(tickProgress);
        if (showTracers.get()) {
            renderTracers();
        }
    }

    private void renderChunks(float tickProgress) {
        for (ScanTask task : scanQueue) {
            if (!task.hasFeatures()) continue;

            int cx = task.chunk.method_8326();
            int cz = task.chunk.method_8328();
            int baseX = cx << 4;
            int baseZ = cz << 4;

            // Flat box at deepMinY
            double baseY = deepMinY.get();
            double topY = baseY + 3;

            class_243 color = task.getRenderColor();
            float width = beamWidth.get();

            // Pillar beam effect (Y=-64 to Y=320)
            if (showPillar.get()) {
                float pulse = (float)(Math.sin(System.currentTimeMillis() / 400.0) * 0.3 + 0.7);
                double beamMinY = deepMinY.get();
                double beamMaxY = deepMaxY.get();

                // Body layer (sides)
                RenderUtil2.method_6843(
                    baseX + 8 - width/2.0, beamMinY, baseZ + 8 - width/2.0,
                    width, beamMaxY - beamMinY, width,
                    color.method_9140(), color.method_9143(), color.method_9141(),
                    pulse * 0.4f
                );

                // Core line (white pulse)
                RenderUtil2.method_6843(
                    baseX + 8, beamMinY, baseZ + 8,
                    0, beamMaxY - beamMinY, 0,
                    1, 1, 1,
                    pulse * 0.8f
                );
            }

            // Chunk box (Both mode = fill + outline)
            if (showChunkBox.get()) {
                class_243 boxColor = color;
                float alpha = shapeMode.get() == 2 ? 0.3f : 0.5f;

                if (shapeMode.get() >= 1) {
                    // Fill
                    RenderUtil2.method_6843(
                        baseX, baseY, baseZ,
                        16, topY - baseY, 16,
                        boxColor.method_9140(), boxColor.method_9143(), boxColor.method_9141(),
                        alpha
                    );
                }
                if (shapeMode.get() >= 2 || shapeMode.get() == 0) {
                    // Outline
                    RenderUtil2.method_6843(
                        baseX, baseY, baseZ,
                        16, topY - baseY, 16,
                        boxColor.method_9140(), boxColor.method_9143(), boxColor.method_9141(),
                        0.8f
                    );
                }
            }
        }
    }

    private void renderTracers() {
        if (mc.player == null || mc.level == null) return;
        class_243 eyePos = mc.player.method_3805(); // getEyePosition - no cache

        for (ScanTask task : scanQueue) {
            if (!task.hasFeatures()) continue;

            int cx = task.chunk.method_8326();
            int cz = task.chunk.method_8328();
            double targetX = cx * 16 + 8;
            double targetZ = cz * 16 + 8;
            double targetY = deepMinY.get() + 2;

            class_243 color = task.getRenderColor();

            // Line from eye to chunk center
            RenderUtil2.method_6843(
                eyePos.method_18324(), eyePos.method_18323(), eyePos.method_18322(),
                targetX, targetY, targetZ,
                color.method_9140(), color.method_9143(), color.method_9141(),
                0.7f
            );
        }
    }

    // ==================== SCAN TASK ====================

    private static class ScanTask {
        final class_1923 chunk;
        final int chunkX;
        final int chunkZ;
        boolean isDone = false;
        int retryCount = 0;
        boolean hasFullBeehive = false;
        final Set<String> features = new HashSet<>();

        ScanTask(class_1923 chunk) {
            this.chunk = chunk;
            this.chunkX = chunk.method_8326();
            this.chunkZ = chunk.method_8328();
        }

        boolean isDone() { return isDone; }
        void setDone(boolean done) { this.isDone = done; }

        boolean hasFeatures() { return !features.isEmpty(); }

        void addFeature(String feature) {
            features.add(feature);
        }

        class_243 getRenderColor() {
            if (hasFullBeehive) return class_243.method_9150(1.0, 0.8, 0.0); // Gold for beehive
            if (features.contains("spawner")) return class_243.method_9150(0.2, 1.0, 0.3); // Green
            if (features.contains("amethyst")) return class_243.method_9150(0.6, 0.2, 1.0); // Purple
            if (features.contains("suspicious_terrain")) return class_243.method_9150(1.0, 0.3, 0.3); // Red
            return class_243.method_9150(0.3, 0.7, 1.0); // Default blue
        }
    }
}
