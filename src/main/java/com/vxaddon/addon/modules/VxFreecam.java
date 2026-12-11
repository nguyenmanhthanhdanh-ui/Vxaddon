
package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.events.world.ChunkOcclusionEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3d;

public class VxFreecam extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> speed = sgGeneral.add(
        new DoubleSetting.Builder()
            .name("speed")
            .description("Camera movement speed.")
            .defaultValue(1.0)
            .min(0.1)
            .max(5.0)
            .sliderMin(0.1)
            .sliderMax(5.0)
            .build()
    );

    public final Vector3d pos = new Vector3d();
    public final Vector3d prevPos = new Vector3d();

    public float yaw, pitch;
    public float prevYaw, prevPitch;

    public VxFreecam() {
        super(
            VxAddon.CATEGORY,
            "vx-freecam",
            "PT-style free camera."
        );
    }

    @Override
    public void onActivate() {
        if (mc.player == null || mc.gameRenderer == null) return;

        Vec3 camera = mc.gameRenderer.getMainCamera().position();

        pos.set(camera.x, camera.y, camera.z);
        prevPos.set(pos);

        yaw = prevYaw = mc.player.getYRot();
        pitch = prevPitch = mc.player.getXRot();
    }

    @Override
    public void onDeactivate() {
        // Không giữ trạng thái di chuyển khi tắt Freecam.
    }

    public void changeLookDirection(double x, double y) {
        double sensitivity = mc.options.sensitivity().get() * 0.6 + 0.2;
        double factor = sensitivity * sensitivity * sensitivity * 8.0;

        yaw += (float) (x * factor * 0.15);
        pitch += (float) (y * factor * 0.15);

        pitch = Mth.clamp(pitch, -90.0f, 90.0f);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.options == null) return;

        // Keep the real player stationary while only the camera is moving.
        mc.player.setDeltaMovement(Vec3.ZERO);

        prevPos.set(pos);
        prevYaw = yaw;
        prevPitch = pitch;

        boolean forward = mc.options.keyUp.isDown();
        boolean backward = mc.options.keyDown.isDown();
        boolean left = mc.options.keyLeft.isDown();
        boolean right = mc.options.keyRight.isDown();
        boolean up = mc.options.keyJump.isDown();
        boolean down = mc.options.keyShift.isDown();

        double forwardInput = (forward ? 1.0 : 0.0)
            - (backward ? 1.0 : 0.0);

        double rightInput = (right ? 1.0 : 0.0)
            - (left ? 1.0 : 0.0);

        double verticalInput = (up ? 1.0 : 0.0)
            - (down ? 1.0 : 0.0);

        double length = Math.sqrt(
            forwardInput * forwardInput +
            rightInput * rightInput
        );

        if (length > 0) {
            forwardInput /= length;
            rightInput /= length;
        }

        double velocity = speed.get()
            * (mc.options.keySprint.isDown() ? 2.0 : 1.0)
            * 0.2;

        Vec3 forwardVec = Vec3.directionFromRotation(0, yaw);
        Vec3 rightVec = Vec3.directionFromRotation(0, yaw + 90.0f);

        double dx = (
            forwardVec.x * forwardInput +
            rightVec.x * rightInput
        ) * velocity;

        double dz = (
            forwardVec.z * forwardInput +
            rightVec.z * rightInput
        ) * velocity;

        double dy = verticalInput * velocity;

        pos.add(dx, dy, dz);
    }

    @EventHandler
    private void onChunkOcclusion(ChunkOcclusionEvent event) {
        event.cancel();
    }

    public double getX(float delta) {
        return Mth.lerp(delta, prevPos.x, pos.x);
    }

    public double getY(float delta) {
        return Mth.lerp(delta, prevPos.y, pos.y);
    }

    public double getZ(float delta) {
        return Mth.lerp(delta, prevPos.z, pos.z);
    }

    public float getYaw(float delta) {
        return Mth.rotLerp(delta, prevYaw, yaw);
    }

    public float getPitch(float delta) {
        return Mth.rotLerp(delta, prevPitch, pitch);
    }
}
