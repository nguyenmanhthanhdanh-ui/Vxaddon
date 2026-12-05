
package com.vxaddon.addon.modules.vxdebug;

import com.vxaddon.addon.VxAddon;

import meteordevelopment.meteorclient.systems.modules.Module;

public class VxDebug extends Module {

    public VxDebug() {
        super(
            VxAddon.CATEGORY,
            "vx-debug",
            "Detects loaded-world features and players."
        );
    }
}
