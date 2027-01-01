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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

public class SusChunkFinder extends Module {

    public SusChunkFinder() {
        super(VxAddon.CATEGORY, "sus-chunk-finder", "Detects suspicious blocks and chunks.");
    }

    // ==================== SETTINGS ====================

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> sensitivity = sgGeneral.add(new IntSetting.Builder()
            .name("sensitivity").defaultValue(10).range(1, 100).sliderRange(1, 50).build());

    private final Setting<Integer> minChest = sgGeneral.add(new IntSetting.Builder()
            .name("min-chest").defaultValue(3).range(1, 20).build());

    private final Setting<Integer> scanRadiusChunks = sgGeneral.add(new IntSetting.Builder()
            .name("scan-radius-chunks").defaultValue(3).range(1, 10).build());

    private final Setting<Boolean> chatFeedback = sgGeneral.add(new BoolSetting.Builder()
            .name("chat-feedback").defaultValue(true).build());

    private final Setting<Integer> alertCooldown = sgGeneral.add(new IntSetting.Builder()
            .name("alert-cooldown").defaultValue(30000).range(0, 120000).build());

    private final Setting<Integer> maxScanTasks = sgGeneral.add(new IntSetting.Builder()
            .name("max-scan-tasks").defaultValue(2).range(1, 10).build());

    // Ngưỡng phát hiện
    private final Setting<Integer> kelpMinAge = sgGeneral.add(new IntSetting.Builder()
            .name("kelp-min-age").description("Min kelp age (0-25) to count as grown")
            .defaultValue(25).range(0, 25).build());

    private final Setting<Integer> minAmethystCluster = sgGeneral.add(new IntSetting.Builder()
            .name("min-amethyst-cluster").description("Min amethyst cluster blocks in a chunk")
            .defaultValue(1).range(1, 20).build());

    private final Setting<Integer> minVineColumn = sgGeneral.add(new IntSetting.Builder()
            .name("min-vine-column").description("Min vertical vine chain length")
            .defaultValue(8).range(1, 32).build());

    private final Setting<Integer> minCaveVineColumn = sgGeneral.add(new IntSetting.Builder()
            .name("min-cave-vine-column").description("Min vertical cave vine chain length")
            .defaultValue(6).range(1, 32).build());

    // --- Render ---
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<Boolean> renderChunks = sgRender.add(new BoolSetting.Builder()
            .name("render-chunks").defaultValue(true).build());

    private final Setting<Integer> renderOpacity = sgRender.add(new IntSetting.Builder()
            .name("render-opacity").defaultValue(50).range(0, 100).build());

    // >>> MỚI: cân bằng Y show chunk — thanh chỉnh độ cao cố định cho mọi khung chunk
    private final Setting<Integer> chunkBoxHeight = sgRender.add(new IntSetting.Builder()
            .name("chunk-box-height")
            .description("Fixed render height (Y) for every chunk box — keeps all chunks same height")
            .defaultValue(8).range(1, 64).sliderRange(1, 32).build());

