package com.vxaddon.addon.modules.vxdebug.render;

import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;
import com.vxaddon.addon.modules.vxdebug.data.DetectionType;

import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.renderer.Renderer3D;

public class VxDebugRenderer {

    public void render(
        DetectionResult result,
        ShapeMode shapeMode,
        SettingColor color
    ) {
        if (result == null || result.isEmpty()) return;

        for (DetectionType type : result.getTypes()) {
            for (var pos : result.getPositions(type)) {
                // Phần vẽ ESP sẽ được nối với Render3DEvent
                // trong module VxDebug ở bước sau.
            }
        }
    }
}
