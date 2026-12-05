
package com.vxaddon.addon.modules.vxdebug.render;

import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;
import com.vxaddon.addon.modules.vxdebug.data.DetectionType;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

import net.minecraft.core.BlockPos;

public class VxDebugRenderer {

    public void render(
        Render3DEvent event,
        DetectionResult result,
        ShapeMode shapeMode,
        boolean tracers
    ) {
        if (result == null || result.isEmpty()) return;

        for (DetectionType type : result.getTypes()) {
            SettingColor color = getColor(type);

            for (BlockPos pos : result.getPositions(type)) {
                event.renderer.box(
                    pos,
                    new SettingColor(
                        color.r,
                        color.g,
                        color.b,
                        50
                    ),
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

    private SettingColor getColor(DetectionType type) {
        return switch (type) {
            case VINE ->
                new SettingColor(0, 255, 0, 255);

            case KELP ->
                new SettingColor(0, 200, 255, 255);

            case BEEHIVE ->
                new SettingColor(255, 180, 0, 255);

            case LLAMA ->
                new SettingColor(255, 255, 255, 255);

            case PILLAGER ->
                new SettingColor(255, 0, 0, 255);

            case DRIPSTONE ->
                new SettingColor(180, 100, 255, 255);

            case PLAYER_CHUNK ->
                new SettingColor(220, 220, 220, 255);
        };
    }
}
