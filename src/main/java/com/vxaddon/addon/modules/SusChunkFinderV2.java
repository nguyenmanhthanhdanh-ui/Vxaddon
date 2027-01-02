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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.AABB;

import java.util.*;

public class SusChunkFinderV2 extends Module {
    // --- Normal scan bounds ---
    private static final int SCAN_MIN_Y = -64;
    private static final int SCAN_MAX_Y = 320;

    // --- Bypass scan bounds (KingMC: anti-freecam/anti-ESP limited at Y15) ---
    private static final int BYPASS_MIN_Y = -64;
    private static final int BYPASS_MAX_Y = 15;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final SettingGroup sgBypass = settings.createGroup("Bypass Scan");

    private final Setting<Integer> distance = sgGeneral.add(
        new IntSetting.Builder().name("distance").defaultValue(8)
            .min(1).max(32).sliderMin(1).sliderMax(32).build()
    );

    private final Setting<Integer> scanSpeed = sgGeneral.add(
        new IntSetting.Builder().name("scan-speed").defaultValue(24000)
            .min(1024).max(100000).sliderMin(1024).sliderMax(100000).build()
    );

    private final Setting<Integer> vineMinLength = sgGeneral.add(
        new IntSetting.Builder().name("vine-min-length").defaultValue(8)
            .min(2).max(64).sliderMin(2).sliderMax(32).build()
    );

    private final Setting<Integer> caveVineMinLength = sgGeneral.add(
        new IntSetting.Builder().name("cave-vine-min-length").defaultValue(6)
            .min(2).max(64).sliderMin(2).sliderMax(32).build()
    );

    private final Setting<Boolean> chatFeedback = sgGeneral.add(
        new BoolSetting.Builder().name("chat-feedback").defaultValue(true).build()
    );

    private final Setting<Boolean> soundFeedback = sgGeneral.add(
        new BoolSetting.Builder().name("sound-feedback")
            .description("Play a sound when a new suspicious chunk is detected.")
            .defaultValue(true).build()
    );

    // --- Render settings (unchanged) ---
    private final Setting<Boolean> showChunk = sgRender.add(
        new BoolSetting.Builder().name("show-chunk").defaultValue(true).build()
    );

    private final Setting<Integer> showY = sgRender.add(
        new IntSetting.Builder().name("show-y").description("Render every detected chunk at this shared Y level.")
            .defaultValue(64).min(-64).max(320).sliderMin(-64).sliderMax(320).build()
    );

