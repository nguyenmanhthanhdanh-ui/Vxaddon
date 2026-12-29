package com.vxaddon.addon.modules;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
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
            .name("amethyst").defaultValue(true).build());
    private final Setting<Boolean> beeNest = sgGeneral.add(new BoolSetting.Builder()
            .name("bee-nest").defaultValue(true).build());
    private final Setting<Boolean> kelp = sgGeneral.add(new BoolSetting.Builder()
            .name("kelp").defaultValue(false).build());
    private final Setting<Boolean> vine = sgGeneral.add(new BoolSetting.Builder()
            .name("vine").defaultValue(true).build());
    private final Setting<Boolean> bamboo = sgGeneral.add(new BoolSetting.Builder()
            .name("bamboo").defaultValue(true).build());
    private final Setting<Boolean> spawner = sgGeneral.add(new BoolSetting.Builder()
            .name("spawner").defaultValue(true).build());
    private final Setting<Boolean> suspiciousTerrain = sgGeneral.add(new BoolSetting.Builder()
            .name("suspicious-terrain").defaultValue(true).build());
    private final Setting<Boolean> blockEntityScan = sgGeneral.add(new BoolSetting.Builder()
            .name("block-entity-scan").defaultValue(true).build());

    // ===== HIDDEN THRESHOLDS =====
    private final Setting<Integer> minAmethyst = sgGeneral.add(new IntSetting.Builder()
            .name("min-amethyst").defaultValue(4).visible(() -> false).build());
    private final Setting<Integer> minKelp = sgGeneral.add(new IntSetting.Builder()
            .name("min-kelp").defaultValue(12).visible(() -> false).build());
    private final Setting<Integer> minVine = sgGeneral.add(new IntSetting.Builder()
            .name("min-vine").defaultValue(28).visible(() -> false).build());
    private final Setting<Integer> minBamboo = sgGeneral.add(new IntSetting.Builder()
            .name("min-bamboo").defaultValue(11).sliderRange(11, 3000).build());

    // ===== SETTINGS: RENDER =====
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final Setting<Boolean> showChunk = sgRender.add(new BoolSetting.Builder()
            .name("show-chunk").defaultValue(true).build());
    private final Setting<Boolean> pillarBeam = sgRender.add(new BoolSetting.Builder()
            .name("pillar-beam").description("Vertical light beam from -64 to 320").defaultValue(true).build());
    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
            .name("shape-mode").defaultValue(ShapeMode.Both).build());
    private final Setting<Integer> fillOpacity = sgRender.add(new IntSetting.Builder()
            .name("fill-opacity").defaultValue(40).sliderRange(0, 255).build());
    private final Setting<SettingColor> susColor = sgRender.add(new ColorSetting.Builder()
            .name("sus-color").defaultValue(new SettingColor(255, 64, 220, 255)).build());
    private final Setting<SettingColor> beamColor = sgRender.add(new ColorSetting.Builder()
            .name("beam-color").defaultValue(new SettingColor(255, 120, 255, 200)).build());
    private final Setting<SettingColor> debugColor = sgRender.add(new ColorSetting.Builder()
            .name("debug-color").defaultValue(new SettingColor(220, 100, 255, 255)).build());
    private final Setting<Boolean> tracers = sgRender.add(new BoolSetting.Builder()
            .name("tracers").defaultValue(true).build());
    private final Setting<Boolean> showDebugChunks = sgRender.add(new BoolSetting.Builder()
            .name("show-debug-chunks").defaultValue(true).build());
    private final Setting<Boolean> debugTracers = sgRender.add(new BoolSetting.Builder()
            .name("debug-tracers").defaultValue(true).build());
    private final Setting<Integer> beamWidth = sgRender.add(new IntSetting.Builder()
            .name("beam-width").defaultValue(2).sliderRange(1, 8).build());

    // ===== CHAT =====
    private final Setting<Boolean> chatFeedback = sgGeneral.add(new BoolSetting.Builder()
            .name("chat-feedback").defaultValue(true).build());
    private final Setting<Boolean> feedbackSound = sgGeneral.add(new BoolSetting.Builder()
            .name("feedback-sound").defaultValue(true).build());

    // ===== BYPASS =====
    private final Setting<Integer> scanSpeed = sgGeneral.add(new IntSetting.Builder()
            .name("scan-speed").defaultValue(24000).visible(() -> false).build());
    private final Setting<Integer> tickDelayMs = sgGeneral.add(new IntSetting.Builder()
            .name("tick-delay-ms").defaultValue(0).sliderRange(0, 50).build());
    private final Setting<Integer> jitterMs = sgGeneral.add(new IntSetting.Builder()
            .name("jitter-ms").defaultValue(2).sliderRange(0, 10).build());
    private final Setting<Integer> maxActiveChunks = sgGeneral.add(new IntSetting.Builder()
            .name("max-active-chunks").defaultValue(4).sliderRange(1, 8).build());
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

        if (currentTick < jitterSkipUntilTick) return;
        if (tickDelayMs.get() > 0 && currentTick % 2 == 0) return;
        if (jitterMs.get() > 0 && rng.nextInt(Math.max(1, jitterMs.get() + 1)) == 0) {
            jitterSkipUntilTick = currentTick + 1 + rng.nextInt(2);
            return;
        }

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

        int totalBudget = scanSpeed.get();
        if (activeTasks.isEmpty()) return;

        int perTask = Math.max(1, totalBudget / activeTasks.size());
        for (ScanTask task : activeTasks) {
            task.process(perTask);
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
        boolean hasFullBeehive = false;
        BlockPos fullBeehivePos = null;

        LevelChunk chunk;
        LevelChunkSection[] sections;
        boolean chunkResolved = false;
        int maxSectionIdx;

        ScanTask(ChunkPos chunkPos, int minY, int maxY) {
            this.chunkPos = chunkPos;
            this.minY = minY;
            this.maxY = maxY;
        }

        void process(int budget) {
            if (isDone) return;
            processedThisTick = 0;

            if (!chunkResolved) {
                chunk = mc.level.getChunkSource().getChunk(chunkPos.x, chunkPos.z, false);
                if (chunk != null) {
                    sections = chunk.getSections();
                    maxSectionIdx = sections.length - 1;
                }
                chunkResolved = true;
            }
            if (chunk == null || sections == null) {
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
                int y = maxY - 1 - (index >> 8);

                int secIdx = (y - chunk.getMinSectionY() * 16) >> 4;
                if (secIdx >= 0 && secIdx <= maxSectionIdx) {
                    LevelChunkSection sec = sections[secIdx];
                    if (sec != null && !sec.hasOnlyAir()) {
                        BlockState state = sec.getBlockState(localX, y & 15, localZ);
                        if (!state.isAir()) {
                            BlockPos pos = null;
                            if (amethyst.get() && isAmethyst(state)) {
                                pos = new BlockPos(baseX + localX, y, baseZ + localZ);
                                addCount("amethyst", pos);
                            }
                            if (beeNest.get() && isBeeNest(state)) {
                                BlockPos bp = new BlockPos(baseX + localX, y, baseZ + localZ);
                                // Check FULL mật ong
                                if (isFullHoney(bp)) {
                                    hasFullBeehive = true;
                                    if (fullBeehivePos == null) fullBeehivePos = bp.immutable();
                                    addCount("bee_nest_full", bp);
                                    positions.putIfAbsent("bee_nest_full", bp.immutable());
                                    distinctFeatures.add("bee_nest_full");
                                } else {
                                    addCount("bee_nest", bp);
                                }
                            }
                            if (kelp.get() && (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT))) {
                                if (pos == null) pos = new BlockPos(baseX + localX, y, baseZ + localZ);
                                addCount("kelp", pos);
                            }
                            if (vine.get() && state.is(Blocks.VINE) && !counts.containsKey("vine")) {
                                int len = scanVineColumn(localX, y, localZ);
                                if (len >= minVine.get()) {
                                    if (pos == null) pos = new BlockPos(baseX + localX, y, baseZ + localZ);
                                    addCount("vine", pos);
                                }
                            }
                            if (bamboo.get() && state.is(Blocks.BAMBOO)) {
                                if (pos == null) pos = new BlockPos(baseX + localX, y, baseZ + localZ);
                                addCount("bamboo", pos);
                            }
                            if (spawner.get() && state.is(Blocks.SPAWNER)) {
                                if (pos == null) pos = new BlockPos(baseX + localX, y, baseZ + localZ);
                                addCount("spawner", pos);
                            }
                            if (suspiciousTerrain.get() && isSuspiciousTerrain(state)) {
                                if (pos == null) pos = new BlockPos(baseX + localX, y, baseZ + localZ);
                                addCount("suspicious_terrain", pos);
                            }
                        }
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

        // Check block entity beehive có ong + mật ong (honey level == max)
        boolean isFullHoney(BlockPos pos) {
            if (mc.level == null || chunk == null) return false;
            BlockEntity be = chunk.getBlockEntity(pos);
            if (!(be instanceof BeehiveBlockEntity hive)) return false;
            // Check honey level qua block state (MAX_HONEY_LEVEL = 5)
            BlockState st = chunk.getBlockState(new BlockPos(pos.getX() - chunkPos.x * 16, pos.getY(), pos.getZ() - chunkPos.z * 16));
            if (st.hasProperty(BeehiveBlock.HONEY_LEVEL)) {
                int level = st.getValue(BeehiveBlock.HONEY_LEVEL);
                // Full mật = honey level max (5)
                return level >= 5;
            }
            return false;
        }

        int scanVineColumn(int lx, int startY, int lz) {
            int count = 0;
            for (int y = startY; y >= minY && count < MAX_VINE_SCAN; y--) {
                int secIdx = (y - chunk.getMinSectionY() * 16) >> 4;
                if (secIdx < 0 || secIdx > maxSectionIdx) break;
                LevelChunkSection sec = sections[secIdx];
                if (sec == null || sec.hasOnlyAir()) break;
                BlockState s = sec.getBlockState(lx, y & 15, lz);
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
            int beeFullCount = counts.getOrDefault("bee_nest_full", 0);
            int kelpCount = counts.getOrDefault("kelp", 0);
            int vineCount = counts.getOrDefault("vine", 0);
            int bambooCount = counts.getOrDefault("bamboo", 0);
            int spawnerCount = counts.getOrDefault("spawner", 0);
            int susCount = counts.getOrDefault("suspicious_terrain", 0);

            total += amethystCount;
            // Bee nest full mật: MỖI tổ full → +2.5 điểm, đủ báo ngay
            if (hasFullBeehive) total += 2.5 * beeFullCount;
            if (kelpCount >= minKelp.get()) total += 2;
            total += vineCount;
            if (bambooCount >= minBamboo.get()) total += 1.5;
            total += spawnerCount * 2.0;
            total += susCount;

            if (distinctFeatures.size() >= 3) total += distinctFeatures.size();

            if (blockEntityScan.get()) total += scanBlockEntities();

            if (ignoreTrialChamber.get() && isInsideTrialChamber(chunkPos)) {
                total *= 0.5;
            }

            // FORCE BÁO: amethyst >= 4 HOẶC có tổ ong FULL MẬT
            boolean forcedSus = amethystCount >= minAmethyst.get() || hasFullBeehive;
            if (forcedSus) total = Math.max(total, sensitivity.get());

            scannedChunks.add(chunkPos);
            scannedThisPass.add(chunkPos);

            if (total >= sensitivity.get()) {
                Detection det = new Detection(chunkPos, total, positions);
                cache.put(chunkPos, det);

                if (chatFeedback.get() && !alertedChunks.contains(chunkPos)) {
                    alertedChunks.add(chunkPos);
                    String extra = hasFullBeehive ? " [FULL HONEY]" : "";
                    info(String.format("SusChunkFinder X:%d Y:%d Z:%d (score=%.1f, features=%d)%s",
                            chunkPos.x * 16, 64, chunkPos.z * 16, total, distinctFeatures.size(), extra));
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
        long time = System.currentTimeMillis();

        if (showChunk.get()) {
            double maxDist = distance.get() * 16.0;
            int beamMinY = mc.level != null ? mc.level.getMinY() : -64;
            int beamMaxY = mc.level != null ? mc.level.getMaxY() : 320;

            for (Map.Entry<ChunkPos, Detection> e : cache.entrySet()) {
                ChunkPos cp = e.getKey();
                Detection det = e.getValue();
                int x = cp.x * 16, z = cp.z * 16;
                double d = Math.sqrt(Math.pow(x + 8 - cam.x, 2) + Math.pow(z + 8 - cam.z, 2));
                if (d > maxDist) continue;

                // Pulse effect
                float pulse = 0.75f + 0.25f * (float) Math.sin(time / 400.0 + (x + z) * 0.01);
                Color col = new Color(
                        (int) (susColor.get().r * pulse),
                        (int) (susColor.get().g * pulse),
                        (int) (susColor.get().b * pulse),
                        susColor.get().a
                );

                // 1. CỘT TIA SÁNG từ -64 đến 320 (beam)
                if (pillarBeam.get()) {
                    int w = beamWidth.get();
                    double cx = x + 8, cz = z + 8;
                    double half = w / 2.0;

                    Color beamCol = beamColor.get();
                    int beamAlpha = (int) (beamCol.a * pulse);
                    Color bc = new Color(beamCol.r, beamCol.g, beamCol.b, beamAlpha);

                    // Outer box (beam body)
                    event.renderer.box(
                            cx - half, beamMinY, cz - half,
                            cx + half, beamMaxY, cz + half,
                            bc, bc, ShapeMode.Sides, Math.min(120, fillOpacity.get() + 30)
                    );

                    // Inner core (bright)
                    Color coreCol = new Color(255, 255, 255, (int) (200 * pulse));
                    event.renderer.box(
                            cx - half * 0.3, beamMinY, cz - half * 0.3,
                            cx + half * 0.3, beamMaxY, cz + half * 0.3,
                            coreCol, coreCol, ShapeMode.Lines, 0
                    );

                    // 4 vertical corner lines (glow edges)
                    event.renderer.line(cx - half, beamMinY, cz - half, cx - half, beamMaxY, cz - half, bc);
                    event.renderer.line(cx + half, beamMinY, cz - half, cx + half, beamMaxY, cz - half, bc);
                    event.renderer.line(cx - half, beamMinY, cz + half, cx - half, beamMaxY, cz + half, bc);
                    event.renderer.line(cx + half, beamMinY, cz + half, cx + half, beamMaxY, cz + half, bc);
                }

                // 2. NỀN CHUNK (box dạng nền, không phải cột)
                int baseY = deepMinY.get();
                int topY = baseY + 3;
                event.renderer.box(
                        x, baseY, z,
                        x + 16, topY, z + 16,
                        col, col, shapeMode.get(), fillOpacity.get()
                );

                // 3. TRACER luôn theo player hiện tại
                if (tracers.get() && mc.player != null) {
                    Vec3 eye = mc.player.getEyePosition();
                    event.renderer.line(eye.x, eye.y, eye.z, x + 8, deepMaxY.get(), z + 8, susColor.get());
                }
            }
        }

        if (showDebugChunks.get()) {
            for (ChunkPos cp : debugChunks.keySet()) {
                int x = cp.x * 16, z = cp.z * 16;
                int minY = mc.level != null ? mc.level.getMinY() : -64;
                int maxY = mc.level != null ? mc.level.getMaxY() : 320;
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