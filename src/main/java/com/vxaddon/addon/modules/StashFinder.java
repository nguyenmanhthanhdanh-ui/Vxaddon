package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Scans loaded chunks for dense storage groups and unusually high piston counts.
 * The scan walks the complete vertical range of each loaded chunk.
 */
public class StashFinder extends Module {
    private static final int RESCAN_INTERVAL = 200;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> distance = sgGeneral.add(
        new IntSetting.Builder()
            .name("distance")
            .description("Số chunk tối đa quét quanh người chơi.")
            .defaultValue(8)
            .min(1)
            .max(32)
            .sliderMin(1)
            .sliderMax(32)
            .build()
    );

    private final Setting<Integer> scanSpeed = sgGeneral.add(
        new IntSetting.Builder()
            .name("scan-speed")
            .description("Số block tối đa quét mỗi tick.")
            .defaultValue(24000)
            .min(1000)
            .max(100000)
            .sliderMin(1000)
            .sliderMax(100000)
            .build()
    );

    private final Setting<Integer> storageThreshold = sgGeneral.add(
        new IntSetting.Builder()
            .name("storage-threshold")
            .description("Số storage block tối thiểu trong một chunk để báo.")
            .defaultValue(6)
            .min(2)
            .max(64)
            .sliderMin(2)
            .sliderMax(32)
            .build()
    );

    private final Setting<Integer> pistonThreshold = sgGeneral.add(
        new IntSetting.Builder()
            .name("piston-threshold")
            .description("Tổng piston thường và sticky piston tối thiểu trong một chunk để báo.")
            .defaultValue(8)
            .min(2)
            .max(128)
            .sliderMin(2)
            .sliderMax(64)
            .build()
    );

    private final List<ScanTask> queue = new ArrayList<>();
    private final Set<ChunkPos> queued = new HashSet<>();
    private final Set<ChunkPos> alerted = new HashSet<>();
    private final java.util.Map<ChunkPos, Long> lastScan = new java.util.HashMap<>();

    private net.minecraft.client.multiplayer.ClientLevel lastLevel;
    private long tick;

    public StashFinder() {
        super(VxAddon.CATEGORY, "stash-finder",
            "Phát hiện khu vực có nhiều storage hoặc piston bất thường.");
    }

    @Override
    public void onActivate() {
        clear();
        lastLevel = null;
        tick = 0;
    }

    @Override
    public void onDeactivate() {
        clear();
        lastLevel = null;
    }

    private void clear() {
        queue.clear();
        queued.clear();
        alerted.clear();
        lastScan.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

        tick++;
        if (lastLevel != mc.level) {
            clear();
            lastLevel = mc.level;
        }

        ChunkPos center = new ChunkPos(mc.player.blockPosition());
        removeOutOfRange(center);
        queueChunks(center);
        processQueue();
    }

    private boolean inRange(ChunkPos pos, ChunkPos center) {
        return Math.abs(pos.x - center.x) <= distance.get()
            && Math.abs(pos.z - center.z) <= distance.get();
    }

    private boolean loaded(ChunkPos pos) {
        return mc.level != null && mc.level.hasChunkAt(
            new BlockPos(pos.getMinBlockX(), mc.level.getMinY(), pos.getMinBlockZ())
        );
    }

    private void removeOutOfRange(ChunkPos center) {
        queue.removeIf(task -> !inRange(task.chunk, center));
        queued.removeIf(pos -> !inRange(pos, center));
        lastScan.keySet().removeIf(pos -> !inRange(pos, center));
        alerted.removeIf(pos -> !inRange(pos, center));
    }

    private void queueChunks(ChunkPos center) {
        int range = distance.get();
        List<ChunkPos> candidates = new ArrayList<>();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                ChunkPos pos = new ChunkPos(center.x + x, center.z + z);
                if (queued.contains(pos) || !loaded(pos)) continue;

                Long previous = lastScan.get(pos);
                if (previous != null && tick - previous < RESCAN_INTERVAL) continue;

                candidates.add(pos);
            }
        }

        candidates.sort(Comparator.comparingLong(pos -> {
            long dx = (long) pos.x - center.x;
            long dz = (long) pos.z - center.z;
            return dx * dx + dz * dz;
        }));

        for (ChunkPos pos : candidates) {
            queue.add(new ScanTask(pos, mc.level.getMinY(), mc.level.getMaxY()));
            queued.add(pos);
        }
    }

    private void processQueue() {
        int budget = scanSpeed.get();

        while (budget > 0 && !queue.isEmpty()) {
            ScanTask task = queue.get(0);

            if (!loaded(task.chunk)) {
                queue.remove(0);
                queued.remove(task.chunk);
                continue;
            }

            int processed = 0;
            MutableBlockPos pos = new MutableBlockPos();

            while (!task.finished() && processed < budget) {
                task.nextPosition(pos);
                BlockState state = mc.level.getBlockState(pos);
                task.inspect(state, pos);
                processed++;
            }

            budget -= processed;

            if (task.finished()) {
                queue.remove(0);
                queued.remove(task.chunk);
                lastScan.put(task.chunk, tick);
                reportIfSuspicious(task);
            } else {
                break;
            }
        }
    }

    private void reportIfSuspicious(ScanTask task) {
        boolean storageBase = task.storageCount >= storageThreshold.get();
        boolean pistonBase = task.pistonCount >= pistonThreshold.get();

        if (!storageBase && !pistonBase) return;
        if (!alerted.add(task.chunk)) return;

        String detail;
        if (storageBase && pistonBase) {
            detail = "Storage + Piston";
        } else if (pistonBase) {
            detail = "Piston activity";
        } else {
            detail = "Storage detected";
        }

        showToast(detail);
    }

    private void showToast(String detail) {
        if (mc == null) return;

        SystemToast.add(
            mc.getToastManager(),
            SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
            Component.literal("Stash Finders"),
            Component.literal(detail)
        );

        if (mc.player != null) {
            mc.player.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8f, 1.0f);
        }
    }

    private static boolean isStorage(BlockState state) {
        Block block = state.getBlock();
        return state.is(Blocks.CHEST)
            || state.is(Blocks.TRAPPED_CHEST)
            || state.is(Blocks.BARREL)
            || state.is(Blocks.ENDER_CHEST)
            || block instanceof ShulkerBoxBlock
            || state.is(Blocks.HOPPER)
            || state.is(Blocks.DISPENSER)
            || state.is(Blocks.DROPPER);
    }

    private static class ScanTask {
        private final ChunkPos chunk;
        private final int minY;
        private final int maxY;
        private int index;
        private int storageCount;
        private int pistonCount;
        private int normalPistons;
        private int stickyPistons;

        private ScanTask(ChunkPos chunk, int minY, int maxY) {
            this.chunk = chunk;
            this.minY = minY;
            this.maxY = maxY;
        }

        private boolean finished() {
            return index >= 256 * (maxY - minY);
        }

        private void nextPosition(MutableBlockPos out) {
            int localX = index % 16;
            int localZ = (index / 16) % 16;
            int y = minY + index / 256;
            index++;
            out.set(chunk.getMinBlockX() + localX, y, chunk.getMinBlockZ() + localZ);
        }

        private void inspect(BlockState state, BlockPos pos) {
            if (isStorage(state)) storageCount++;

            if (state.is(Blocks.PISTON)) {
                normalPistons++;
                pistonCount++;
            } else if (state.is(Blocks.STICKY_PISTON)) {
                stickyPistons++;
                pistonCount++;
            }
        }
    }
}
