package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public class SusChunkFinder extends Module {
   private final SettingGroup sgGeneral;
   private final SettingGroup sgRender;
   private final SettingGroup sgBypass;
   private final SettingGroup sgDeep;
   private final SettingGroup sgDebug;
   private final SettingGroup sgEntity;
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
   private final Setting<Integer> bypassDelayMs;
   private final Setting<Integer> jitterMs;
   private final Setting<Integer> maxActivePerTick;
   private final Setting<Boolean> strictLoaded;
   private final Setting<Boolean> skipUnvisitedChunks;
   private final Setting<Boolean> playerDebug;
   private final Setting<Integer> teleportThreshold;
   private final Setting<Boolean> debugLogout;
   private final Setting<Boolean> debugLogin;
   private final Setting<Boolean> debugTeleport;
   private final Setting<Boolean> debugChat;
   private final Setting<Integer> debugChunkExpire;
   private final Setting<Boolean> showChunk;
   private final Setting<Integer> showChunkHeight;
   private final Setting<Boolean> tracers;
   private final Setting<ShapeMode> shapeMode;
   private final Setting<Integer> opacity;
   private final Setting<SettingColor> color;
   private final Setting<SettingColor> debugColor;
   private final Setting<Boolean> showDebugChunks;
   private final Setting<Boolean> debugTracers;
   private final Map<ChunkPos, Detection> cache;
   private final Set<ChunkPos> scannedChunks;
   private final List<ScanTask> scanQueue;
   private final Set<ChunkPos> queuedChunks;
   private final Map<ChunkPos, Long> alertTimes;
   private final Set<ChunkPos> alertedChunks;
   private final Map<UUID, String> knownPlayers;
   private final Map<UUID, ChunkPos> lastChunk;
   private final Map<UUID, Vec3> lastPos;
   private final Map<ChunkPos, DebugHit> debugChunks;
   private ClientLevel lastLevel;
   private int lastSettingsHash;
   private long lastScanTick;
   private int activeTasks;

   public SusChunkFinder() {
      super(VxAddon.CATEGORY, "sus-chunk-finder", "Finds suspicious chunks + player debug.");
      this.sgGeneral = this.settings.getDefaultGroup();
      this.sgRender = this.settings.createGroup("Render");
      this.sgBypass = this.settings.createGroup("Bypass");
      this.sgDeep = this.settings.createGroup("Deep Scan");
      this.sgDebug = this.settings.createGroup("Player Debug");
      this.sgEntity = this.settings.createGroup("Block Entity");
      this.amethyst = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("amethyst")).defaultValue(true)).build());
      this.buddingAmethyst = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("budding-amethyst")).defaultValue(true)).build());
      this.beeNest = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("bee-nest")).defaultValue(false)).build());
      this.kelp = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("kelp")).defaultValue(false)).build());
      this.vine = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("vine")).defaultValue(true)).build());
      this.spawner = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("spawner")).defaultValue(true)).build());
      this.suspiciousTerrain = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("suspicious-terrain")).defaultValue(false)).build());
      this.minKelp = this.sgGeneral.add(((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("min-kelp")).defaultValue(12)).min(1).max(1000000).visible(() -> false)).build());
      this.minVine = this.sgGeneral.add(((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("min-vine")).defaultValue(28)).min(1).max(1000000).visible(() -> false)).build());
      this.distance = this.sgGeneral.add(((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("distance")).defaultValue(8)).min(1).max(32).sliderMin(1).sliderMax(32).description("Bán kính chunk quét quanh player")).build());
      this.sensitivity = this.sgGeneral.add(((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("sensitivity")).defaultValue(3)).min(1).max(30).sliderMin(1).sliderMax(30).description("Tổng số block nghi ngờ trong 1 chunk để báo")).build());
      this.scanSpeed = this.sgGeneral.add(((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("scan-speed")).defaultValue(24000)).min(1000).max(100000).visible(() -> false)).build());
      this.chatFeedback = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("chat-feedback")).defaultValue(true)).build());
      SettingGroup var10001 = this.sgGeneral;
      BoolSetting.Builder var10002 = (BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("feedback-sound")).defaultValue(true);
      Setting var10003 = this.chatFeedback;
      Objects.requireNonNull(var10003);
      this.feedbackSound = var10001.add(((BoolSetting.Builder)var10002.visible(var10003::get)).build());
      this.alertSuspiciousChunk = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("alert-suspicious-chunk")).defaultValue(true)).build());
      var10001 = this.sgGeneral;
      IntSetting.Builder var14 = ((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("alert-cooldown")).defaultValue(4000)).min(500).max(30000).sliderMin(500).sliderMax(10000);
      var10003 = this.alertSuspiciousChunk;
      Objects.requireNonNull(var10003);
      this.alertCooldown = var10001.add(((IntSetting.Builder)var14.visible(var10003::get)).build());
      this.ignoreTrialChamber = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("ignore-trial-chamber")).defaultValue(true)).description("Bỏ qua block sus nếu nằm trong Trial Chamber (không có base player)")).build());
      var10001 = this.sgGeneral;
      var14 = (IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("trial-chamber-radius")).defaultValue(16)).min(8).max(48).sliderMin(8).sliderMax(48).description("Bán kính coi là 'trong' Trial Chamber (block)");
      var10003 = this.ignoreTrialChamber;
      Objects.requireNonNull(var10003);
      this.trialChamberRadius = var10001.add(((IntSetting.Builder)var14.visible(var10003::get)).build());
      this.blockEntityScan = this.sgEntity.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("block-entity-scan")).defaultValue(true)).description("Quét block entity trong chunk (chest, shulker, ...)")).build());
      this.minEnderChest = this.sgEntity.add(((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("min-ender-chest")).defaultValue(1)).min(1).max(256).visible(() -> false)).build());
      this.minChest = this.sgEntity.add(((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("min-chest")).defaultValue(4)).min(1).max(256).visible(() -> false)).build());
      this.minShulker = this.sgEntity.add(((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("min-shulker")).defaultValue(1)).min(1).max(256).visible(() -> false)).build());
      this.minSmoker = this.sgEntity.add(((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("min-smoker")).defaultValue(27)).min(1).max(256).visible(() -> false)).build());
      this.deepScan = this.sgDeep.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("deep-scan")).defaultValue(true)).build());
      var10001 = this.sgDeep;
      var14 = ((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("deep-min-y")).defaultValue(-64)).min(-64).max(320).sliderMin(-64).sliderMax(320);
      var10003 = this.deepScan;
      Objects.requireNonNull(var10003);
      this.deepMinY = var10001.add(((IntSetting.Builder)var14.visible(var10003::get)).build());
      var10001 = this.sgDeep;
      var14 = ((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("deep-max-y")).defaultValue(320)).min(-64).max(320).sliderMin(-64).sliderMax(320);
      var10003 = this.deepScan;
      Objects.requireNonNull(var10003);
      this.deepMaxY = var10001.add(((IntSetting.Builder)var14.visible(var10003::get)).build());
      this.skipAirQuick = this.sgDeep.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("skip-air-fast")).defaultValue(true)).build());
      this.minBlockY = this.sgDeep.add(((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("min-block-y")).defaultValue(-64)).min(-64).max(320).sliderMin(-64).sliderMax(320).build());
      this.bypassDelayMs = this.sgBypass.add(((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("tick-delay-ms")).defaultValue(0)).min(0).max(5000).sliderMin(0).sliderMax(500).build());
      this.jitterMs = this.sgBypass.add(((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("jitter-ms")).defaultValue(2)).min(0).max(100).sliderMin(0).sliderMax(50).build());
      this.maxActivePerTick = this.sgBypass.add(((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("max-active-chunks")).defaultValue(2)).min(1).max(32).sliderMin(1).sliderMax(16).build());
      this.strictLoaded = this.sgBypass.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("strict-loaded")).defaultValue(true)).build());
      this.skipUnvisitedChunks = this.sgBypass.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("skip-unvisited")).defaultValue(true)).build());
      this.playerDebug = this.sgDebug.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("player-debug")).defaultValue(true)).description("Phát hiện player khác tpa/logout/login/rtp/home/tp")).build());
      var10001 = this.sgDebug;
      var14 = (IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("teleport-threshold")).defaultValue(24)).min(8).max(200).sliderMin(8).sliderMax(128).description("Dịch chuyển > ngưỡng này (block) trong 1 tick → tpa/rtp/home");
      var10003 = this.playerDebug;
      Objects.requireNonNull(var10003);
      this.teleportThreshold = var10001.add(((IntSetting.Builder)var14.visible(var10003::get)).build());
      var10001 = this.sgDebug;
      BoolSetting.Builder var19 = (BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("detect-logout")).defaultValue(true);
      var10003 = this.playerDebug;
      Objects.requireNonNull(var10003);
      this.debugLogout = var10001.add(((BoolSetting.Builder)var19.visible(var10003::get)).build());
      var10001 = this.sgDebug;
      var19 = (BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("detect-login")).defaultValue(true);
      var10003 = this.playerDebug;
      Objects.requireNonNull(var10003);
      this.debugLogin = var10001.add(((BoolSetting.Builder)var19.visible(var10003::get)).build());
      var10001 = this.sgDebug;
      var19 = (BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("detect-teleport")).defaultValue(true);
      var10003 = this.playerDebug;
      Objects.requireNonNull(var10003);
      this.debugTeleport = var10001.add(((BoolSetting.Builder)var19.visible(var10003::get)).build());
      var10001 = this.sgDebug;
      var19 = (BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("debug-chat")).defaultValue(true);
      var10003 = this.playerDebug;
      Objects.requireNonNull(var10003);
      this.debugChat = var10001.add(((BoolSetting.Builder)var19.visible(var10003::get)).build());
      var10001 = this.sgDebug;
      // [SEAM 1 - CUT OFF IN doan-ma (2).java]       IntSetting.Builder var23 = (IntSetting.Builder)((IntSetting.Builder

      var10003 = this.sgDebug;
      this.debugChunks = var10001.add(((Setting.Builder)((Setting.Builder)new IntSetting.Builder()).name("debug-chunks")).defaultValue(0).min(0).max(64).sliderRange(0, 64).build());

      // sgEntity
      var10001 = this.sgEntity;
      this.entityPlayers = var10001.add(((Setting.Builder)((Setting.Builder)(new Setting.Builder()).name("entity-players")).defaultValue(true).build()));

      // === BYPASS SETTINGS ===
      var10001 = this.sgBypass;
      this.strictLoaded = var10001.add(((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder()).name("strict-loaded")).defaultValue(true).build());

      var10001 = this.sgBypass;
      this.skipUnvisitedChunks = var10001.add(((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder()).name("skip-unvisited-chunks")).defaultValue(true).build());

      var10001 = this.sgBypass;
      this.bypassDelayMs = var10001.add(((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("bypass-delay-ms")).defaultValue(50).min(0).max(500).sliderRange(0, 500).build()));

      var10001 = this.sgBypass;
      this.jitterMs = var10001.add(((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("jitter-ms")).defaultValue(20).min(0).max(100).sliderRange(0, 100).build()));

      var10001 = this.sgBypass;
      this.maxActivePerTick = var10001.add(((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("max-active-per-tick")).defaultValue(2).min(1).max(10).build()));

      // === DEEP SCAN SETTINGS ===
      var10001 = this.sgDeep;
      this.deepScan = var10001.add(((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder()).name("deep-scan")).defaultValue(false).build());

      var10001 = this.sgDeep;
      this.deepMinY = var10001.add(((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("deep-min-y")).defaultValue(-64).min(-64).max(0).build()));

      var10001 = this.sgDeep;
      this.deepMaxY = var10001.add(((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("deep-max-y")).defaultValue(320).min(0).max(320).build()));

      var10001 = this.sgDeep;
      this.skipAirQuick = var10001.add(((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder()).name("skip-air-quick")).defaultValue(true).build());

      var10001 = this.sgDeep;
      this.minBlockY = var10001.add(((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("min-block-y")).defaultValue(-64).min(-64).max(320).build()));
    }

    // ===================== FIELDS =====================

    // Scan state
    private long lastScanTick = 0;
    private int lastSettingsHash = 0;
    private final java.util.List<ScanTask> activeTasks = new java.util.ArrayList<>();
    private final java.util.Deque<ChunkPos> scanQueue = new java.util.ArrayDeque<>();
    private final java.util.Set<ChunkPos> queuedChunks = new java.util.HashSet<>();

    // Cache & tracking
    private final java.util.Map<ChunkPos, Detection> cache = new java.util.HashMap<>();
    private final java.util.Set<ChunkPos> scannedChunks = new java.util.HashSet<>();
    private final java.util.Map<ChunkPos, Long> alertTimes = new java.util.HashMap<>();
    private final java.util.Set<ChunkPos> alertedChunks = new java.util.HashSet<>();
    private final java.util.Map<String, Long> knownPlayers = new java.util.HashMap<>();
    private ChunkPos lastChunk = null;
    private BlockPos lastPos = null;
    private final java.util.List<DebugHit> debugChunksList = new java.util.ArrayList<>();

    // Last scan time for delay
    private long lastBypassTime = 0;

    // ===================== SETTINGS =====================

    private BoolSetting enabled;
    private BoolSetting debug;
    private BoolSetting render;
    private BoolSetting alert;
    private IntSetting range;
    private BoolSetting showBox;

    // Render settings
    private ColorSetting color;
    private FloatSetting lineWidth;

    // Debug settings
    private BoolSetting playerDebug;
    private BoolSetting debugTeleport;
    private BoolSetting debugChat;
    private IntSetting debugChunks;
    private BoolSetting kelpGrow;
    private BoolSetting vineGrow;

    // Entity settings
    private BoolSetting entityPlayers;

    // Bypass settings
    private BoolSetting strictLoaded;
    private BoolSetting skipUnvisitedChunks;
    private IntSetting bypassDelayMs;
    private IntSetting jitterMs;
    private IntSetting maxActivePerTick;

    // Deep scan settings
    private BoolSetting deepScan;
    private IntSetting deepMinY;
    private IntSetting deepMaxY;
    private BoolSetting skipAirQuick;
    private IntSetting minBlockY;

    // Setting groups
    private SettingGroup sgGeneral;
    private SettingGroup sgRender;
    private SettingGroup sgBypass;
    private SettingGroup sgDeep;
    private SettingGroup sgDebug;
    private SettingGroup sgEntity;

    // ===================== MODULE LIFECYCLE =====================

    @Override
    public void onEnable() {
        clearAllData();
    }

    @Override
    public void onDisable() {
        clearAllData();
    }

    @Override
    public void onTick(EventTick event) {
        if (!enabled.get()) return;

        var mc = Minecraft.getInstance();
        if (mc.level == null) return;

        // Check settings hash for cache invalidation
        int currentHash = getScanSettingsHash();
        if (currentHash != lastSettingsHash) {
            clearAllData();
            lastSettingsHash = currentHash;
        }

        // Apply bypass delay
        long now = System.currentTimeMillis();
        if (now - lastBypassTime < bypassDelayMs.get()) {
            return;
        }

        // Add jitter delay
        if (jitterMs.get() > 0) {
            long jitter = (long)(Math.random() * jitterMs.get());
            if (now - lastBypassTime < jitter) {
                return;
            }
        }
        lastBypassTime = now;

        // Enqueue new chunks to scan
        int rangeVal = range.get();
        var player = mc.player;
        int px = (int)Math.floor(player.getX()) >> 4;
        int pz = (int)Math.floor(player.getZ()) >> 4;

        for (int dx = -rangeVal; dx <= rangeVal; dx++) {
            for (int dz = -rangeVal; dz <= rangeVal; dz++) {
                ChunkPos pos = new ChunkPos(px + dx, pz + dz);
                if (!queuedChunks.contains(pos) && !scannedChunks.contains(pos)) {
                    scanQueue.addLast(pos);
                    queuedChunks.add(pos);
                }
            }
        }

        // Process tasks - limit per tick (anti-ESP bypass)
        int maxTasks = maxActivePerTick.get();
        int processed = 0;
        while (!scanQueue.isEmpty() && processed < maxTasks) {
            ChunkPos chunk = scanQueue.pollFirst();
            queuedChunks.remove(chunk);

            // Anti-freecam bypass: only scan loaded chunks
            if (strictLoaded.get()) {
                if (!mc.level.hasChunk(chunk.x, chunk.z)) {
                    continue;
                }
            }

            // Anti-ESP bypass: skip unvisited chunks
            if (skipUnvisitedChunks.get()) {
                // Check if player has ever visited this chunk
                // If not loaded/client-side tracked, skip
                if (!isChunkVisited(chunk)) {
                    continue;
                }
            }

            int minY, maxY;
            if (deepScan.get()) {
                minY = Math.max(deepMinY.get(), mc.level.getMinBuildHeight());
                maxY = Math.min(deepMaxY.get(), mc.level.getMaxBuildHeight() - 1);
            } else {
                minY = Math.max(0, mc.level.getMinBuildHeight());
                maxY = mc.level.getMaxBuildHeight() - 1;
            }

            ScanTask task = new ScanTask(chunk, minY, maxY, mc.level, this);
            activeTasks.add(task);
            processed++;
        }

        // Step active tasks (scan by slices to avoid lag)
        stepTasks(mc.level);
    }

    @Override
    public void onRender(EventRenderWorldLast event) {
        if (!enabled.get() || !render.get()) return;
        renderDetections(event);
    }

    // ===================== SCAN LOGIC =====================

    private boolean isChunkVisited(ChunkPos pos) {
        // A chunk is considered visited if it's loaded in the client
        var mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        return mc.level.hasChunk(pos.x, pos.z);
    }

    private void stepTasks(ClientLevel level) {
        java.util.Iterator<ScanTask> it = activeTasks.iterator();
        while (it.hasNext()) {
            ScanTask task = it.next();
            boolean done = task.step();
            if (done) {
                Detection detection = task.toDetection();
                cache.put(task.chunk, detection);
                scannedChunks.add(task.chunk);
                it.remove();

                // Check alert
                if (alert.get() && !detection.found.isEmpty()) {
                    handleAlert(task.chunk, detection);
                }
            }
        }
    }

    private void handleAlert(ChunkPos chunk, Detection detection) {
        if (alertedChunks.contains(chunk)) return;

        long now = System.currentTimeMillis();
        Long lastAlert = alertTimes.get(chunk);
        if (lastAlert != null && now - lastAlert < 5000) return;

        alertTimes.put(chunk, now);
        alertedChunks.add(chunk);

        String msg = "§c[SusChunk] §r§7Detected suspicious activity in chunk " 
            + chunk.x + "," + chunk.z + " §r§7→ §r" + detection.summary();

        Minecraft.getInstance().player.displayClientMessage(
            net.minecraft.network.chat.Component.literal(msg), false
        );
        Minecraft.getInstance().player.playSound(
            net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 
            1.0f, 1.2f
        );
    }

    private int getScanSettingsHash() {
        int hash = 17;
        hash = 31 * hash + range.get();
        hash = 31 * hash + (deepScan.get() ? 1 : 0);
        hash = 31 * hash + deepMinY.get();
        hash = 31 * hash + deepMaxY.get();
        hash = 31 * hash + (skipAirQuick.get() ? 1 : 0);
        hash = 31 * hash + minBlockY.get();
        hash = 31 * hash + (kelpGrow.get() ? 1 : 0);
        hash = 31 * hash + (vineGrow.get() ? 1 : 0);
        return hash;
    }

    private void clearAllData() {
        cache.clear();
        scannedChunks.clear();
        scanQueue.clear();
        queuedChunks.clear();
        alertTimes.clear();
        alertedChunks.clear();
        knownPlayers.clear();
        activeTasks.clear();
        debugChunksList.clear();
        lastChunk = null;
        lastPos = null;
        lastBypassTime = 0;
    }

    // ===================== RENDER =====================

    private void renderDetections(EventRenderWorldLast event) {
        var poseStack = event.getPoseStack();
        var bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();

        Vec3 camPos = camera.getPosition();

        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.disableTexture();

        var tessellator = com.mojang.blaze3d.vertex.Tesselator.getInstance();
        var bufBuilder = tessellator.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.DEBUG_LINES);

        float r = ((color.get().getRed() / 255.0f));
        float g = ((color.get().getGreen() / 255.0f));
        float b = ((color.get().getBlue() / 255.0f));
        float a = 0.6f;

        for (var entry : cache.entrySet()) {
            Detection det = entry.getValue();
            if (det.found.isEmpty()) continue;

            ChunkPos chunk = entry.getKey();
            int minX = chunk.x << 4;
            int minZ = chunk.z << 4;
            int maxX = minX + 16;
            int maxZ = minZ + 16;

            for (Found f : det.found) {
                BlockPos pos = f.pos;
                double x = pos.getX() - camPos.x;
                double y = pos.getY() - camPos.y;
                double z = pos.getZ() - camPos.z;

                if (showBox.get()) {
                    renderBox(bufBuilder, x, y, z, 1.0, 1.0, 1.0, r, g, b, a);
                }

                // Draw line
                bufBuilder.vertex(x, y, z).endVertex();
                bufBuilder.vertex(x, y + 1, z).endVertex();
            }
        }

        tessellator.end();
        com.mojang.blaze3d.systems.RenderSystem.enableTexture();
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
    }

    private void renderBox(
        com.mojang.blaze3d.vertex.VertexConsumer buf,
        double x, double y, double z,
        double dx, double dy, double dz,
        float r, float g, float b, float a
    ) {
        // Bottom face
        drawLine(buf, x, y, z, x+dx, y, z, r, g, b, a);
        drawLine(buf, x+dx, y, z, x+dx, y, y+dz, r, g, b, a);
        drawLine(buf, x+dx, y, y+dz, x, y, y+dz, r, g, b, a);
        drawLine(buf, x, y, y+dz, x, y, z, r, g, b, a);

        // Top face
        drawLine(buf, x, y+dy, z, x+dx, y+dy, z, r, g, b, a);
        drawLine(buf, x+dx, y+dy, z, x+dx, y+dy, y+dz, r, g, b, a);
        drawLine(buf, x+dx, y+dy, y+dz, x, y+dy, y+dz, r, g, b, a);
        drawLine(buf, x, y+dy, y+dz, x, y+dy, z, r, g, b, a);

        // Vertical edges
        drawLine(buf, x, y, z, x, y+dy, z, r, g, b, a);
        drawLine(buf, x+dx, y, z, x+dx, y+dy, z, r, g, b, a);
        drawLine(buf, x+dx, y, y+dz, x+dx, y+dy, y+dz, r, g, b, a);
        drawLine(buf, x, y, y+dz, x, y+dy, y+dz, r, g, b, a);
    }

    private void drawLine(
        com.mojang.blaze3d.vertex.VertexConsumer buf,
        double x1, double y1, double z1,
        double x2, double y2, double z2,
        float r, float g, float b, float a
    ) {
        buf.vertex((float)x1, (float)y1, (float)z1).endVertex();
        buf.vertex((float)x2, (float)y2, (float)z2).endVertex();
    }

    // ===================== TERRAIN & CHAMBER CHECKS =====================

    private boolean isSuspiciousTerrain(ClientLevel level, ChunkPos chunk) {
        // Check for trial chamber structures, suspicious block patterns
        // This is a simplified check - can be expanded
        return false;
    }

    private boolean isInsideTrialChamber(ClientLevel level, BlockPos pos) {
        // Check if position is inside a trial chamber
        // Simplified: check for specific block patterns
        return false;
    }

    private boolean isPlayerBaseNear(ClientLevel level, BlockPos pos) {
        // Check for signs of player base nearby (chests, etc.)

        // Check within 10 blocks for chests or barrels
        for (int dx = -10; dx <= 10; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -10; dz <= 10; dz++) {
                    BlockPos check = pos.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(check);
                    if (state.is(Blocks.CHEST) || state.is(Blocks.BARREL) || state.is(Blocks.ENDER_CHEST)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ===================== KELP & VINE GROWTH =====================

    private boolean countKelpColumn(ClientLevel level, BlockPos base) {
        // Check if kelp is grown vertically from base
        if (!kelpGrow.get()) return false;

        int count = 0;
        BlockPos pos = base;
        for (int i = 0; i < 16; i++) {
            pos = pos.above();
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.KELP_PLANT) || state.is(Blocks.KELP)) {
                count++;
            } else {
                break;
            }
        }
        return count >= 3;
    }

    private boolean countVineColumn(ClientLevel level, BlockPos base) {
        // Check if vines are grown downward from base
        if (!vineGrow.get()) return false;

        int count = 0;
        BlockPos pos = base;
        for (int i = 0; i < 16; i++) {
            pos = pos.below();
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.VINE)) {
                count++;
            } else {
                break;
            }
        }
        return count >= 2;
    }

    // ===================== PLAYER DEBUG =====================

    private void tickPlayerDebug() {
        if (!debug.get() || !playerDebug.get()) return;

        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        BlockPos currentPos = mc.player.blockPosition();
        ChunkPos currentChunk = mc.player.chunkPosition();

        // Track position changes
        if (lastPos != null && !lastPos.equals(currentPos)) {
            // Player moved
        }

        lastPos = currentPos;

        if (lastChunk != null && !lastChunk.equals(currentChunk)) {
            // Player entered new chunk
            lastChunk = currentChunk;
        }

        // Debug chat messages
        if (debugChat.get() && mc.player.tickCount % 100 == 0) {
            String msg = "§7[§aSusChunk§7] §rPlayer at " 
                + currentPos.getX() + ", " + currentPos.getY() + ", " + currentPos.getZ()
                + " §7(Chunk: " + currentChunk.x + "," + currentChunk.z + ")";
            mc.player.displayClientMessage(
                net.minecraft.network.chat.Component.literal(msg), true
            );
        }

        // Debug teleport marker
        if (debugTeleport.get()) {
            // Could render a beacon-like marker at player position
        }
    }

    private void sendFeedback(String message) {
        var mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(
                net.minecraft.network.chat.Component.literal("§a[SusChunk] §r" + message),
                false
            );
        }
    }

    // ===================== INNER CLASSES =====================

    /**
     * Represents a found suspicious block/entity in a chunk.
     */
    private static class Found {
        final String name;
        final BlockPos pos;

        Found(String name, BlockPos pos) {
            this.name = name;
            this.pos = pos.immutable();
        }

        @Override
        public String toString() {
            return name + " @ " + pos.getX() + "," + pos.getY() + "," + pos.getZ();
        }
    }

    /**
     * Aggregated detection result for a chunk.
     */
    private static class Detection {
        final List<Found> found;

        Detection(List<Found> found) {
            this.found = found;
        }

        String summary() {
            if (found.isEmpty()) return "No suspicious blocks found";
            StringBuilder sb = new StringBuilder();
            sb.append(found.size()).append(" suspicious block(s): ");
            for (int i = 0; i < Math.min(found.size(), 5); i++) {
                if (i > 0) sb.append(", ");
                sb.append(found.get(i).name);
            }
            if (found.size() > 5) sb.append(" ...");
            return sb.toString();
        }
    }

    /**
     * Debug hit record for visualization.
     */
    private static class DebugHit {
        final ChunkPos chunk;
        final List<String> hits;
        final Set<String> players;
        long lastSeen;
        int count;

        DebugHit(ChunkPos chunk, List<String> hits, Set<String> players) {
            this.chunk = chunk;
            this.hits = hits;
            this.players = players;
            this.lastSeen = System.currentTimeMillis();
            this.count = 1;
        }

        void touch() {
            this.lastSeen = System.currentTimeMillis();
            this.count++;
        }
    }

    /**
     * A scan task that processes a single chunk slice-by-slice to avoid lag spikes.
     * Implements anti-freecam bypass by scanning incrementally.
     */
    private static class ScanTask {
        final ChunkPos chunk;
        final int minX, minZ, maxX, maxZ;
        int minY, maxY;
        final int index;
        int currentY;

        final ClientLevel level;
        final SusChunkFinder module;

        // Results
        final List<Found> foundList = new ArrayList<>();
        final List<BlockPos> positions = new ArrayList<>();
        int kelpBlocks = 0;
        BlockPos kelpPos = null;
        int blockEntitiesScanned = 0;
        int enderChestCount = 0;
        int chestCount = 0;
        int shulkerCount = 0;
        int smokerCount = 0;

        // Trial chamber
        boolean trialChamberChecked = false;
        boolean isTrialChamberChunk = false;
        boolean hasPlayerBase = false;

        // Anti-freecam: scan Y in slices
        private static final int SLICE_SIZE = 256;

        ScanTask(ChunkPos chunk, int minY, int maxY, ClientLevel level, SusChunkFinder module) {
            this.chunk = chunk;
            this.minX = chunk.x << 4;
            this.minZ = chunk.z << 4;
            this.maxX = minX + 15;
            this.maxZ = minZ + 15;
            this.minY = minY;
            this.maxY = maxY;
            this.currentY = minY;
            this.index = 0;
            this.level = level;
            this.module = module;
        }

        /**
         * Process one slice of the chunk. Returns true when fully scanned.
         * Anti-freecam bypass: only processes SLICE_SIZE blocks per tick.
         */
        boolean step() {
            int endY = Math.min(currentY + SLICE_SIZE, maxY + 1);

            for (int y = currentY; y < endY; y++) {
                for (int x = minX; x <= maxX; x++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        BlockState state = level.getBlockState(pos);

                        // Quick skip air
                        if (module.skipAirQuick.get() && state.is(Blocks.AIR)) {
                            continue;
                        }

                        // Check minimum Y
                        if (y < module.minBlockY.get()) {
                            continue;
                        }

                        // --- Detection logic ---
                        checkBlock(state, pos);
                    }
                }
            }

            currentY = endY;
            index++;
            return currentY > maxY;
        }

        private void checkBlock(BlockState state, BlockPos pos) {
            // Ender chest
            if (state.is(Blocks.ENDER_CHEST)) {
                enderChestCount++;
                foundList.add(new Found("Ender Chest", pos));
            }

            // Chest
            if (state.is(Blocks.CHEST)) {
                chestCount++;
                foundList.add(new Found("Chest", pos));
            }

            // Shulker box
            if (state.is(Blocks.SHULKER_BOX) || state.is(Blocks.WHITE_SHULKER_BOX)
                || state.is(Blocks.ORANGE_SHULKER_BOX) || state.is(Blocks.MAGENTA_SHULKER_BOX)
                || state.is(Blocks.LIGHT_BLUE_SHULKER_BOX) || state.is(Blocks.YELLOW_SHULKER_BOX)
                || state.is(Blocks.LIME_SHULKER_BOX) || state.is(Blocks.PINK_SHULKER_BOX)
                || state.is(Blocks.GRAY_SHULKER_BOX) || state.is(Blocks.LIGHT_GRAY_SHULKER_BOX)
                || state.is(Blocks.CYAN_SHULKER_BOX) || state.is(Blocks.PURPLE_SHULKER_BOX)
                || state.is(Blocks.BLUE_SHULKER_BOX) || state.is(Blocks.BROWN_SHULKER_BOX)
                || state.is(Blocks.GREEN_SHULKER_BOX) || state.is(Blocks.RED_SHULKER_BOX)
                || state.is(Blocks.BLACK_SHULKER_BOX)) {
                shulkerCount++;
                foundList.add(new Found("Shulker Box", pos));
            }

            // Smoker
            if (state.is(Blocks.SMOKER)) {
                smokerCount++;
            }

            // Kelp growth check
            if (state.is(Blocks.KELP) && module.kelpGrow.get()) {
                if (module.countKelpColumn(level, pos)) {
                    kelpBlocks++;
                    kelpPos = pos;
                }
            }

            // Vine growth check
            if (state.is(Blocks.VINE) && module.vineGrow.get()) {
                if (module.countVineColumn(level, pos)) {
                    foundList.add(new Found("Vine Growth", pos));
                }
            }

            // Trial chamber blocks
            if (state.is(Blocks.TRIAL_SPAWNER)) {
                isTrialChamberChunk = true;
                foundList.add(new Found("Trial Spawner", pos));
            }

            // Block entity scanning limit
            if (level.getBlockEntity(pos) != null) {
                blockEntitiesScanned++;
            }
        }

        /**
         * Convert scan results to a Detection object.
         */
        Detection toDetection() {
            // Check trial chamber
            if (!trialChamberChecked && isSuspiciousTerrain(level, chunk)) {
                isTrialChamberChunk = true;
                trialChamberChecked = true;
            }

            // Check player base proximity
            hasPlayerBase = isPlayerBaseNear(level, new BlockPos(
                (minX + maxX) / 2, minY + (maxY - minY) / 2, (minZ + maxZ) / 2
            ));

            return new Detection(new ArrayList<>(foundList));
        }
    }
}