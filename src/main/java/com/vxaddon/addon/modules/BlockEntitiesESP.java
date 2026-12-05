
package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

public class BlockEntitiesESP extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render");

    // Block filters
    private final Setting<Boolean> furnace = sgGeneral.add(
        new BoolSetting.Builder()
            .name("furnace")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> blastFurnace = sgGeneral.add(
        new BoolSetting.Builder()
            .name("blast-furnace")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> smoker = sgGeneral.add(
        new BoolSetting.Builder()
            .name("smoker")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> hopper = sgGeneral.add(
        new BoolSetting.Builder()
            .name("hopper")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> dispenser = sgGeneral.add(
        new BoolSetting.Builder()
            .name("dispenser")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> dropper = sgGeneral.add(
        new BoolSetting.Builder()
            .name("dropper")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> spawner = sgGeneral.add(
        new BoolSetting.Builder()
            .name("spawner")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> beacon = sgGeneral.add(
        new BoolSetting.Builder()
            .name("beacon")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> enderChest = sgGeneral.add(
        new BoolSetting.Builder()
            .name("ender-chest")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> brewingStand = sgGeneral.add(
        new BoolSetting.Builder()
            .name("brewing-stand")
            .defaultValue(true)
            .build()
    );

    // Distance is measured in blocks.
    private final Setting<Integer> distance = sgGeneral.add(
        new IntSetting.Builder()
            .name("distance")
            .defaultValue(16)
            .min(4)
            .max(32)
            .sliderMin(4)
            .sliderMax(32)
            .build()
    );

    private final Setting<Integer> scanSpeed = sgGeneral.add(
        new IntSetting.Builder()
            .name("scan-speed")
            .defaultValue(4096)
            .min(512)
            .max(8192)
            .sliderMin(512)
            .sliderMax(8192)
            .build()
    );

    // Render settings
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
            .build()
    );

    private final Setting<Integer> fillOpacity = sgRender.add(
        new IntSetting.Builder()
            .name("fill-opacity")
            .defaultValue(50)
            .min(0)
            .max(255)
            .sliderMin(0)
            .sliderMax(255)
            .build()
    );

    private final Setting<SettingColor> color = sgRender.add(
        new ColorSetting.Builder()
            .name("color")
            .defaultValue(new SettingColor(255, 0, 0, 255))
            .build()
    );

    // Cache
    private final Map<ChunkPos, Set<BlockPos>> cache = new HashMap<>();
    private final Map<ChunkPos, Long> lastScanTick = new HashMap<>();

    private final Queue<ScanTask> scanQueue = new ArrayDeque<>();
    private final Set<ChunkPos> queuedChunks = new HashSet<>();

    private static final long RESCAN_INTERVAL = 1200L;

    private net.minecraft.client.multiplayer.ClientLevel lastLevel;

    private long tickCounter;
    private int lastFilterHash;

    public BlockEntitiesESP() {
        super(
            VxAddon.CATEGORY,
            "block-entities-esp",
            "Highlights selected block entities."
        );
    }

    @Override
    public void onActivate() {
        if (lastLevel != mc.level) {
            clearCache();
        }

        lastLevel = mc.level;
    }

    @Override
    public void onDeactivate() {
        // Preserve cache when disabled.
        scanQueue.clear();
        queuedChunks.clear();
    }

    private void clearCache() {
        cache.clear();
        lastScanTick.clear();
        scanQueue.clear();
        queuedChunks.clear();
        tickCounter = 0;
    }

    private boolean isChunkLoaded(ChunkPos chunk) {
        return mc.level != null
            && mc.level.hasChunk(chunk.x, chunk.z);
    }

    private int getFilterHash() {
        return Objects.hash(
            furnace.get(),
            blastFurnace.get(),
            smoker.get(),
            hopper.get(),
            dispenser.get(),
            dropper.get(),
            spawner.get(),
            beacon.get(),
            enderChest.get(),
            brewingStand.get()
        );
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

        if (lastLevel != mc.level) {
            clearCache();
            lastLevel = mc.level;
        }

        tickCounter++;

        ChunkPos center = mc.player.chunkPosition();

        int currentFilterHash = getFilterHash();
        boolean filtersChanged = currentFilterHash != lastFilterHash;

        if (filtersChanged) {
            lastFilterHash = currentFilterHash;
        }

        int chunkRadius = (distance.get() + 15) / 16;

        Set<ChunkPos> activeChunks = new HashSet<>();

        for (int x = -chunkRadius; x <= chunkRadius; x++) {
            for (int z = -chunkRadius; z <= chunkRadius; z++) {
                ChunkPos chunk = new ChunkPos(
                    center.x + x,
                    center.z + z
                );

                if (!isChunkLoaded(chunk)) continue;

                activeChunks.add(chunk);

                long lastScan = lastScanTick.getOrDefault(chunk, -1L);

                boolean needsScan =
                    !cache.containsKey(chunk)
                    || tickCounter - lastScan >= RESCAN_INTERVAL
                    || filtersChanged;

                if (needsScan) {
                    queueChunk(chunk);
                }
            }
        }

        // Remove queued tasks that are no longer in range.
        scanQueue.removeIf(task -> {
            if (activeChunks.contains(task.chunk)) return false;

            queuedChunks.remove(task.chunk);
            return true;
        });

        // Remove cache only when the actual chunk is unloaded.
        cache.keySet().removeIf(chunk -> {
            if (isChunkLoaded(chunk)) return false;

            lastScanTick.remove(chunk);
            return true;
        });

        scanLoadedChunks();
    }

    private void queueChunk(ChunkPos chunk) {
        if (!isChunkLoaded(chunk)) return;
        if (!queuedChunks.add(chunk)) return;

        scanQueue.add(
            new ScanTask(
                chunk,
                mc.level.getMinY(),
                mc.level.getMaxY()
            )
        );
    }

    private void scanLoadedChunks() {
        int budget = scanSpeed.get();

        while (budget > 0 && !scanQueue.isEmpty()) {
            ScanTask task = scanQueue.peek();

            if (!isChunkLoaded(task.chunk)) {
                scanQueue.poll();
                queuedChunks.remove(task.chunk);
                continue;
            }

            int used = task.scan(mc.level, budget);

            budget -= used;

            if (task.finished()) {
                // Replace the complete result atomically.
                cache.put(
                    task.chunk,
                    new HashSet<>(task.found)
                );

                lastScanTick.put(
                    task.chunk,
                    tickCounter
                );

                scanQueue.poll();
                queuedChunks.remove(task.chunk);
            } else if (used <= 0) {
                break;
            }
        }
    }

    private boolean isTarget(BlockState state) {
        return (furnace.get() && state.is(Blocks.FURNACE))
            || (blastFurnace.get() && state.is(Blocks.BLAST_FURNACE))
            || (smoker.get() && state.is(Blocks.SMOKER))
            || (hopper.get() && state.is(Blocks.HOPPER))
            || (dispenser.get() && state.is(Blocks.DISPENSER))
            || (dropper.get() && state.is(Blocks.DROPPER))
            || (spawner.get() && state.is(Blocks.SPAWNER))
            || (beacon.get() && state.is(Blocks.BEACON))
            || (enderChest.get() && state.is(Blocks.ENDER_CHEST))
            || (brewingStand.get() && state.is(Blocks.BREWING_STAND));
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null) return;

        ChunkPos center = mc.player.chunkPosition();
        int chunkRadius = (distance.get() + 15) / 16;

        SettingColor base = color.get();

        SettingColor side = new SettingColor(
            base.r,
            base.g,
            base.b,
            fillOpacity.get()
        );

        SettingColor line = new SettingColor(
            base.r,
            base.g,
            base.b,
            base.a
        );

        for (Map.Entry<ChunkPos, Set<BlockPos>> entry : cache.entrySet()) {
            ChunkPos chunk = entry.getKey();

            if (!isChunkLoaded(chunk)) continue;

            if (Math.abs(chunk.x - center.x) > chunkRadius
                || Math.abs(chunk.z - center.z) > chunkRadius) {
                continue;
            }

            for (BlockPos pos : entry.getValue()) {
                BlockState state = mc.level.getBlockState(pos);

                if (!isTarget(state)) continue;

                event.renderer.box(
                    pos,
                    side,
                    line,
                    shapeMode.get(),
                    0
                );

                if (tracers.get()) {
                    event.renderer.line(
                        RenderUtils.center.x,
                        RenderUtils.center.y,
                        RenderUtils.center.z,
                        pos.getX() + 0.5,
                        pos.getY() + 0.5,
                        pos.getZ() + 0.5,
                        line
                    );
                }
            }
        }
    }

    private class ScanTask {
        private final ChunkPos chunk;
        private final int minY;
        private final int height;

        private final Set<BlockPos> found = new HashSet<>();

        private int index;

        private ScanTask(
            ChunkPos chunk,
            int minY,
            int maxY
        ) {
            this.chunk = chunk;
            this.minY = minY;
            this.height = maxY - minY;
        }

        private int scan(
            net.minecraft.world.level.Level world,
            int budget
        ) {
            int used = 0;

            while (used < budget && !finished()) {
                int column = index / height;
                int yIndex = index % height;

                int localX = column & 15;
                int localZ = column >> 4;

                BlockPos pos = new BlockPos(
                    chunk.getMinBlockX() + localX,
                    minY + yIndex,
                    chunk.getMinBlockZ() + localZ
                );

                BlockState state = world.getBlockState(pos);

                if (isTarget(state)) {
                    found.add(pos.immutable());
                }

                index++;
                used++;
            }

            return used;
        }

        private boolean finished() {
            return index >= 256 * height;
        }
    }
          }
