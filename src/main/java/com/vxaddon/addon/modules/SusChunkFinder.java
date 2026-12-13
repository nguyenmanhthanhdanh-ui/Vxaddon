
package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.render.NametagUtils;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.sounds.SoundEvents;

import java.util.*;
import org.joml.Vector3d;

public class SusChunkFinder extends Module {
    private static final int RESCAN_INTERVAL = 100;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render");

    // Detection settings

    private final Setting<Boolean> amethyst = sgGeneral.add(
        new BoolSetting.Builder()
            .name("amethyst")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> beeNest = sgGeneral.add(
        new BoolSetting.Builder()
            .name("bee-nest")
            .defaultValue(false)
            .build()
    );

    private final Setting<Boolean> kelp = sgGeneral.add(
        new BoolSetting.Builder()
            .name("kelp")
            .defaultValue(false)
            .build()
    );

    private final Setting<Boolean> vine = sgGeneral.add(
        new BoolSetting.Builder()
            .name("vine")
            .defaultValue(true)
            .build()
    );

    private final Setting<Integer> vineLength = sgGeneral.add(
        new IntSetting.Builder()
            .name("vine-length")
            .description("Minimum connected vertical vine length.")
            .defaultValue(28)
            .min(28)
            .max(64)
            .sliderMin(3)
            .sliderMax(64)
            .visible(vine::get)
            .build()
    );

    private final Setting<Boolean> storage = sgGeneral.add(
        new BoolSetting.Builder()
            .name("storage")
            .defaultValue(false)
            .build()
    );

    private final Setting<Boolean> playerChunkEnabled = sgGeneral.add(
        new BoolSetting.Builder()
            .name("player-chunk")
            .description("Tracks repeated player arrivals in the same chunk.")
            .defaultValue(false)
            .build()
    );

    private final Setting<Integer> playerChunkThreshold = sgGeneral.add(
        new IntSetting.Builder()
            .name("player-chunk-threshold")
            .description("Number of observed arrivals required to mark a chunk.")
            .defaultValue(3)
            .min(2)
            .max(10)
            .sliderMin(2)
            .sliderMax(10)
            .visible(playerChunkEnabled::get)
            .build()
    );

    private final Setting<Integer> distance = sgGeneral.add(
        new IntSetting.Builder()
            .name("distance")
            .defaultValue(8)
            .min(1)
            .max(32)
            .sliderMin(1)
            .sliderMax(32)
            .build()
    );

    private final Setting<Integer> sensitivity = sgGeneral.add(
        new IntSetting.Builder()
            .name("sensitivity")
            .defaultValue(3)
            .min(1)
            .max(10)
            .sliderMin(1)
            .sliderMax(10)
            .build()
    );

    private final Setting<Integer> scanSpeed = sgGeneral.add(
        new IntSetting.Builder()
            .name("scan-speed")
            .defaultValue(24000)
            .min(1000)
            .max(100000)
            .sliderMin(1000)
            .sliderMax(50000)
            .build()
    );

    private final Setting<Boolean> chatFeedback = sgGeneral.add(
        new BoolSetting.Builder()
            .name("chat-feedback")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> feedbackSound = sgGeneral.add(
        new BoolSetting.Builder()
            .name("feedback-sound")
            .defaultValue(true)
            .build()
    );

    // Render settings

    private final Setting<Boolean> showChunk = sgRender.add(
        new BoolSetting.Builder()
            .name("show-chunk")
            .defaultValue(true)
            .build()
    );

    private final Setting<Integer> showChunkHeight = sgRender.add(
        new IntSetting.Builder()
            .name("show-chunk-height")
            .defaultValue(100)
            .min(-64)
            .max(320)
            .sliderMin(-64)
            .sliderMax(320)
            .visible(showChunk::get)
            .build()
    );

    private final Setting<Boolean> tracers = sgRender.add(
        new BoolSetting.Builder()
            .name("tracers")
            .defaultValue(true)
            .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(
        new EnumSetting.Builder<ShapeMode>()
            .name("shape-mode")
            .defaultValue(ShapeMode.Both)
            .visible(showChunk::get)
            .build()
    );

    private final Setting<Integer> opacity = sgRender.add(
        new IntSetting.Builder()
            .name("fill-opacity")
            .defaultValue(35)
            .min(0)
            .max(255)
            .sliderMin(0)
            .sliderMax(255)
            .visible(showChunk::get)
            .build()
    );

    private final Setting<SettingColor> color = sgRender.add(
        new ColorSetting.Builder()
            .name("color")
            .defaultValue(new SettingColor(255, 60, 60))
            .build()
    );

    // Scan data

    private final Map<ChunkPos, Detection> cache = new HashMap<>();
    private final Map<ChunkPos, Long> lastScanTime = new HashMap<>();

    private final Map<UUID, PlayerTrack> playerTracks = new HashMap<>();
    private final Map<ChunkPos, PlayerChunkData> playerChunkCache = new HashMap<>();

    private final List<ScanTask> scanQueue = new ArrayList<>();
    private final Set<ChunkPos> queuedChunks = new HashSet<>();

    private ClientLevel lastLevel;
    private int lastSettingsHash = Integer.MIN_VALUE;
    private long worldTick;
    private final Vector3d labelPos = new Vector3d();

    public SusChunkFinder() {
        super(
            VxAddon.CATEGORY,
            "sus-chunk-finder",
            "Finds suspicious chunks."
        );
    }

    @Override
    public void onActivate() {
        clearAllData();
        lastLevel = null;
        lastSettingsHash = Integer.MIN_VALUE;
        worldTick = 0;
    }

    @Override
    public void onDeactivate() {
        clearAllData();
        lastLevel = null;
    }

    private void clearAllData() {
        clearScanData();
        playerTracks.clear();
        playerChunkCache.clear();
    }

    private void clearScanData() {
        cache.clear();
        lastScanTime.clear();
        scanQueue.clear();
        queuedChunks.clear();
    }

    private int getScanSettingsHash() {
        return Objects.hash(
            amethyst.get(),
            beeNest.get(),
            kelp.get(),
            vine.get(),
            vineLength.get(),
            storage.get(),
            playerChunkEnabled.get(),
            playerChunkThreshold.get(),
            sensitivity.get()
        );
    }

    // Tick

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

        worldTick++;

        if (lastLevel != mc.level) {
            // Keep Player Chunk history across a client-world reconnect.
            clearScanData();
            lastLevel = mc.level;
        }

        int settingsHash = getScanSettingsHash();

        if (settingsHash != lastSettingsHash) {
            clearAllData();
            lastSettingsHash = settingsHash;
        }

        if (playerChunkEnabled.get()) {
            updatePlayerChunkHistory();
        }

        ChunkPos playerChunk = new ChunkPos(
            mc.player.blockPosition()
        );

        removeChunksOutsideRange(playerChunk);
        removeUnloadedChunks();
        queueNearbyChunks(playerChunk);
        scanLoadedChunks(playerChunk);
    }

    // Chunk range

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
        cache.keySet().removeIf(
            chunk -> !isWithinRange(chunk, center)
        );

        lastScanTime.keySet().removeIf(
            chunk -> !isWithinRange(chunk, center)
        );

        scanQueue.removeIf(
            task -> !isWithinRange(task.chunk, center)
        );

        rebuildQueuedChunks();
    }

    private void removeUnloadedChunks() {
        cache.keySet().removeIf(
            chunk -> !isChunkLoaded(chunk)
        );

        lastScanTime.keySet().removeIf(
            chunk -> !isChunkLoaded(chunk)
        );

        scanQueue.removeIf(
            task -> !isChunkLoaded(task.chunk)
        );

        rebuildQueuedChunks();
    }

    private void rebuildQueuedChunks() {
        queuedChunks.clear();

        for (ScanTask task : scanQueue) {
            queuedChunks.add(task.chunk);
        }
    }

    private boolean isChunkLoaded(ChunkPos pos) {
        if (mc.level == null) return false;

        return mc.level.hasChunkAt(
            new BlockPos(
                pos.getMinBlockX(),
                mc.level.getMinY(),
                pos.getMinBlockZ()
            )
        );
    }

    // Queue

    private void queueNearbyChunks(ChunkPos center) {
        int range = distance.get();

        List<ChunkPos> candidates = new ArrayList<>();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                ChunkPos pos = new ChunkPos(
                    center.x + x,
                    center.z + z
                );

                if (queuedChunks.contains(pos)) continue;
                if (!isChunkLoaded(pos)) continue;

                Long lastScan = lastScanTime.get(pos);

                if (
                    lastScan != null
                        && worldTick - lastScan < RESCAN_INTERVAL
                ) {
                    continue;
                }

                candidates.add(pos);
            }
        }

