
package com.vxaddon.addon.mixin;

import com.vxaddon.addon.modules.VxFreecam;

import meteordevelopment.meteorclient.systems.modules.Modules;

import net.minecraft.client.Camera;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("RETURN"))
    private void vxaddon$updateFreecam(
        Level level,
        Entity entity,
        boolean thirdPerson,
        boolean inverseView,
        float tickDelta,
        CallbackInfo ci
    ) {
        VxFreecam freecam = Modules.get().get(VxFreecam.class);

        if (freecam == null || !freecam.isActive()) return;

        setPosition(
            freecam.getX(tickDelta),
            freecam.getY(tickDelta),
            freecam.getZ(tickDelta)
        );

        setRotation(
            freecam.getYaw(tickDelta),
            freecam.getPitch(tickDelta)
        );
    }
}
