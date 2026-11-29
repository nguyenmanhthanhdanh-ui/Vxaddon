
package com.vxaddon.addon.mixin;

import com.vxaddon.addon.modules.VxFreecam;

import meteordevelopment.meteorclient.systems.modules.Modules;

import net.minecraft.client.Mouse;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseMixin {

    @Shadow
    private double cursorDeltaX;

    @Shadow
    private double cursorDeltaY;

    @Inject(method = "updateMouse", at = @At("HEAD"), cancellable = true)
    private void vxaddon$updateMouse(double tickDelta, CallbackInfo ci) {
        VxFreecam freecam = Modules.get().get(VxFreecam.class);

        if (freecam == null || !freecam.isActive()) return;

        freecam.changeLookDirection(cursorDeltaX, cursorDeltaY);

        cursorDeltaX = 0;
        cursorDeltaY = 0;

        ci.cancel();
    }
}
