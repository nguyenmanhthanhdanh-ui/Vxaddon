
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
    private final SettingGroup sgBee = settings.createGroup("Beehive ESP");
    private final SettingGroup sgLlama = settings.createGroup("Llama ESP");
    private final SettingGroup sgPillager = settings.createGroup("Pillager ESP");
    private final SettingGroup sgDripstone = settings.createGroup("Dripstone ESP");
    private final SettingGroup sgAlert = settings.createGroup("Alert");

    private final Setting<Integer> distance = sgScan.add(
        new IntSetting.Builder().name("scan-distance")
            .defaultValue(4).min(1).max(16).sliderMax(16).build()
    );

    private final Setting<Integer> budget = sgScan.add(
        new IntSetting.Builder().name("blocks-per-tick")
            .defaultValue(4096).min(512).max(16384).sliderMax(8192).build()
    );

    private final Setting<Boolean> vineEnabled = bool(sgVine, "enabled", true);
    private final Setting<SettingColor> vineColor = color(sgVine, "color", 0, 255, 0);
    private final Setting<Boolean> vineTracer = bool(sgVine, "tracers", true);
    private final Setting<ShapeMode> vineShape = shape(sgVine);

    private final Setting<Boolean> kelpEnabled = bool(sgKelp, "enabled", true);
    private final Setting<SettingColor> kelpColor = color(sgKelp, "color", 0, 200, 255);
    private final Setting<Boolean> kelpTracer = bool(sgKelp, "tracers", true);
    private final Setting<ShapeMode> kelpShape = shape(sgKelp);

    private final Setting<Boolean> beeEnabled = bool(sgBee, "enabled", true);
    private final Setting<SettingColor> beeColor = color(sgBee, "color", 255, 180, 0);
    private final Setting<Boolean> beeTracer = bool(sgBee, "tracers", true);
    private final Setting<ShapeMode> beeShape = shape(sgBee);

    private final Setting<Boolean> llamaEnabled = bool(sgLlama, "enabled", true);
    private final Setting<SettingColor> llamaColor = color(sgLlama, "color", 255, 255, 255);
    private final Setting<Boolean> llamaTracer = bool(sgLlama, "tracers", true);
    private final Setting<ShapeMode> llamaShape = shape(sgLlama);

    private final Setting<Boolean> pillagerEnabled = bool(sgPillager, "enabled", true);
    private final Setting<SettingColor> pillagerColor = color(sgPillager, "color", 255, 0, 0);
    private final Setting<Boolean> pillagerTracer = bool(sgPillager, "tracers", true);
    private final Setting<ShapeMode> pillagerShape = shape(sgPillager);

    private final Setting<Boolean> dripEnabled = bool(sgDripstone, "enabled", true);
    private final Setting<SettingColor> dripColor = color(sgDripstone, "color", 180, 100, 255);
    private final Setting<Boolean> dripTracer = bool(sgDripstone, "tracers", true);
    private final Setting<ShapeMode> dripShape = shape(sgDripstone);

    private final Setting<Boolean> alerts = sgAlert.add(
        new BoolSetting.Builder().name("alerts").defaultValue(true).build()
    );

    public VxDebug() {
        super(VxAddon.CATEGORY, "vx-debug",
            "Scans loaded chunks for world features and entities.");
    }

    private Setting<Boolean> bool(SettingGroup group, String name, boolean value) {
        return group.add(new BoolSetting.Builder()
            .name(name).defaultValue(value).build());
    }

    private Setting<SettingColor> color(
        SettingGroup group, String name, int r, int g, int b
    ) {
        return group.add(new ColorSetting.Builder()
            .name(name)
            .defaultValue(new SettingColor(r, g, b, 255))
            .build());
    }

    private Setting<ShapeMode> shape(SettingGroup group) {
        return group.add(new EnumSetting.Builder<ShapeMode>()
            .name("shape-mode").defaultValue(ShapeMode.Both).build());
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
        Set<Long> active = new HashSet<>();
        int range = distance.get();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);

                if (!mc.level.hasChunk(chunk.x, chunk.z)) continue;

                active.add(chunk.toLong());
                scanner.queueChunk(chunk);
            }
        }

        scanner.removeOutside(active);
        scanner.tick(mc.level, budget.get());

        if (alerts.get()) {
            for (String message : scanner.pollAlerts()) {
                info(message);
            }
        } else {
            scanner.pollAlerts();
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.level == null || mc.player == null) return;

        ChunkPos center = mc.player.chunkPosition();
        int range = distance.get();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);

                if (!mc.level.hasChunk(chunk.x, chunk.z)) continue;

                DetectionResult result = scanner.getResult(chunk);
                if (result == null) continue;

                draw(event, result, DetectionType.VINE,
                    vineEnabled.get(), vineColor.get(), vineShape.get(), vineTracer.get());

                draw(event, result, DetectionType.KELP,
                    kelpEnabled.get(), kelpColor.get(), kelpShape.get(), kelpTracer.get());

                draw(event, result, DetectionType.BEEHIVE,
                    beeEnabled.get(), beeColor.get(), beeShape.get(), beeTracer.get());

                draw(event, result, DetectionType.LLAMA,
                    llamaEnabled.get(), llamaColor.get(), llamaShape.get(), llamaTracer.get());

                draw(event, result, DetectionType.PILLAGER,
                    pillagerEnabled.get(), pillagerColor.get(), pillagerShape.get(), pillagerTracer.get());

                draw(event, result, DetectionType.DRIPSTONE,
                    dripEnabled.get(), dripColor.get(), dripShape.get(), dripTracer.get());
            }
        }
    }

    private void draw(
        Render3DEvent event,
        DetectionResult result,
        DetectionType type,
        boolean enabled,
        SettingColor color,
        ShapeMode shape,
        boolean tracer
    ) {
        if (!enabled) return;

        renderer.render(
            event,
            result.getPositions(type),
            color,
            shape,
            tracer
        );
    }
}