    private final Setting<Boolean> verticalBeam = sgRender.add(
        new BoolSetting.Builder().name("vertical-beam").defaultValue(true).build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(
        new EnumSetting.Builder<ShapeMode>().name("shape-mode")
            .defaultValue(ShapeMode.Both).build()
    );

    private final Setting<Integer> opacity = sgRender.add(
        new IntSetting.Builder().name("opacity").defaultValue(45)
            .min(0).max(255).sliderMax(255).build()
    );

    private final Setting<SettingColor> color = sgRender.add(
        new ColorSetting.Builder().name("color")
            .defaultValue(new SettingColor(255, 70, 40, 255)).build()
    );

    // ===================== BYPASS SCAN SETTINGS =====================
    private final Setting<Boolean> bypassEnabled = sgBypass.add(
        new BoolSetting.Builder()
            .name("bypass-enabled")
            .description("Enable bypass scan for underground data beyond KingMC Y15 anti-freecam/anti-ESP limit.")
            .defaultValue(true).build()
    );

    private final Setting<Integer> bypassSpeed = sgBypass.add(
        new IntSetting.Builder()
            .name("bypass-scan-speed")
            .description("Blocks per tick budget for the bypass scan (separate from main scan).")
            .defaultValue(12000)
            .min(1024).max(50000).sliderMin(1024).sliderMax(50000).build()
    );

    private final Setting<Boolean> bypassChatFeedback = sgBypass.add(
        new BoolSetting.Builder()
            .name("bypass-chat-feedback")
            .description("Send chat messages for bypass scan findings with [BYPASS] prefix.")
            .defaultValue(true).build()
    );

    private final Setting<Boolean> bypassSoundFeedback = sgBypass.add(
        new BoolSetting.Builder()
            .name("bypass-sound-feedback")
            .description("Play sound when bypass scan detects a new chunk.")
            .defaultValue(true).build()
    );

    private final Setting<Boolean> bypassRenderChunks = sgBypass.add(
        new BoolSetting.Builder()
            .name("bypass-render-chunks")
            .description("Render bypass scan results with a distinct marker.")
            .defaultValue(true).build()
    );

    private final Setting<SettingColor> bypassColor = sgBypass.add(
        new ColorSetting.Builder()
            .name("bypass-color")
            .description("Color for bypass scan results (distinct from main scan color).")
            .defaultValue(new SettingColor(40, 170, 255, 255)).build()
    );

    private final Setting<Integer> bypassOpacity = sgBypass.add(
        new IntSetting.Builder()
            .name("bypass-opacity")
            .description("Opacity for bypass scan chunk markers.")
            .defaultValue(35)
            .min(0).max(255).sliderMax(255).build()
    );

    // ===================== STATE FIELDS =====================

    // Normal scan state (unchanged)
    private final Map<ChunkPos, ChunkResult> results = new HashMap<>();
    private final Queue<ScanTask> queue = new ArrayDeque<>();
    private final Set<ChunkPos> queued = new HashSet<>();
    private final Set<ChunkPos> announced = new HashSet<>();
    private final Map<ChunkPos, Long> lastScanTick = new HashMap<>();
    private static final long RESCAN_INTERVAL = 100L;

    // Bypass scan state (new — parallel, independent)
    private final Map<ChunkPos, ChunkResult> bypassResults = new HashMap<>();
    private final Queue<BypassScanTask> bypassQueue = new ArrayDeque<>();
    private final Set<ChunkPos> bypassQueued = new HashSet<>();
    private final Set<ChunkPos> bypassAnnounced = new HashSet<>();
    private final Map<ChunkPos, Long> bypassLastScanTick = new HashMap<>();
    private BypassScanTask bypassCurrent;

    private net.minecraft.client.multiplayer.ClientLevel lastLevel;
    private ScanTask current;
    private long tick;

    public SusChunkFinderV2() {
        super(VxAddon.CATEGORY, "sus-chunk-finder-v2",
            "Scans loaded chunks for growth signs and rare player-placeable blocks.");
    }

    @Override
    public void onActivate() {
        clear();
        lastLevel = mc.level;
    }

    @Override
    public void onDeactivate() {
        clear();
    }

    private void clear() {
        results.clear();
        queue.clear();
        queued.clear();
        announced.clear();
        lastScanTick.clear();
        current = null;

        bypassResults.clear();
        bypassQueue.clear();
        bypassQueued.clear();
        bypassAnnounced.clear();
        bypassLastScanTick.clear();
        bypassCurrent = null;

        tick = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

        if (lastLevel != mc.level) {
            clear();
            lastLevel = mc.level;
        }

        tick++;
        ChunkPos center = mc.player.chunkPosition();
        int radius = distance.get();

        // --- Prune normal scan state ---
        results.keySet().removeIf(c -> !inRange(c, center, radius) || !mc.level.hasChunk(c.x, c.z));
        lastScanTick.keySet().removeIf(c -> !inRange(c, center, radius) || !mc.level.hasChunk(c.x, c.z));
        announced.removeIf(c -> !results.containsKey(c));
        queue.removeIf(task -> {
            boolean remove = !inRange(task.chunk, center, radius) || !mc.level.hasChunk(task.chunk.x, task.chunk.z);
            if (remove) queued.remove(task.chunk);
            return remove;
        });
        if (current != null && (!inRange(current.chunk, center, radius)
            || !mc.level.hasChunk(current.chunk.x, current.chunk.z))) {
            queued.remove(current.chunk);
            current = null;
        }

        // --- Queue normal chunks (unchanged) ---
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);
                if (!mc.level.hasChunk(chunk.x, chunk.z) || queued.contains(chunk)) continue;
                long last = lastScanTick.getOrDefault(chunk, -1L);
                if (last != -1L && tick - last < RESCAN_INTERVAL) continue;
                queue.add(new ScanTask(chunk, vineMinLength.get(), caveVineMinLength.get()));
                queued.add(chunk);
            }
        }

        // --- Process normal scan budget (unchanged) ---
        int budget = scanSpeed.get();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (budget-- > 0) {
            if (current == null) {
                current = queue.poll();
                if (current == null) break;
            }

            if (!mc.level.hasChunk(current.chunk.x, current.chunk.z)) {
                queued.remove(current.chunk);
                current = null;
                continue;
            }

            if (current.next(pos)) {
                BlockState state = mc.level.getBlockState(pos);
                current.inspect(mc.level, pos, state);
            } else {
                finishCurrent();
            }
        }

        // ===================== BYPASS SCAN TICK =====================
        if (bypassEnabled.get()) {
            processBypassScan(center, radius);
        } else {
            // If disabled, clear bypass state
            if (!bypassResults.isEmpty()) {
                bypassResults.clear();
                bypassQueue.clear();
                bypassQueued.clear();
                bypassAnnounced.clear();
                bypassLastScanTick.clear();
                bypassCurrent = null;
            }
        }
    }

    // ===================== BYPASS SCAN PROCESSING =====================
    private void processBypassScan(ChunkPos center, int radius) {
        // Prune out-of-range bypass chunks
        bypassResults.keySet().removeIf(c -> !inRange(c, center, radius) || !mc.level.hasChunk(c.x, c.z));
        bypassLastScanTick.keySet().removeIf(c -> !inRange(c, center, radius) || !mc.level.hasChunk(c.x, c.z));
        bypassAnnounced.removeIf(c -> !bypassResults.containsKey(c));
        bypassQueue.removeIf(task -> {
            boolean remove = !inRange(task.chunk, center, radius) || !mc.level.hasChunk(task.chunk.x, task.chunk.z);
            if (remove) bypassQueued.remove(task.chunk);
            return remove;
        });
        if (bypassCurrent != null && (!inRange(bypassCurrent.chunk, center, radius)
            || !mc.level.hasChunk(bypassCurrent.chunk.x, bypassCurrent.chunk.z))) {
            bypassQueued.remove(bypassCurrent.chunk);
            bypassCurrent = null;
        }

        // Queue chunks for bypass scan — only if not already in normal queue
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);
                if (!mc.level.hasChunk(chunk.x, chunk.z)) continue;
                if (bypassQueued.contains(chunk)) continue;
                long last = bypassLastScanTick.getOrDefault(chunk, -1L);
                if (last != -1L && tick - last < RESCAN_INTERVAL) continue;
                bypassQueue.add(new BypassScanTask(chunk, vineMinLength.get(), caveVineMinLength.get(), getBypassTopY()));
                bypassQueued.add(chunk);
            }
        }

        // Process bypass scan budget
        int bypassBudget = bypassSpeed.get();
        BlockPos.MutableBlockPos bypassPos = new BlockPos.MutableBlockPos();
        while (bypassBudget-- > 0) {
            if (bypassCurrent == null) {
                bypassCurrent = bypassQueue.poll();
                if (bypassCurrent == null) break;
            }

            if (!mc.level.hasChunk(bypassCurrent.chunk.x, bypassCurrent.chunk.z)) {
                bypassQueued.remove(bypassCurrent.chunk);
                bypassCurrent = null;
                continue;
            }

            if (bypassCurrent.next(bypassPos)) {
                BlockState state = mc.level.getBlockState(bypassPos);
                bypassCurrent.inspect(mc.level, bypassPos, state);
            } else {
                finishBypassCurrent();
            }
        }
    }

    private void finishBypassCurrent() {
        if (bypassCurrent == null) return;
        ChunkPos chunk = bypassCurrent.chunk;

        // Trial-spawner chunks excluded from bypass results too
        if (!bypassCurrent.trialChamber) {
            ChunkResult result = bypassCurrent.result;

            // Check for end crystals in bypass Y range
            int minX = chunk.getMinBlockX();
            int minZ = chunk.getMinBlockZ();
            int bypassTopY = getBypassTopY();
            for (EndCrystal crystal : mc.level.getEntitiesOfClass(
                EndCrystal.class,
                new AABB(minX, BYPASS_MIN_Y, minZ, minX + 16, bypassTopY, minZ + 16)
            )) {
                result.findings.add(new Finding("END_CRYSTAL", crystal.blockPosition()));
            }

            ChunkResult previous = bypassResults.put(chunk, result);
            Set<String> previousTypes = new HashSet<>();
            if (previous != null) {
                for (Finding finding : previous.findings) previousTypes.add(finding.name);
            }

            if (result.hasFindings()) {
                boolean hasNewFinding = false;
                for (Finding finding : result.findings) {
                    if (previousTypes.contains(finding.name)) continue;
                    hasNewFinding = true;
                    if (bypassChatFeedback.get() && mc.player != null) {
                        BlockPos p = finding.pos;
                        mc.player.displayClientMessage(Component.literal(
                            "\u00A73[VxSusChunkFinderV2\u00A7r \u00A7n[BYPASS]\u00A7r "
                                + finding.name
                                + " \u00A77tọa độ \u00A7fX:" + p.getX() + " Y:" + p.getY() + " Z:" + p.getZ()
                        ), false);
                    }
                }
                if (hasNewFinding && bypassSoundFeedback.get() && mc.level != null && mc.player != null) {
                    mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                        SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.MASTER, 1.0f, 1.2f, false);
                }
            } else {
                bypassResults.remove(chunk);
            }
        } else {
            bypassResults.remove(chunk);
            bypassAnnounced.remove(chunk);
        }

        bypassLastScanTick.put(chunk, tick);
        bypassQueued.remove(chunk);
        bypassCurrent = null;
    }

    // ===================== BYPASS TOP Y (dynamic) =====================
    /**
     * Trên của vùng quét bypass.
     * Người chơi ở y ≥ 64 → quét xuyên lòng đất từ tầng người chơi xuống -64,
     * bao trùm cả vùng anti-freecam/anti-ESP KingMC (Y ≤ 15) nên không cần xuống dưới Y15.
     * Nếu người chơi ở thấp hơn Y15 → ít nhất vẫn quét tới BYPASS_MAX_Y (15).
     */
    private int getBypassTopY() {
        int playerY = (mc.player != null) ? (int) Math.floor(mc.player.getY()) : BYPASS_MAX_Y;
        return Math.max(playerY, BYPASS_MAX_Y);
    }

    private boolean inRange(ChunkPos c, ChunkPos center, int radius) {
        return Math.abs(c.x - center.x) <= radius && Math.abs(c.z - center.z) <= radius;
    }

    private void finishCurrent() {
        if (current == null) return;
        ChunkPos chunk = current.chunk;

        // Trial-spawner chunks are excluded from results and alerts.
        if (!current.trialChamber) {
            ChunkResult result = current.result;
            int minX = chunk.getMinBlockX();
            int minZ = chunk.getMinBlockZ();
            for (EndCrystal crystal : mc.level.getEntitiesOfClass(
                EndCrystal.class,
                new AABB(minX, SCAN_MIN_Y, minZ, minX + 16, SCAN_MAX_Y, minZ + 16)
            )) {
                result.findings.add(new Finding("END_CRYSTAL", crystal.blockPosition()));
            }
            ChunkResult previous = results.put(chunk, result);
            Set<String> previousTypes = new HashSet<>();
            if (previous != null) {
                for (Finding finding : previous.findings) previousTypes.add(finding.name);
            }
            if (result.hasFindings()) {
                boolean hasNewFinding = false;
                for (Finding finding : result.findings) {
                    if (previousTypes.contains(finding.name)) continue;
                    hasNewFinding = true;
                    if (chatFeedback.get() && mc.player != null) {
                        BlockPos p = finding.pos;
                        mc.player.displayClientMessage(Component.literal(
                            "[VxSusChunkFinderV2] " + finding.name
                                + " tọa độ X:" + p.getX() + " Z:" + p.getZ()
                        ), false);
                    }
                }
                if (hasNewFinding && soundFeedback.get() && mc.level != null && mc.player != null) {
                    mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                        SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.MASTER, 1.0f, 1.0f, false);
                }
            } else {
                results.remove(chunk);
            }
        } else {
            results.remove(chunk);
            announced.remove(chunk);
        }

        lastScanTick.put(chunk, tick);
        queued.remove(chunk);
        current = null;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null) return;

        SettingColor base = color.get();
        SettingColor fill = new SettingColor(base.r, base.g, base.b, opacity.get());
        var camera = mc.gameRenderer.getMainCamera().position();
        ChunkPos center = mc.player.chunkPosition();

        // --- Normal scan render (unchanged) ---
        for (Map.Entry<ChunkPos, ChunkResult> entry : results.entrySet()) {
            ChunkPos chunk = entry.getKey();
            if (!inRange(chunk, center, distance.get())) continue;

            double x = chunk.getMinBlockX();
            double z = chunk.getMinBlockZ();
            double y = showY.get();

            if (showChunk.get()) {
                event.renderer.box(x, y, z, x + 16, y + 0.04, z + 16,
                    fill, base, shapeMode.get(), 0);
            }

            if (verticalBeam.get()) {
                event.renderer.line(x + 8, SCAN_MIN_Y, z + 8,
                    x + 8, SCAN_MAX_Y, z + 8, base);
            }

            event.renderer.line(camera.x, camera.y, camera.z,
                x + 8, y, z + 8, base);
        }

        // ===================== BYPASS SCAN RENDER =====================
        if (bypassEnabled.get() && bypassRenderChunks.get()) {
            SettingColor bColor = bypassColor.get();
            SettingColor bFill = new SettingColor(bColor.r, bColor.g, bColor.b, bypassOpacity.get());
            int bypassY = BYPASS_MIN_Y; // render at bottom of bypass range
            int bypassTopY = getBypassTopY(); // upper bound = max(player Y, 15)

            for (Map.Entry<ChunkPos, ChunkResult> entry : bypassResults.entrySet()) {
                ChunkPos chunk = entry.getKey();
                if (!inRange(chunk, center, distance.get())) continue;

                double x = chunk.getMinBlockX();
                double z = chunk.getMinBlockZ();

                // Transparent marker at bypass Y range bottom
                if (bypassRenderChunks.get()) {
                    event.renderer.box(x, bypassY, z, x + 16, bypassY + 0.04, z + 16,
                        bFill, bColor, shapeMode.get(), 0);
                }

                // Bypass beam — from BYPASS_MIN_Y to current bypass top (player Y or 15)
                event.renderer.line(x + 8, BYPASS_MIN_Y, z + 8,
                    x + 8, bypassTopY, z + 8, bColor);

                // Indicator line at bypass top (visual boundary marker)
                event.renderer.line(x + 8, bypassTopY, z + 8,
                    x + 8, bypassTopY + 1, z + 8, bColor);
            }
        }
    }

    private static boolean isRareBlock(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return id.equals("shulker_box") || id.endsWith("_shulker_box")
            || state.is(Blocks.ENDER_CHEST)
            || state.is(Blocks.BEACON)
            || state.is(Blocks.CONDUIT)
            || state.is(Blocks.ENCHANTING_TABLE)
            || state.is(Blocks.JUKEBOX)
            || state.is(Blocks.NOTE_BLOCK)
            || state.is(Blocks.OBSERVER)
            || state.is(Blocks.DROPPER)
            || state.is(Blocks.REDSTONE_LAMP)
            || state.is(Blocks.DAYLIGHT_DETECTOR)
            || state.is(Blocks.TARGET)
            || state.is(Blocks.TNT)
            || state.is(Blocks.RESPAWN_ANCHOR)
            || state.is(Blocks.LODESTONE);
    }

    private static String rareName(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().toUpperCase(Locale.ROOT);
    }

    // ===================== NORMAL SCAN TASK (UNCHANGED) =====================
    private static class ScanTask {
        private final ChunkPos chunk;
        private final ChunkResult result = new ChunkResult();
        private final int minY;
        private final int maxY;
        private final int minVineLength;
        private final int minCaveVineLength;
        private int index;
        private boolean trialChamber;
        private final Map<Long, Integer> vineRuns = new HashMap<>();
        private final Map<Long, Integer> caveVineRuns = new HashMap<>();
        private final Set<String> added = new HashSet<>();

        private ScanTask(ChunkPos chunk, int minVineLength, int minCaveVineLength) {
            this.chunk = chunk;
            this.minY = SCAN_MIN_Y;
            this.maxY = SCAN_MAX_Y + 1;
            this.minVineLength = minVineLength;
            this.minCaveVineLength = minCaveVineLength;
        }

        private boolean next(BlockPos.MutableBlockPos pos) {
            int total = 16 * 16 * (maxY - minY);
            if (index >= total) return false;

            int yIndex = index / 256;
            int column = index % 256;
            int x = column % 16;
            int z = column / 16;
            pos.set(chunk.getMinBlockX() + x, minY + yIndex, chunk.getMinBlockZ() + z);
            index++;
            return true;
        }

        private void inspect(net.minecraft.world.level.Level level, BlockPos pos, BlockState state) {
            if (state.is(Blocks.TRIAL_SPAWNER)) {
                trialChamber = true;
                return;
            }

            if (state.is(Blocks.KELP) && state.getValue(net.minecraft.world.level.block.KelpBlock.AGE) >= 25) {
                add("KELP_GROW", pos);
            }

            if (state.is(Blocks.AMETHYST_CLUSTER)) {
                add("AMETHYST_CLUSTER", pos);
            }

            if ((state.is(Blocks.BEE_NEST) || state.is(Blocks.BEEHIVE))
                && state.hasProperty(BeehiveBlock.HONEY_LEVEL)
                && state.getValue(BeehiveBlock.HONEY_LEVEL) == 5) {
                add("BEE_NEST_FULL_HONEY", pos);
            }

            if (state.is(Blocks.VINE)) {
                long key = ((long) pos.getX() << 32) ^ (pos.getZ() & 0xffffffffL);
                int run = vineRuns.getOrDefault(key, 0) + 1;
                vineRuns.put(key, run);
                if (run >= minVineLength) add("VINE_GROW", pos);
            } else {
                long key = ((long) pos.getX() << 32) ^ (pos.getZ() & 0xffffffffL);
                vineRuns.remove(key);
            }

            if (state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT)) {
                long key = ((long) pos.getX() << 32) ^ (pos.getZ() & 0xffffffffL);
                int run = caveVineRuns.getOrDefault(key, 0) + 1;
                caveVineRuns.put(key, run);
                if (run >= minCaveVineLength) add("CAVE_VINE_GROWTH", pos);
            } else {
                long key = ((long) pos.getX() << 32) ^ (pos.getZ() & 0xffffffffL);
                caveVineRuns.remove(key);
            }

            if (isRareBlock(state)) add(rareName(state), pos);
        }

        private void add(String name, BlockPos pos) {
            if (added.add(name)) result.findings.add(new Finding(name, pos.immutable()));
        }
    }

    // ===================== BYPASS SCAN TASK (NEW) =====================
    /**
     * Scans the underground range from dynamic top (player Y ≥ 64, or 15 minimum)
     * down to BYPASS_MIN_Y (-64), bypassing KingMC anti-freecam/anti-ESP restrictions
     * at Y15+. Logic identical to normal ScanTask but with a taller Y bound.
     */
    private static class BypassScanTask {
        private final ChunkPos chunk;
        private final ChunkResult result = new ChunkResult();
        private final int minY;
        private final int maxY;
        private final int minVineLength;
        private final int minCaveVineLength;
        private int index;
        private boolean trialChamber;
        private final Map<Long, Integer> vineRuns = new HashMap<>();
        private final Map<Long, Integer> caveVineRuns = new HashMap<>();
        private final Set<String> added = new HashSet<>();

        private BypassScanTask(ChunkPos chunk, int minVineLength, int minCaveVineLength, int topY) {
            this.chunk = chunk;
            this.minY = BYPASS_MIN_Y;   // -64
            // topY inclusive → maxY exclusive
            this.maxY = Math.max(topY, BYPASS_MAX_Y) + 1;
            this.minVineLength = minVineLength;
            this.minCaveVineLength = minCaveVineLength;
        }

        private boolean next(BlockPos.MutableBlockPos pos) {
            int total = 16 * 16 * (maxY - minY);
            if (index >= total) return false;

            int yIndex = index / 256;
            int column = index % 256;
            int x = column % 16;
            int z = column / 16;
            pos.set(chunk.getMinBlockX() + x, minY + yIndex, chunk.getMinBlockZ() + z);
            index++;
            return true;
        }

        private void inspect(net.minecraft.world.level.Level level, BlockPos pos, BlockState state) {
            if (state.is(Blocks.TRIAL_SPAWNER)) {
                trialChamber = true;
                return;
            }

            if (state.is(Blocks.KELP) && state.getValue(net.minecraft.world.level.block.KelpBlock.AGE) >= 25) {
                add("KELP_GROW", pos);
            }

            if (state.is(Blocks.AMETHYST_CLUSTER)) {
                add("AMETHYST_CLUSTER", pos);
            }

            if ((state.is(Blocks.BEE_NEST) || state.is(Blocks.BEEHIVE))
                && state.hasProperty(BeehiveBlock.HONEY_LEVEL)
                && state.getValue(BeehiveBlock.HONEY_LEVEL) == 5) {
                add("BEE_NEST_FULL_HONEY", pos);
            }

            if (state.is(Blocks.VINE)) {
                long key = ((long) pos.getX() << 32) ^ (pos.getZ() & 0xffffffffL);
                int run = vineRuns.getOrDefault(key, 0) + 1;
                vineRuns.put(key, run);
                if (run >= minVineLength) add("VINE_GROW", pos);
            } else {
                long key = ((long) pos.getX() << 32) ^ (pos.getZ() & 0xffffffffL);
                vineRuns.remove(key);
            }

            if (state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT)) {
                long key = ((long) pos.getX() << 32) ^ (pos.getZ() & 0xffffffffL);
                int run = caveVineRuns.getOrDefault(key, 0) + 1;
                caveVineRuns.put(key, run);
                if (run >= minCaveVineLength) add("CAVE_VINE_GROWTH", pos);
            } else {
                long key = ((long) pos.getX() << 32) ^ (pos.getZ() & 0xffffffffL);
                caveVineRuns.remove(key);
            }

            if (isRareBlock(state)) add(rareName(state), pos);
        }

        private void add(String name, BlockPos pos) {
            if (added.add(name)) result.findings.add(new Finding(name, pos.immutable()));
        }
    }

    // ===================== SHARED DATA CLASSES (UNCHANGED) =====================
    private static class ChunkResult {
        private final List<Finding> findings = new ArrayList<>();
        private boolean hasFindings() { return !findings.isEmpty(); }
    }

    private static class Finding {
        private final String name;
        private final BlockPos pos;
        private Finding(String name, BlockPos pos) {
            this.name = name;
            this.pos = pos;
        }
    }
}