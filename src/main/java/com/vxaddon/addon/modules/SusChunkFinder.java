package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.Chunk;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

public class SusChunkFinder extends Module {

    public SusChunkFinder() {
        super(VxAddon.ADDON, Category.EXPLORE, "SusChunkFinder");
    }

    // ==================== SETTINGS ====================

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    // --- General ---
    private final Setting<Integer> sensitivity = sgGeneral.add(new IntSetting.Builder()
            .name("sensitivity")
            .description("Detection sensitivity (higher = more chunks detected)")
            .defaultValue(10)
            .range(1, 100)
            .sliderRange(1, 50)
            .build());

    private final Setting<Integer> minChest = sgGeneral.add(new IntSetting.Builder()
            .name("min-chest")
            .description("Minimum chests to consider suspicious")
            .defaultValue(3)
            .range(1, 20)
            .build());

    private final Setting<Integer> scanRadiusChunks = sgGeneral.add(new IntSetting.Builder()
            .name("scan-radius-chunks")
            .description("Scan radius in chunks")
            .defaultValue(3)
            .range(1, 10)
            .build());

    private final Setting<Boolean> chatFeedback = sgGeneral.add(new BoolSetting.Builder()
            .name("chat-feedback")
            .description("Send chat message when suspicious chunk detected")
            .defaultValue(true)
            .build());

    private final Setting<Integer> alertCooldown = sgGeneral.add(new IntSetting.Builder()
            .name("alert-cooldown")
            .description("Minimum ms between alerts for same chunk")
            .defaultValue(30000)
            .range(0, 120000)
            .build());

    private final Setting<Integer> maxScanTasks = sgGeneral.add(new IntSetting.Builder()
            .name("max-scan-tasks")
            .description("Max scan tasks per tick")
            .defaultValue(2)
            .range(1, 10)
            .build());

    // --- Render ---
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<Boolean> renderChunks = sgRender.add(new BoolSetting.Builder()
            .name("render-chunks")
            .description("Render suspicious chunks")
            .defaultValue(true)
            .build());

    private final Setting<Integer> renderOpacity = sgRender.add(new IntSetting.Builder()
            .name("render-opacity")
            .description("Chunk box opacity (0-100)")
            .defaultValue(50)
            .range(0, 100)
            .build());

    private final Setting<Boolean> renderChunkFill = sgRender.add(new BoolSetting.Builder()
            .name("render-chunk-fill")
            .description("Fill chunk boxes with color")
            .defaultValue(false)
            .build());

    private final Setting<Double> renderLineWidth = sgRender.add(new DoubleSetting.Builder()
            .name("render-line-width")
            .description("Line width for chunk boxes")
            .defaultValue(2.0)
            .range(0.5, 5.0)
            .build());

    private final Setting<Boolean> renderText = sgRender.add(new BoolSetting.Builder()
            .name("render-text")
            .description("Render detection summary above chunk")
            .defaultValue(true)
            .build());

    private final Setting<Boolean> renderTracers = sgRender.add(new BoolSetting.Builder()
            .name("render-tracers")
            .description("Render tracers to detected blocks")
            .defaultValue(false)
            .build());

    private final Setting<Double> tracerMaxDistance = sgRender.add(new DoubleSetting.Builder()
            .name("tracer-max-distance")
            .description("Maximum distance for tracer lines")
            .defaultValue(64.0)
            .range(8.0, 256.0)
            .build());

    private final Setting<Double> tracerLineWidth = sgRender.add(new DoubleSetting.Builder()
            .name("tracer-line-width")
            .description("Line width for tracers")
            .defaultValue(1.5)
            .range(0.5, 5.0)
            .build());

    private final Setting<Boolean> renderDebugChunks = sgRender.add(new BoolSetting.Builder()
            .name("render-debug-chunks")
            .description("Render chunks with debug hits")
            .defaultValue(false)
            .build());

    private final Setting<Integer> debugChunkTimeout = sgRender.add(new IntSetting.Builder()
            .name("debug-chunk-timeout")
            .description("Duration (ms) to keep debug chunks rendered")
            .defaultValue(10000)
            .range(1000, 60000)
            .build());

    // --- Deep Scan ---
    private final SettingGroup sgDeepScan = settings.createGroup("Deep Scan");

