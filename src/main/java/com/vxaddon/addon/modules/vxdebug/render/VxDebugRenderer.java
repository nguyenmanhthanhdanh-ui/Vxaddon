
package com.vxaddon.addon.modules.vxdebug.render;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

import net.minecraft.core.BlockPos;

import java.util.Set;

public class VxDebugRenderer {

    public void render(
        Render3DEvent event,
        Set<BlockPos> positions,
        SettingColor color,
        ShapeMode shapeMode,
        boolean tracers
    ) {
        if (positions == null || positions.isEmpty()) return;

        for (BlockPos pos : positions) {
            event.renderer.box(
                pos,
                new SettingColor(color.r, color.g, color.b, 50),
                color,
                shapeMode,
                0
            );

            if (tracers) {
                event.renderer.line(
                    RenderUtils.center.x,
                    RenderUtils.center.y,
                    RenderUtils.center.z,
                    pos.getX() + 0.5,
                    pos.getY() + 0.5,
                    pos.getZ() + 0.5,
                    color
                );
            }
        }
    }
}
