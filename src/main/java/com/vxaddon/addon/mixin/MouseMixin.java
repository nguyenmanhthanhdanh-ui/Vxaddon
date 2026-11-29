
package com.vxaddon.addon.mixin;

import com.vxaddon.addon.modules.VxFreecam;
import meteordevelopment.meteorclient.systems.modules.Modules;

import net.minecraft.client.MouseHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseMixin {

    @Shadow
    private double accumulatedDX;

    @Shadow
    private double accumulatedDY;

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void vxaddon$updateMouse(double timeDelta, CallbackInfo ci) {
        VxFreecam freecam = Modules.get().get(VxFreecam.class);

        if (freecam == null || !freecam.isActive()) return;

        freecam.changeLookDirection(accumulatedDX, accumulatedDY);

        accumulatedDX = 0;
        accumulatedDY = 0;

        ci.cancel();
    }
}