        candidates.sort(
            Comparator.comparingLong(
                pos -> getChunkDistanceSquared(pos, center)
            )
        );

        for (ChunkPos pos : candidates) {
            if (queuedChunks.contains(pos)) continue;

            scanQueue.add(
                new ScanTask(
                    pos,
                    mc.level.getMinY(),
                    mc.level.getMaxY()
                )
            );

            queuedChunks.add(pos);
        }
    }

    // Scanner

    private void scanLoadedChunks(ChunkPos playerChunk) {
        int budget = scanSpeed.get();

        scanQueue.sort(
            Comparator.comparingLong(
                task -> getChunkDistanceSquared(
                    task.chunk,
                    playerChunk
                )
            )
        );

        while (budget > 0 && !scanQueue.isEmpty()) {
            ScanTask task = scanQueue.remove(0);

            if (!isChunkLoaded(task.chunk)) {
                queuedChunks.remove(task.chunk);
                cache.remove(task.chunk);
                lastScanTime.remove(task.chunk);
                continue;
            }

            int processed = 0;

            while (!task.finished() && processed < budget) {
                BlockPos pos = task.nextPosition();

                if (pos != null) {
                    checkBlock(task, pos);
                }

                processed++;
            }

            budget -= processed;

            if (task.finished()) {
                finishScan(task);
            } else {
                scanQueue.add(task);
            }
        }
    }

    // Detection result

    private void finishScan(ScanTask task) {
        Detection previous = cache.get(task.chunk);
        Detection detection = task.finish(sensitivity.get());

        boolean kelpGrowth = kelp.get()
            && previous != null
            && detection.kelpCount > previous.kelpCount;

        if (kelpGrowth) {
            detection.found.add(
                new Found("Kelp", detection.firstKelpPos)
            );
        } else if (
            previous != null
                && previous.getFound("Kelp") != null
                && detection.kelpCount > 0
        ) {
            detection.found.add(
                previous.getFound("Kelp")
            );
        }

        List<Found> newFindings = new ArrayList<>();

        for (Found found : detection.found) {
            if (found.name.equals("Kelp")) continue;

            if (previous == null || !previous.contains(found)) {
                newFindings.add(found);
            }
        }

        cache.put(task.chunk, detection);
        lastScanTime.put(task.chunk, worldTick);
        queuedChunks.remove(task.chunk);

        if (kelpGrowth && chatFeedback.get()) {
            info(
                "Kelp grew in chunk %d, %d (%d -> %d)",
                task.chunk.x,
                task.chunk.z,
                previous.kelpCount,
                detection.kelpCount
            );

            playFeedbackSound();
        }

        if (!newFindings.isEmpty()) {
            sendFeedback(newFindings);
        }
    }

    // Block checks

    private void checkBlock(ScanTask task, BlockPos pos) {
        BlockState state = mc.level.getBlockState(pos);

        if (amethyst.get() && (
            state.is(Blocks.AMETHYST_CLUSTER)
                || state.is(Blocks.LARGE_AMETHYST_BUD)
        )) {
            task.add("Amethyst", pos);
        }

        if (
            beeNest.get()
                && (
                    state.is(Blocks.BEE_NEST)
                        || state.is(Blocks.BEEHIVE)
                )
        ) {
            int honeyLevel = state.getValue(
                BeehiveBlock.HONEY_LEVEL
            );

            if (honeyLevel == 5) {
                task.add("Bee Nest", pos);
            }
        }

        if (kelp.get() && (
            state.is(Blocks.KELP)
                || state.is(Blocks.KELP_PLANT)
        )) {
            task.addKelp(pos);
        }

        if (
            vine.get()
                && state.is(Blocks.VINE)
                && isLongVine(pos)
        ) {
            task.add("Long Vine", pos);
        }

        if (storage.get() && isStorage(state)) {
            task.add("Storage", pos);
        }

    }

    // Vine detection

    private boolean isLongVine(BlockPos pos) {
        int length = 1;
        int requiredLength = vineLength.get();

        for (int y = 1; y < requiredLength; y++) {
            BlockPos check = pos.below(y);

            if (!mc.level.getBlockState(check).is(Blocks.VINE)) {
                break;
            }

            length++;
        }

        for (int y = 1; y < requiredLength; y++) {
            BlockPos check = pos.above(y);

            if (!mc.level.getBlockState(check).is(Blocks.VINE)) {
                break;
            }

            length++;
        }

        return length >= requiredLength;
    }

    // Storage detection

    private boolean isStorage(BlockState state) {
        Block block = state.getBlock();

        return state.is(Blocks.CHEST)
            || state.is(Blocks.TRAPPED_CHEST)
            || state.is(Blocks.BARREL)
            || state.is(Blocks.ENDER_CHEST)
            || block instanceof ShulkerBoxBlock;
    }

    // Player Chunk history

    private static final long PLAYER_RETURN_GAP_MS = 5_000L;
    private static final double PLAYER_TELEPORT_DISTANCE_SQUARED = 256.0;

    private void updatePlayerChunkHistory() {
        if (mc.level == null || mc.player == null) return;

        long now = System.currentTimeMillis();

        for (Player player : mc.level.players()) {
            if (player == mc.player || player.isRemoved()) continue;

            UUID id = player.getUUID();
            ChunkPos currentChunk = new ChunkPos(player.blockPosition());
            PlayerTrack track = playerTracks.computeIfAbsent(id, ignored -> new PlayerTrack());

            boolean firstSeen = track.lastChunk == null;
            boolean changedChunk = !firstSeen && !track.lastChunk.equals(currentChunk);
            boolean returnedToSameChunk = !firstSeen
                && !changedChunk
                && now - track.lastSeenAt >= PLAYER_RETURN_GAP_MS;
            boolean sameChunkTeleport = !firstSeen
                && !changedChunk
                && track.lastPosition != null
                && track.lastPosition.distanceToSqr(player.position())
                    > PLAYER_TELEPORT_DISTANCE_SQUARED;

            if (firstSeen || changedChunk || returnedToSameChunk || sameChunkTeleport) {
                recordPlayerChunkVisit(
                    id,
                    player.getName().getString(),
                    currentChunk,
                    player.blockPosition()
                );
            }

            track.lastChunk = currentChunk;
            track.lastSeenAt = now;
            track.lastPosition = player.position();
        }
    }

    private void recordPlayerChunkVisit(
        UUID playerId,
        String playerName,
        ChunkPos chunk,
        BlockPos position
    ) {
        PlayerChunkData data = playerChunkCache.computeIfAbsent(
            chunk,
            ignored -> new PlayerChunkData()
        );
        PlayerVisit visit = data.players.computeIfAbsent(
            playerId,
            ignored -> new PlayerVisit()
        );

        visit.name = playerName;
        visit.count++;
        visit.lastPosition = position.immutable();

        if (!visit.alerted && visit.count >= playerChunkThreshold.get()) {
            visit.alerted = true;

            if (chatFeedback.get()) {
                info(
                    "Player Chunk: %s appeared %d times | Chunk %d, %d | X:%d Y:%d Z:%d",
                    playerName,
                    visit.count,
                    chunk.x,
                    chunk.z,
                    position.getX(),
                    position.getY(),
                    position.getZ()
                );
            }

            playFeedbackSound();
        }
    }

    // Feedback

    private void sendFeedback(List<Found> findings) {
        if (findings.isEmpty()) return;

        if (chatFeedback.get()) {
            for (Found found : findings) {
                info(
                    "%s: X:%d Y:%d Z:%d",
                    found.name,
                    found.pos.getX(),
                    found.pos.getY(),
                    found.pos.getZ()
                );
            }
        }

        playFeedbackSound();
    }

    private void playFeedbackSound() {
        if (!feedbackSound.get() || mc.player == null) return;

        mc.player.playSound(
            SoundEvents.NOTE_BLOCK_PLING.value(),
            0.8f,
            1.4f
        );
    }

    // Rendering

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null) return;

        SettingColor base = color.get();

        SettingColor fill = new SettingColor(
            base.r,
            base.g,
            base.b,
            opacity.get()
        );

        ChunkPos playerChunk = new ChunkPos(
            mc.player.blockPosition()
        );

        Vec3 camera = mc.gameRenderer
            .getMainCamera()
            .position();

        Set<ChunkPos> chunksToRender = new HashSet<>();

        for (Map.Entry<ChunkPos, Detection> entry : cache.entrySet()) {
            if (!entry.getValue().found.isEmpty()) {
                chunksToRender.add(entry.getKey());
            }
        }

        if (playerChunkEnabled.get()) {
            for (Map.Entry<ChunkPos, PlayerChunkData> entry : playerChunkCache.entrySet()) {
                if (entry.getValue().hasAlertedPlayer()) {
                    chunksToRender.add(entry.getKey());
                }
            }
        }

        for (ChunkPos chunk : chunksToRender) {
            if (!isWithinRange(chunk, playerChunk)) continue;
            if (!isChunkLoaded(chunk)) continue;

            int x = chunk.getMinBlockX();
            int z = chunk.getMinBlockZ();
            int y = showChunkHeight.get();

            if (showChunk.get()) {
                event.renderer.box(
                    x, y, z,
                    x + 16, y + 0.02, z + 16,
                    fill,
                    base,
                    shapeMode.get(),
                    0
                );
            }

            if (tracers.get()) {
                event.renderer.line(
                    camera.x,
                    camera.y,
                    camera.z,
                    x + 8,
                    y,
                    z + 8,
                    base
                );
            }
        }
    }

    // VX label centered over Player Chunk markers

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!playerChunkEnabled.get() || !showChunk.get()) return;
        if (mc.player == null || mc.level == null) return;

        TextRenderer text = TextRenderer.get();
        ChunkPos localChunk = new ChunkPos(mc.player.blockPosition());

        for (Map.Entry<ChunkPos, PlayerChunkData> entry : playerChunkCache.entrySet()) {
            ChunkPos chunk = entry.getKey();

            if (!entry.getValue().hasAlertedPlayer()) continue;
            if (!isWithinRange(chunk, localChunk)) continue;
            if (!isChunkLoaded(chunk)) continue;

            labelPos.set(
                chunk.getMinBlockX() + 8.0,
                showChunkHeight.get() + 0.35,
                chunk.getMinBlockZ() + 8.0
            );

            if (!NametagUtils.to2D(labelPos, 1.0)) continue;

            NametagUtils.begin(labelPos, event.drawContext);

            text.beginBig();
            text.render(
                "VX",
                -text.getWidth("VX", true) / 2,
                0,
                color.get(),
                true
            );
            text.end();

            NametagUtils.end(event.drawContext);
        }
    }

    // Player Chunk data

    private static class PlayerTrack {
        private ChunkPos lastChunk;
        private long lastSeenAt;
        private Vec3 lastPosition;
    }

    private static class PlayerChunkData {
        private final Map<UUID, PlayerVisit> players = new HashMap<>();

        private boolean hasAlertedPlayer() {
            for (PlayerVisit visit : players.values()) {
                if (visit.alerted) return true;
            }
            return false;
        }
    }

    private static class PlayerVisit {
        private String name;
        private int count;
        private BlockPos lastPosition;
        private boolean alerted;
    }

    // Detection data

    private static class Detection {
        private final List<Found> found = new ArrayList<>();

        private int kelpCount;
        private BlockPos firstKelpPos;

        private Found getFound(String name) {
            for (Found item : found) {
                if (item.name.equals(name)) {
                    return item;
                }
            }

            return null;
        }

        private boolean contains(Found target) {
            for (Found item : found) {
                if (
                    item.name.equals(target.name)
                        && item.pos.equals(target.pos)
                ) {
                    return true;
                }
            }

            return false;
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

    // Scan task
    
    private static class ScanTask {
        private final ChunkPos chunk;
        private final int minY;
        private final int maxY;

        private int index;

        private final Map<String, Integer> counts = new LinkedHashMap<>();
        private final Map<String, BlockPos> firstPositions = new LinkedHashMap<>();

        private int kelpCount;
        private BlockPos firstKelpPos;

        private ScanTask(ChunkPos chunk, int minY, int maxY) {
            this.chunk = chunk;
            this.minY = minY;
            this.maxY = maxY;
            this.index = 0;
        }

        private boolean finished() {
            return index >= 256 * (maxY - minY);
        }

        private BlockPos nextPosition() {
            if (finished()) return null;

            int localX = index % 16;
            int localZ = (index / 16) % 16;
            int y = minY + index / 256;

            index++;

            return new BlockPos(
                chunk.getMinBlockX() + localX,
                y,
                chunk.getMinBlockZ() + localZ
            );
        }

        private void add(String name, BlockPos pos) {
            counts.merge(name, 1, Integer::sum);
            firstPositions.putIfAbsent(name, pos.immutable());
        }

        private void addKelp(BlockPos pos) {
            kelpCount++;

            if (firstKelpPos == null) {
                firstKelpPos = pos.immutable();
            }
        }

        private Detection finish(int sensitivity) {
            Detection detection = new Detection();

            detection.kelpCount = kelpCount;
            detection.firstKelpPos = firstKelpPos;

            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                if (entry.getValue() >= sensitivity) {
                    BlockPos pos = firstPositions.get(entry.getKey());

                    if (pos != null) {
                        detection.found.add(
                            new Found(entry.getKey(), pos)
                        );
                    }
                }
            }

            return detection;
        }
    }
}


 
