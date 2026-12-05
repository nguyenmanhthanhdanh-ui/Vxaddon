package com.vxaddon.addon.modules.vxdebug;

import com.vxaddon.addon.VxAddon;
import com.vxaddon.addon.modules.vxdebug.scanner.VxDebugScanner;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.world.level.ChunkPos;

public class VxDebug extends Module {
    private final VxDebugScanner scanner = new VxDebugScanner();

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

        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);

                if (mc.level.hasChunk(chunk.x, chunk.z)) {
                    scanner.queueChunk(chunk);
                }
            }
        }

        scanner.tick(mc.level);
    }
}
