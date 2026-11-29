
package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;

import meteordevelopment.meteorclient.events.meteor.KeyEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.events.world.ChunkOcclusionEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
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

    private boolean forward;
    private boolean backward;
    private boolean left;
    private boolean right;
    private boolean up;
    private boolean down;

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

        unpress();
    }

    @Override
    public void onDeactivate() {
        unpress();
    }

    private void unpress() {
        forward = false;
        backward = false;
        left = false;
        right = false;
        up = false;
        down = false;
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
        if (mc.player == null) return;

        prevPos.set(pos);
        prevYaw = yaw;
        prevPitch = pitch;

        Vec3 forwardVec = Vec3.directionFromRotation(0, yaw);
        Vec3 rightVec = Vec3.directionFromRotation(0, yaw + 90);

        double velocity = speed.get()
            * (mc.options.keySprint.isDown() ? 2.0 : 1.0)
            * 0.2;

        double dx = 0;
        double dy = 0;
        double dz = 0;

        if (forward) {
            dx += forwardVec.x * velocity;
            dz += forwardVec.z * velocity;
        }

        if (backward) {
            dx -= forwardVec.x * velocity;
            dz -= forwardVec.z * velocity;
        }

        if (right) {
            dx += rightVec.x * velocity;
            dz += rightVec.z * velocity;
        }

        if (left) {
            dx -= rightVec.x * velocity;
            dz -= rightVec.z * velocity;
        }

        if (up) dy += velocity;
        if (down) dy -= velocity;

        pos.add(dx, dy, dz);
    }

    @EventHandler
    private void onKey(KeyEvent event) {
        if (mc.screen != null) return;

        boolean pressed = event.action != KeyAction.Release;

        if (mc.options.keyUp.matches(event.input)) {
            forward = pressed;
            event.cancel();
        } else if (mc.options.keyDown.matches(event.input)) {
            backward = pressed;
            event.cancel();
        } else if (mc.options.keyLeft.matches(event.input)) {
            left = pressed;
            event.cancel();
        } else if (mc.options.keyRight.matches(event.input)) {
            right = pressed;
            event.cancel();
        } else if (mc.options.keyJump.matches(event.input)) {
            up = pressed;
            event.cancel();
        } else if (mc.options.keyShift.matches(event.input)) {
            down = pressed;
            event.cancel();
        }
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
        
