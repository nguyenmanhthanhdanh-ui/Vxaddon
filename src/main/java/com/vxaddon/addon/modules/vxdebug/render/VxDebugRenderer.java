
package com.vxaddon.addon.modules.vxdebug.render;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public class VxDebugRenderer {
    private static final int MAX_RENDER_BLOCKS = 1500;

    public void render(
        Render3DEvent event,
        Set<BlockPos> positions,
        SettingColor color,
        ShapeMode shapeMode,
        boolean tracers
    ) {
        if (positions == null || positions.isEmpty()) return;
        if (color == null || shapeMode == null) return;

        Minecraft mc = Minecraft.getInstance();

        if (mc.gameRenderer == null || mc.player == null) return;

        Vec3 camera = mc.gameRenderer.getMainCamera().position();

        int rendered = 0;

        for (BlockPos pos : positions) {
            if (rendered >= MAX_RENDER_BLOCKS) break;
            if (pos == null) continue;

            event.renderer.box(
                pos,
                new SettingColor(color.r, color.g, color.b, 50),
                color,
                shapeMode,
                0
            );

            if (tracers) {
                event.renderer.line(
                    camera.x,
                    camera.y,
                    camera.z,
                    pos.getX() + 0.5,
                    pos.getY() + 0.5,
                    pos.getZ() + 0.5,
                    color
                );
            }

            rendered++;
        }
    }
}