    // >>> MỚI: ShapeMode (mặc định Both)
    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
            .name("shape-mode")
            .description("How chunk boxes are rendered")
            .defaultValue(ShapeMode.Both).build());

    private final Setting<Boolean> renderText = sgRender.add(new BoolSetting.Builder()
            .name("render-text").defaultValue(true).build());

    private final Setting<Boolean> renderTracers = sgRender.add(new BoolSetting.Builder()
            .name("render-tracers").defaultValue(false).build());

    private final Setting<Double> tracerMaxDistance = sgRender.add(new DoubleSetting.Builder()
            .name("tracer-max-distance").defaultValue(64.0).range(8.0, 256.0).build());

    private final Setting<Boolean> renderDebugChunks = sgRender.add(new BoolSetting.Builder()
            .name("render-debug-chunks").defaultValue(false).build());

    private final Setting<Integer> debugChunkTimeout = sgRender.add(new IntSetting.Builder()
            .name("debug-chunk-timeout").defaultValue(10000).range(1000, 60000).build());

    // --- Deep Scan ---
    private final SettingGroup sgDeepScan = settings.createGroup("Deep Scan");

    private final Setting<Boolean> deepScanEnabled = sgDeepScan.add(new BoolSetting.Builder()
            .name("deep-scan-enabled").defaultValue(true).build());

    private final Setting<Integer> deepScanRadius = sgDeepScan.add(new IntSetting.Builder()
            .name("deep-scan-radius").defaultValue(16).range(4, 64).build());

    private final Setting<Integer> deepScanInterval = sgDeepScan.add(new IntSetting.Builder()
            .name("deep-scan-interval").defaultValue(100).range(10, 600).build());

    // --- Player Debug ---
    private final SettingGroup sgPlayerDebug = settings.createGroup("Player Debug");

    private final Setting<Boolean> playerDebugEnabled = sgPlayerDebug.add(new BoolSetting.Builder()
            .name("player-debug-enabled").defaultValue(false).build());

    private final Setting<Boolean> playerDebugLogs = sgPlayerDebug.add(new BoolSetting.Builder()
            .name("player-debug-logs").defaultValue(true).build());

    private final Setting<Boolean> trackTeleports = sgPlayerDebug.add(new BoolSetting.Builder()
            .name("track-teleports").defaultValue(true).build());

    // --- Block Entity ---
    private final SettingGroup sgBlockEntity = settings.createGroup("Block Entity");

    private final Setting<Boolean> scanBlockEntities = sgBlockEntity.add(new BoolSetting.Builder()
            .name("scan-block-entities").defaultValue(true).build());

    // >>> MỚI: mặc định tắt trial spawner / trial chamber
    private final Setting<Boolean> detectTrialSpawner = sgBlockEntity.add(new BoolSetting.Builder()
            .name("detect-trial-spawner")
            .description("Detect trial spawners / trial chamber (off by default)")
            .defaultValue(false).build());

    private final Setting<Boolean> detectChest = sgBlockEntity.add(new BoolSetting.Builder()
            .name("detect-chest").defaultValue(true).build());

    private final Setting<Boolean> detectShulker = sgBlockEntity.add(new BoolSetting.Builder()
            .name("detect-shulker").defaultValue(true).build());

    private final Setting<Boolean> detectBeeNest = sgBlockEntity.add(new BoolSetting.Builder()
            .name("detect-bee-nest").defaultValue(true).build());

    // ==================== INTERNAL STATE ====================

    private final Map<ChunkPos, Detection> detections = new HashMap<>();
    private final Map<ChunkPos, Long> alertTimes = new HashMap<>();
    private final Set<ChunkPos> alertedChunks = new HashSet<>();
    private final Set<ChunkPos> loadedChunks = new HashSet<>();
    private final Queue<ChunkPos> scanQueue = new ConcurrentLinkedQueue<>();
    private final Map<ChunkPos, Long> debugChunks = new HashMap<>();
    private final Set<UUID> debugSeen = new HashSet<>();

    private Vec3 lastPlayerPos = null;
    private int scanQueueSize = 0;
    private int tickCounter = 0;
    private int deepScanCounter = 0;

    // ==================== ENUM ====================

    public enum SusBlock {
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
        BAMBOO("Bamboo", Blocks.BAMBOO),
        BEACON("Beacon", Blocks.BEACON),
        CONDUIT("Conduit", Blocks.CONDUIT),
        ENCHANTING_TABLE("Enchanting Table", Blocks.ENCHANTING_TABLE),
        JUKEBOX("Jukebox", Blocks.JUKEBOX),
        NOTE_BLOCK("Note Block", Blocks.NOTE_BLOCK),
        OBSERVER("Observer", Blocks.OBSERVER),
        REDSTONE_LAMP("Redstone Lamp", Blocks.REDSTONE_LAMP),
        DAYLIGHT_DETECTOR("Daylight Detector", Blocks.DAYLIGHT_DETECTOR),
        TARGET("Target", Blocks.TARGET),
        TNT("TNT", Blocks.TNT),
        RESPAWN_ANCHOR("Respawn Anchor", Blocks.RESPAWN_ANCHOR),
        LODESTONE("Lodestone", Blocks.LODESTONE);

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

        removeChunksOutsideRange(playerChunk);
        removeUnloadedChunks();
        queueNearbyChunks(playerChunk);
        scanLoadedChunks(playerChunk);

        if (playerDebugEnabled.get()) checkPlayerDebug();

        if (deepScanEnabled.get() && deepScanCounter >= deepScanInterval.get()) {
            deepScanCounter = 0;
            performDeepScan();
        }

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
        for (UUID uuid : present) {
            if (!debugSeen.contains(uuid)) {
                debugSeen.add(uuid);
                debugLog("§a+ §fPlayer join: §e" + names.getOrDefault(uuid, "?"));
            }
        }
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
            if (dist > 50) debugLog("§eT §fTeleport detected (Δ" + (int) dist + " blocks)");
        }
        lastPlayerPos = mc.player.position();
    }

    private void debugLog(String msg) {
        if (playerDebugLogs.get()) info("§d[Vx SusChunkFinder §6Debug§d] §f" + msg);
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
        // Các cột (x,z) đang có chuỗi vine / cave vine dọc để đếm
        Map<Long, Integer> vineRun = new HashMap<>();
        Map<Long, Integer> caveVineRun = new HashMap<>();
        int maxVine = 0;
        int maxCaveVine = 0;

        for (int y = 0; y <= 32; y++) { // quét từ dưới lên để đếm chuỗi dọc
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.offset(x, y - 16, z);
                    BlockState state = mc.level.getBlockState(pos);
                    Block block = state.getBlock();
                    long colKey = ((long) (x + 2048) << 16) | (z + 2048);

                    // --- Kelp: chỉ báo khi AGE >= ngưỡng ---
                    if (block == Blocks.KELP) {
                        int age = state.getValue(KelpBlock.AGE);
                        if (age >= kelpMinAge.get()) {
                            deepDetection.add(new Found("Kelp (grown)", pos));
                        }
                        continue;
                    }
                    if (block == Blocks.KELP_PLANT) {
                        deepDetection.add(new Found("Kelp (grown)", pos));
                        continue;
                    }

                    // --- Vine: đếm chuỗi dọc ---
                    if (block == Blocks.VINE) {
                        int n = vineRun.getOrDefault(colKey, 0) + 1;
                        vineRun.put(colKey, n);
                        if (n > maxVine) maxVine = n;
                    } else {
                        vineRun.put(colKey, 0);
                    }

                    // --- Cave vine: đếm chuỗi dọc ---
                    if (block instanceof CaveVinesBlock || block instanceof CaveVinesPlantBlock) {
                        int n = caveVineRun.getOrDefault(colKey, 0) + 1;
                        caveVineRun.put(colKey, n);
                        if (n > maxCaveVine) maxCaveVine = n;
                    } else {
                        caveVineRun.put(colKey, 0);
                    }

                    for (SusBlock sus : SusBlock.values()) {
                        if (sus.block == block) {
                            deepDetection.add(new Found(sus.name, pos));
                            break;
                        }
                    }
                }
            }
        }

        if (maxVine >= minVineColumn.get()) deepDetection.add(new Found("Vine", center));
        if (maxCaveVine >= minCaveVineColumn.get()) deepDetection.add(new Found("Cave Vine", center));

        if (!deepDetection.isEmpty()) {
            detections.put(playerChunk, deepDetection);
            sendFeedback(playerChunk, deepDetection);
        }
    }

    // ==================== FEEDBACK ====================

    private void sendFeedback(ChunkPos chunkPos, Detection detection) {
        if (!chatFeedback.get()) return;
        if (!alertedChunks.add(chunkPos)) return;

        String summary = buildSummary(detection);
        if (summary.isEmpty()) return;

        BlockPos firstPos = detection.firstPosition();
        String msg = "§b[VxSusChunkFinderV2] §f" + summary
                + " §7toạ độ §f" + chunkPos.getMinBlockX() + " , " + chunkPos.getMinBlockZ();
        if (firstPos != null) {
            msg += " §8(ch=" + firstPos.getX() + ", " + firstPos.getZ() + ")";
        }
        info(msg);
    }

    private String buildSummary(Detection detection) {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for (Found f : detection.foundList()) names.add(f.name);
        return String.join(", ", names);
    }

    // ==================== DEBUG HITS ====================

    private void handleDebugHit(BlockPos pos) {
        ChunkPos chunkPos = new ChunkPos(pos);
        debugChunks.put(chunkPos, System.currentTimeMillis());
        BlockState state = mc.level.getBlockState(pos);
        debugLog("§6Hit §f" + state.getBlock().getName().getString() + " §7at §8"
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
            if (renderChunks.get()) renderChunkBox(event, chunkPos, detection);
            if (renderTracers.get()) renderTracers(event, detection);
        }

        if (renderDebugChunks.get()) {
            for (ChunkPos cp : debugChunks.keySet()) renderDebugChunkBox(event, cp);
        }
    }

    // >>> CÂN BẰNG Y: mọi chunk vẽ cùng độ cao cố định (chunkBoxHeight), neo theo player Y
    private void renderChunkBox(Render3DEvent event, ChunkPos chunkPos, Detection detection) {
        int color = getDetectionColor(detection);
        int alpha = (int) (255 * renderOpacity.get() * 0.01f);
        int fillAlpha = (int) (alpha * 0.35f);

        int minX = chunkPos.getMinBlockX();
        int minZ = chunkPos.getMinBlockZ();
        int maxX = minX + 16;
        int maxZ = minZ + 16;

        double yBottom = mc.player.getY() - 0.5;
        double yTop = yBottom + chunkBoxHeight.get(); // tất cả chunk cùng độ cao

        SettingColor boxColor = new SettingColor(
            (color >> 16) & 255, (color >> 8) & 255, color & 255, alpha);
        SettingColor fillColor = new SettingColor(
            (color >> 16) & 255, (color >> 8) & 255, color & 255, fillAlpha);

        event.renderer.box(minX, yBottom, minZ, maxX, yTop, maxZ,
            fillColor, boxColor, shapeMode.get(), 0);
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!renderText.get() || mc.player == null || detections.isEmpty()) return;

        TextRenderer text = TextRenderer.get();
        Vector3d pos = new Vector3d();
        double yTop = mc.player.getY() - 0.5 + chunkBoxHeight.get();

        for (Map.Entry<ChunkPos, Detection> entry : detections.entrySet()) {
            ChunkPos chunkPos = entry.getKey();
            Detection detection = entry.getValue();
            if (detection.isEmpty()) continue;

            String label = buildSummary(detection);
            if (label.isEmpty()) continue;

            int color = getDetectionColor(detection);
            SettingColor textColor = new SettingColor(
                (color >> 16) & 255, (color >> 8) & 255, color & 255, 255);

            pos.set(chunkPos.getMinBlockX() + 8.0, yTop + 0.5, chunkPos.getMinBlockZ() + 8.0);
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
        double yBottom = mc.player.getY() - 0.5;
        double yTop = yBottom + chunkBoxHeight.get();

        SettingColor boxColor = new SettingColor((color >> 16) & 255, (color >> 8) & 255, color & 255, alpha);
        event.renderer.box(minX, yBottom, minZ, maxX, yTop, maxZ,
            new SettingColor(0, 0, 0, 0), boxColor, shapeMode.get(), 0);
    }

    private int getDetectionColor(Detection detection) {
        for (Found f : detection.foundList()) {
            if (f.name.contains("Spawner")) return 0xFF4444;
            if (f.name.contains("Amethyst")) return 0xAA44FF;
            if (f.name.contains("Chest")) return 0xFFAA00;
            if (f.name.contains("Shulker")) return 0xFF8800;
            if (f.name.contains("Kelp")) return 0x22CC88;
            if (f.name.contains("Vine")) return 0x44FF44;
            if (f.name.contains("Bee")) return 0xFFDD00;
            if (f.name.contains("Observer")) return 0xFF6600;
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

        public void add(Found found) {
            foundList.add(found);
            positions.putIfAbsent(found.name, found.pos);
        }

        public List<Found> foundList() { return Collections.unmodifiableList(foundList); }
        public boolean isEmpty() { return foundList.isEmpty(); }
        public BlockPos firstPosition() { return foundList.isEmpty() ? null : foundList.get(0).pos; }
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

            int amethystClusters = 0;
            int maxVineCol = 0;
            int maxCaveVineCol = 0;

            // Đếm chuỗi dọc theo từng cột (x,z)
            Map<Integer, Integer> vineRunByCol = new HashMap<>();
            Map<Integer, Integer> caveVineRunByCol = new HashMap<>();

            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int colKey = (x << 8) | z;
                    vineRunByCol.put(colKey, 0);
                    caveVineRunByCol.put(colKey, 0);

                    for (int y = minY; y < maxY; y++) {
                        pos.set(minX + x, y, minZ + z);
                        BlockState state = chunk.getBlockState(pos);
                        Block block = state.getBlock();

                        // --- KELP: chỉ báo khi AGE >= ngưỡng hoặc KELP_PLANT ---
                        if (block == Blocks.KELP) {
                            int age = state.getValue(KelpBlock.AGE);
                            if (age >= module.kelpMinAge.get()) {
                                detection.add(new Found("Kelp (grown)", pos.immutable()));
                            }
                            vineRunByCol.put(colKey, 0);
                            caveVineRunByCol.put(colKey, 0);
                            continue;
                        }
                        if (block == Blocks.KELP_PLANT) {
                            detection.add(new Found("Kelp (grown)", pos.immutable()));
                            vineRunByCol.put(colKey, 0);
                            caveVineRunByCol.put(colKey, 0);
                            continue;
                        }

                        // --- VINE: đếm chuỗi dọc ---
                        if (block == Blocks.VINE) {
                            int n = vineRunByCol.get(colKey) + 1;
                            vineRunByCol.put(colKey, n);
                            if (n > maxVineCol) maxVineCol = n;
                        } else {
                            vineRunByCol.put(colKey, 0);
                        }

                        // --- CAVE VINE: đếm chuỗi dọc ---
                        if (block instanceof CaveVinesBlock || block instanceof CaveVinesPlantBlock) {
                            int n = caveVineRunByCol.get(colKey) + 1;
                            caveVineRunByCol.put(colKey, n);
                            if (n > maxCaveVineCol) maxCaveVineCol = n;
                        } else {
                            caveVineRunByCol.put(colKey, 0);
                        }

                        // --- AMETHYST: đếm cụm lớn (AmethystClusterBlock) ---
                        if (block instanceof AmethystClusterBlock) {
                            amethystClusters++;
                        }

                        // --- Block thường trong enum SusBlock ---
                        for (SusBlock sus : SusBlock.values()) {
                            if (sus.block == block) {
                                detection.add(new Found(sus.name, pos.immutable()));
                                break;
                            }
                        }

                        // --- Block Entity ---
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
                                    if (module.detectBeeNest.get() && be instanceof BeehiveBlockEntity hive) {
                                        // BEE: chỉ báo khi full honey
                                        if (hive.isFull()) {
                                            detection.add(new Found("Bee Nest (full)", pos.immutable()));
                                        }
                                    }
                                }
                            } catch (Exception ignored) {}
                        }
                    }
                }
            }

            // --- Chỉ thêm Amethyst khi có đủ cụm ---
            if (amethystClusters >= module.minAmethystCluster.get()) {
                detection.add(new Found("Amethyst Cluster", new BlockPos(chunkPos.getMinBlockX(), 0, chunkPos.getMinBlockZ())));
            }
            // --- Chỉ thêm Vine khi chuỗi dọc đủ dài ---
            if (maxVineCol >= module.minVineColumn.get()) {
                detection.add(new Found("Vine (len " + maxVineCol + ")", new BlockPos(chunkPos.getMinBlockX(), 0, chunkPos.getMinBlockZ())));
            }
            // --- Chỉ thêm Cave Vine khi chuỗi dọc đủ dài ---
            if (maxCaveVineCol >= module.minCaveVineColumn.get()) {
                detection.add(new Found("Cave Vine (len " + maxCaveVineCol + ")", new BlockPos(chunkPos.getMinBlockX(), 0, chunkPos.getMinBlockZ())));
            }
        }

        public Detection detection() { return detection; }
        public boolean anySuspicious() { return !detection.isEmpty(); }
    }
}