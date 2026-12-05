
package com.vxaddon.addon.modules.vxdebug;

import com.vxaddon.addon.VxAddon;
import com.vxaddon.addon.modules.vxdebug.scanner.VxDebugScanner;
import com.vxaddon.addon.modules.vxdebug.render.VxDebugRenderer;
import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.world.level.ChunkPos;

import java.util.HashSet;
import java.util.Set;

public class VxDebug extends Module {
    private final VxDebugScanner scanner = new VxDebugScanner();
    private final VxDebugRenderer renderer = new VxDebugRenderer();

    private final SettingGroup sgRender = settings.createGroup("Render");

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

    public VxDebug() {
        super(VxAddon.CATEGORY, "vx-debug",
            "Detects loaded-world features and players.");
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

        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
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

        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);

                if (!mc.level.hasChunk(chunk.x, chunk.z)) continue;

                DetectionResult result = scanner.getResult(chunk);

                renderer.render(
                    event,
                    result,
                    shapeMode.get(),
                    tracers.get()
                );
            }
        }
    }
}
