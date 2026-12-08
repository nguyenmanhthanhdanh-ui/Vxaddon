
package com.vxaddon.addon.modules.vxdebug;

import com.vxaddon.addon.VxAddon;
import com.vxaddon.addon.modules.vxdebug.scanner.VxDebugScanner;
import com.vxaddon.addon.modules.vxdebug.render.VxDebugRenderer;
import com.vxaddon.addon.modules.vxdebug.alert.VxDebugAlert;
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
    private final VxDebugAlert alerts = new VxDebugAlert();

    private final SettingGroup scan = settings.createGroup("Scan");
    private final SettingGroup alert = settings.createGroup("Alert");
    private final SettingGroup vine = settings.createGroup("Vine ESP");
    private final SettingGroup kelp = settings.createGroup("Kelp ESP");
    private final SettingGroup bee = settings.createGroup("Beehive ESP");
    private final SettingGroup llama = settings.createGroup("Llama ESP");
    private final SettingGroup pillager = settings.createGroup("Pillager ESP");
    private final SettingGroup drip = settings.createGroup("Dripstone ESP");

    // SCAN
    private final Setting<Integer> distance = scan.add(
        new IntSetting.Builder().name("scan-distance")
            .defaultValue(4).min(1).max(16).build()
    );

    private final Setting<Integer> budget = scan.add(
        new IntSetting.Builder().name("blocks-per-tick")
            .defaultValue(4096).min(512).max(16384).build()
    );

    private final Setting<Boolean> continuousScan = scan.add(
        new BoolSetting.Builder().name("continuous-scan")
            .defaultValue(true).build()
    );

    private final Setting<Integer> rescanInterval = scan.add(
        new IntSetting.Builder().name("rescan-interval")
            .defaultValue(40).min(1).max(1200).build()
    );

    // ALERT
    private final Setting<Boolean> chunkAlert =
        bool(alert, "chunk-alert", true);

    private final Setting<Boolean> soundEnabled =
        bool(alert, "sound-alerts", true);

    private final Setting<SettingColor> alertColor =
        color(alert, "alert-color", 150, 40, 210);

    private final Setting<Double> alertVolume = alert.add(
        new DoubleSetting.Builder().name("sound-volume")
            .defaultValue(1.0).min(0).max(1).build()
    );

    private final Setting<Double> alertPitch = alert.add(
        new DoubleSetting.Builder().name("sound-pitch")
            .defaultValue(1.8).min(0.5).max(2).build()
    );

    private final Setting<SettingColor> pillagerChunkColor =
        color(alert, "pillager-chunk-color", 120, 40, 50);

    private final Setting<SettingColor> llamaChunkColor =
        color(alert, "llama-chunk-color", 130, 100, 40);

    private final Setting<SettingColor> dripstoneChunkColor =
        color(alert, "dripstone-chunk-color", 40, 100, 140);

    // VINE ESP
    private final Setting<Boolean> vineEnabled = bool(vine, "enabled", true);
    private final Setting<SettingColor> vineColor = color(vine, "color", 0, 180, 30);
    private final Setting<ShapeMode> vineShape = shape(vine, "shape-mode");
    private final Setting<Boolean> vineTracer = bool(vine, "tracers", true);
    private final Setting<SettingColor> vineTracerColor = color(vine, "tracer-color", 0, 255, 0);
    private final Setting<Boolean> vineChat = bool(vine, "chat-feedback", true);
    private final Setting<Integer> minVineLength = integer(vine, "min-vine-length", 20, 1, 384);
    private final Setting<Integer> vineMinY = integer(vine, "min-y", -64, -64, 320);
    private final Setting<Integer> vineMaxY = integer(vine, "max-y", 320, -64, 320);
    private final Setting<Integer> vineRenderDistance = integer(vine, "render-distance", 128, 16, 512);
    private final Setting<Boolean> vineLimitChat = bool(vine, "limit-chat-spam", true);
    private final Setting<Integer> vineCleanup = integer(vine, "cleanup-interval", 100, 1, 1200);

    // KELP ESP
    private final Setting<Boolean> kelpEnabled = bool(kelp, "enabled", true);
    private final Setting<SettingColor> kelpColor = color(kelp, "color", 30, 150, 40);
    private final Setting<ShapeMode> kelpShape = shape(kelp, "shape-mode");
    private final Setting<Integer> minKelpColumns = integer(kelp, "min-kelp-columns", 1, 1, 1000);
    private final Setting<Boolean> kelpAtY62 = bool(kelp, "tops-at-y62", false);
    private final Setting<Boolean> kelpChat = bool(kelp, "chat-feedback", true);

    // BEEHIVE ESP
    private final Setting<Boolean> beeEnabled = bool(bee, "enabled", true);
    private final Setting<SettingColor> beeColor = color(bee, "color", 255, 190, 0);
    private final Setting<ShapeMode> beeShape = shape(bee, "shape-mode");
    private final Setting<Boolean> beeTracer = bool(bee, "tracers", true);
    private final Setting<SettingColor> beeTracerColor = color(bee, "tracer-color", 255, 220, 0);
    private final Setting<Boolean> beeChat = bool(bee, "chat-feedback", true);
    private final Setting<Boolean> beeLevel0 = bool(bee, "level-0", false);
    private final Setting<Boolean> beeLevel1 = bool(bee, "level-1", false);
    private final Setting<Boolean> beeLevel2 = bool(bee, "level-2", false);
    private final Setting<Boolean> beeLevel3 = bool(bee, "level-3", false);
    private final Setting<Boolean> beeLevel4 = bool(bee, "level-4", false);
    private final Setting<Boolean> beeLevel5 = bool(bee, "level-5", true);
    private final Setting<Boolean> beehives = bool(bee, "beehives", true);
    private final Setting<Boolean> beeNests = bool(bee, "bee-nests", true);
    private final Setting<Integer> beeMinY = integer(bee, "min-y", 50, -64, 320);
    private final Setting<Integer> beeMaxY = integer(bee, "max-y", 200, -64, 320);
    private final Setting<Boolean> beeLimitChat = bool(bee, "limit-chat-spam", true);

    // LLAMA ESP
    private final Setting<Boolean> llamaEnabled = bool(llama, "enabled", true);
    private final Setting<SettingColor> llamaColor = color(llama, "color", 255, 255, 255);
    private final Setting<ShapeMode> llamaShape = shape(llama, "shape-mode");
    private final Setting<Boolean> llamaTracer = bool(llama, "tracers", true);
    private final Setting<SettingColor> llamaTracerColor = color(llama, "tracer-color", 255, 255, 255);
    private final Setting<Boolean> llamaChat = bool(llama, "chat-feedback", true);
    private final Setting<Boolean> llamaToggleFound = bool(llama, "toggle-when-found", false);

    // PILLAGER ESP
    private final Setting<Boolean> pillagerEnabled = bool(pillager, "enabled", true);
    private final Setting<Integer> pillagerDistance = integer(pillager, "max-distance", 128, 8, 512);
    private final Setting<Boolean> pillagerCount = bool(pillager, "show-count", true);
    private final Setting<SettingColor> pillagerColor = color(pillager, "color", 255, 0, 0);
    private final Setting<ShapeMode> pillagerShape = shape(pillager, "shape-mode");
    private final Setting<Boolean> pillagerTracer = bool(pillager, "tracers", true);
    private final Setting<SettingColor> pillagerTracerColor = color(pillager, "tracer-color", 255, 0, 0);
    private final Setting<Boolean> pillagerChat = bool(pillager, "chat-feedback", true);
    private final Setting<Boolean> pillagerToggleFound = bool(pillager, "toggle-when-found", false);

    // DRIPSTONE ESP
    private final Setting<Boolean> dripEnabled = bool(drip, "enabled", true);
    private final Setting<SettingColor> dripColor = color(drip, "color", 180, 100, 255);
    private final Setting<ShapeMode> dripShape = shape(drip, "shape-mode");
    private final Setting<Boolean> dripTracer = bool(drip, "tracers", true);
    private final Setting<SettingColor> dripTracerColor = color(drip, "tracer-color", 200, 120, 255);
    private final Setting<Boolean> stalactite = bool(drip, "stalactite", true);
    private final Setting<Boolean> stalagmite = bool(drip, "stalagmite", true);
    private final Setting<Boolean> dripColumn = bool(drip, "dripstone-column", true);
    private final Setting<Integer> dripChunksPerTick = integer(drip, "chunks-per-tick", 4, 1, 64);
    private final Setting<Boolean> dripNotifications = bool(drip, "notifications", true);

    private int tickCounter;

    public VxDebug() {
        super(VxAddon.CATEGORY, "vx-debug", "VxDebug scanner and ESP.");
    }

    private Setting<Boolean> bool(SettingGroup group, String name, boolean value) {
        return group.add(new BoolSetting.Builder()
            .name(name).defaultValue(value).build());
    }

    private Setting<Integer> integer(
        SettingGroup group, String name, int value, int min, int max
    ) {
        return group.add(new IntSetting.Builder()
            .name(name).defaultValue(value).min(min).max(max)
            .sliderMax(max).build());
    }

    private Setting<SettingColor> color(
        SettingGroup group, String name, int r, int g, int b
    ) {
        return group.add(new ColorSetting.Builder()
            .name(name).defaultValue(new SettingColor(r, g, b, 255)).build());
    }

    private Setting<ShapeMode> shape(SettingGroup group, String name) {
        return group.add(new EnumSetting.Builder<ShapeMode>()
            .name(name).defaultValue(ShapeMode.Both).build());
    }

    @Override
    public void onActivate() {
        tickCounter = 0;
        scanner.clear();
    }

    @Override
    public void onDeactivate() {
        scanner.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null || mc.player == null) return;

        tickCounter++;

        ChunkPos center = mc.player.chunkPosition();
        Set<Long> activeChunks = new HashSet<>();
        int range = distance.get();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);

                if (!mc.level.hasChunk(chunk.x, chunk.z)) continue;

                activeChunks.add(chunk.toLong());

                if (continuousScan.get()
                    && tickCounter % rescanInterval.get() == 0) {
                    scanner.invalidate(chunk);
                }

                scanner.queueChunk(chunk);
            }
        }

        scanner.removeOutside(activeChunks);
        scanner.tick(mc.level, budget.get());

        for (String message : scanner.pollAlerts()) {
            if (!chunkAlert.get()) continue;
            if (!shouldNotify(message)) continue;

            alerts.notify(message);

            if (soundEnabled.get()) {
                alerts.playSound();
            }
        }
    }

    private boolean shouldNotify(String message) {
        String text = message.toUpperCase();

        if (text.contains("VINE")) return vineChat.get();
        if (text.contains("KELP")) return kelpChat.get();
        if (text.contains("BEEHIVE")) return beeChat.get();
        if (text.contains("LLAMA")) return llamaChat.get();
        if (text.contains("PILLAGER")) return pillagerChat.get();
        if (text.contains("DRIPSTONE")) return dripNotifications.get();

        return true;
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
                    vineEnabled.get(), vineColor.get(),
                    vineShape.get(), vineTracer.get());

                draw(event, result, DetectionType.KELP,
                    kelpEnabled.get(), kelpColor.get(),
                    kelpShape.get(), false);

                draw(event, result, DetectionType.BEEHIVE,
                    beeEnabled.get(), beeColor.get(),
                    beeShape.get(), beeTracer.get());

                draw(event, result, DetectionType.LLAMA,
                    llamaEnabled.get(), llamaColor.get(),
                    llamaShape.get(), llamaTracer.get());

                draw(event, result, DetectionType.PILLAGER,
                    pillagerEnabled.get(), pillagerColor.get(),
                    pillagerShape.get(), pillagerTracer.get());

                draw(event, result, DetectionType.DRIPSTONE,
                    dripEnabled.get(), dripColor.get(),
                    dripShape.get(), dripTracer.get());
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
            
