package com.vxaddon.addon.mixin;

import com.vxaddon.addon.modules.VxFreecam;

import meteordevelopment.meteorclient.systems.modules.Modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class LocalPlayerMovementMixin {
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void vxaddon$freezePlayer(MoverType type, Vec3 movement, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null || (Object) this != minecraft.player) return;

        VxFreecam freecam = Modules.get().get(VxFreecam.class);
        if (freecam != null && freecam.isActive()) {
            ci.cancel();
        }
    }
}
