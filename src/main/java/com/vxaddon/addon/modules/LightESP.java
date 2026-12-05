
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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;

import java.util.*;

public class LightESP extends Module {
    private final SettingGroup sgGeneral = settings.createGroup("General");
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<Integer> distance = sgGeneral.add(
        new IntSetting.Builder()
            .name("distance")
            .defaultValue(4)
            .min(1)
            .max(8)
            .sliderMax(8)
            .build()
    );

    private final Setting<Integer> blocksPerTick = sgGeneral.add(
        new IntSetting.Builder()
            .name("blocks-per-tick")
            .defaultValue(4096)
            .min(512)
            .max(8192)
            .sliderMax(8192)
            .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(
        new EnumSetting.Builder<ShapeMode>()
            .name("shape-mode")
            .defaultValue(ShapeMode.Both)
            .build()
    );

    private final Setting<SettingColor> color = sgRender.add(
        new ColorSetting.Builder()
            .name("color")
            .defaultValue(new SettingColor(255, 190, 40, 255))
            .build()
    );

    private final Map<Long, List<BlockPos>> cache = new HashMap<>();
    private final Queue<ScanTask> queue = new ArrayDeque<>();
    private final Set<Long> queued = new HashSet<>();

    private Level lastWorld;

    private static final Set<String> LIGHT_BLOCKS = Set.of(
        "torch",
        "wall_torch",
        "soul_torch",
        "soul_wall_torch",
        "lantern",
        "soul_lantern",
        "glowstone",
        "sea_lantern",
        "shroomlight",
        "jack_o_lantern",
        "end_rod",
        "beacon",
        "respawn_anchor",
        "crying_obsidian",
        "ochre_froglight",
        "verdant_froglight",
        "pearlescent_froglight",
        "redstone_lamp",
        "copper_bulb",
        "exposed_copper_bulb",
        "weathered_copper_bulb",
        "oxidized_copper_bulb",
        "waxed_copper_bulb",
        "waxed_exposed_copper_bulb",
        "waxed_weathered_copper_bulb",
        "waxed_oxidized_copper_bulb",
        "candle",
        "white_candle",
        "orange_candle",
        "magenta_candle",
        "light_blue_candle",
        "yellow_candle",
        "lime_candle",
        "pink_candle",
        "gray_candle",
        "light_gray_candle",
        "cyan_candle",
        "purple_candle",
        "blue_candle",
        "brown_candle",
        "green_candle",
        "red_candle",
        "black_candle",
        "candle_cake",
        "campfire",
        "soul_campfire"
    );

    public LightESP() {
        super(
            VxAddon.CATEGORY,
            "light-esp",
            "Highlights artificial light source blocks."
        );
    }

    @Override
    public void onActivate() {
        clear();
        lastWorld = mc.level;
    }

    @Override
    public void onDeactivate() {
        clear();
        lastWorld = null;
    }

    private void clear() {
        cache.clear();
        queue.clear();
        queued.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null || mc.player == null) return;

        if (lastWorld != mc.level) {
            clear();
            lastWorld = mc.level;
        }

        Level world = mc.level;
        ChunkPos center = mc.player.chunkPosition();

        Set<Long> activeChunks = new HashSet<>();

        for (int x = -distance.get(); x <= distance.get(); x++) {
            for (int z = -distance.get(); z <= distance.get(); z++) {
                ChunkPos chunk = new ChunkPos(
                    center.x + x,
                    center.z + z
                );

                if (!world.hasChunk(chunk.x, chunk.z)) continue;

                long key = chunk.toLong();
                activeChunks.add(key);

                if (!cache.containsKey(key) && !queued.contains(key)) {
                    queue.add(new ScanTask(chunk, world));
                    queued.add(key);
                }
            }
        }

        cache.keySet().removeIf(key -> !activeChunks.contains(key));

        queue.removeIf(task -> {
            if (activeChunks.contains(task.chunk.toLong())) {
                return false;
            }

            queued.remove(task.chunk.toLong());
            return true;
        });

        int budget = blocksPerTick.get();

        while (budget > 0 && !queue.isEmpty()) {
            ScanTask task = queue.peek();

            if (!world.hasChunk(task.chunk.x, task.chunk.z)) {
                queue.poll();
                queued.remove(task.chunk.toLong());
                continue;
            }

            int used = task.scan(world, budget);
            budget -= used;

            if (task.finished()) {
                cache.put(
                    task.chunk.toLong(),
                    task.found
                );

                queue.poll();
                queued.remove(task.chunk.toLong());
            } else if (used == 0) {
                break;
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.level == null || mc.player == null) return;

        SettingColor current = color.get();

        SettingColor side = new SettingColor(
            current.r,
            current.g,
            current.b,
            35
        );

        for (List<BlockPos> positions : cache.values()) {
            for (BlockPos pos : positions) {
                event.renderer.box(
                    pos,
                    side,
                    current,
                    shapeMode.get(),
                    0
                );
            }
        }
    }

    private static class ScanTask {
        private final ChunkPos chunk;
        private final int minY;
        private final int height;

        private final List<BlockPos> found = new ArrayList<>();

        private int index;

        private ScanTask(ChunkPos chunk, Level world) {
            this.chunk = chunk;
            this.minY = world.getMinY();
            this.height = world.getMaxY() - world.getMinY();
        }

        private int scan(Level world, int budget) {
            int used = 0;

            while (used < budget && !finished()) {
                int x = chunk.getMinBlockX() + (index & 15);
                int z = chunk.getMinBlockZ() + ((index >> 4) & 15);
                int y = minY + (index >> 8);

                BlockPos pos = new BlockPos(x, y, z);
                var state = world.getBlockState(pos);

                if (state.getLightEmission() > 0) {
                    String blockId = BuiltInRegistries.BLOCK
                        .getKey(state.getBlock())
                        .getPath();

                    if (LIGHT_BLOCKS.contains(blockId)) {
                        found.add(pos.immutable());
                    }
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
                    
