
package com.vxaddon.addon.modules.vxdebug.alert;

import meteordevelopment.meteorclient.MeteorClient;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class VxDebugAlert {

    public void notify(String message) {
        if (MeteorClient.mc.player == null) return;

        MeteorClient.mc.player.displayClientMessage(
            Component.literal("[VxDebug] " + message),
            false
        );
    }

    public void notify(String message, BlockPos pos) {
        if (pos == null) {
            notify(message);
            return;
        }

        notify(message + " | X: " + pos.getX()
            + " Y: " + pos.getY()
            + " Z: " + pos.getZ());
    }

    public void playSound() {
        if (MeteorClient.mc.player == null
            || MeteorClient.mc.level == null) return;

        MeteorClient.mc.level.playSound(
            MeteorClient.mc.player,
            MeteorClient.mc.player.blockPosition(),
            SoundEvents.NOTE_BLOCK_PLING.value(),
            SoundSource.MASTER,
            1.0f,
            1.0f
        );
    }

    public void alert(String message, BlockPos pos, boolean sound) {
        notify(message, pos);

        if (sound) {
            playSound();
        }
    }
}
