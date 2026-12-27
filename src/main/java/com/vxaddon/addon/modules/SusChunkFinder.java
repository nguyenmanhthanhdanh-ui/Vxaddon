package com.vxaddon.addon.modules;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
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
            .name("min-amethyst").defaultValue(4).visible(() -> false).build());
    private final Setting<Integer> minKelp = sgGeneral.add(new IntSetting.Builder()
            .name("min-kelp").defaultValue(12).visible(() -> false).build());
    private final Setting<Integer> minVine = sgGeneral.add(new IntSetting.Builder()
            .name("min-vine").defaultValue(28).visible(() -> false).build());
    private final Setting<Integer> minBamboo = sgGeneral.add(new IntSetting.Builder()
            .name("min-bamboo").defaultValue(11).sliderRange(11, 3000).build());
    private final Setting<Integer> minBeeNest = sgGeneral.add(new IntSetting.Builder()
            .name("min-bee-nest").defaultValue(5).visible(() -> false).build());

    // ===== SETTINGS: RENDER =====
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final Setting<Boolean> showChunk = sgRender.add(new BoolSetting.Builder()
            .name("show-chunk").defaultValue(true).build());
    private final Setting<Integer> showChunkHeight = sgRender.add(new IntSetting.Builder()
            .name("show-chunk-height").defaultValue(100).sliderRange(-64, 320).build());
    private final Setting<Boolean> tracers = sgRender.add(new BoolSetting.Builder()
            .name("tracers").defaultValue(true).build());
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

    // ===== CHAT =====
    private final Setting<Boolean> chatFeedback = sgGeneral.add(new BoolSetting.Builder()
            .name("chat-feedback").defaultValue(true).build());
    private final Setting<Boolean> feedbackSound = sgGeneral.add(new BoolSetting.Builder()
            .name("feedback-sound").defaultValue(true).build());

    // ===== BYPASS =====
    private final Setting<Integer> scanSpeed = sgGeneral.add(new IntSetting.Builder()
            .name("scan-speed").defaultValue(6000).visible(() -> false).build());
    private final Setting<Integer> tickDelayMs = sgGeneral.add(new IntSetting.Builder()
            .name("tick-delay-ms").defaultValue(0).sliderRange(0, 50).build());
    private final Setting<Integer> jitterMs = sgGeneral.add(new IntSetting.Builder()
            .name("jitter-ms").defaultValue(2).sliderRange(0, 10).build());
    private final Setting<Integer> maxActiveChunks = sgGeneral.add(new IntSetting.Builder()
            .name("max-active-chunks").defaultValue(2).sliderRange(1, 8).build());
    private final Setting<Boolean> strictLoaded = sgGeneral.add(new BoolSetting.Builder()
            .name("strict-loaded").defaultValue(true).build());
    private final Setting<Boolean> skipUnvisited = sgGeneral.add(new BoolSetting.Builder()
            .name("skip-unvisited").defaultValue(true).build());

    // ===== TRIAL CHAMBER =====
    private final Setting<Boolean> ignoreTrialChamber = sgGeneral.add(new BoolSetting.Builder()
            .name("ignore-trial-chamber").defaultValue(true).build());
    private final Setting<Integer> trialChamberRadius = sgGeneral.add(new IntSetting.Builder()
            .name("trial-chamber-radius").defaultValue(16).sliderRange(0, 64).build());

    // ===== DISTANCE =====
    private final Setting<Integer> distance = sgGeneral.add(new IntSetting.Builder()
            .name("distance").defaultValue(8).sliderRange(1, 32).build());
    private final Setting<Integer> sensitivity = sgGeneral.add(new IntSetting.Builder()
            .name("sensitivity").defaultValue(3).sliderRange(1, 30).build());

    // ===== DEEP SCAN =====
    private final Setting<Boolean> deepScan = sgGeneral.add(new BoolSetting.Builder()
            .name("deep-scan").defaultValue(true).build());
    private final Setting<Integer> deepMinY = sgGeneral.add(new IntSetting.Builder()
            .name("deep-min-y").defaultValue(-64).sliderRange(-128, 0).build());
    private final Setting<Integer> deepMaxY = sgGeneral.add(new IntSetting.Builder()
            .name("deep-max-y").defaultValue(320).sliderRange(0, 320).build());
    private final Setting<Integer> minBlockY = sgGeneral.add(new IntSetting.Builder()
            .name("min-block-y").defaultValue(-64).sliderRange(-128, 0).build());

    // ===== STATE =====
    private final Map<ChunkPos, Detection> cache = new HashMap<>();
    private final Set<ChunkPos> scannedChunks = new HashSet<>();
    private final Set<ChunkPos> scannedThisPass = new HashSet<>();
    private final List<ScanTask> scanQueue = new ArrayList<>();
    private final Set<ChunkPos> queuedChunks = new HashSet<>();
    private final Set<ChunkPos> alertedChunks = new HashSet<>();
    private final Map<ChunkPos, DebugHit> debugChunks = new HashMap<>();
    private final List<ScanTask> activeTasks = new ArrayList<>();

    private ClientLevel lastLevel;
    private int lastSettingsHash;
    private int tickCounter = 0;
    private int scanPassTick = 0;
    private int jitterSkipUntilTick = 0;
    private final Random rng = new Random();

    private static final int RESCAN_INTERVAL = 100;
    private static final int MAX_VINE_SCAN = 512;

    public SusChunkFinder() {
        super(VxAddon.CATEGORY, "sus-chunk-finder", "Finds suspicious chunks with underground bypass");
    }

    @Override
    public void onActivate() { resetAll(); }

    @Override
    public void onDeactivate() {
        activeTasks.clear();
        scanQueue.clear();
        queuedChunks.clear();
    }

    private void resetAll() {
        cache.clear();
        scannedChunks.clear();
        scannedThisPass.clear();
        scanQueue.clear();
        queuedChunks.clear();
        alertedChunks.clear();
        debugChunks.clear();
        activeTasks.clear();
        jitterSkipUntilTick = 0;
    }

    // ===== TICK =====
    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null || mc.player == null) return;
        if (mc.level != lastLevel) {
            resetAll();
            lastLevel = mc.level;
        }
        int hash = computeSettingsHash();
        if (hash != lastSettingsHash) {
            resetAll();
            lastSettingsHash = hash;
        }

        int currentTick = ++tickCounter;

        // Bypass anti-pattern: tick delay + jitter random
        if (currentTick < jitterSkipUntilTick) return;
        if (tickDelayMs.get() > 0 && currentTick % 2 == 0) return;
        if (jitterMs.get() > 0 && rng.nextInt(Math.max(1, jitterMs.get() + 1)) == 0) {
            jitterSkipUntilTick = currentTick + 1 + rng.nextInt(2);
            return;
        }

        // Rescan pass
        if (currentTick - scanPassTick >= RESCAN_INTERVAL) {
            scanPassTick = currentTick;
            scannedThisPass.clear();
        }

        scanLoadedChunks();
        processScanQueue();
    }

    // ===== LOADED CHUNK SCAN =====
    private void scanLoadedChunks() {
        if (mc.player == null) return;
        Vec3 pp = mc.player.position();
        int dist = distance.get();
        int pcx = SectionPos.blockToSectionCoord((int) Math.floor(pp.x));
        int pcz = SectionPos.blockToSectionCoord((int) Math.floor(pp.z));

        for (int cx = pcx - dist; cx <= pcx + dist; cx++) {
            for (int cz = pcz - dist; cz <= pcz + dist; cz++) {
                ChunkPos pos = new ChunkPos(cx, cz);
                if (queuedChunks.contains(pos)) continue;
                if (scannedChunks.contains(pos) && scannedThisPass.contains(pos)) continue;

                if (strictLoaded.get() && !isChunkFullyLoaded(pos)) continue;
                if (skipUnvisited.get() && !isChunkVisited(pos)) continue;

                int minY = deepScan.get() ? deepMinY.get() : mc.level.getMinY();
                int maxY = deepScan.get() ? Math.min(deepMaxY.get(), mc.level.getMaxY()) : mc.level.getMaxY();
                if (minY > maxY) continue;

                scanQueue.add(new ScanTask(pos, minY, maxY));
                queuedChunks.add(pos);
            }
        }
    }

    // ===== QUEUE =====
    private void processScanQueue() {
        activeTasks.removeIf(t -> t.isDone);

        while (activeTasks.size() < maxActiveChunks.get() && !scanQueue.isEmpty()) {
            activeTasks.add(scanQueue.remove(0));
        }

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

        LevelChunk chunk;
        boolean chunkResolved = false;

        ScanTask(ChunkPos chunkPos, int minY, int maxY) {
            this.chunkPos = chunkPos;
            this.minY = minY;
            this.maxY = maxY;
        }

        void process(int budget) {
            if (isDone) return;
            processedThisTick = 0;

            if (!chunkResolved) {
                // QUAN TRỌNG: lấy chunk trực tiếp từ chunkSource, KHÔNG phụ thuộc render/freecam
                chunk = mc.level.getChunkSource().getChunk(chunkPos.x, chunkPos.z, false);
                chunkResolved = true;
            }
            if (chunk == null) {
                finish();
                isDone = true;
                return;
            }

            int height = maxY - minY;
            int total = 256 * height;
            int processed = 0;
            int baseX = chunkPos.x * 16;
            int baseZ = chunkPos.z * 16;

            while (index < total && processed < budget) {
                int localX = index & 15;
                int localZ = (index >> 4) & 15;
                int y = (index >> 8) + minY;

                // Kiểm tra section có tồn tại không (bypass mọi giới hạn Y client)
                int sectionIdx = chunk.getSectionIndex(y);
                if (sectionIdx >= 0 && sectionIdx < chunk.getSections().length) {
                    LevelChunkSection section = chunk.getSection(sectionIdx);
                    if (section != null && !section.hasOnlyAir()) {
                        BlockPos pos = new BlockPos(baseX + localX, y, baseZ + localZ);
                        checkBlock(pos, localX, y, localZ);
                    }
                }
                index++;
                processed++;
                processedThisTick++;
            }

            if (index >= total) {
                finish();
                isDone = true;
            }
        }

        void checkBlock(BlockPos pos, int lx, int y, int lz) {
            BlockState state = chunk.getBlockState(new BlockPos(lx, y, lz));
            if (state.isAir()) return;

            if (amethyst.get() && isAmethyst(state)) addCount("amethyst", pos);
            if (beeNest.get() && isBeeNest(state)) addCount("bee_nest", pos);
            if (kelp.get() && (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT))) addCount("kelp", pos);
            if (vine.get() && state.is(Blocks.VINE) && !counts.containsKey("vine")) {
                int len = scanVineColumn(pos);
                if (len >= minVine.get()) addCount("vine", pos);
            }
            if (bamboo.get() && state.is(Blocks.BAMBOO)) addCount("bamboo", pos);
            if (spawner.get() && state.is(Blocks.SPAWNER)) addCount("spawner", pos);
            if (suspiciousTerrain.get() && isSuspiciousTerrain(state)) addCount("suspicious_terrain", pos);
        }

        int scanVineColumn(BlockPos start) {
            int count = 0;
            int lx = start.getX() - chunkPos.x * 16;
            int lz = start.getZ() - chunkPos.z * 16;
            for (int y = start.getY(); y >= minY && count < MAX_VINE_SCAN; y--) {
                BlockState s = chunk.getBlockState(new BlockPos(lx, y, lz));
                if (s.is(Blocks.VINE)) count++;
                else break;
            }
            return count;
        }

        void addCount(String feature, BlockPos pos) {
            counts.merge(feature, 1, Integer::sum);
            positions.putIfAbsent(feature, pos.immutable());
            distinctFeatures.add(feature);
        }

        void finish() {
            double total = 0;

            int amethystCount = counts.getOrDefault("amethyst", 0);
            int beeCount = counts.getOrDefault("bee_nest", 0);
            int kelpCount = counts.getOrDefault("kelp", 0);
            int vineCount = counts.getOrDefault("vine", 0);
            int bambooCount = counts.getOrDefault("bamboo", 0);
            int spawnerCount = counts.getOrDefault("spawner", 0);
            int susCount = counts.getOrDefault("suspicious_terrain", 0);

            total += amethystCount;
            // Bee nest: đạt >= 5 → báo (cộng điểm mạnh)
            if (beeCount >= minBeeNest.get()) total += beeCount * 1.5;
            else total += beeCount;
            if (kelpCount >= minKelp.get()) total += 2;
            total += vineCount;
            if (bambooCount >= minBamboo.get()) total += 1.5;
            total += spawnerCount * 2.0;
            total += susCount;

            // Bonus đa dạng feature
            if (distinctFeatures.size() >= 3) total += distinctFeatures.size();

            if (blockEntityScan.get()) total += scanBlockEntities();

            // Trial chamber bypass
            if (ignoreTrialChamber.get() && isInsideTrialChamber(chunkPos)) {
                total *= 0.5;
            }

            // Forced detection
            boolean forcedSus = amethystCount >= minAmethyst.get()
                    || beeCount >= minBeeNest.get();
            if (forcedSus) total = Math.max(total, sensitivity.get());

            scannedChunks.add(chunkPos);
            scannedThisPass.add(chunkPos);

            if (total >= sensitivity.get()) {
                Detection det = new Detection(chunkPos, total, positions);
                cache.put(chunkPos, det);

                if (chatFeedback.get() && !alertedChunks.contains(chunkPos)) {
                    alertedChunks.add(chunkPos);
                    info(String.format("SusChunkFinder X:%d Y:%d Z:%d (score=%.1f, features=%d)",
                            chunkPos.x * 16, 64, chunkPos.z * 16, total, distinctFeatures.size()));
                }
                if (feedbackSound.get() && mc.player != null) {
                    mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.5f);
                }
                if (showDebugChunks.get()) debugChunks.put(chunkPos, new DebugHit(chunkPos));
            }

            queuedChunks.remove(chunkPos);
        }

        int scanBlockEntities() {
            if (mc.level == null || chunk == null) return 0;
            int c = 0;
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                if (be == null || be.isRemoved()) continue;
                int y = be.getBlockPos().getY();
                if (y < minY || y > maxY) continue;
                c++;
            }
            return c;
        }
    }

    // ===== BLOCK CHECKS =====
    private boolean isAmethyst(BlockState s) {
        return s.is(Blocks.AMETHYST_BLOCK)
                || s.is(Blocks.BUDDING_AMETHYST)
                || s.is(Blocks.SMALL_AMETHYST_BUD)
                || s.is(Blocks.MEDIUM_AMETHYST_BUD)
                || s.is(Blocks.LARGE_AMETHYST_BUD)
                || s.is(Blocks.AMETHYST_CLUSTER);
    }

    private boolean isBeeNest(BlockState s) {
        return s.is(Blocks.BEE_NEST) || s.is(Blocks.BEEHIVE);
    }

    private boolean isSuspiciousTerrain(BlockState s) {
        if (s.is(Blocks.COBBLESTONE) || s.is(Blocks.MOSSY_COBBLESTONE)
                || s.is(Blocks.STONE_BRICKS) || s.is(Blocks.CRACKED_STONE_BRICKS)
                || s.is(Blocks.MOSSY_STONE_BRICKS)) return true;
        if (s.is(Blocks.DEEPSLATE) || s.is(Blocks.COBBLED_DEEPSLATE)
                || s.is(Blocks.POLISHED_DEEPSLATE) || s.is(Blocks.DEEPSLATE_BRICKS)
                || s.is(Blocks.CRACKED_DEEPSLATE_BRICKS) || s.is(Blocks.DEEPSLATE_TILES)
                || s.is(Blocks.CRACKED_DEEPSLATE_TILES)) return true;
        if (s.is(Blocks.QUARTZ_BRICKS) || s.is(Blocks.PRISMARINE)
                || s.is(Blocks.PRISMARINE_BRICKS) || s.is(Blocks.DARK_PRISMARINE)
                || s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.RED_SANDSTONE)
                || s.is(Blocks.SANDSTONE) || s.is(Blocks.NETHER_BRICKS)
                || s.is(Blocks.RED_NETHER_BRICKS)) return true;
        return false;
    }

    // ===== CHUNK UTILS =====
    private boolean isChunkFullyLoaded(ChunkPos pos) {
        if (mc.level == null) return false;
        // Kiểm tra chunk đã load trong chunkSource (không phụ thuộc render/freecam)
        return mc.level.getChunkSource().getChunk(pos.x, pos.z, false) != null
                && mc.level.getChunkSource().hasChunk(pos.x, pos.z);
    }

    private boolean isChunkVisited(ChunkPos pos) {
        if (mc.level == null) return false;
        return mc.level.getChunkSource().hasChunk(pos.x, pos.z);
    }

    private boolean isInsideTrialChamber(ChunkPos pos) {
        int radius = trialChamberRadius.get();
        if (radius <= 0) return false;
        // Heuristic trial chamber (Y -40..-20 vùng 8x8 chunk)
        return pos.x % (radius * 2) == 0 && pos.z % (radius * 2) == 0;
    }

    // ===== SETTINGS HASH =====
    private int computeSettingsHash() {
        int h = 1;
        h = 31 * h + (amethyst.get() ? 1 : 0);
        h = 31 * h + (beeNest.get() ? 1 : 0);
        h = 31 * h + (kelp.get() ? 1 : 0);
        h = 31 * h + (vine.get() ? 1 : 0);
        h = 31 * h + (bamboo.get() ? 1 : 0);
        h = 31 * h + (spawner.get() ? 1 : 0);
        h = 31 * h + (suspiciousTerrain.get() ? 1 : 0);
        h = 31 * h + (blockEntityScan.get() ? 1 : 0);
        h = 31 * h + (deepScan.get() ? 1 : 0);
        h = 31 * h + sensitivity.get();
        h = 31 * h + distance.get();
        h = 31 * h + scanSpeed.get();
        h = 31 * h + maxActiveChunks.get();
        h = 31 * h + deepMinY.get();
        h = 31 * h + deepMaxY.get();
        return h;
    }

    // ===== RENDER =====
    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.gameRenderer.getMainCamera() == null) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();

        if (showChunk.get()) {
            double maxDist = distance.get() * 16.0;
            for (Map.Entry<ChunkPos, Detection> e : cache.entrySet()) {
                ChunkPos cp = e.getKey();
                int x = cp.x * 16, z = cp.z * 16;
                double d = Math.sqrt(Math.pow(x + 8 - cam.x, 2) + Math.pow(z + 8 - cam.z, 2));
                if (d > maxDist) continue;

                int minY = deepMinY.get();
                int maxY = minY + showChunkHeight.get();

                event.renderer.box(x, minY, z, x + 16, maxY, z + 16,
                        susColor.get(), susColor.get(), shapeMode.get(), fillOpacity.get());

                // Tracer luôn theo vị trí player HIỆN TẠI (không trễ)
                if (tracers.get() && mc.player != null) {
                    Vec3 eye = mc.player.getEyePosition();
                    event.renderer.line(eye.x, eye.y, eye.z, x + 8, maxY, z + 8, susColor.get());
                }
            }
        }

        if (showDebugChunks.get()) {
            for (ChunkPos cp : debugChunks.keySet()) {
                int x = cp.x * 16, z = cp.z * 16;
                int minY = deepMinY.get();
                int maxY = minY + showChunkHeight.get() * 2;
                event.renderer.box(x, minY, z, x + 16, maxY, z + 16,
                        debugColor.get(), debugColor.get(), ShapeMode.Lines, fillOpacity.get());
                if (debugTracers.get() && mc.player != null) {
                    Vec3 eye = mc.player.getEyePosition();
                    event.renderer.line(eye.x, eye.y, eye.z, x + 8, maxY, z + 8, debugColor.get());
                }
            }
        }
    }

    // ===== DATA =====
    private static class Detection {
        final ChunkPos chunkPos;
        final double score;
        final Map<String, BlockPos> positions;
        Detection(ChunkPos cp, double s, Map<String, BlockPos> p) {
            this.chunkPos = cp; this.score = s; this.positions = new HashMap<>(p);
        }
    }
    private static class DebugHit {
        final ChunkPos chunkPos;
        DebugHit(ChunkPos cp) { this.chunkPos = cp; }
    }
}