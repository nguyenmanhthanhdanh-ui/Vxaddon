package com.vxaddon.addon.modules.vxdebug;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Categories;

import com.vxaddon.addon.VxAddon;

public class VxDebug extends Module {

    public VxDebug() {
        super(
            VxAddon.CATEGORY,
            "vx-debug",
            "Detects loaded-world features and players."
        );
    }
}
