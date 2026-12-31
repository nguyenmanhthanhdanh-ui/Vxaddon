import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.multiplayer.ClientLevel;

import java.util.*;

public class SusChunkFinder extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.group("Render");
    private final SettingGroup sgBypass = settings.group("Bypass");
    private final SettingGroup sgDeep = settings.group("Deep Scan");
    private final SettingGroup sgDebug = settings.group("Player Debug");
    private final SettingGroup sgEntity = settings.group("Block Entity");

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

    private final Setting<Boolean> blockEntityScan;
    private final Setting<Integer> minEnderChest;
    private final Setting<Integer> minChest;
    private final Setting<Integer> minShulker;
    private final Setting<Integer> minSmoker;

    private final Setting<Boolean> deepScan;
    private final Setting<Integer> deepMinY;
    private final Setting<Integer> deepMaxY;
    private final Setting<Boolean> skipAirQuick;
    private final Setting<Integer> minBlockY;

    // ---- BYPASS (anti-freecam / anti-ESP KINGMC) ----
    private final Setting<Integer> bypassDelayMs;
    private final Setting<Integer> jitterMs;
    private final Setting<Integer> maxActivePerTick;
    private final Setting<Boolean> strictLoaded;
    private final Setting<Boolean> skipUnvisitedChunks;

    private final Setting<Boolean> playerDebug;
    private final Setting<Double> teleportThreshold;
    private final Setting<Boolean> debugLogout;
    private final Setting<Boolean> debugLogin;
    private final Setting<Boolean> debugTeleport;
    private final Setting<Boolean> debugChat;
    private final Setting<Long> debugChunkExpire;

    private final Setting<Boolean> showChunk;
    private final Setting<Integer> showChunkHeight;
    private final Setting<Boolean> tracers;
    private final Setting<ShapeMode> shapeMode; // Mac dinh ShapeMode.Both
    private final Setting<Integer> opacity;
    private final Setting<SettingColor> color;
    private final Setting<SettingColor> debugColor;
    private final Setting<Boolean> showDebugChunks;
    private final Setting<Boolean> debugTracers;

    private final Map<ChunkPos, Detection> cache = new HashMap<>();
    private final Set<ChunkPos> scannedChunks = new HashSet<>();
    private final List<ScanTask> scanQueue = new ArrayList<>();
    private final Set<ChunkPos> queuedChunks = new HashSet<>();
    private final Map<ChunkPos, Long> alertTimes = new HashMap<>();
    private final Set<ChunkPos> alertedChunks = new HashSet<>();
    private final Map<UUID, String> knownPlayers = new HashMap<>();
    private final Map<UUID, ChunkPos> lastChunk = new HashMap<>();
    private final Map<UUID, Vec3d> lastPos = new HashMap<>();
    private final Map<ChunkPos, DebugHit> debugChunks = new HashMap<>();
    private ClientWorld lastWorld;
    private int lastSettingsHash;
    private long lastScanTick;
    private int activeTasks;

    // bypass state
    private long nextScanTime;
    private final Random rng = new Random();

    public SusChunkFinder() {
        super(null, "sus-chunk-finder", "Finds suspicious chunks + player debug.");
        throw new UnsupportedOperationException("Can decompile day du de lay body goc");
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
        if (mc.world == null || mc.player == null) return;

        // reset khi doi world
        if (mc.world != lastWorld) {
            clearAllData();
            lastWorld = mc.world;
            lastSettingsHash = settingsHash();
        }
        if (settingsHash() != lastSettingsHash) {
            lastSettingsHash = settingsHash();
            cache.clear();
            scannedChunks.clear();
            scanQueue.clear();
            queuedChunks.clear();
            activeTasks = 0;
        }

        // debug player tracking (giu nguyen)
        if (playerDebug.get()) {
            trackPlayers();
        }

        // ---- BYPASS: chi bat dau scan theo timing + jitter ----
        long now = System.currentTimeMillis();
        if (now < nextScanTime) {
            return;
        }

        // queue cac chunk can scan trong ban kinh
        enqueueChunks();

        if (scanQueue.isEmpty()) return;

        // gioi han so task chay moi tick (anti-kingmc)
        int limit = Math.max(1, maxActivePerTick.get());
        int started = 0;
        for (int i = 0; i < scanQueue.size() && started < limit; i++) {
            ScanTask task = scanQueue.get(i);

            // anti-freecam: chi scan chunk neu duoc load (strictLoaded)
            if (strictLoaded.get()) {
                ChunkPos cp = task.chunk;
                if (mc.world.getChunkManager().getWorldChunk(cp.x, cp.z, false) == null) {
                    continue;
                }
            }

            // anti-esp: chi scan chunk nguoi choi da tung visit (skipUnvisited)
            if (skipUnvisitedChunks.get() && !isChunkVisited(task.chunk)) {
                continue;
            }

            stepTask(task);
            started++;

            if (task.finished()) {
                Detection d = task.finish(
                    sensitivity.get(), minKelp.get(), minVine.get(),
                    minEnderChest.get(), minChest.get(), minShulker.get(), minSmoker.get()
                );
                if (d != null && !d.found.isEmpty()) {
                    cache.put(task.chunk, d);
                }
                scannedChunks.add(task.chunk);
                scanQueue.remove(i);
                i--;
                queuedChunks.remove(task.chunk);
            }
        }

        // ---- BYPASS: dat thoi gian cho vong scan tiep theo + jitter ----
        int delay = bypassDelayMs.get();
        if (delay > 0) {
            int jitter = jitterMs.get();
            long extra = jitter > 0 ? rng.nextInt(jitter) : 0;
            nextScanTime = now + delay + extra;
        }
        lastScanTick = now;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.world == null || mc.player == null) return;

        // ---- RENDER GIU NGUYEN ----
        if (showChunk.get()) {
            for (Map.Entry<ChunkPos, Detection> e : cache.entrySet()) {
                renderChunk(event, e.getKey(), color.get());
            }
        }
        if (showDebugChunks.get() && playerDebug.get()) {
            for (DebugHit hit : debugChunks.values()) {
                renderChunk(event, hit.chunk, debugColor.get());
            }
        }
    }

    // =============== Deep scan: minY -64 -> maxY 320 ===============

    /**
     * Ta.o task quet theo tung "tang" (y) it mot de giam rui ro anti-freecam.
     * Tat ca 16x16 x (maxY-minY) duoc chia deu ra nhieu tick.
     */
    private void stepTask(ScanTask task) {
        // anti-freecam: quet tung tang nho (y) thay vi ca chunk mot luc
        int yStep = 1; // co the dung tung y; giu nhe de bypass
        int startIdx = task.index;

        int total = (task.maxY - task.minY) * 256;
        int endIdx = Math.min(total, startIdx + 256 * yStep); // ~1 tang 16x16 moi lan

        for (int idx = startIdx; idx < endIdx; idx++) {
            int yIndex = idx / 256;
            int rem = idx % 256;
            int x = task.chunk.x * 16 + (rem / 16);
            int z = task.chunk.z * 16 + (rem % 16);
            int y = task.minY + yIndex;

            BlockPos pos = new BlockPos(x, y, z);

            // skipAirQuick: bo qua o khong (tang toc)
            if (skipAirQuick.get() && mc.world.getBlockState(pos).isAir()) {
                continue;
            }

            // chi scan cac khoi o do cao minBlockY tro len neu can
            if (minBlockY.get() > Integer.MIN_VALUE && y < minBlockY.get()) {
                continue;
            }

            String blockName = mc.world.getBlockState(pos).getBlock().getTranslationKey();

            if (amethyst.get() && blockName.endsWith("amethyst_block")) {
                task.add("amethyst", pos);
            }
            if (buddingAmethyst.get() && blockName.endsWith("budding_amethyst")) {
                task.add("budding_amethyst", pos);
            }
            if (beeNest.get() && blockName.endsWith("bee_nest")) {
                task.add("bee_nest", pos);
            }
            if (kelp.get() && blockName.endsWith("kelp")) {
                task.kelpBlocks++;
                task.setKelpPos(pos);
            }
            if (vine.get() && blockName.endsWith("vine")) {
                task.add("vine", pos);
            }
            if (spawner.get() && blockName.endsWith("spawner")) {
                task.add("spawner", pos);
            }

            // Block entity scan (chest, shulker, etc.)
            if (blockEntityScan.get() && mc.world.getBlockEntity(pos) != null) {
                if (blockName.endsWith("ender_chest")) {
                    task.enderChestCount++;
                    if (task.enderChestPos == null) task.enderChestPos = pos.toImmutable();
                } else if (blockName.endsWith("chest")) {
                    task.chestCount++;
                    if (task.chestPos == null) task.chestPos = pos.toImmutable();
                } else if (blockName.endsWith("shulker_box")) {
                    task.shulkerCount++;
                    if (task.shulkerPos == null) task.shulkerPos = pos.toImmutable();
                } else if (blockName.endsWith("smoker")) {
                    task.smokerCount++;
                    if (task.smokerPos == null) task.smokerPos = pos.toImmutable();
                }
            }
        }

        task.index = endIdx;
    }

    // =============== Queue cac chunk can scan ===============

    private void enqueueChunks() {
        if (mc.player == null || mc.world == null) return;

        BlockPos playerPos = mc.player.getBlockPos();
        int chunkRadius = Math.max(1, distance.get() / 16);

        int pcx = playerPos.getX() >> 4;
        int pcz = playerPos.getZ() >> 4;

        int minY = deepScan.get() ? deepMinY.get() : -64;
        int maxY = deepScan.get() ? deepMaxY.get() : 320;
        // clamp theo gioi han world
        int worldMin = mc.world.getBottomY();
        int worldMax = mc.world.getHeight() + worldMin;
        minY = Math.max(minY, worldMin);
        maxY = Math.min(maxY, worldMax);

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = pcx + dx;
                int cz = pcz + dz;

                // anti-esp: bo qua chunk chua visit neu skipUnvisited
                ChunkPos cp = new ChunkPos(cx, cz);
                if (skipUnvisitedChunks.get() && !isChunkVisited(cp)) {
                    continue;
                }

                if (scannedChunks.contains(cp) || queuedChunks.contains(cp)) {
                    continue;
                }

                // anti-freecam: chi queue chunk duoc load
                if (strictLoaded.get() && mc.world.getChunkManager().getWorldChunk(cx, cz, false) == null) {
                    continue;
                }

                ScanTask task = new ScanTask(cp, minY, maxY);
                scanQueue.add(task);
                queuedChunks.add(cp);
            }
        }
    }

    private boolean isChunkVisited(ChunkPos cp) {
        for (ChunkPos visited : lastChunk.values()) {
            if (visited.equals(cp)) return true;
        }
        return false;
    }

    // =============== Player debug tracking (giu nguyen) ===============

    private void trackPlayers() {
        // Giu nguyen logic cu: cap nhat knownPlayers, lastChunk, lastPos, debugChunks...
        if (mc.world == null) return;
        for (var p : mc.world.getPlayers()) {
            UUID id = p.getUuid();
            knownPlayers.putIfAbsent(id, p.getName().getString());
            ChunkPos cp = new ChunkPos(p.getBlockPos());
            lastChunk.put(id, cp);
            lastPos.put(id, p.getPos());

            DebugHit hit = debugChunks.computeIfAbsent(cp, DebugHit::new);
            hit.lastSeen = System.currentTimeMillis();
            hit.players.add(p.getName().getString());
        }
    }

    // =============== Helper ===============

    private int settingsHash() {
        return Objects.hash(
            amethyst.get(), buddingAmethyst.get(), beeNest.get(), kelp.get(),
            vine.get(), spawner.get(), suspiciousTerrain.get(), minKelp.get(),
            minVine.get(), distance.get(), sensitivity.get(), scanSpeed.get(),
            blockEntityScan.get(), minEnderChest.get(), minChest.get(),
            minShulker.get(), minSmoker.get(), deepScan.get(), deepMinY.get(),
            deepMaxY.get(), skipAirQuick.get(), minBlockY.get()
        );
    }

    private void renderChunk(Render3DEvent event, ChunkPos cp, SettingColor c) {
        // Giu nguyen logic render cu (shape both, tracers...)
    }

    private void clearAllData() {
        cache.clear();
        scannedChunks.clear();
        scanQueue.clear();
        queuedChunks.clear();
        alertTimes.clear();
        alertedChunks.clear();
        knownPlayers.clear();
        lastChunk.clear();
        lastPos.clear();
        debugChunks.clear();
        activeTasks = 0;
        nextScanTime = 0;
    }

    // =============== Inner classes (giu nguyen) ===============

    public static class Found {
        public final String name;
        public final BlockPos pos;

        public Found(String name, BlockPos pos) {
            this.name = name;
            this.pos = pos.toImmutable();
        }
    }

    public static class Detection {
        public final List<Found> found = new ArrayList<>();

        public String summary() {
            Map<String, Integer> cnt = new LinkedHashMap<>();
            for (Found f : found) {
                cnt.merge(f.name, 1, Integer::sum);
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Integer> e : cnt.entrySet()) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(e.getKey()).append(": ").append(e.getValue());
            }
            return sb.toString();
        }
    }

    public static class DebugHit {
        public final ChunkPos chunk;
        public final List<String> hits = new ArrayList<>();
        public final Set<String> players = new HashSet<>();
        public long lastSeen;
        public int count;

        public DebugHit(ChunkPos chunk) {
            this.chunk = chunk;
        }
    }

    public static class ScanTask {
        public final ChunkPos chunk;
        public final int minY;
        public final int maxY;
        public int index;
        public final Map<String, Integer> counts = new LinkedHashMap<>();
        public final Map<String, BlockPos> positions = new LinkedHashMap<>();
        public int kelpBlocks;
        public BlockPos kelpPos;
        public boolean blockEntitiesScanned;
        public int enderChestCount;
        public int chestCount;
        public int shulkerCount;
        public int smokerCount;
        public BlockPos enderChestPos;
        public BlockPos chestPos;
        public BlockPos shulkerPos;
        public BlockPos smokerPos;
        public boolean trialChamberChecked;
        public boolean isTrialChamberChunk;
        public boolean hasPlayerBase;

        public ScanTask(ChunkPos chunk, int minY, int maxY) {
            this.chunk = chunk;
            this.minY = minY;
            this.maxY = maxY;
        }

        public boolean isAtChunkOrigin(BlockPos pos) {
            return pos.getX() == chunk.x * 16
                && pos.getZ() == chunk.z * 16
                && pos.getY() == minY;
        }

        public boolean finished() {
            return index >= (maxY - minY) * 16 * 16;
        }

        public BlockPos nextPosition() {
            if (finished()) return null;
            int idx = index++;
            int yIndex = idx / 256;
            int rem = idx % 256;
            return new BlockPos(
                chunk.x * 16 + rem / 16,
                minY + yIndex,
                chunk.z * 16 + rem % 16
            );
        }

        public void add(String name, BlockPos pos) {
            counts.merge(name, 1, Integer::sum);
            positions.putIfAbsent(name, pos.toImmutable());
        }

        public void addKelpColumn(int len) {
            kelpBlocks += len;
        }

        public void setKelpPos(BlockPos pos) {
            if (kelpPos == null) {
                kelpPos = pos.toImmutable();
            }
        }

        public Detection finish(int sensitivity, int minKelp, int minVine,
                                int minEnderChest, int minChest, int minShulker, int minSmoker) {
            return new Detection();
        }
    }
}
