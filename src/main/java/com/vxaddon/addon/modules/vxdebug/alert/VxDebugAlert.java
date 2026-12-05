package com.vxaddon.addon.modules.vxdebug.alert;

import meteordevelopment.meteorclient.MeteorClient;

public class VxDebugAlert {

    public void notify(String message) {
        if (MeteorClient.mc.player == null) return;

        MeteorClient.mc.player.displayClientMessage(
            net.minecraft.network.chat.Component.literal(message),
            false
        );
    }
}
