
package com.vxaddon.addon.modules.vxdebug;

import com.vxaddon.addon.VxAddon;
import com.vxaddon.addon.modules.vxdebug.scanner.VxDebugScanner;
import com.vxaddon.addon.modules.vxdebug.render.VxDebugRenderer;
import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;
import com.vxaddon.addon.modules.vxdebug.data.DetectionType;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.world.level.ChunkPos;

import java.util.HashSet;
import java.util.Set;

public class VxDebug extends Module {
    private final VxDebugScanner scanner = new VxDebugScanner();
    private final VxDebugRenderer renderer = new VxDebugRenderer();

    private final SettingGroup sgScan = settings.createGroup("Scan");
    private final SettingGroup sgVine = settings.createGroup("Vine ESP");
    private final SettingGroup sgKelp = settings.createGroup("Kelp ESP");
    private final SettingGroup sgBeehive = settings.createGroup("Beehive ESP");
    private final SettingGroup sgLlama = settings.createGroup("Llama ESP");
    private final SettingGroup sgPillager = settings.createGroup("Pillager ESP");
    private final SettingGroup sgDripstone = settings.createGroup("Dripstone ESP");

    private final Setting<Integer> scanDistance = sgScan.add(
        new IntSetting.Builder()
            .name("scan-distance")
            .defaultValue(4)
            .min(1)
            .max(16)
            .sliderMax(16)
            .build()
    );

    private final Setting<Boolean> vine = bool(sgVine, "enabled", true);
    private final Setting<SettingColor> vineColor = color(sgVine, "color", 0, 255, 0);
    private final Setting<Boolean> vineTracer = bool(sgVine, "tracers", true);

    private final Setting<Boolean> kelp = bool(sgKelp, "enabled", true);
    private final Setting<SettingColor> kelpColor = color(sgKelp, "color", 0, 200, 255);
    private final Setting<Boolean> kelpTracer = bool(sgKelp, "tracers", true);

    private final Setting<Boolean> beehive = bool(sgBeehive, "enabled", true);
    private final Setting<SettingColor> beehiveColor = color(sgBeehive, "color", 255, 180, 0);
    private final Setting<Boolean> beehiveTracer = bool(sgBeehive, "tracers", true);

    private final Setting<Boolean> llama = bool(sgLlama, "enabled", true);
    private final Setting<SettingColor> llamaColor = color(sgLlama, "color", 255, 255, 255);
    private final Setting<Boolean> llamaTracer = bool(sgLlama, "tracers", true);

    private final Setting<Boolean> pillager = bool(sgPillager, "enabled", true);
    private final Setting<SettingColor> pillagerColor = color(sgPillager, "color", 255, 0, 0);
    private final Setting<Boolean> pillagerTracer = bool(sgPillager, "tracers", true);

    private final Setting<Boolean> dripstone = bool(sgDripstone, "enabled", true);
    private final Setting<SettingColor> dripstoneColor = color(sgDripstone, "color", 180, 100, 255);
    private final Setting<Boolean> dripstoneTracer = bool(sgDripstone, "tracers", true);

    public VxDebug() {
        super(VxAddon.CATEGORY, "vx-debug",
            "Advanced world debug and ESP module.");
    }

    private Setting<Boolean> bool(SettingGroup group, String name, boolean value) {
        return group.add(new BoolSetting.Builder()
            .name(name)
            .defaultValue(value)
            .build());
    }

    private Setting<SettingColor> color(
        SettingGroup group, String name, int r, int g, int b
    ) {
        return group.add(new ColorSetting.Builder()
            .name(name)
            .defaultValue(new SettingColor(r, g, b, 255))
            .build());
    }

    @Override
    public void onActivate() {
        scanner.clear();
    }

    @Override
    public void onDeactivate() {
        scanner.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null || mc.player == null) return;

        ChunkPos center = mc.player.chunkPosition();
        Set<Long> activeChunks = new HashSet<>();
        int distance = scanDistance.get();

        for (int x = -distance; x <= distance; x++) {
            for (int z = -distance; z <= distance; z++) {
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);

                if (!mc.level.hasChunk(chunk.x, chunk.z)) continue;

                activeChunks.add(chunk.toLong());
                scanner.queueChunk(chunk);
            }
        }

        scanner.getCache().removeOutside(activeChunks);
        scanner.tick(mc.level);
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.level == null || mc.player == null) return;

        ChunkPos center = mc.player.chunkPosition();
        int distance = scanDistance.get();

        for (int x = -distance; x <= distance; x++) {
            for (int z = -distance; z <= distance; z++) {
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);

                if (!mc.level.hasChunk(chunk.x, chunk.z)) continue;

                DetectionResult result = scanner.getResult(chunk);
                if (result == null) continue;

                renderType(event, result, DetectionType.VINE,
                    vine.get(), vineColor.get(), vineTracer.get());

                renderType(event, result, DetectionType.KELP,
                    kelp.get(), kelpColor.get(), kelpTracer.get());

                renderType(event, result, DetectionType.BEEHIVE,
                    beehive.get(), beehiveColor.get(), beehiveTracer.get());

                renderType(event, result, DetectionType.LLAMA,
                    llama.get(), llamaColor.get(), llamaTracer.get());

                renderType(event, result, DetectionType.PILLAGER,
                    pillager.get(), pillagerColor.get(), pillagerTracer.get());

                renderType(event, result, DetectionType.DRIPSTONE,
                    dripstone.get(), dripstoneColor.get(), dripstoneTracer.get());
            }
        }
    }

    private void renderType(
        Render3DEvent event,
        DetectionResult result,
        DetectionType type,
        boolean enabled,
        SettingColor color,
        boolean tracers
    ) {
        if (!enabled) return;

        DetectionResult filtered = new DetectionResult();

        for (var pos : result.getPositions(type)) {
            filtered.add(type, pos);
        }

        renderer.render(
            event,
            filtered,
            ShapeMode.Both,
            tracers,
            color
        );
    }
}
