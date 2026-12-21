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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class SusChunkFinder extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final SettingGroup sgBypass = settings.createGroup("Bypass");
    private final SettingGroup sgDeep = settings.createGroup("Deep Scan");
    private final SettingGroup sgDebug = settings.createGroup("Player Debug");

    // ==================== DETECTION (đã xoá storage) ====================
    private final Setting<Boolean> amethyst = sgGeneral.add(new BoolSetting.Builder()
        .name("amethyst").defaultValue(true).build());

    private final Setting<Boolean> buddingAmethyst = sgGeneral.add(new BoolSetting.Builder()
        .name("budding-amethyst").defaultValue(true).build());

    private final Setting<Boolean> beeNest = sgGeneral.add(new BoolSetting.Builder()
        .name("bee-nest").defaultValue(false).build());

    private final Setting<Boolean> kelp = sgGeneral.add(new BoolSetting.Builder()
        .name("kelp").defaultValue(false).build());

    private final Setting<Boolean> vine = sgGeneral.add(new BoolSetting.Builder()
        .name("vine").defaultValue(true).build());

    private final Setting<Boolean> spawner = sgGeneral.add(new BoolSetting.Builder()
        .name("spawner").defaultValue(true).build());

    private final Setting<Boolean> suspiciousTerrain = sgGeneral.add(new BoolSetting.Builder()
        .name("suspicious-terrain").defaultValue(false).build());

    // distance = bán kính chunk quét quanh player
    private final Setting<Integer> distance = sgGeneral.add(new IntSetting.Builder()
        .name("distance").defaultValue(8).min(1).max(32)
        .sliderMin(1).sliderMax(32)
        .description("Bán kính chunk quét quanh player")
        .build());

    // sensitivity = tổng số block nghi ngờ trong 1 chunk để báo chunk nghi ngờ
    private final Setting<Integer> sensitivity = sgGeneral.add(new IntSetting.Builder()
        .name("sensitivity").defaultValue(3).min(1).max(30)
        .sliderMin(1).sliderMax(30)
        .description("Tổng số block nghi ngờ trong 1 chunk để báo (liên kết với distance)")
        .build());

    // scan-speed ẩn nhưng vẫn dùng nội bộ
    private final Setting<Integer> scanSpeed = sgGeneral.add(new IntSetting.Builder()
        .name("scan-speed").defaultValue(24000).min(1000).max(100000)
        .visible(() -> false)
        .build());

    private final Setting<Boolean> chatFeedback = sgGeneral.add(new BoolSetting.Builder()
        .name("chat-feedback").defaultValue(true).build());

    private final Setting<Boolean> feedbackSound = sgGeneral.add(new BoolSetting.Builder()
        .name("feedback-sound").defaultValue(true).visible(chatFeedback::get).build());

    private final Setting<Boolean> alertSuspiciousChunk = sgGeneral.add(new BoolSetting.Builder()
        .name("alert-suspicious-chunk").defaultValue(true).build());

    private final Setting<Integer> alertCooldown = sgGeneral.add(new IntSetting.Builder()
        .name("alert-cooldown").defaultValue(4000).min(500).max(30000)
        .sliderMin(500).sliderMax(10000)
        .visible(alertSuspiciousChunk::get).build());

    // ==================== DEEP SCAN ====================
    private final Setting<Boolean> deepScan = sgDeep.add(new BoolSetting.Builder()
        .name("deep-scan").defaultValue(true).build());

    private final Setting<Integer> deepMinY = sgDeep.add(new IntSetting.Builder()
        .name("deep-min-y").defaultValue(-64).min(-64).max(320)
        .sliderMin(-64).sliderMax(320).visible(deepScan::get).build());

    private final Setting<Integer> deepMaxY = sgDeep.add(new IntSetting.Builder()
        .name("deep-max-y").defaultValue(320).min(-64).max(320)
        .sliderMin(-64).sliderMax(320).visible(deepScan::get).build());

    private final Setting<Boolean> skipAirQuick = sgDeep.add(new BoolSetting.Builder()
        .name("skip-air-fast").defaultValue(true).build());

    private final Setting<Integer> minBlockY = sgDeep.add(new IntSetting.Builder()
        .name("min-block-y").defaultValue(-64).min(-64).max(320)
        .sliderMin(-64).sliderMax(320).build());

    // ==================== BYPASS ====================
    private final Setting<Integer> bypassDelayMs = sgBypass.add(new IntSetting.Builder()
        .name("tick-delay-ms").defaultValue(0).min(0).max(5000)
        .sliderMin(0).sliderMax(500).build());

    private final Setting<Integer> jitterMs = sgBypass.add(new IntSetting.Builder()
        .name("jitter-ms").defaultValue(2).min(0).max(100)
        .sliderMin(0).sliderMax(50).build());

    private final Setting<Integer> maxActivePerTick = sgBypass.add(new IntSetting.Builder()
        .name("max-active-chunks").defaultValue(4).min(1).max(32)
        .sliderMin(1).sliderMax(16).build());

    private final Setting<Boolean> strictLoaded = sgBypass.add(new BoolSetting.Builder()
        .name("strict-loaded").defaultValue(true).build());

    private final Setting<Boolean> skipUnvisitedChunks = sgBypass.add(new BoolSetting.Builder()
        .name("skip-unvisited").defaultValue(true).build());

    // ==================== PLAYER DEBUG ====================
    private final Setting<Boolean> playerDebug = sgDebug.add(new BoolSetting.Builder()
        .name("player-debug").defaultValue(true)
        .description("Phát hiện player khác tpa/logout/login/rtp/home/tp")
        .build());

    private final Setting<Integer> teleportThreshold = sgDebug.add(new IntSetting.Builder()
        .name("teleport-threshold").defaultValue(24).min(8).max(200)
        .sliderMin(8).sliderMax(128)
        .description("Dịch chuyển > ngưỡng này (block) trong 1 tick → coi là tpa/rtp/home")
        .visible(playerDebug::get).build());

    private final Setting<Boolean> debugLogout = sgDebug.add(new BoolSetting.Builder()
        .name("detect-logout").defaultValue(true).visible(playerDebug::get).build());

    private final Setting<Boolean> debugLogin = sgDebug.add(new BoolSetting.Builder()
        .name("detect-login").defaultValue(true).visible(playerDebug::get).build());

    private final Setting<Boolean> debugTeleport = sgDebug.add(new BoolSetting.Builder()
        .name("detect-teleport").defaultValue(true).visible(playerDebug::get).build());

    private final Setting<Boolean> debugChat = sgDebug.add(new BoolSetting.Builder()
        .name("debug-chat").defaultValue(true).visible(playerDebug::get).build());

    private final Setting<Integer> debugChunkExpire = sgDebug.add(new IntSetting.Builder()
        .name("debug-chunk-expire-ms").defaultValue(120000).min(5000).max(600000)
        .sliderMin(5000).sliderMax(300000)
        .description("Chunk đánh dấu sẽ hết hạn sau (ms)")
        .visible(playerDebug::get).build());

    // ==================== RENDER ====================
    private final Setting<Boolean> showChunk = sgRender.add(new BoolSetting.Builder()
        .name("show-chunk").defaultValue(true).build());

    private final Setting<Integer> showChunkHeight = sgRender.add(new IntSetting.Builder()
        .name("show-chunk-height").defaultValue(100).min(-64).max(320)
        .sliderMin(-64).sliderMax(320).visible(showChunk::get).build());

    private final Setting<Boolean> tracers = sgRender.add(new BoolSetting.Builder()
        .name("tracers").defaultValue(true).build());

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode").defaultValue(ShapeMode.Both)
        .visible(showChunk::get).build());

    private final Setting<Integer> opacity = sgRender.add(new IntSetting.Builder()
        .name("fill-opacity").defaultValue(35).min(0).max(255)
        .sliderMin(0).sliderMax(255)
        .visible(showChunk::get).build());

    // màu mặc định hồng tím
    private final Setting<SettingColor> color = sgRender.add(new ColorSetting.Builder()
        .name("sus-color")
        .defaultValue(new SettingColor(255, 64, 220))
        .description("Màu chunk nghi ngờ (mặc định hồng tím)")
        .build());

    private final Setting<SettingColor> debugColor = sgRender.add(new ColorSetting.Builder()
        .name("debug-color")
        .defaultValue(new SettingColor(220, 100, 255))
        .description("Màu chunk player debug (tpa/logout/rtp/home)")
        .build());

    private final Setting<Boolean> showDebugChunks = sgRender.add(new BoolSetting.Builder()
        .name("show-debug-chunks").defaultValue(true).build());

    private final Setting<Boolean> debugTracers = sgRender.add(new BoolSetting.Builder()
        .name("debug-tracers").defaultValue(true).build());

    // ==================== STATE ====================
    private final Map<ChunkPos, Detection> cache = new HashMap<>();
    private final Set<ChunkPos> scannedChunks = new HashSet<>();
    private final List<ScanTask> scanQueue = new ArrayList<>();
    private final Set<ChunkPos> queuedChunks = new HashSet<>();
    private final Map<ChunkPos, Long> alertTimes = new HashMap<>();

    // Player debug state
    private final Map<UUID, String> knownPlayers = new HashMap<>();
    private final Map<UUID, ChunkPos> lastChunk = new HashMap<>();
    private final Map<UUID, Vec3> lastPos = new HashMap<>();
    private final Map<ChunkPos, DebugHit> debugChunks = new HashMap<>();

    private net.minecraft.client.multiplayer.ClientLevel lastLevel;
    private int lastSettingsHash = Integer.MIN_VALUE;
    private long lastScanTick = 0L;
    private int activeTasks = 0;

    public SusChunkFinder() {
        super(VxAddon.CATEGORY, "sus-chunk-finder", "Finds suspicious chunks + player debug.");
    }

    @Override
    public void onActivate() {
        clearAllData();
        lastLevel = null;
        lastSettingsHash = Integer.MIN_VALUE;
    }

    @Override
    public void onDeactivate() {
        clearAllData();
    }

    private void clearAllData() {
        cache.clear();
        scannedChunks.clear();
        scanQueue.clear();
        queuedChunks.clear();
        alertTimes.clear();
        activeTasks = 0;
        knownPlayers.clear();
        lastChunk.clear();
        lastPos.clear();
        debugChunks.clear();
    }

    private int getScanSettingsHash() {
        return Objects.hash(
            amethyst.get(), buddingAmethyst.get(), beeNest.get(), kelp.get(),
            vine.get(), spawner.get(), suspiciousTerrain.get(),
            sensitivity.get(), deepScan.get(), deepMinY.get(), deepMaxY.get(),
            minBlockY.get()
        );
    }

    // ==================== TICK ====================
    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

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

        // Player debug luôn chạy dù có delay
        if (playerDebug.get()) {
            tickPlayerDebug();
        }

        // Bypass rate limit
        long now = System.currentTimeMillis();
        long delay = bypassDelayMs.get();
        if (delay > 0) {
            long jitter = jitterMs.get() > 0
                ? (long) (Math.random() * jitterMs.get()) : 0L;
            if (now - lastScanTick < delay + jitter) return;
        }
        lastScanTick = now;

        ChunkPos playerChunk = new ChunkPos(mc.player.blockPosition());

        removeChunksOutsideRange(playerChunk);
        removeUnloadedChunks();
        queueNearbyChunks(playerChunk);
        scanLoadedChunks(playerChunk);

        pruneDebugChunks();
    }

    // ==================== PLAYER DEBUG ====================
    private void tickPlayerDebug() {
        if (mc.getConnection() == null) return;

        Set<UUID> present = new HashSet<>();
        Map<UUID, String> names = new HashMap<>();

        for (PlayerInfo info : mc.getConnection().getListedOnlinePlayers()) {
            Object profile = info.getProfile();
            UUID id = profileId(profile);
            String name = profileName(profile);
            if (id == null) continue;

            present.add(id);
            names.put(id, name);
        }

        // LOGIN
        if (debugLogin.get()) {
            for (UUID id : present) {
                if (!knownPlayers.containsKey(id)) {
                    String name = names.get(id);
                    Player p = findPlayer(id);
                    if (p != null && p != mc.player) {
                        ChunkPos c = new ChunkPos(p.blockPosition());
                        markDebugChunk(c, name, "LOGIN");
                        if (debugChat.get()) info("§d[Debug] §f%s §aLOGIN §7@ §f[%d, %d]",
                            name, c.x, c.z);
                    }
                    knownPlayers.put(id, name);
                }
            }
        }

        // LOGOUT
        if (debugLogout.get()) {
            Set<UUID> gone = new HashSet<>(knownPlayers.keySet());
            gone.removeAll(present);
            for (UUID id : gone) {
                String name = knownPlayers.get(id);
                ChunkPos lastC = lastChunk.get(id);
                if (lastC != null) {
                    markDebugChunk(lastC, name, "LOGOUT");
                    if (debugChat.get()) info("§d[Debug] §f%s §cLOGOUT §7from §f[%d, %d]",
                        name, lastC.x, lastC.z);
                }
                knownPlayers.remove(id);
                lastChunk.remove(id);
                lastPos.remove(id);
            }
        }

        // TELEPORT (tpa/rtp/home/tp)
        if (debugTeleport.get()) {
            int thresh = teleportThreshold.get();
            for (Player p : mc.level.players()) {
                if (p == mc.player) continue;
                UUID id = p.getUUID();

                Vec3 cur = p.position();
                Vec3 prev = lastPos.get(id);
                ChunkPos curChunk = new ChunkPos(p.blockPosition());

                if (prev != null) {
                    double d = cur.distanceTo(prev);
                    if (d >= thresh) {
                        ChunkPos prevChunk = lastChunk.get(id);
                        boolean jumpedChunk = prevChunk == null
                            || prevChunk.x != curChunk.x
                            || prevChunk.z != curChunk.z;

                        if (jumpedChunk) {
                            String name = p.getName().getString();
                            String type = classifyTeleport(prev, cur, d);
                            markDebugChunk(curChunk, name, type + " (" + (int) d + "b)");
                            if (debugChat.get()) {
                                info("§d[Debug] §f%s §e%s §7→ §f[%d, %d]",
                                    name, type, curChunk.x, curChunk.z);
                            }
                        }
                    }
                }

                lastPos.put(id, cur);
                lastChunk.put(id, curChunk);
                knownPlayers.putIfAbsent(id, p.getName().getString());
            }
        }
    }

    /** 1.21.5+ record accessor `id()` / cũ `getId()` — fallback an toàn bằng reflection */
    private UUID profileId(Object profile) {
        if (profile == null) return null;
        try {
            var m = profile.getClass().getMethod("id");
            Object r = m.invoke(profile);
            if (r instanceof UUID u) return u;
        } catch (Throwable ignored) {}
        try {
            var m = profile.getClass().getMethod("getId");
            Object r = m.invoke(profile);
            if (r instanceof UUID u) return u;
        } catch (Throwable ignored) {}
        return null;
    }

    private String profileName(Object profile) {
        if (profile == null) return "?";
        try {
            var m = profile.getClass().getMethod("name");
            Object r = m.invoke(profile);
            if (r instanceof String s) return s;
        } catch (Throwable ignored) {}
        try {
            var m = profile.getClass().getMethod("getName");
            Object r = m.invoke(profile);
            if (r instanceof String s) return s;
        } catch (Throwable ignored) {}
        return "?";
    }

    private String classifyTeleport(Vec3 from, Vec3 to, double dist) {
        double dy = to.y - from.y;
        if (Math.abs(dy) > 30) return "TP/Y";
        if (dist > 500) return "RTP";
        if (dist > 100) return "TPA/HOME";
        return "TP";
    }

    private Player findPlayer(UUID id) {
        if (mc.level == null) return null;
        for (Player p : mc.level.players()) {
            if (p.getUUID().equals(id)) return p;
        }
        return null;
    }

    private void markDebugChunk(ChunkPos chunk, String player, String reason) {
        DebugHit hit = debugChunks.get(chunk);
        long now = System.currentTimeMillis();
        if (hit == null) {
            hit = new DebugHit(chunk);
            debugChunks.put(chunk, hit);
        }
        hit.hits.add(reason);
        hit.players.add(player);
        if (hit.hits.size() > 8) hit.hits.remove(0);
        hit.lastSeen = now;
        hit.count++;
    }

    private void pruneDebugChunks() {
        long now = System.currentTimeMillis();
        long expire = debugChunkExpire.get();
        debugChunks.entrySet().removeIf(e -> now - e.getValue().lastSeen > expire);
    }

    // ==================== RANGE / QUEUE ====================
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
        cache.keySet().removeIf(chunk -> !isWithinRange(chunk, center));
        scannedChunks.removeIf(chunk -> !isWithinRange(chunk, center));
        scanQueue.removeIf(task -> !isWithinRange(task.chunk, center));
        queuedChunks.clear();
        for (ScanTask task : scanQueue) queuedChunks.add(task.chunk);
    }

    private void removeUnloadedChunks() {
        cache.keySet().removeIf(chunk -> !isChunkLoaded(chunk));
        scannedChunks.removeIf(chunk -> !isChunkLoaded(chunk));
        scanQueue.removeIf(task -> !isChunkLoaded(task.chunk));
        queuedChunks.clear();
        for (ScanTask task : scanQueue) queuedChunks.add(task.chunk);
    }

    private void queueNearbyChunks(ChunkPos center) {
        int range = distance.get();
        List<ChunkPos> candidates = new ArrayList<>();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                ChunkPos pos = new ChunkPos(center.x + x, center.z + z);
                if (scannedChunks.contains(pos)) continue;
                if (queuedChunks.contains(pos)) continue;
                if (!isChunkLoaded(pos)) continue;
                if (strictLoaded.get() && !isChunkFullyLoaded(pos)) continue;
                if (skipUnvisitedChunks.get() && !isChunkVisited(pos)) continue;
                candidates.add(pos);
            }
        }

        candidates.sort(Comparator.comparingLong(
            pos -> getChunkDistanceSquared(pos, center)));

        for (ChunkPos pos : candidates) {
            if (scannedChunks.contains(pos)) continue;
            if (queuedChunks.contains(pos)) continue;

            int minY = deepScan.get() ? deepMinY.get() : mc.level.getMinY();
            int maxY = deepScan.get() ? deepMaxY.get() : mc.level.getMaxY();
            scanQueue.add(new ScanTask(pos, minY, maxY));
            queuedChunks.add(pos);
        }
    }

    // ==================== CHUNK VALIDITY ====================
    private boolean isChunkLoaded(ChunkPos pos) {
        if (mc.level == null) return false;
        return mc.level.getChunkSource().hasChunk(pos.x, pos.z);
    }

    private boolean isChunkFullyLoaded(ChunkPos pos) {
        if (mc.level == null) return false;
        return mc.level.getChunkSource().hasChunk(pos.x, pos.z);
    }

    private boolean isChunkVisited(ChunkPos pos) {
        if (mc.level == null || mc.player == null) return false;
        ChunkPos pc = new ChunkPos(mc.player.blockPosition());
        int dist = Math.max(Math.abs(pos.x - pc.x), Math.abs(pos.z - pc.z));
        return dist <= mc.options.renderDistance().get() + 1;
    }

    // ==================== SCAN ====================
    private void scanLoadedChunks(ChunkPos playerChunk) {
        int budget = scanSpeed.get();
        int maxActive = maxActivePerTick.get();

        scanQueue.sort(Comparator.comparingLong(
            task -> getChunkDistanceSquared(task.chunk, playerChunk)));

        activeTasks = 0;

        while (budget > 0 && !scanQueue.isEmpty() && activeTasks < maxActive) {
            ScanTask task = scanQueue.remove(0);
            activeTasks++;

            if (!isChunkLoaded(task.chunk)) {
                queuedChunks.remove(task.chunk);
                cache.remove(task.chunk);
                scannedChunks.remove(task.chunk);
                continue;
            }

            int processed = 0;
            while (!task.finished() && processed < budget) {
                BlockPos pos = task.nextPosition();
                if (pos != null && pos.getY() >= minBlockY.get()) {
                    checkBlock(task, pos);
                }
                processed++;
            }
            budget -= processed;

            if (task.finished()) {
                Detection detection = task.finishTotal(sensitivity.get());
                if (!detection.found.isEmpty()) {
                    cache.put(task.chunk, detection);
                    sendFeedback(detection, task.chunk);
                } else {
                    cache.remove(task.chunk);
                }
                scannedChunks.add(task.chunk);
                queuedChunks.remove(task.chunk);
            } else {
                scanQueue.add(task);
                break;
            }
        }
    }

    private void checkBlock(ScanTask task, BlockPos pos) {
        BlockState state = mc.level.getBlockState(pos);
        if (skipAirQuick.get() && state.isAir()) return;

        if (amethyst.get() && (
            state.is(Blocks.AMETHYST_CLUSTER)
            || state.is(Blocks.LARGE_AMETHYST_BUD)
            || state.is(Blocks.MEDIUM_AMETHYST_BUD)
            || state.is(Blocks.SMALL_AMETHYST_BUD))) {
            task.add("Amethyst", pos);
        }
        if (buddingAmethyst.get() && state.is(Blocks.BUDDING_AMETHYST)) {
            task.add("Budding Amethyst", pos);
        }
        if (beeNest.get() && (state.is(Blocks.BEE_NEST) || state.is(Blocks.BEEHIVE))) {
            int honey = state.getValue(BeehiveBlock.HONEY_LEVEL);
            if (honey >= 1 && honey <= 5) task.add("Bee Nest", pos);
        }
        if (kelp.get() && (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT))) {
            task.add("Kelp", pos);
        }
        if (vine.get() && state.is(Blocks.VINE) && isLongVine(pos)) {
            task.add("Long Vine", pos);
        }
        if (spawner.get() && state.is(Blocks.SPAWNER)) {
            task.add("Spawner", pos);
        }
        if (suspiciousTerrain.get() && isSuspiciousTerrain(state)) {
            task.add("Suspicious Terrain", pos);
        }
    }

    private boolean isLongVine(BlockPos pos) {
        int length = 1;
        for (int y = 1; y <= 10; y++) {
            if (!mc.level.getBlockState(pos.below(y)).is(Blocks.VINE)) break;
            length++;
        }
        return length >= 4;
    }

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
    private void sendFeedback(Detection detection, ChunkPos chunk) {
        if (alertSuspiciousChunk.get()) {
            long now = System.currentTimeMillis();
            Long last = alertTimes.get(chunk);
            if (last == null || now - last >= alertCooldown.get()) {
                alertTimes.put(chunk, now);
                info("Sus chunk [%d, %d] §c%s", chunk.x, chunk.z, detection.summary());
            }
        }
        if (!chatFeedback.get()) return;

        for (Found found : detection.found) {
            info("%s: X:%d Y:%d Z:%d",
                found.name,
                found.pos.getX(), found.pos.getY(), found.pos.getZ());
        }
        if (feedbackSound.get() && mc.player != null) {
            mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f, 1.4f);
        }
    }

    // ==================== RENDER ====================
    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null) return;

        ChunkPos playerChunk = new ChunkPos(mc.player.blockPosition());
        Vec3 camera = cameraPos();

        // ---- Chunk nghi ngờ ----
        SettingColor base = color.get();
        SettingColor fill = new SettingColor(base.r, base.g, base.b, opacity.get());

        for (Map.Entry<ChunkPos, Detection> entry : cache.entrySet()) {
            ChunkPos chunk = entry.getKey();
            if (!isWithinRange(chunk, playerChunk)) continue;
            if (!isChunkLoaded(chunk)) continue;

            int x = chunk.getMinBlockX();
            int z = chunk.getMinBlockZ();
            int y = showChunkHeight.get();

            if (showChunk.get()) {
                event.renderer.box(x, y, z, x + 16, y + 0.02, z + 16,
                    fill, base, shapeMode.get(), 0);
            }
            if (tracers.get()) {
                event.renderer.line(camera.x, camera.y, camera.z,
                    x + 8, y, z + 8, base);
            }
        }

        // ---- Chunk Player Debug ----
        if (playerDebug.get() && showDebugChunks.get()) {
            SettingColor dBase = debugColor.get();
            SettingColor dFill = new SettingColor(dBase.r, dBase.g, dBase.b, opacity.get());

            for (Map.Entry<ChunkPos, DebugHit> e : debugChunks.entrySet()) {
                ChunkPos c = e.getKey();
                int x = c.getMinBlockX();
                int z = c.getMinBlockZ();
                int y = showChunkHeight.get();

                if (showChunk.get()) {
                    event.renderer.box(x, y, z, x + 16, y + 0.05, z + 16,
                        dFill, dBase, shapeMode.get(), 0);
                }
                if (debugTracers.get()) {
                    event.renderer.line(camera.x, camera.y, camera.z,
                        x + 8, y, z + 8, dBase);
                }
            }
        }
    }

    /** 1.21.5+ getPos() / cũ getPosition() — fallback reflection */
    private Vec3 cameraPos() {
        var cam = mc.gameRenderer.getMainCamera();
        try {
            var m = cam.getClass().getMethod("getPos");
            Object r = m.invoke(cam);
            if (r instanceof Vec3 v) return v;
        } catch (Throwable ignored) {}
        try {
            var m = cam.getClass().getMethod("getPosition");
            Object r = m.invoke(cam);
            if (r instanceof Vec3 v) return v;
        } catch (Throwable ignored) {}
        return mc.player != null ? mc.player.getEyePosition() : Vec3.ZERO;
    }

    // ==================== DATA ====================
    private static class Detection {
        private final List<Found> found = new ArrayList<>();
        String summary() {
            Map<String, Integer> cnt = new LinkedHashMap<>();
            for (Found f : found) cnt.merge(f.name, 1, Integer::sum);
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Integer> e : cnt.entrySet()) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(e.getKey());
                if (e.getValue() > 1) sb.append(" x").append(e.getValue());
            }
            return sb.toString();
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

    private static class DebugHit {
        private final ChunkPos chunk;
        private final List<String> hits = new ArrayList<>();
        private final List<String> players = new ArrayList<>();
        private long lastSeen;
        private int count = 0;
        private DebugHit(ChunkPos chunk) { this.chunk = chunk; }
    }

    private static class ScanTask {
        private final ChunkPos chunk;
        private final int minY, maxY;
        private int index = 0;
        private final Map<String, Integer> counts = new LinkedHashMap<>();
        private final Map<String, BlockPos> positions = new LinkedHashMap<>();

        private ScanTask(ChunkPos chunk, int minY, int maxY) {
            this.chunk = chunk; this.minY = minY; this.maxY = maxY;
        }

        private boolean finished() {
            return index >= 16 * 16 * (maxY - minY);
        }

        private BlockPos nextPosition() {
            if (finished()) return null;
            int yIndex = index / 256;
            int column = index % 256;
            int x = column % 16;
            int z = column / 16;
            int y = minY + yIndex;
            index++;
            return new BlockPos(chunk.getMinBlockX() + x, y, chunk.getMinBlockZ() + z);
        }

        private void add(String name, BlockPos pos) {
            counts.merge(name, 1, Integer::sum);
            positions.putIfAbsent(name, pos.immutable());
        }

        /** sensitivity = TỔNG số block nghi ngờ (không phân biệt loại) */
        private Detection finishTotal(int sensitivity) {
            Detection result = new Detection();
            int total = 0;
            for (int v : counts.values()) total += v;
            if (total >= sensitivity) {
                for (Map.Entry<String, Integer> e : counts.entrySet()) {
                    result.found.add(new Found(e.getKey(), positions.get(e.getKey())));
                }
            }
            return result;
        }
    }
}