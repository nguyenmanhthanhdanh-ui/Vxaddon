
package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class KelpESP extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<Integer> minKelp = sgGeneral.add(
        new IntSetting.Builder()
            .name("min-kelp")
            .defaultValue(1)
            .min(1)
            .max(1000)
            .sliderMax(1000)
            .build()
    );

    private final Setting<Integer> maxKelp = sgGeneral.add(
        new IntSetting.Builder()
            .name("max-kelp")
            .defaultValue(1000)
            .min(1)
            .max(1000)
            .sliderMax(1000)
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

    private final Setting<Integer> scanTick = sgGeneral.add(
        new IntSetting.Builder()
            .name("scan-tick")
            .description("Ticks between scan batches.")
            .defaultValue(5)
            .min(1)
            .max(20)
            .sliderMax(20)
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
            .defaultValue(false)
            .visible(chatFeedback::get)
            .build()
    );

    private final Setting<Boolean> showChunk = sgRender.add(
        new BoolSetting.Builder()
            .name("show-chunk")
            .defaultValue(true)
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
            .defaultValue(ShapeMode.Lines)
            .build()
    );

    private final Setting<Integer> opacity = sgRender.add(
        new IntSetting.Builder()
            .name("opacity")
            .defaultValue(60)
            .min(0)
            .max(255)
            .sliderMax(255)
            .build()
    );

    private final Setting<SettingColor> color = sgRender.add(
        new ColorSetting.Builder()
            .name("color")
            .defaultValue(new SettingColor(0, 255, 0, 255))
            .build()
    );

    private static final int RESCAN_INTERVAL = 100;

    private final Map<ChunkPos, ChunkResult> cache = new HashMap<>();
    private final Map<ChunkPos, Long> lastScanTime = new HashMap<>();

    private final List<ScanTask> scanQueue = new ArrayList<>();
    private final Set<ChunkPos> queuedChunks = new HashSet<>();

    private ScanTask currentScan;

    private net.minecraft.client.multiplayer.ClientLevel lastLevel;

    private long worldTick;
    private int tickCounter;

    public KelpESP() {
        super(
            VxAddon.CATEGORY,
            "kelp-esp",
            "Highlights chunks containing mature kelp."
        );
    }

    @Override
    public void onActivate() {
        clearData();
        lastLevel = null;
    }

    @Override
    public void onDeactivate() {
        clearData();
    }

    private void clearData() {
        cache.clear();
        lastScanTime.clear();
        scanQueue.clear();
        queuedChunks.clear();

        currentScan = null;
        worldTick = 0;
        tickCounter = 0;
    }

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

    private boolean isChunkLoaded(ChunkPos chunk) {
        if (mc.level == null) return false;

        return mc.level.hasChunkAt(new BlockPos(
            chunk.getMinBlockX(),
            mc.level.getMinY(),
            chunk.getMinBlockZ()
        ));
    }

    private void removeInvalidChunks(ChunkPos center) {
        cache.keySet().removeIf(chunk ->
            !isWithinRange(chunk, center) || !isChunkLoaded(chunk)
        );

        lastScanTime.keySet().removeIf(chunk ->
            !isWithinRange(chunk, center) || !isChunkLoaded(chunk)
        );

        scanQueue.removeIf(task ->
            !isWithinRange(task.chunk, center) || !isChunkLoaded(task.chunk)
        );

        queuedChunks.clear();

        for (ScanTask task : scanQueue) {
            queuedChunks.add(task.chunk);
        }

        if (currentScan != null &&
            (!isWithinRange(currentScan.chunk, center)
                || !isChunkLoaded(currentScan.chunk))) {

            currentScan = null;
        }
    }

    private void queueNearbyChunks(ChunkPos center) {
        int range = distance.get();

        List<ChunkPos> candidates = new ArrayList<>();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                ChunkPos chunk = new ChunkPos(
                    center.x + x,
                    center.z + z
                );

                if (!isChunkLoaded(chunk)) continue;
                if (queuedChunks.contains(chunk)) continue;

                if (currentScan != null &&
                    currentScan.chunk.equals(chunk)) continue;

                long lastScan = lastScanTime.getOrDefault(chunk, -1L);

                if (lastScan != -1L &&
                    worldTick - lastScan < RESCAN_INTERVAL) continue;

                candidates.add(chunk);
            }
        }

        candidates.sort(Comparator.comparingLong(
            chunk -> getChunkDistanceSquared(chunk, center)
        ));

        for (ChunkPos chunk : candidates) {
            if (queuedChunks.contains(chunk)) continue;

            scanQueue.add(new ScanTask(
                chunk,
                mc.level.getMinY(),
                mc.level.getMaxY()
            ));

            queuedChunks.add(chunk);
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

        if (lastLevel != mc.level) {
            clearData();
            lastLevel = mc.level;
        }

        worldTick++;

        ChunkPos playerChunk = new ChunkPos(mc.player.blockPosition());

        removeInvalidChunks(playerChunk);
        queueNearbyChunks(playerChunk);

        tickCounter++;

        if (tickCounter < scanTick.get()) return;

        tickCounter = 0;

        if (currentScan == null) {
            startNextScan(playerChunk);

            if (currentScan == null) return;
        }

        int budget = scanSpeed.get();

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        while (budget > 0 && !currentScan.finished()) {
            BlockPos blockPos = currentScan.nextPosition(pos);

            if (blockPos != null) {
                checkKelp(currentScan, blockPos);
            }

            budget--;
        }

        if (currentScan.finished()) {
            finishScan();
        }
    }

    private void startNextScan(ChunkPos center) {
        scanQueue.sort(Comparator.comparingLong(
            task -> getChunkDistanceSquared(task.chunk, center)
        ));

        while (!scanQueue.isEmpty()) {
            ScanTask task = scanQueue.remove(0);
            queuedChunks.remove(task.chunk);

            if (!isChunkLoaded(task.chunk)) continue;

            currentScan = task;
            return;
        }
    }

    private void checkKelp(ScanTask task, BlockPos pos) {
        var state = mc.level.getBlockState(pos);

        if (state.is(Blocks.KELP) &&
            state.getValue(KelpBlock.AGE) >= 25) {

            task.count++;

            if (task.firstKelpPos == null) {
                task.firstKelpPos = pos.immutable();
            }
        }
    }

    private void finishScan() {
        if (currentScan == null) return;

        ChunkPos chunk = currentScan.chunk;
        int count = currentScan.count;

        ChunkResult previous = cache.get(chunk);

        if (count >= minKelp.get() && count <= maxKelp.get()) {
            ChunkResult result = new ChunkResult(
                count,
                currentScan.firstKelpPos
            );

            cache.put(chunk, result);

            boolean changed = previous == null
                || previous.firstKelpPos == null
                || previous.count != count;

            if (changed && chatFeedback.get() && mc.player != null) {
                info("Kelp: %d | Chunk: X:%d Z:%d",
                    count,
                    chunk.x,
                    chunk.z
                );

                if (feedbackSound.get()) {
                    mc.player.playSound(
                        SoundEvents.NOTE_BLOCK_PLING.value(),
                        0.8f,
                        1.4f
                    );
                }
            }
        } else {
            cache.remove(chunk);
        }

        lastScanTime.put(chunk, worldTick);
        currentScan = null;
    }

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

        Vec3 camera = mc.gameRenderer.getMainCamera().position();

        ChunkPos playerChunk = new ChunkPos(mc.player.blockPosition());

        for (Map.Entry<ChunkPos, ChunkResult> entry : cache.entrySet()) {
            ChunkPos chunk = entry.getKey();
            ChunkResult result = entry.getValue();

            if (!isWithinRange(chunk, playerChunk)) continue;
            if (!isChunkLoaded(chunk)) continue;
            if (result.firstKelpPos == null) continue;

            if (result.count < minKelp.get() ||
                result.count > maxKelp.get()) continue;

            double x = chunk.getMinBlockX();
            double z = chunk.getMinBlockZ();
            double y = result.firstKelpPos.getY() + 0.02;

            if (showChunk.get()) {
                event.renderer.box(
                    x, y, z,
                    x + 16, y + 0.02, z + 16,
                    fill, base,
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

    private static class ScanTask {
        private final ChunkPos chunk;
        private final int minY;
        private final int totalBlocks;

        private int index;
        private int count;

        private BlockPos firstKelpPos;

        private ScanTask(ChunkPos chunk, int minY, int maxY) {
            this.chunk = chunk;
            this.minY = minY;
            this.totalBlocks = 16 * 16 * (maxY - minY);
        }

        private boolean finished() {
            return index >= totalBlocks;
        }

        private BlockPos nextPosition(BlockPos.MutableBlockPos pos) {
            if (finished()) return null;

            int yIndex = index / 256;
            int column = index % 256;

            int x = column % 16;
            int z = column / 16;
            int y = minY + yIndex;

            index++;

            pos.set(
                chunk.getMinBlockX() + x,
                y,
                chunk.getMinBlockZ() + z
            );

            return pos;
        }
    }

    private static class ChunkResult {
        private final int count;
        private final BlockPos firstKelpPos;

        private ChunkResult(int count, BlockPos firstKelpPos) {
            this.count = count;
            this.firstKelpPos = firstKelpPos;
        }
    }
                        }
                      
