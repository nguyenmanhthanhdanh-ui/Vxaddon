package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;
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
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Incremental chunk scanner for notable blocks. Scans loaded chunks only.
 * The scan is deliberately spread over ticks to avoid a large client hitch.
 */
public class SusChunkFinder extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgDetection = settings.createGroup("Detection");
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<Integer> distance = sgGeneral.add(new IntSetting.Builder()
        .name("distance").defaultValue(8).min(1).max(32).sliderMax(32).build());
    private final Setting<Integer> scanSpeed = sgGeneral.add(new IntSetting.Builder()
        .name("scan-speed").defaultValue(4096).min(256).max(40000).sliderMax(20000).build());
    private final Setting<Integer> minY = sgGeneral.add(new IntSetting.Builder()
        .name("min-y").defaultValue(-58).min(-64).max(320).sliderMin(-64).sliderMax(100).build());
    private final Setting<Integer> maxY = sgGeneral.add(new IntSetting.Builder()
        .name("max-y").defaultValue(320).min(-58).max(320).sliderMin(100).sliderMax(320).build());
    private final Setting<Integer> rescanInterval = sgGeneral.add(new IntSetting.Builder()
        .name("rescan-interval").defaultValue(100).min(20).max(1200).sliderMax(600).build());

    private final Setting<Boolean> amethyst = sgDetection.add(new BoolSetting.Builder()
        .name("amethyst").defaultValue(true).build());
    private final Setting<Boolean> beeNest = sgDetection.add(new BoolSetting.Builder()
        .name("bee-nest").defaultValue(false).build());
    private final Setting<Boolean> kelp = sgDetection.add(new BoolSetting.Builder()
        .name("kelp").defaultValue(false).build());
    private final Setting<Boolean> vine = sgDetection.add(new BoolSetting.Builder()
        .name("vine").defaultValue(true).build());
    private final Setting<Boolean> storage = sgDetection.add(new BoolSetting.Builder()
        .name("storage").defaultValue(false).build());
    private final Setting<Boolean> spawner = sgDetection.add(new BoolSetting.Builder()
        .name("spawner").defaultValue(true).build());
    private final Setting<Integer> minKelp = sgDetection.add(new IntSetting.Builder()
        .name("min-kelp").defaultValue(1).min(1).max(1000).sliderMax(1000)
        .visible(kelp::get).build());
    private final Setting<Integer> maxKelp = sgDetection.add(new IntSetting.Builder()
        .name("max-kelp").defaultValue(1000).min(1).max(1000).sliderMax(1000)
        .visible(kelp::get).build());
    private final Setting<Integer> minVines = sgDetection.add(new IntSetting.Builder()
        .name("min-vines").defaultValue(28).min(1).max(512).sliderMax(128)
        .visible(vine::get).build());
    private final Setting<Integer> maxVines = sgDetection.add(new IntSetting.Builder()
        .name("max-vines").defaultValue(64).min(1).max(512).sliderMax(128)
        .visible(vine::get).build());
    private final Setting<Boolean> chatFeedback = sgGeneral.add(new BoolSetting.Builder()
        .name("chat-feedback").defaultValue(true).build());
    private final Setting<Boolean> feedbackSound = sgGeneral.add(new BoolSetting.Builder()
        .name("feedback-sound").defaultValue(true).visible(chatFeedback::get).build());

    private final Setting<Boolean> showChunk = sgRender.add(new BoolSetting.Builder()
        .name("show-chunk").defaultValue(true).build());
    private final Setting<Integer> showChunkY = sgRender.add(new IntSetting.Builder()
        .name("show-chunk-y").description("Fixed Y level used to render the chunk marker.")
        .defaultValue(64).min(-64).max(320).sliderMin(-64).sliderMax(320)
        .visible(showChunk::get).build());
    private final Setting<Boolean> tracers = sgRender.add(new BoolSetting.Builder()
        .name("tracers").defaultValue(true).build());
    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode").defaultValue(ShapeMode.Both).build());
    private final Setting<Integer> opacity = sgRender.add(new IntSetting.Builder()
        .name("opacity").defaultValue(35).min(0).max(255).sliderMax(255).build());
    private final Setting<SettingColor> color = sgRender.add(new ColorSetting.Builder()
        .name("color").defaultValue(new SettingColor(225, 25, 190, 255)).build());
    private final Setting<SettingColor> beamColor = sgRender.add(new ColorSetting.Builder()
        .name("beam-color").defaultValue(new SettingColor(155, 55, 255, 255)).build());

    private final Map<ChunkPos, Result> results = new HashMap<>();
    private final Map<ChunkPos, Long> lastScan = new HashMap<>();
    private final List<ScanTask> queue = new ArrayList<>();
    private final Set<ChunkPos> queued = new HashSet<>();
    private ScanTask current;
    private net.minecraft.client.multiplayer.ClientLevel lastLevel;
    private long tick;

    public SusChunkFinder() {
        super(VxAddon.CATEGORY, "sus-chunk-finder", "Scans nearby loaded chunks for notable block patterns.");
    }

    @Override
    public void onActivate() {
        clear();
        lastLevel = null;
    }

    @Override
    public void onDeactivate() {
        clear();
    }

    private void clear() {
        results.clear();
        lastScan.clear();
        queue.clear();
        queued.clear();
        current = null;
        tick = 0;
    }

    private boolean loaded(ChunkPos cp) {
        return mc.level != null && mc.level.hasChunkAt(new BlockPos(cp.getMinBlockX(), mc.level.getMinY(), cp.getMinBlockZ()));
    }

    private boolean inRange(ChunkPos cp, ChunkPos center) {
        return Math.abs(cp.x - center.x) <= distance.get() && Math.abs(cp.z - center.z) <= distance.get();
    }

    private long distanceSq(ChunkPos a, ChunkPos b) {
        long dx = (long) a.x - b.x, dz = (long) a.z - b.z;
        return dx * dx + dz * dz;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;
        if (lastLevel != mc.level) {
            clear();
            lastLevel = mc.level;
        }
        tick++;
        ChunkPos center = new ChunkPos(mc.player.blockPosition());
        results.keySet().removeIf(cp -> !inRange(cp, center) || !loaded(cp));
        lastScan.keySet().removeIf(cp -> !inRange(cp, center) || !loaded(cp));
        queue.removeIf(task -> !inRange(task.chunk, center) || !loaded(task.chunk));
        queued.clear();
        for (ScanTask task : queue) queued.add(task.chunk);
        if (current != null && (!inRange(current.chunk, center) || !loaded(current.chunk))) current = null;

        int range = distance.get();
        List<ChunkPos> candidates = new ArrayList<>();
        for (int x = -range; x <= range; x++) for (int z = -range; z <= range; z++) {
            ChunkPos cp = new ChunkPos(center.x + x, center.z + z);
            if (!loaded(cp) || queued.contains(cp) || (current != null && current.chunk.equals(cp))) continue;
            long previous = lastScan.getOrDefault(cp, -1L);
            if (previous < 0 || tick - previous >= rescanInterval.get()) candidates.add(cp);
        }
        candidates.sort(Comparator.comparingLong(cp -> distanceSq(cp, center)));
        for (ChunkPos cp : candidates) {
            queue.add(new ScanTask(cp, Math.max(minY.get(), mc.level.getMinY()), Math.min(maxY.get(), mc.level.getMaxY())));
            queued.add(cp);
        }

        if (current == null) {
            queue.sort(Comparator.comparingLong(task -> distanceSq(task.chunk, center)));
            while (!queue.isEmpty()) {
                ScanTask next = queue.remove(0);
                queued.remove(next.chunk);
                if (loaded(next.chunk)) { current = next; break; }
            }
        }
        if (current == null) return;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int budget = scanSpeed.get();
        while (budget-- > 0 && !current.finished()) {
            BlockPos found = current.next(pos);
            if (found != null) inspect(current, found);
        }
        if (current.finished()) {
            current.finishGrowth();
            finishCurrent();
        }
    }

    private void inspect(ScanTask task, BlockPos pos) {
        var state = mc.level.getBlockState(pos);
        // Count the geode source and developed crystal formations only.
        // Small/medium buds are excluded because they are easy to over-count.
        if (amethyst.get() && (state.is(Blocks.BUDDING_AMETHYST)
            || state.is(Blocks.LARGE_AMETHYST_BUD) || state.is(Blocks.AMETHYST_CLUSTER))) {
            task.amethyst++;
            task.mark(pos);
        }
        if (beeNest.get() && (state.is(Blocks.BEE_NEST) || state.is(Blocks.BEEHIVE))) {
            int honey = state.hasProperty(BeehiveBlock.HONEY_LEVEL) ? state.getValue(BeehiveBlock.HONEY_LEVEL) : 0;
            if (honey >= 5) { task.bee++; task.mark(pos); }
        }
        // Growth evidence is evaluated as a continuous vertical column below.
        // A single isolated Kelp/Vine block is never counted as a grown structure.
        task.trackGrowth(pos, kelp.get() && (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT)),
            vine.get() && state.is(Blocks.VINE));
        if (storage.get() && (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST) || state.is(Blocks.BARREL)
            || state.is(Blocks.SHULKER_BOX) || state.is(Blocks.ENDER_CHEST))) {
            task.storage++;
            task.mark(pos);
        }
        if (spawner.get() && state.is(Blocks.SPAWNER)) {
            task.spawners++;
            task.mark(pos);
        }
    }

    private void finishCurrent() {
        ScanTask task = current;
        current = null;
        lastScan.put(task.chunk, tick);
        boolean suspicious = (amethyst.get() && task.amethyst > 0)
            || (beeNest.get() && task.bee > 0)
            || (kelp.get() && task.kelp >= minKelp.get() && task.kelp <= maxKelp.get())
            || (vine.get() && task.vines >= minVines.get() && task.vines <= maxVines.get())
            || (storage.get() && task.storage > 0) || (spawner.get() && task.spawners > 0);
        if (!suspicious) {
            results.remove(task.chunk);
            return;
        }
        Result old = results.put(task.chunk, new Result(task.firstPos, task.amethyst, task.bee, task.kelp, task.vines, task.storage, task.spawners));
        if (old == null && chatFeedback.get() && mc.player != null) {
            info("Sus chunk X:%d Z:%d | Amethyst:%d Bee:%d Kelp:%d Vine:%d Storage:%d Spawner:%d",
                task.chunk.x, task.chunk.z, task.amethyst, task.bee, task.kelp, task.vines, task.storage, task.spawners);
            if (feedbackSound.get()) mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f, 1.4f);
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null) return;
        SettingColor base = color.get();
        SettingColor fill = new SettingColor(base.r, base.g, base.b, opacity.get());
        Vec3 camera = mc.gameRenderer.getMainCamera().position();
        ChunkPos center = new ChunkPos(mc.player.blockPosition());
        for (Map.Entry<ChunkPos, Result> entry : results.entrySet()) {
            ChunkPos cp = entry.getKey();
            if (!inRange(cp, center) || !loaded(cp)) continue;
            Result result = entry.getValue();
            double x = cp.getMinBlockX(), z = cp.getMinBlockZ();
            double y = showChunkY.get();
            if (showChunk.get()) event.renderer.box(x, y, z, x + 16, y + 0.08, z + 16, fill, base, shapeMode.get(), 0);
            if (tracers.get()) {
                event.renderer.line(camera.x, camera.y, camera.z, x + 8, y + 0.1, z + 8, beamColor.get());
                event.renderer.line(x + 8, y, z + 8, x + 8, Math.max(y + 1, mc.player.getY()), z + 8, beamColor.get());
            }
        }
    }

    private static class ScanTask {
        private static final int MIN_KELP_COLUMN = 3;
        private static final int MIN_VINE_COLUMN = 4;

        private final ChunkPos chunk;
        private final int minY;
        private final int height;
        private final int total;
        private int index;
        private int amethyst, bee, kelp, vines, storage, spawners;
        private BlockPos firstPos;

        // Scan order is column-major, bottom-to-top, so vertical growth can be
        // measured without loading or repeatedly walking the same positions.
        private int activeX = Integer.MIN_VALUE;
        private int activeZ = Integer.MIN_VALUE;
        private int kelpRun, vineRun;
        private BlockPos kelpRunStart, vineRunStart;

        private ScanTask(ChunkPos chunk, int minY, int maxY) {
            this.chunk = chunk;
            this.minY = minY;
            this.height = Math.max(0, maxY - minY);
            this.total = 256 * height;
        }

        private boolean finished() { return index >= total; }

        private BlockPos next(BlockPos.MutableBlockPos pos) {
            if (finished() || height == 0) return null;
            int column = index / height;
            int yOffset = index % height;
            int x = column & 15;
            int z = column >> 4;
            index++;
            pos.set(chunk.getMinBlockX() + x, minY + yOffset, chunk.getMinBlockZ() + z);
            return pos;
        }

        private void trackGrowth(BlockPos pos, boolean isKelp, boolean isVine) {
            if (pos.getX() != activeX || pos.getZ() != activeZ) {
                flushKelpRun();
                flushVineRun();
                activeX = pos.getX();
                activeZ = pos.getZ();
            }

            if (isKelp) {
                if (kelpRun == 0) kelpRunStart = pos.immutable();
                kelpRun++;
            } else flushKelpRun();

            if (isVine) {
                if (vineRun == 0) vineRunStart = pos.immutable();
                vineRun++;
            } else flushVineRun();
        }

        private void flushKelpRun() {
            if (kelpRun >= MIN_KELP_COLUMN) {
                kelp += kelpRun;
                mark(kelpRunStart);
            }
            kelpRun = 0;
            kelpRunStart = null;
        }

        private void flushVineRun() {
            if (vineRun >= MIN_VINE_COLUMN) {
                vines += vineRun;
                mark(vineRunStart);
            }
            vineRun = 0;
            vineRunStart = null;
        }

        private void finishGrowth() {
            flushKelpRun();
            flushVineRun();
        }

        private void mark(BlockPos pos) {
            if (firstPos == null && pos != null) firstPos = pos.immutable();
        }
    }

    private static class Result {
        private final BlockPos firstPos;
        private final int amethyst, bee, kelp, vines, storage, spawners;
        private Result(BlockPos firstPos, int amethyst, int bee, int kelp, int vines, int storage, int spawners) {
            this.firstPos = firstPos;
            this.amethyst = amethyst;
            this.bee = bee;
            this.kelp = kelp;
            this.vines = vines;
            this.storage = storage;
            this.spawners = spawners;
        }
    }
}
