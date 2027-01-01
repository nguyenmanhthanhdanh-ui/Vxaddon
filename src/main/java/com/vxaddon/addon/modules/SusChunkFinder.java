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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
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
      this.feedbackSound = var10001.add(((BoolSetting.Builder)var10002.visible(() -> this.this.chatFeedback.get())).build());
      this.alertSuspiciousChunk = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("alert-suspicious-chunk")).defaultValue(true)).build());
      var10001 = this.sgGeneral;
      IntSetting.Builder var14 = ((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("alert-cooldown")).defaultValue(4000)).min(500).max(30000).sliderMin(500).sliderMax(10000);
      var10003 = this.alertSuspiciousChunk;
      Objects.requireNonNull(var10003);
      this.alertCooldown = var10001.add(((IntSetting.Builder)var14.visible(() -> this.this.alertSuspiciousChunk.get())).build());
      this.ignoreTrialChamber = this.sgGeneral.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("ignore-trial-chamber")).defaultValue(true)).description("Bỏ qua block sus nếu nằm trong Trial Chamber (không có base player)")).build());
      var10001 = this.sgGeneral;
      var14 = (IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("trial-chamber-radius")).defaultValue(16)).min(8).max(48).sliderMin(8).sliderMax(48).description("Bán kính coi là 'trong' Trial Chamber (block)");
      var10003 = this.ignoreTrialChamber;
      Objects.requireNonNull(var10003);
      this.trialChamberRadius = var10001.add(((IntSetting.Builder)var14.visible(() -> this.this.ignoreTrialChamber.get())).build());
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
      this.deepMinY = var10001.add(((IntSetting.Builder)var14.visible(() -> this.this.deepScan.get())).build());
      var10001 = this.sgDeep;
      var14 = ((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("deep-max-y")).defaultValue(320)).min(-64).max(320).sliderMin(-64).sliderMax(320);
      var10003 = this.deepScan;
      Objects.requireNonNull(var10003);
      this.deepMaxY = var10001.add(((IntSetting.Builder)var14.visible(() -> this.this.deepScan.get())).build());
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
      this.teleportThreshold = var10001.add(((IntSetting.Builder)var14.visible(() -> this.this.playerDebug.get())).build());
      var10001 = this.sgDebug;
      BoolSetting.Builder var19 = (BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("detect-logout")).defaultValue(true);
      var10003 = this.playerDebug;
      Objects.requireNonNull(var10003);
      this.debugLogout = var10001.add(((BoolSetting.Builder)var19.visible(() -> this.this.playerDebug.get())).build());
      var10001 = this.sgDebug;
      var19 = (BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("detect-login")).defaultValue(true);
      var10003 = this.playerDebug;
      Objects.requireNonNull(var10003);
      this.debugLogin = var10001.add(((BoolSetting.Builder)var19.visible(() -> this.this.playerDebug.get())).build());
      var10001 = this.sgDebug;
      var19 = (BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("detect-teleport")).defaultValue(true);
      var10003 = this.playerDebug;
      Objects.requireNonNull(var10003);
      this.debugTeleport = var10001.add(((BoolSetting.Builder)var19.visible(() -> this.this.playerDebug.get())).build());
      var10001 = this.sgDebug;
      var19 = (BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("debug-chat")).defaultValue(true);
      var10003 = this.playerDebug;
      Objects.requireNonNull(var10003);
      this.debugChat = var10001.add(((BoolSetting.Builder)var19.visible(() -> this.this.playerDebug.get())).build());
      var10001 = this.sgDebug;
      IntSetting.Builder var23 = (IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("debug-chunk-expire-ms")).defaultValue(120000)).min(5000).max(600000).sliderMin(5000).sliderMax(300000).description("Chunk đánh dấu hết hạn sau (ms)");
      var10003 = this.playerDebug;
      Objects.requireNonNull(var10003);
      this.debugChunkExpire = var10001.add(((IntSetting.Builder)var23.visible(() -> this.this.playerDebug.get())).build());
      this.showChunk = this.sgRender.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("show-chunk")).defaultValue(true)).build());
      var10001 = this.sgRender;
      var23 = ((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("show-chunk-height")).defaultValue(100)).min(-64).max(320).sliderMin(-64).sliderMax(320);
      var10003 = this.showChunk;
      Objects.requireNonNull(var10003);
      this.showChunkHeight = var10001.add(((IntSetting.Builder)var23.visible(() -> this.this.showChunk.get())).build());
      this.tracers = this.sgRender.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("tracers")).defaultValue(true)).build());
      var10001 = this.sgRender;
      EnumSetting.Builder var25 = (EnumSetting.Builder)((EnumSetting.Builder)(new EnumSetting.Builder()).name("shape-mode")).defaultValue(ShapeMode.Both);
      var10003 = this.showChunk;
      Objects.requireNonNull(var10003);
      this.shapeMode = var10001.add(((EnumSetting.Builder)var25.visible(() -> this.this.showChunk.get())).build());
      var10001 = this.sgRender;
      IntSetting.Builder var26 = ((IntSetting.Builder)((IntSetting.Builder)(new IntSetting.Builder()).name("fill-opacity")).defaultValue(35)).min(0).max(255).sliderMin(0).sliderMax(255);
      var10003 = this.showChunk;
      Objects.requireNonNull(var10003);
      this.opacity = var10001.add(((IntSetting.Builder)var26.visible(() -> this.this.showChunk.get())).build());
      this.color = this.sgRender.add(((ColorSetting.Builder)((ColorSetting.Builder)(new ColorSetting.Builder()).name("sus-color")).defaultValue(new SettingColor(255, 64, 220)).description("Màu chunk nghi ngờ (mặc định hồng tím)")).build());
      this.debugColor = this.sgRender.add(((ColorSetting.Builder)((ColorSetting.Builder)(new ColorSetting.Builder()).name("debug-color")).defaultValue(new SettingColor(220, 100, 255)).description("Màu chunk player debug")).build());
      this.showDebugChunks = this.sgRender.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("show-debug-chunks")).defaultValue(true)).build());
      this.debugTracers = this.sgRender.add(((BoolSetting.Builder)((BoolSetting.Builder)(new BoolSetting.Builder()).name("debug-tracers")).defaultValue(true)).build());
      this.cache = new HashMap();
      this.scannedChunks = new HashSet();
      this.scanQueue = new ArrayList();
      this.queuedChunks = new HashSet();
      this.alertTimes = new HashMap();
      this.alertedChunks = new HashSet();
      this.knownPlayers = new HashMap();
      this.lastChunk = new HashMap();
      this.lastPos = new HashMap();
      this.debugChunks = new HashMap();
      this.lastSettingsHash = Integer.MIN_VALUE;
      this.lastScanTick = 0L;
      this.activeTasks = 0;
   }

   public void onActivate() {
      this.clearAllData();
      this.lastLevel = null;
      this.lastSettingsHash = Integer.MIN_VALUE;
   }

   public void onDeactivate() {
      this.clearAllData();
   }

   private void clearAllData() {
      this.cache.clear();
      this.scannedChunks.clear();
      this.scanQueue.clear();
      this.queuedChunks.clear();
      this.alertTimes.clear();
      this.alertedChunks.clear();
      this.activeTasks = 0;
      this.knownPlayers.clear();
      this.lastChunk.clear();
      this.lastPos.clear();
      this.debugChunks.clear();
   }

   private int getScanSettingsHash() {
      return Objects.hash(new Object[]{this.amethyst.get(), this.buddingAmethyst.get(), this.beeNest.get(), this.kelp.get(), this.vine.get(), this.spawner.get(), this.suspiciousTerrain.get(), this.sensitivity.get(), this.deepScan.get(), this.deepMinY.get(), this.deepMaxY.get(), this.minBlockY.get(), this.minKelp.get(), this.minVine.get(), this.blockEntityScan.get(), this.minEnderChest.get(), this.minChest.get(), this.minShulker.get(), this.minSmoker.get(), this.ignoreTrialChamber.get(), this.trialChamberRadius.get()});
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      if (this.mc.player != null && this.mc.level != null) {
         if (this.lastLevel != this.mc.level) {
            this.clearAllData();
            this.lastLevel = this.mc.level;
            this.lastSettingsHash = Integer.MIN_VALUE;
         }

         int settingsHash = this.getScanSettingsHash();
         if (settingsHash != this.lastSettingsHash) {
            this.clearAllData();
            this.lastSettingsHash = settingsHash;
         }

         if ((Boolean)this.playerDebug.get()) {
            this.tickPlayerDebug();
         }

         long now = System.currentTimeMillis();
         long delay = (long)(Integer)this.bypassDelayMs.get();
         if (delay > 0L) {
            long jitter = (Integer)this.jitterMs.get() > 0 ? (long)(Math.random() * (double)(Integer)this.jitterMs.get()) : 0L;
            if (now - this.lastScanTick < delay + jitter) {
               return;
            }
         }

         this.lastScanTick = now;
         ChunkPos playerChunk = new ChunkPos(this.mc.player.blockPosition());
         this.removeChunksOutsideRange(playerChunk);
         this.removeUnloadedChunks();
         this.queueNearbyChunks(playerChunk);
         this.scanLoadedChunks(playerChunk);
         this.pruneDebugChunks();
      }
   }

   private void tickPlayerDebug() {
      if (this.mc.getConnection() != null) {
         Set<UUID> present = new HashSet();
         Map<UUID, String> names = new HashMap();

         for(PlayerInfo info : this.mc.getConnection().getOnlinePlayers()) {
            Object profile = info.getProfile();
            UUID id = this.profileId(profile);
            String name = this.profileName(profile);
            if (id != null) {
               present.add(id);
               names.put(id, name);
            }
         }

         if ((Boolean)this.debugLogin.get()) {
            for(UUID id : present) {
               if (!this.knownPlayers.containsKey(id)) {
                  String name = (String)names.get(id);
                  Player p = this.findPlayer(id);
                  if (p != null && p != this.mc.player) {
                     ChunkPos c = new ChunkPos(p.blockPosition());
                     this.markDebugChunk(c, name, "LOGIN");
                     if ((Boolean)this.debugChat.get()) {
                        this.info("§d[Debug] §f%s §aLOGIN §7@ §f[%d, %d]", new Object[]{name, c.x, c.z});
                     }
                  }

                  this.knownPlayers.put(id, name);
               }
            }
         }

         if ((Boolean)this.debugLogout.get()) {
            Set<UUID> gone = new HashSet(this.knownPlayers.keySet());
            gone.removeAll(present);

            for(UUID id : gone) {
               String name = (String)this.knownPlayers.get(id);
               ChunkPos lastC = (ChunkPos)this.lastChunk.get(id);
               if (lastC != null) {
                  this.markDebugChunk(lastC, name, "LOGOUT");
                  if ((Boolean)this.debugChat.get()) {
                     this.info("§d[Debug] §f%s §cLOGOUT §7from §f[%d, %d]", new Object[]{name, lastC.x, lastC.z});
                  }
               }

               this.knownPlayers.remove(id);
               this.lastChunk.remove(id);
               this.lastPos.remove(id);
            }
         }

         if ((Boolean)this.debugTeleport.get()) {
            int thresh = (Integer)this.teleportThreshold.get();

            for(Player p : this.mc.level.players()) {
               if (p != this.mc.player) {
                  UUID id = p.getUUID();
                  Vec3 cur = p.position();
                  Vec3 prev = (Vec3)this.lastPos.get(id);
                  ChunkPos curChunk = new ChunkPos(p.blockPosition());
                  if (prev != null) {
                     double d = cur.distanceToSqr(prev);
                     if (d >= (double)thresh) {
                        ChunkPos prevChunk = (ChunkPos)this.lastChunk.get(id);
                        boolean jumpedChunk = prevChunk == null || prevChunk.x != curChunk.x || prevChunk.z != curChunk.z;
                        if (jumpedChunk) {
                           String name = p.getDisplayName().getString();
                           String type = this.classifyTeleport(prev, cur, d);
                           this.markDebugChunk(curChunk, name, type + " (" + (int)d + "b)");
                           if ((Boolean)this.debugChat.get()) {
                              this.info("§d[Debug] §f%s §e%s §7→ §f[%d, %d]", new Object[]{name, type, curChunk.x, curChunk.z});
                           }
                        }
                     }
                  }

                  this.lastPos.put(id, cur);
                  this.lastChunk.put(id, curChunk);
                  this.knownPlayers.putIfAbsent(id, p.getDisplayName().getString());
               }
            }
         }

      }
   }

   private UUID profileId(Object profile) {
      if (profile == null) {
         return null;
      } else {
         try {
            Method m = profile.getClass().getMethod("id");
            Object r = m.invoke(profile);
            if (r instanceof UUID) {
               UUID u = (UUID)r;
               return u;
            }
         } catch (Throwable var6) {
         }

         try {
            Method m = profile.getClass().getMethod("getId");
            Object r = m.invoke(profile);
            if (r instanceof UUID) {
               UUID u = (UUID)r;
               return u;
            }
         } catch (Throwable var5) {
         }

         return null;
      }
   }

   private String profileName(Object profile) {
      if (profile == null) {
         return "?";
      } else {
         try {
            Method m = profile.getClass().getMethod("name");
            Object r = m.invoke(profile);
            if (r instanceof String) {
               String s = (String)r;
               return s;
            }
         } catch (Throwable var6) {
         }

         try {
            Method m = profile.getClass().getMethod("getName");
            Object r = m.invoke(profile);
            if (r instanceof String) {
               String s = (String)r;
               return s;
            }
         } catch (Throwable var5) {
         }

         return "?";
      }
   }

   private String classifyTeleport(Vec3 from, Vec3 to, double dist) {
      double dy = to.y - from.y;
      if (Math.abs(dy) > (double)30.0F) {
         return "TP/Y";
      } else if (dist > (double)500.0F) {
         return "RTP";
      } else {
         return dist > (double)100.0F ? "TPA/HOME" : "TP";
      }
   }

   private Player findPlayer(UUID id) {
      if (this.mc.level == null) {
         return null;
      } else {
         for(Player p : this.mc.level.players()) {
            if (p.getUUID().equals(id)) {
               return p;
            }
         }

         return null;
      }
   }

   private void markDebugChunk(ChunkPos chunk, String player, String reason) {
      DebugHit hit = (DebugHit)this.debugChunks.get(chunk);
      long now = System.currentTimeMillis();
      if (hit == null) {
         hit = new DebugHit(chunk);
         this.debugChunks.put(chunk, hit);
      }

      hit.hits.add(reason);
      hit.players.add(player);
      if (hit.hits.size() > 8) {
         hit.hits.remove(0);
      }

      hit.lastSeen = now;
      ++hit.count;
   }

   private void pruneDebugChunks() {
      long now = System.currentTimeMillis();
      long expire = (long)(Integer)this.debugChunkExpire.get();
      this.debugChunks.entrySet().removeIf((e) -> now - ((DebugHit)e.getValue()).lastSeen > expire);
   }

   private boolean isWithinRange(ChunkPos chunk, ChunkPos center) {
      int range = (Integer)this.distance.get();
      return Math.abs(chunk.x - center.x) <= range && Math.abs(chunk.z - center.z) <= range;
   }

   private long getChunkDistanceSquared(ChunkPos a, ChunkPos b) {
      long dx = (long)a.x - (long)b.x;
      long dz = (long)a.z - (long)b.z;
      return dx * dx + dz * dz;
   }

   private void removeChunksOutsideRange(ChunkPos center) {
      this.cache.keySet().removeIf((chunk) -> !this.isWithinRange(chunk, center));
      this.scannedChunks.removeIf((chunk) -> !this.isWithinRange(chunk, center));
      this.scanQueue.removeIf((taskx) -> !this.isWithinRange(taskx.chunk, center));
      this.queuedChunks.clear();

      for(ScanTask task : this.scanQueue) {
         this.queuedChunks.add(task.chunk);
      }

   }

   private void removeUnloadedChunks() {
      this.cache.keySet().removeIf((chunk) -> !this.isChunkLoaded(chunk));
      this.scannedChunks.removeIf((chunk) -> !this.isChunkLoaded(chunk));
      this.scanQueue.removeIf((taskx) -> !this.isChunkLoaded(taskx.chunk));
      this.queuedChunks.clear();

      for(ScanTask task : this.scanQueue) {
         this.queuedChunks.add(task.chunk);
      }

   }

   private void queueNearbyChunks(ChunkPos center) {
      int range = (Integer)this.distance.get();
      List<ChunkPos> candidates = new ArrayList();

      for(int x = -range; x <= range; ++x) {
         for(int z = -range; z <= range; ++z) {
            ChunkPos pos = new ChunkPos(center.x + x, center.z + z);
            if (!this.scannedChunks.contains(pos) && !this.queuedChunks.contains(pos) && this.isChunkLoaded(pos) && (!(Boolean)this.strictLoaded.get() || this.isChunkFullyLoaded(pos)) && (!(Boolean)this.skipUnvisitedChunks.get() || this.isChunkVisited(pos))) {
               candidates.add(pos);
            }
         }
      }

      candidates.sort(Comparator.comparingLong((posx) -> this.getChunkDistanceSquared(posx, center)));

      for(ChunkPos pos : candidates) {
         if (!this.scannedChunks.contains(pos) && !this.queuedChunks.contains(pos)) {
            int minY = (Boolean)this.deepScan.get() ? (Integer)this.deepMinY.get() : this.mc.level.getMinY();
            int maxY = (Boolean)this.deepScan.get() ? (Integer)this.deepMaxY.get() : this.mc.level.getMaxY();
            this.scanQueue.add(new ScanTask(pos, minY, maxY));
            this.queuedChunks.add(pos);
         }
      }

   }

   private boolean isChunkLoaded(ChunkPos pos) {
      return this.mc.level == null ? false : this.mc.level.getChunkSource().hasChunk(pos.x, pos.z);
   }

   private boolean isChunkFullyLoaded(ChunkPos pos) {
      return this.mc.level == null ? false : this.mc.level.getChunkSource().hasChunk(pos.x, pos.z);
   }

   private boolean isChunkVisited(ChunkPos pos) {
      if (this.mc.level != null && this.mc.player != null) {
         ChunkPos pc = new ChunkPos(this.mc.player.blockPosition());
         int dist = Math.max(Math.abs(pos.x - pc.x), Math.abs(pos.z - pc.z));
         return dist <= (Integer)this.mc.options.renderDistance().get() + 1;
      } else {
         return false;
      }
   }

   private void scanLoadedChunks(ChunkPos playerChunk) {
      int budget = (Integer)this.scanSpeed.get();
      int maxActive = (Integer)this.maxActivePerTick.get();
      this.scanQueue.sort(Comparator.comparingLong((taskx) -> this.getChunkDistanceSquared(taskx.chunk, playerChunk)));
      this.activeTasks = 0;

      while(budget > 0 && !this.scanQueue.isEmpty() && this.activeTasks < maxActive) {
         ScanTask task = (ScanTask)this.scanQueue.remove(0);
         ++this.activeTasks;
         if (!this.isChunkLoaded(task.chunk)) {
            this.queuedChunks.remove(task.chunk);
            this.cache.remove(task.chunk);
            this.scannedChunks.remove(task.chunk);
         } else {
            int processed;
            for(processed = 0; !task.finished() && processed < budget; ++processed) {
               BlockPos pos = task.nextPosition();
               if (pos != null && pos.getY() >= (Integer)this.minBlockY.get()) {
                  this.checkBlock(task, pos);
               }
            }

            budget -= processed;
            if (!task.finished()) {
               this.scanQueue.add(task);
               break;
            }

            Detection detection = task.finish((Integer)this.sensitivity.get(), (Integer)this.minKelp.get(), (Integer)this.minVine.get(), (Integer)this.minEnderChest.get(), (Integer)this.minChest.get(), (Integer)this.minShulker.get(), (Integer)this.minSmoker.get());
            if (!detection.found.isEmpty()) {
               this.cache.put(task.chunk, detection);
               this.sendFeedback(detection, task.chunk);
            } else {
               this.cache.remove(task.chunk);
            }

            this.scannedChunks.add(task.chunk);
            this.queuedChunks.remove(task.chunk);
         }
      }

   }

   private void checkBlock(ScanTask task, BlockPos pos) {
      BlockState state = this.mc.level.getBlockState(pos);
      if (!(Boolean)this.skipAirQuick.get() || !state.isAir()) {
         if ((Boolean)this.ignoreTrialChamber.get() && !task.trialChamberChecked) {
            task.trialChamberChecked = true;
            task.isTrialChamberChunk = this.isInsideTrialChamber(pos);
         }

         if ((Boolean)this.ignoreTrialChamber.get() && task.isTrialChamberChunk && !task.hasPlayerBase) {
            task.hasPlayerBase = this.isPlayerBaseNear(pos);
         }

         if (!(Boolean)this.ignoreTrialChamber.get() || !task.isTrialChamberChunk || task.hasPlayerBase) {
            if ((Boolean)this.amethyst.get() && state.is(Blocks.AMETHYST_CLUSTER)) {
               task.add("Amethyst", pos);
            }

            if ((Boolean)this.buddingAmethyst.get() && state.is(Blocks.BUDDING_AMETHYST)) {
               task.add("Budding Amethyst", pos);
            }

            if ((Boolean)this.beeNest.get() && (state.is(Blocks.BEE_NEST) || state.is(Blocks.BEEHIVE))) {
               int honey = (Integer)state.getValue(BeehiveBlock.HONEY_LEVEL);
               if (honey >= 5) {
                  task.add("Bee Nest", pos);
               }
            }

            if ((Boolean)this.kelp.get() && (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT))) {
               BlockState above = this.mc.level.getBlockState(pos.above());
               if (!above.is(Blocks.KELP) && !above.is(Blocks.KELP_PLANT)) {
                  int columnLen = this.countKelpColumn(pos);
                  task.addKelpColumn(columnLen);
                  task.setKelpPos(pos);
               }
            }

            if ((Boolean)this.vine.get() && state.is(Blocks.VINE)) {
               BlockState above = this.mc.level.getBlockState(pos.above());
               if (!above.is(Blocks.VINE)) {
                  int columnLen = this.countVineColumn(pos);
                  if (columnLen >= (Integer)this.minVine.get()) {
                     task.add("Long Vine", pos);
                  }
               }
            }

            if ((Boolean)this.spawner.get() && state.is(Blocks.SPAWNER)) {
               task.add("Spawner", pos);
            }

            if ((Boolean)this.suspiciousTerrain.get() && this.isSuspiciousTerrain(state)) {
               task.add("Suspicious Terrain", pos);
            }

            if ((Boolean)this.blockEntityScan.get() && !task.blockEntitiesScanned && task.isAtChunkOrigin(pos)) {
               this.scanBlockEntitiesInChunk(task);
            }

         }
      }
   }

   private void scanBlockEntitiesInChunk(ScanTask task) {
      if (!task.blockEntitiesScanned) {
         task.blockEntitiesScanned = true;
         ChunkPos cp = task.chunk;
         LevelChunk chunk = this.mc.level.getChunkSource().getChunk(cp.x, cp.z, false);
         if (chunk != null) {
            for(BlockEntity be : chunk.getBlockEntities().values()) {
               BlockPos pos = be.getBlockPos();
               int y = pos.getY();
               if (y >= task.minY && y < task.maxY && y >= (Integer)this.minBlockY.get() && (!(Boolean)this.ignoreTrialChamber.get() || !task.isTrialChamberChunk || task.hasPlayerBase)) {
                  if (be instanceof SpawnerBlockEntity) {
                     ++task.enderChestCount;
                     task.enderChestPos = pos;
                  } else if (be instanceof ShulkerBoxBlockEntity) {
                     ++task.shulkerCount;
                     task.shulkerPos = pos;
                  } else if (be instanceof ChestBlockEntity) {
                     ++task.chestCount;
                     if (task.chestPos == null) {
                        task.chestPos = pos;
                     }
                  } else if (be instanceof FurnaceBlockEntity && this.mc.level.getBlockState(pos).is(Blocks.SMOKER)) {
                     ++task.smokerCount;
                     if (task.smokerPos == null) {
                        task.smokerPos = pos;
                     }
                  }
               }
            }

         }
      }
   }

   private int countKelpColumn(BlockPos topPos) {
      int len = 0;
      BlockPos cur = topPos;

      for(int guard = 0; guard < 512; ++guard) {
         BlockState s = this.mc.level.getBlockState(cur);
         if (!s.is(Blocks.KELP) && !s.is(Blocks.KELP_PLANT)) {
            break;
         }

         ++len;
         cur = cur.below();
      }

      return len;
   }

   private int countVineColumn(BlockPos topPos) {
      int len = 0;
      BlockPos cur = topPos;

      for(int guard = 0; guard < 512; ++guard) {
         BlockState s = this.mc.level.getBlockState(cur);
         if (!s.is(Blocks.VINE)) {
            break;
         }

         ++len;
         cur = cur.below();
      }

      return len;
   }

   private boolean isSuspiciousTerrain(BlockState state) {
      return state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE) || state.is(Blocks.STONE_BRICKS) || state.is(Blocks.CRACKED_STONE_BRICKS) || state.is(Blocks.MOSSY_STONE_BRICKS) || state.is(Blocks.OAK_PLANKS) || state.is(Blocks.SPRUCE_PLANKS) || state.is(Blocks.BIRCH_PLANKS) || state.is(Blocks.JUNGLE_PLANKS) || state.is(Blocks.ACACIA_PLANKS) || state.is(Blocks.DARK_OAK_PLANKS) || state.is(Blocks.MANGROVE_PLANKS) || state.is(Blocks.CHERRY_PLANKS) || state.is(Blocks.BAMBOO_PLANKS) || state.is(Blocks.GLASS) || state.is(Blocks.TORCH) || state.is(Blocks.LANTERN) || state.is(Blocks.LADDER) || state.is(Blocks.IRON_BARS) || state.is(Blocks.RAIL) || state.is(Blocks.POWERED_RAIL);
   }

   private boolean isInsideTrialChamber(BlockPos pos) {
      if (!(Boolean)this.ignoreTrialChamber.get()) {
         return false;
      } else {
         int r = (Integer)this.trialChamberRadius.get();
         BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

         for(int dx = -r; dx <= r; dx += 4) {
            for(int dz = -r; dz <= r; dz += 4) {
               for(int dy = -8; dy <= 8; dy += 4) {
                  m.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                  BlockState s = this.mc.level.getBlockState(m);
                  if (s.is(Blocks.TRIAL_SPAWNER) || s.is(Blocks.VAULT)) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   private boolean isPlayerBaseNear(BlockPos pos) {
      int r = 16;
      List<Block> hints = new ArrayList();
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

      for(int dx = -r; dx <= r; dx += 3) {
         for(int dz = -r; dz <= r; dz += 3) {
            for(int dy = -6; dy <= 6; dy += 3) {
               m.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
               BlockState s = this.mc.level.getBlockState(m);
               if (s.is(Blocks.CRAFTING_TABLE) || s.is(Blocks.FURNACE) || s.is(Blocks.BLAST_FURNACE) || s.is(Blocks.SMOKER) || s.is(Blocks.ANVIL) || s.is(Blocks.ENCHANTING_TABLE) || s.is(Blocks.BREWING_STAND) || s.is(Blocks.IRON_DOOR) || s.is(Blocks.OAK_DOOR) || s.is(Blocks.SPRUCE_DOOR) || s.is(Blocks.OAK_PLANKS) || s.is(Blocks.SPRUCE_PLANKS) || s.is(Blocks.STONE_BRICKS) || s.is(Blocks.BARREL) || s.is(Blocks.FLETCHING_TABLE) || s.is(Blocks.CARTOGRAPHY_TABLE) || s.is(Blocks.LOOM) || s.is(Blocks.SMITHING_TABLE) || s.is(Blocks.LECTERN) || s.is(Blocks.COMPOSTER)) {
                  hints.add(s.getBlock());
                  if (hints.size() >= 2) {
                     return true;
                  }
               }
            }
         }
      }

      if (hints.size() == 1) {
         Block b = (Block)hints.get(0);
         if (b == Blocks.CRAFTING_TABLE || b == Blocks.FURNACE || b == Blocks.BLAST_FURNACE || b == Blocks.SMOKER || b == Blocks.ANVIL || b == Blocks.ENCHANTING_TABLE || b == Blocks.BREWING_STAND || b == Blocks.BARREL || b == Blocks.SMITHING_TABLE) {
            return true;
         }
      }

      return false;
   }

   private void sendFeedback(Detection detection, ChunkPos chunk) {
      if (!detection.found.isEmpty()) {
         Found anchor = (Found)detection.found.get(0);
         ChunkPos realChunk = new ChunkPos(anchor.pos);
         if (this.alertedChunks.add(realChunk)) {
            if ((Boolean)this.chatFeedback.get()) {
               this.info("§d[Vx SusChunkFinder] §fSusChunkFinder §fX: %d Y: %d Z: %d", new Object[]{anchor.pos.getX(), anchor.pos.getY(), anchor.pos.getZ()});
               if ((Boolean)this.feedbackSound.get() && this.mc.player != null) {
                  this.mc.player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), 0.8F, 1.4F);
               }

            }
         }
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         ChunkPos playerChunk = new ChunkPos(this.mc.player.blockPosition());
         Vec3 camera = this.cameraPos();
         SettingColor base = (SettingColor)this.color.get();
         SettingColor fill = new SettingColor(base.r, base.g, base.b, (Integer)this.opacity.get());

         for(Map.Entry<ChunkPos, Detection> entry : this.cache.entrySet()) {
            Detection det = (Detection)entry.getValue();
            if (!det.found.isEmpty()) {
               BlockPos anchor = ((Found)det.found.get(0)).pos;
               ChunkPos chunk = new ChunkPos(anchor);
               if (this.isWithinRange(chunk, playerChunk) && this.isChunkLoaded(chunk)) {
                  int x = chunk.getMinBlockX();
                  int z = chunk.getMinBlockZ();
                  int y = (Integer)this.showChunkHeight.get();
                  if ((Boolean)this.showChunk.get()) {
                     event.renderer.box((double)x, (double)y, (double)z, (double)(x + 16), (double)y + 0.02, (double)(z + 16), fill, base, (ShapeMode)this.shapeMode.get(), 0);
                  }

                  if ((Boolean)this.tracers.get()) {
                     event.renderer.line(camera.x, camera.y, camera.z, (double)(x + 8), (double)y, (double)(z + 8), base);
                  }
               }
            }
         }

         if ((Boolean)this.playerDebug.get() && (Boolean)this.showDebugChunks.get()) {
            SettingColor dBase = (SettingColor)this.debugColor.get();
            SettingColor dFill = new SettingColor(dBase.r, dBase.g, dBase.b, (Integer)this.opacity.get());

            for(Map.Entry<ChunkPos, DebugHit> e : this.debugChunks.entrySet()) {
               ChunkPos c = (ChunkPos)e.getKey();
               int x = c.getMinBlockX();
               int z = c.getMinBlockZ();
               int y = (Integer)this.showChunkHeight.get();
               if ((Boolean)this.showChunk.get()) {
                  event.renderer.box((double)x, (double)y, (double)z, (double)(x + 16), (double)y + 0.05, (double)(z + 16), dFill, dBase, (ShapeMode)this.shapeMode.get(), 0);
               }

               if ((Boolean)this.debugTracers.get()) {
                  event.renderer.line(camera.x, camera.y, camera.z, (double)(x + 8), (double)y, (double)(z + 8), dBase);
               }
            }
         }

      }
   }

   private Vec3 cameraPos() {
      Camera cam = this.mc.gameRenderer.getMainCamera();

      try {
         Method m = cam.getClass().getMethod("getPos");
         Object r = m.invoke(cam);
         if (r instanceof Vec3 v) {
            return v;
         }
      } catch (Throwable var6) {
      }

      try {
         Method m = cam.getClass().getMethod("getPosition");
         Object r = m.invoke(cam);
         if (r instanceof Vec3 v) {
            return v;
         }
      } catch (Throwable var5) {
      }

      return this.mc.player != null ? this.mc.player.position() : Vec3.ZERO;
   }

   private static class Found {
      private final String name;
      private final BlockPos pos;
      private Found(String name, BlockPos pos) {
         this.name = name;
         this.pos = pos.immutable();
      }
   }

   private static class Detection {
      private final List<Found> found = new ArrayList<>();
      private String summary() {
         Map<String, Integer> counts = new java.util.LinkedHashMap<>();
         for (Found item : this.found) counts.merge(item.name, 1, Integer::sum);
         StringBuilder result = new StringBuilder();
         for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (result.length() > 0) result.append(",");
            result.append(entry.getKey());
            if (entry.getValue() > 1) result.append(" x").append(entry.getValue());
         }
         return result.toString();
      }
   }

   private static class ScanTask {
      private final ChunkPos chunk;
      private final int minY, maxY;
      private int index;
      private final Map<String, Integer> counts = new java.util.LinkedHashMap<>();
      private final Map<String, BlockPos> positions = new java.util.LinkedHashMap<>();
      private int kelpBlocks;
      private BlockPos kelpPos;
      boolean blockEntitiesScanned;
      int enderChestCount, chestCount, shulkerCount, smokerCount;
      BlockPos enderChestPos, chestPos, shulkerPos, smokerPos;
      boolean trialChamberChecked, isTrialChamberChunk, hasPlayerBase;

      private ScanTask(ChunkPos chunk, int minY, int maxY) {
         this.chunk = chunk;
         this.minY = minY;
         this.maxY = maxY;
      }

      private boolean isAtChunkOrigin(BlockPos pos) {
         return pos.getX() == this.chunk.getMinBlockX()
            && pos.getZ() == this.chunk.getMinBlockZ()
            && pos.getY() == this.minY;
      }

      private boolean finished() {
         return this.index >= 256 * (this.maxY - this.minY);
      }

      private BlockPos nextPosition() {
         if (this.finished()) return null;
         int yOffset = this.index / 256;
         int column = this.index % 256;
         int localX = column % 16;
         int localZ = column / 16;
         int y = this.minY + yOffset;
         this.index++;
         return new BlockPos(this.chunk.getMinBlockX() + localX, y,
            this.chunk.getMinBlockZ() + localZ);
      }

      private void add(String name, BlockPos pos) {
         this.counts.merge(name, 1, Integer::sum);
         this.positions.putIfAbsent(name, pos.immutable());
      }

      private void addKelpColumn(int amount) { this.kelpBlocks += amount; }

      private void setKelpPos(BlockPos pos) {
         if (this.kelpPos == null) this.kelpPos = pos.immutable();
      }

      private Detection finish(int sensitivity, int minKelp, int minVine,
            int minEnderChest, int minChest, int minShulker, int minSmoker) {
         Detection detection = new Detection();
         int total = 0;

         for (Map.Entry<String, Integer> entry : this.counts.entrySet()) {
            if (!"Amethyst".equals(entry.getKey()) || entry.getValue() >= 2) {
               total += entry.getValue();
            }
         }

         if (this.kelpBlocks >= minKelp) {
            total++;
            this.counts.put("Kelp", 1);
            if (this.kelpPos == null)
               this.kelpPos = new BlockPos(this.chunk.getMinBlockX(), 0, this.chunk.getMinBlockZ());
            this.positions.putIfAbsent("Kelp", this.kelpPos);
         }
         if (this.enderChestCount >= minEnderChest) {
            total += 2;
            this.counts.put("EnderChest", 1);
            this.positions.putIfAbsent("EnderChest", this.enderChestPos != null ? this.enderChestPos :
               new BlockPos(this.chunk.getMinBlockX(), 0, this.chunk.getMinBlockZ()));
         }
         if (this.chestCount >= minChest) {
            total += 2;
            this.counts.put("Chest", 1);
            this.positions.putIfAbsent("Chest", this.chestPos != null ? this.chestPos :
               new BlockPos(this.chunk.getMinBlockX(), 0, this.chunk.getMinBlockZ()));
         }
         if (this.shulkerCount >= minShulker) {
            total += 2;
            this.counts.put("Shulker", 1);
            this.positions.putIfAbsent("Shulker", this.shulkerPos != null ? this.shulkerPos :
               new BlockPos(this.chunk.getMinBlockX(), 0, this.chunk.getMinBlockZ()));
         }
         if (this.smokerCount >= minSmoker) {
            total += 2;
            this.counts.put("Smoker", 1);
            this.positions.putIfAbsent("Smoker", this.smokerPos != null ? this.smokerPos :
               new BlockPos(this.chunk.getMinBlockX(), 0, this.chunk.getMinBlockZ()));
         }

         if (total >= sensitivity) {
            for (Map.Entry<String, Integer> entry : this.counts.entrySet()) {
               if ("Amethyst".equals(entry.getKey()) && entry.getValue() < 2) continue;
               BlockPos pos = this.positions.get(entry.getKey());
               if (pos == null) pos = new BlockPos(this.chunk.getMinBlockX(), 0, this.chunk.getMinBlockZ());
               detection.found.add(new Found(entry.getKey(), pos));
            }
         }
         return detection;
      }
   }

   private static class DebugHit {
      private final ChunkPos chunk;
      private final List<String> hits = new ArrayList<>();
      private final List<String> players = new ArrayList<>();
      private long lastSeen;
      private int count;
      private DebugHit(ChunkPos chunk) { this.chunk = chunk; }
   }

}
