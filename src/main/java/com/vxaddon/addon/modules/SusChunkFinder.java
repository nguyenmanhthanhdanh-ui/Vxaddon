package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.NametagUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.chunk.LevelChunk;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.joml.Vector3d;

public class SusChunkFinder extends Module {

    public SusChunkFinder() {
        super(VxAddon.CATEGORY, "sus-chunk-finder", "Detects suspicious blocks and chunks.");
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

    private Vec3 lastPlayerPos = null;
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
        WEEPING_VINE("Weeping Vine", Blocks.WEEPING_VINES),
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
        if (playerDebugEnabled.get()) {
            checkPlayerDebug();
        }

        // Deep scan
        if (deepScanEnabled.get() && deepScanCounter >= deepScanInterval.get()) {
            deepScanCounter = 0;
            performDeepScan();
        }

        // Prune debug chunks
        pruneDebugChunks();
    }

    // ==================== PLAYER DEBUG ====================

    private void checkPlayerDebug() {
        if (!playerDebugEnabled.get()) return;
        checkPlayerLoginLogout();
        if (trackTeleports.get()) checkPlayerTeleport();
    }

    private void checkPlayerLoginLogout() {
        if (mc.level == null) return;

        Set<UUID> present = new HashSet<>();
        Map<UUID, String> names = new HashMap<>();

        for (Player player : mc.level.players()) {
            UUID uuid = player.getUUID();
            if (uuid != null) {
                present.add(uuid);
                names.put(uuid, player.getName().getString());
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
        if (playerDebugLogs.get()) {
            info("§d[Vx SusChunkFinder §6Debug§d] §f" + msg);
        }
    }

    // ==================== CHUNK MANAGEMENT ====================

    private void removeChunksOutsideRange(ChunkPos center) {
        int maxDist = scanRadiusChunks.get() + 1;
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
        for (int dx = -scanRadiusChunks.get(); dx <= scanRadiusChunks.get(); dx++) {
            for (int dz = -scanRadiusChunks.get(); dz <= scanRadiusChunks.get(); dz++) {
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

        int tasksToRun = Math.min(scanQueue.size(), Math.max(1, maxScanTasks.get()));
        for (int i = 0; i < tasksToRun; i++) {
            ChunkPos next = scanQueue.poll();
            if (next == null) break;
            scanQueueSize--;

            LevelChunk chunk = mc.level.getChunkSource().getChunkNow(next.x, next.z);
            if (chunk == null) continue;

            ScanTask task = new ScanTask(next, chunk, this);
            if (task.anySuspicious()) {
                detections.put(next, task.detection());

                // Check cooldown before alerting
                long now = System.currentTimeMillis();
                Long lastAlert = alertTimes.get(next);
                if (lastAlert == null || now - lastAlert >= alertCooldown.get()) {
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
        int radius = deepScanRadius.get();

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
                    if (detectTrialSpawner.get() && (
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
        if (!chatFeedback.get()) return;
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
        debugChunks.entrySet().removeIf(e -> now - e.getValue() > debugChunkTimeout.get());
    }

    // ==================== RENDER ====================

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (!renderChunks.get() && !renderTracers.get() && !renderDebugChunks.get()) return;
        if (mc.player == null) return;

        for (Map.Entry<ChunkPos, Detection> entry : detections.entrySet()) {
            ChunkPos chunkPos = entry.getKey();
            Detection detection = entry.getValue();
            if (detection.isEmpty()) continue;

            if (renderChunks.get()) {
                renderChunkBox(event, chunkPos, detection);
            }
            if (renderTracers.get()) {
                renderTracers(event, detection);
            }
        }

        if (renderDebugChunks.get()) {
            for (Map.Entry<ChunkPos, Long> entry : debugChunks.entrySet()) {
                renderDebugChunkBox(event, entry.getKey());
            }
        }
    }

    private void renderChunkBox(Render3DEvent event, ChunkPos chunkPos, Detection detection) {
        int color = getDetectionColor(detection);
        int alpha = (int) (255 * renderOpacity.get() * 0.01f);

        int minX = chunkPos.getMinBlockX();
        int minZ = chunkPos.getMinBlockZ();
        int maxX = minX + 16;
        int maxZ = minZ + 16;
        double y = mc.player.getY() - 0.5;

        SettingColor boxColor = new SettingColor((color >> 16) & 255, (color >> 8) & 255, color & 255, alpha);
        SettingColor fillColor = new SettingColor((color >> 16) & 255, (color >> 8) & 255, color & 255, (int) (alpha * 0.3f));

        event.renderer.box(minX, y, minZ, maxX, y + 0.01, maxZ,
            renderChunkFill.get() ? fillColor : new SettingColor(0, 0, 0, 0),
            boxColor, renderChunkFill.get() ? ShapeMode.Both : ShapeMode.Lines, 0);

    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!renderText.get() || mc.player == null || detections.isEmpty()) return;

        TextRenderer text = TextRenderer.get();
        Vector3d pos = new Vector3d();

        for (Map.Entry<ChunkPos, Detection> entry : detections.entrySet()) {
            ChunkPos chunkPos = entry.getKey();
            Detection detection = entry.getValue();
            if (detection.isEmpty()) continue;

            String label = buildSummary(detection);
            if (label.isEmpty()) continue;

            int color = getDetectionColor(detection);
            SettingColor textColor = new SettingColor(
                (color >> 16) & 255,
                (color >> 8) & 255,
                color & 255,
                255
            );

            pos.set(
                chunkPos.getMinBlockX() + 8.0,
                mc.player.getY() + 0.5,
                chunkPos.getMinBlockZ() + 8.0
            );

            if (!NametagUtils.to2D(pos, 1.0)) continue;

            NametagUtils.begin(pos, event.drawContext);
            text.beginBig();
            text.render(label, -text.getWidth(label, true) / 2.0, 0, textColor, true);
            text.end();
            NametagUtils.end(event.drawContext);
        }
    }

    private void renderTracers(Render3DEvent event, Detection detection) {
        Vec3 from = mc.player.getEyePosition();
        for (Found found : detection.foundList()) {
            Vec3 to = new Vec3(found.pos.getX() + 0.5, found.pos.getY() + 0.5, found.pos.getZ() + 0.5);
            double dist = from.distanceTo(to);
            if (dist > tracerMaxDistance.get()) continue;

            float alpha = 1f - (float) (dist / tracerMaxDistance.get());
            SettingColor lineColor = new SettingColor(255, 0, 255, (int) (255 * alpha));
            event.renderer.line(from.x, from.y, from.z, to.x, to.y, to.z, lineColor);
        }
    }

    private void renderDebugChunkBox(Render3DEvent event, ChunkPos chunkPos) {
        int color = 0xFFAA00;
        int alpha = (int) (255 * renderOpacity.get() * 0.01f);

        int minX = chunkPos.getMinBlockX();
        int minZ = chunkPos.getMinBlockZ();
        int maxX = minX + 16;
        int maxZ = minZ + 16;
        double y = mc.player.getY() - 0.5;

        SettingColor boxColor = new SettingColor((color >> 16) & 255, (color >> 8) & 255, color & 255, alpha);
        event.renderer.box(minX, y, minZ, maxX, y + 0.01, maxZ,
            new SettingColor(0, 0, 0, 0), boxColor, ShapeMode.Lines, 0);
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
        private final LevelChunk chunk;
        private final Detection detection = new Detection();
        private final SusChunkFinder module;

        public ScanTask(ChunkPos chunkPos, LevelChunk chunk, SusChunkFinder module) {
            this.chunkPos = chunkPos;
            this.chunk = chunk;
            this.module = module;
            scan();
        }

        private void scan() {
            if (chunk == null || module.mc.level == null) return;

            int minX = chunkPos.getMinBlockX();
            int minZ = chunkPos.getMinBlockZ();
            int minY = module.mc.level.getMinY();
            int maxY = module.mc.level.getMaxY();

            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = 0; x < 16; x++) {
                for (int y = minY; y < maxY; y++) {
                    for (int z = 0; z < 16; z++) {
                        pos.set(minX + x, y, minZ + z);
                        BlockState state = chunk.getBlockState(pos);
                        Block block = state.getBlock();

                        for (SusBlock sus : SusBlock.values()) {
                            if (sus.block == block) {
                                detection.add(new Found(sus.name, pos.immutable()));
                                break;
                            }
                        }

                        if (module.scanBlockEntities.get()) {
                            try {
                                BlockEntity be = chunk.getBlockEntity(pos);
                                if (be != null) {
                                    if (module.detectChest.get() && be instanceof ChestBlockEntity) {
                                        detection.add(new Found("Chest", pos.immutable()));
                                    }
                                    if (module.detectShulker.get() && be instanceof ShulkerBoxBlockEntity) {
                                        detection.add(new Found("Shulker", pos.immutable()));
                                    }
                                    if (module.detectTrialSpawner.get() && be instanceof TrialSpawnerBlockEntity) {
                                        detection.add(new Found("Trial Spawner", pos.immutable()));
                                    }
                                    if (module.detectBeeNest.get() && be instanceof BeehiveBlockEntity) {
                                        detection.add(new Found("Bee Nest", pos.immutable()));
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