    private final Setting<Boolean> deepScanEnabled = sgDeepScan.add(new BoolSetting.Builder()
            .name("deep-scan-enabled")
            .description("Enable deep scan around player")
            .defaultValue(true)
            .build());

    private final Setting<Integer> deepScanRadius = sgDeepScan.add(new IntSetting.Builder()
            .name("deep-scan-radius")
            .description("Deep scan radius in blocks")
            .defaultValue(16)
            .range(4, 64)
            .build());

    private final Setting<Integer> deepScanInterval = sgDeepScan.add(new IntSetting.Builder()
            .name("deep-scan-interval")
            .description("Deep scan interval in ticks")
            .defaultValue(100)
            .range(10, 600)
            .build());

    // --- Player Debug ---
    private final SettingGroup sgPlayerDebug = settings.createGroup("Player Debug");

    private final Setting<Boolean> playerDebugEnabled = sgPlayerDebug.add(new BoolSetting.Builder()
            .name("player-debug-enabled")
            .description("Track player login/logout/teleport")
            .defaultValue(false)
            .build());

    private final Setting<Boolean> playerDebugLogs = sgPlayerDebug.add(new BoolSetting.Builder()
            .name("player-debug-logs")
            .description("Log player events to chat")
            .defaultValue(true)
            .build());

    private final Setting<Boolean> trackTeleports = sgPlayerDebug.add(new BoolSetting.Builder()
            .name("track-teleports")
            .description("Detect player teleports")
            .defaultValue(true)
            .build());

    // --- Block Entity ---
    private final SettingGroup sgBlockEntity = settings.createGroup("Block Entity");

    private final Setting<Boolean> scanBlockEntities = sgBlockEntity.add(new BoolSetting.Builder()
            .name("scan-block-entities")
            .description("Scan block entities for detection")
            .defaultValue(true)
            .build());

    private final Setting<Boolean> detectTrialSpawner = sgBlockEntity.add(new BoolSetting.Builder()
            .name("detect-trial-spawner")
            .description("Detect trial spawners")
            .defaultValue(true)
            .build());

    private final Setting<Boolean> detectChest = sgBlockEntity.add(new BoolSetting.Builder()
            .name("detect-chest")
            .description("Detect chests")
            .defaultValue(true)
            .build());

    private final Setting<Boolean> detectShulker = sgBlockEntity.add(new BoolSetting.Builder()
            .name("detect-shulker")
            .description("Detect shulker boxes")
            .defaultValue(true)
            .build());

    private final Setting<Boolean> detectBeeNest = sgBlockEntity.add(new BoolSetting.Builder()
            .name("detect-bee-nest")
            .description("Detect bee nests")
            .defaultValue(true)
            .build());

    // ==================== INTERNAL STATE ====================

    private final Map<ChunkPos, Detection> detections = new HashMap<>();
    private final Map<ChunkPos, Long> alertTimes = new HashMap<>();
    private final Set<ChunkPos> alertedChunks = new HashSet<>();
    private final Set<ChunkPos> loadedChunks = new HashSet<>();
    private final Queue<ChunkPos> scanQueue = new ConcurrentLinkedQueue<>();
    private final Map<ChunkPos, Long> debugChunks = new HashMap<>();
    private final Set<UUID> debugSeen = new HashSet<>();
    private final Map<UUID, String> debugNames = new HashMap<>();

    private Vec3d lastPlayerPos = null;
    private int scanQueueSize = 0;
    private int tickCounter = 0;
    private int deepScanCounter = 0;

    // ==================== ENUM ====================

    public enum SusBlock {
        AMETHYST("Amethyst", Blocks.AMETHYST_BLOCK),
        BUDDING_AMETHYST("Budding Amethyst", Blocks.BUDDING_AMETHYST),
        CHEST("Chest", Blocks.CHEST),
        BARREL("Barrel", Blocks.BARREL),
        SHULKER("Shulker Box", Blocks.SHULKER_BOX),
        ENDER_CHEST("Ender Chest", Blocks.ENDER_CHEST),
        HOPPER("Hopper", Blocks.HOPPER),
        DROPPER("Dropper", Blocks.DROPPER),
        DISPENSER("Dispenser", Blocks.DISPENSER),
        SMOKER("Smoker", Blocks.SMOKER),
        FURNACE("Furnace", Blocks.FURNACE),
        BREWING_STAND("Brewing Stand", Blocks.BREWING_STAND),
        SPAWNER("Spawner", Blocks.SPAWNER),
        VINE("Vine", Blocks.VINE),
        WEEPING_VINE("Weeping Vine", Blocks.WEEPING_VINE),
        BEE_NEST("Bee Nest", Blocks.BEE_NEST),
        BEEHIVE("Beehive", Blocks.BEEHIVE),
        BAMBOO("Bamboo", Blocks.BAMBOO),
        TRIAL_SPAWNER("Trial Spawner", Blocks.TRIAL_SPAWNER),
        TUFF_BRICKS("Tuff Bricks", Blocks.TUFF_BRICKS),
        POLISHED_TUFF("Polished Tuff", Blocks.POLISHED_TUFF);

        public final String name;
        public final Block block;

        SusBlock(String name, Block block) {
            this.name = name;
            this.block = block;
        }
    }

    // ==================== LIFECYCLE ====================

    @Override
    public void onActivate() {
        detections.clear();
        alertTimes.clear();
        alertedChunks.clear();
        loadedChunks.clear();
        scanQueue.clear();
        debugChunks.clear();
        debugSeen.clear();
        debugNames.clear();
        lastPlayerPos = null;
        scanQueueSize = 0;
        tickCounter = 0;
        deepScanCounter = 0;
    }

    @Override
    public void onDeactivate() {
        detections.clear();
        scanQueue.clear();
        debugChunks.clear();
    }

    // ==================== TICK ====================

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null) return;

        tickCounter++;
        deepScanCounter++;

        ChunkPos playerChunk = new ChunkPos(mc.player.blockPosition());

        // Remove chunks outside range
        removeChunksOutsideRange(playerChunk);

        // Remove unloaded chunks
        removeUnloadedChunks();

        // Queue nearby chunks for scanning
        queueNearbyChunks(playerChunk);

        // Process scan queue
        scanLoadedChunks(playerChunk);

        // Player debug
        if (playerDebugEnabled) {
            checkPlayerDebug();
        }

        // Deep scan
        if (deepScanEnabled && deepScanCounter >= deepScanInterval) {
            deepScanCounter = 0;
            performDeepScan();
        }

        // Prune debug chunks
        pruneDebugChunks();
    }

    // ==================== PLAYER DEBUG ====================

    private void checkPlayerDebug() {
        if (!playerDebugEnabled) return;
        checkPlayerLoginLogout();
        if (trackTeleports) checkPlayerTeleport();
    }

    private void checkPlayerLoginLogout() {
        if (mc.level == null) return;

        Set<UUID> present = new HashSet<>();
        Map<UUID, String> names = new HashMap<>();

        for (PlayerInfo info : mc.level.getPlayers().values()) {
            if (info.getGameProfile() != null) {
                UUID uuid = info.getGameProfile().getId();
                if (uuid != null) {
                    present.add(uuid);
                    names.put(uuid, info.getGameProfile().getName());
                }
            }
        }

        // New players
        for (UUID uuid : present) {
            if (!debugSeen.contains(uuid)) {
                debugSeen.add(uuid);
                String name = names.getOrDefault(uuid, "?");
                debugLog("§a+ §fPlayer join: §e" + name);
            }
        }

        // Left players
        Iterator<UUID> it = debugSeen.iterator();
        while (it.hasNext()) {
            UUID uuid = it.next();
            if (!present.contains(uuid)) {
                it.remove();
                debugLog("§c- §fPlayer left: §e" + uuid);
            }
        }
    }

    private void checkPlayerTeleport() {
        if (mc.player == null) return;
        if (lastPlayerPos != null) {
            double dist = mc.player.position().distanceTo(lastPlayerPos);
            if (dist > 50) {
                debugLog("§eT §fTeleport detected (Δ" + (int) dist + " blocks)");
            }
        }
        lastPlayerPos = mc.player.position();
    }

    private void debugLog(String msg) {
        if (playerDebugLogs) {
            info("§d[Vx SusChunkFinder §6Debug§d] §f" + msg);
        }
    }

    // ==================== CHUNK MANAGEMENT ====================

    private void removeChunksOutsideRange(ChunkPos center) {
        int maxDist = scanRadiusChunks + 1;
        loadedChunks.removeIf(c -> {
            int dx = Math.abs(c.x - center.x);
            int dz = Math.abs(c.z - center.z);
            return Math.max(dx, dz) > maxDist;
        });
        alertedChunks.retainAll(loadedChunks);
        detections.keySet().retainAll(loadedChunks);
    }

    private void removeUnloadedChunks() {
        if (mc.level == null) return;
        loadedChunks.removeIf(c -> !mc.level.getChunkSource().hasChunk(c.x, c.z));
        alertedChunks.retainAll(loadedChunks);
        detections.keySet().retainAll(loadedChunks);
    }

    private void queueNearbyChunks(ChunkPos center) {
        if (mc.level == null) return;
        for (int dx = -scanRadiusChunks; dx <= scanRadiusChunks; dx++) {
            for (int dz = -scanRadiusChunks; dz <= scanRadiusChunks; dz++) {
                ChunkPos pos = new ChunkPos(center.x + dx, center.z + dz);
                if (mc.level.getChunkSource().hasChunk(pos.x, pos.z)) {
                    if (loadedChunks.add(pos)) {
                        scanQueue.add(pos);
                        scanQueueSize++;
                    }
                }
            }
        }
    }

    private void scanLoadedChunks(ChunkPos center) {
        if (mc.level == null) return;

        int tasksToRun = Math.min(scanQueue.size(), Math.max(1, maxScanTasks));
        for (int i = 0; i < tasksToRun; i++) {
            ChunkPos next = scanQueue.poll();
            if (next == null) break;
            scanQueueSize--;

            Chunk chunk = mc.level.getChunkSource().getChunkNow(next.x, next.z);
            if (chunk == null) continue;

            ScanTask task = new ScanTask(next, chunk, this);
            if (task.anySuspicious()) {
                detections.put(next, task.detection());

                // Check cooldown before alerting
                long now = System.currentTimeMillis();
                Long lastAlert = alertTimes.get(next);
                if (lastAlert == null || now - lastAlert >= alertCooldown) {
                    alertTimes.put(next, now);
                    sendFeedback(next, task.detection());
                }
            }
        }
    }

    // ==================== DEEP SCAN ====================

    private void performDeepScan() {
        if (mc.player == null || mc.level == null) return;

        ChunkPos playerChunk = new ChunkPos(mc.player.blockPosition());
        BlockPos center = mc.player.blockPosition();
        int radius = deepScanRadius;

        Detection deepDetection = new Detection();

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = -16; y <= 16; y++) {
                    BlockPos pos = center.offset(x, y, z);
                    BlockState state = mc.level.getBlockState(pos);
                    Block block = state.getBlock();

                    String blockName = null;
                    for (SusBlock sus : SusBlock.values()) {
                        if (sus.block == block) {
                            blockName = sus.name;
                            break;
                        }
                    }

                    if (blockName != null) {
                        deepDetection.add(new Found(blockName, pos));
                    }

                    // Trial Chamber detection
                    if (detectTrialSpawner && (
                            block == Blocks.TUFF_BRICKS
                            || block == Blocks.POLISHED_TUFF
                            || block == Blocks.TUFF_BRICK_STAIRS
                            || block == Blocks.TUFF_BRICK_SLAB
                            || block == Blocks.TUFF_BRICK_WALL)) {
                        deepDetection.add(new Found("Trial Chamber", pos));
                    }
                }
            }
        }

        if (!deepDetection.isEmpty()) {
            detections.put(playerChunk, deepDetection);
            sendFeedback(playerChunk, deepDetection);
        }
    }

    // ==================== FEEDBACK ====================

    private void sendFeedback(ChunkPos chunkPos, Detection detection) {
        if (!chatFeedback) return;
        if (!alertedChunks.add(chunkPos)) return; // Already alerted this chunk

        String summary = buildSummary(detection);
        if (summary.isEmpty()) return;

        BlockPos firstPos = detection.firstPosition();

        String msg = "§d[Vx SusChunkFinder] §fSusChunkFinder @ Chunk ["
                + chunkPos.x + ", " + chunkPos.z + "] §7- §f" + summary;

        if (firstPos != null) {
            msg += "\n§8└ §7X: " + firstPos.getX() + ", Y: " + firstPos.getY() + ", Z: " + firstPos.getZ();
        }

        info(msg);
    }

    private String buildSummary(Detection detection) {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for (Found f : detection.foundList()) {
            names.add(f.name);
        }
        return String.join(", ", names);
    }

    // ==================== DEBUG HITS ====================

    private void handleDebugHit(BlockPos pos) {
        ChunkPos chunkPos = new ChunkPos(pos);
        debugChunks.put(chunkPos, System.currentTimeMillis());

        BlockState state = mc.level.getBlockState(pos);
        String blockName = state.getBlock().getName().getString();

        debugLog("§6Hit §f" + blockName + " §7at §8"
                + pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
    }

    private void pruneDebugChunks() {
        long now = System.currentTimeMillis();
        debugChunks.entrySet().removeIf(e -> now - e.getValue() > debugChunkTimeout);
    }

    // ==================== RENDER ====================

    @Override
    public void onRender3D(Render3DEvent event) {
        if (!renderChunks && !renderTracers && !renderDebugChunks) return;
        if (mc.player == null) return;

        for (Map.Entry<ChunkPos, Detection> entry : detections.entrySet()) {
            ChunkPos chunkPos = entry.getKey();
            Detection detection = entry.getValue();
            if (detection.isEmpty()) continue;

            if (renderChunks) {
                renderChunkBox(event, chunkPos, detection);
            }
            if (renderTracers) {
                renderTracers(event, detection);
            }
        }

        if (renderDebugChunks) {
            for (Map.Entry<ChunkPos, Long> entry : debugChunks.entrySet()) {
                renderDebugChunkBox(event, entry.getKey());
            }
        }
    }

    private void renderChunkBox(Render3DEvent event, ChunkPos chunkPos, Detection detection) {
        int color = getDetectionColor(detection);
        float alpha = renderOpacity * 0.01f;

        int minX = chunkPos.getMinBlockX();
        int minZ = chunkPos.getMinBlockZ();
        int maxX = minX + 15;
        int maxZ = minZ + 15;
        double y = mc.player.getY() - 0.5;

        Vec3d v1 = new Vec3d(minX, y, minZ);
        Vec3d v2 = new Vec3d(maxX, y, minZ);
        Vec3d v3 = new Vec3d(maxX, y, maxZ);
        Vec3d v4 = new Vec3d(minX, y, maxZ);

        SettingColor boxColor = new SettingColor(color, (int) (255 * alpha));

        event.line(v1, v2, boxColor, renderLineWidth);
        event.line(v2, v3, boxColor, renderLineWidth);
        event.line(v3, v4, boxColor, renderLineWidth);
        event.line(v4, v1, boxColor, renderLineWidth);

        if (renderChunkFill) {
            event.box(new Vec3d(minX, y, minZ), new Vec3d(maxX, y + 0.01, maxZ),
                    new SettingColor(color, (int) (255 * alpha * 0.3f)), false, ShapeMode.Filled);
        }

        if (renderText) {
            String label = buildSummary(detection);
            if (!label.isEmpty()) {
                event.text(new Vec3d((minX + maxX) / 2.0, y + 1.0, (minZ + maxZ) / 2.0),
                        new SettingColor(color, 255), label);
            }
        }
    }

    private void renderTracers(Render3DEvent event, Detection detection) {
        Vec3d from = mc.player.getEyePosition();
        for (Found found : detection.foundList()) {
            Vec3d to = new Vec3d(found.pos.getX() + 0.5, found.pos.getY() + 0.5, found.pos.getZ() + 0.5);
            double dist = from.distanceTo(to);
            if (dist > tracerMaxDistance) continue;

            float alpha = 1f - (float) (dist / tracerMaxDistance);
            SettingColor lineColor = new SettingColor(0xFF, 0x00, 0xFF, (int) (255 * alpha));
            event.line(from, to, lineColor, tracerLineWidth);
        }
    }

    private void renderDebugChunkBox(Render3DEvent event, ChunkPos chunkPos) {
        int color = 0xFFAA00;
        float alpha = renderOpacity * 0.01f;

        int minX = chunkPos.getMinBlockX();
        int minZ = chunkPos.getMinBlockZ();
        int maxX = minX + 15;
        int maxZ = minZ + 15;
        double y = mc.player.getY() - 0.5;

        SettingColor boxColor = new SettingColor(color, (int) (255 * alpha));

        Vec3d v1 = new Vec3d(minX, y, minZ);
        Vec3d v2 = new Vec3d(maxX, y, minZ);
        Vec3d v3 = new Vec3d(maxX, y, maxZ);
        Vec3d v4 = new Vec3d(minX, y, maxZ);

        event.line(v1, v2, boxColor, renderLineWidth);
        event.line(v2, v3, boxColor, renderLineWidth);
        event.line(v3, v4, boxColor, renderLineWidth);
        event.line(v4, v1, boxColor, renderLineWidth);
    }

    private int getDetectionColor(Detection detection) {
        for (Found f : detection.foundList()) {
            if (f.name.contains("Spawner")) return 0xFF4444;
            if (f.name.contains("Amethyst") || f.name.contains("Budding")) return 0xAA44FF;
            if (f.name.contains("Chest")) return 0xFFAA00;
            if (f.name.contains("Shulker")) return 0xFF8800;
            if (f.name.contains("Vine")) return 0x44FF44;
            if (f.name.contains("Trial")) return 0x44AAFF;
            if (f.name.contains("Bee")) return 0xFFDD00;
        }
        return 0xFF00FF;
    }

    // ==================== INNER CLASSES ====================

    public static class Found {
        public final String name;
        public final BlockPos pos;

        public Found(String name, BlockPos pos) {
            this.name = name;
            this.pos = pos;
        }
    }

    public static class Detection {
        private final List<Found> foundList = new ArrayList<>();
        private final Map<String, BlockPos> positions = new HashMap<>();
        private final Map<String, Integer> counts = new HashMap<>();

        public void add(Found found) {
            foundList.add(found);
            counts.put(found.name, 1);
            positions.putIfAbsent(found.name, found.pos);
        }

        public List<Found> foundList() {
            return Collections.unmodifiableList(foundList);
        }

        public boolean isEmpty() {
            return foundList.isEmpty();
        }

        public BlockPos firstPosition() {
            for (Found f : foundList) {
                return f.pos;
            }
            return null;
        }

        public Map<String, Integer> counts() {
            return Collections.unmodifiableMap(counts);
        }

        public Map<String, BlockPos> positions() {
            return Collections.unmodifiableMap(positions);
        }

        public String summary() {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                if (!sb.isEmpty()) sb.append(", ");
                sb.append(entry.getKey());
            }
            return sb.toString();
        }
    }

    public static class ScanTask {
        private final ChunkPos chunkPos;
        private final Chunk chunk;
        private final Detection detection = new Detection();
        private final SusChunkFinder module;

        public ScanTask(ChunkPos chunkPos, Chunk chunk, SusChunkFinder module) {
            this.chunkPos = chunkPos;
            this.chunk = chunk;
            this.module = module;
            scan();
        }

        private void scan() {
            if (chunk == null || mc.level == null) return;

            int minX = chunkPos.getMinBlockX();
            int minZ = chunkPos.getMinBlockZ();
            int minY = mc.level.getMinBuildHeight();
            int maxY = mc.level.getMaxBuildHeight();

            for (int x = 0; x < 16; x++) {
                for (int y = minY; y < maxY; y++) {
                    for (int z = 0; z < 16; z++) {
                        int sectionY = y - minY;
                        if (sectionY < 0 || sectionY >= 16 * 16) continue;

                        BlockPos pos = new BlockPos(minX + x, y, minZ + z);
                        BlockState state = chunk.getBlockState(x, sectionY, z);
                        Block block = state.getBlock();

                        // Block check
                        for (SusBlock sus : SusBlock.values()) {
                            if (sus.block == block) {
                                detection.add(new Found(sus.name, pos));
                                break;
                            }
                        }

                        // BlockEntity check
                        if (module.scanBlockEntities) {
                            try {
                                BlockEntity be = chunk.getBlockEntity(x, sectionY, z);
                                if (be != null) {
                                    if (module.detectChest && be instanceof ChestBlockEntity) {
                                        detection.add(new Found("Chest", pos));
                                    }
                                    if (module.detectShulker && be instanceof ShulkerBoxBlockEntity) {
                                        detection.add(new Found("Shulker", pos));
                                    }
                                    if (module.detectTrialSpawner && be instanceof TrialSpawner) {
                                        detection.add(new Found("Trial Spawner", pos));
                                    }
                                    if (module.detectBeeNest && be instanceof BeehiveBlockEntity) {
                                        detection.add(new Found("Bee Nest", pos));
                                    }
                                }
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }
            }
        }

        public Detection detection() {
            return detection;
        }

        public boolean anySuspicious() {
            return !detection.isEmpty();
        }
    }
}
