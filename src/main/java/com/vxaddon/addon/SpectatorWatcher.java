package com.vxaddon.addon;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.GameType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Always-on VxAddon warning for nearby players whose server-reported mode is Spectator. */
public final class SpectatorWatcher {
    private static final double DETECTION_RANGE = 64.0;
    private static final int ALERT_TICKS = 80;

    private final Minecraft mc = Minecraft.getInstance();
    private final Map<UUID, Alert> activeAlerts = new HashMap<>();
    private final Set<UUID> currentlyDetected = new HashSet<>();

    public SpectatorWatcher() {
        MeteorClient.EVENT_BUS.subscribe(this);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null || mc.getConnection() == null) {
            activeAlerts.clear();
            currentlyDetected.clear();
            return;
        }

        Set<UUID> detectedThisTick = new HashSet<>();
        for (AbstractClientPlayer player : mc.level.players()) {
            if (player == mc.player || player.isRemoved()) continue;
            if (mc.player.distanceTo(player) > DETECTION_RANGE) continue;

            PlayerInfo info = mc.getConnection().getPlayerInfo(player.getUUID());
            if (info == null || info.getGameMode() != GameType.SPECTATOR) continue;

            UUID id = player.getUUID();
            detectedThisTick.add(id);
            if (!currentlyDetected.contains(id)) {
                String name = player.getGameProfile().getName();
                activeAlerts.put(id, new Alert(name, player.getSkin().texture(), ALERT_TICKS));
                mc.player.displayClientMessage(
                    Component.literal("[VxAddon] " + name + " đang theo dõi bạn!"), false
                );
                mc.player.playSound(SoundEvents.ELDER_GUARDIAN_CURSE.value(), 1.0F, 1.0F);
            }
        }

        currentlyDetected.clear();
        currentlyDetected.addAll(detectedThisTick);

        activeAlerts.values().removeIf(alert -> --alert.ticksLeft <= 0);
    }

    @EventHandler
    private void onRender(Render2DEvent event) {
        if (mc.player == null || activeAlerts.isEmpty()) return;

        Alert alert = activeAlerts.values().stream().findFirst().orElse(null);
        if (alert == null) return;

        int width = event.drawContext.guiWidth();
        int height = event.drawContext.guiHeight();
        int centerX = width / 2;
        int top = height / 2 - 58;

        // Simple, compact panel matching the approved mock-up.
        event.drawContext.fill(centerX - 112, top - 8, centerX + 112, top + 91, 0x88000000);

        if (alert.skinTexture != null) {
            // Face layer (8x8 pixels) from the player's actual skin texture.
            event.drawContext.blit(
                RenderPipelines.GUI_TEXTURED, alert.skinTexture,
                centerX - 16, top - 2, 8, 8, 8, 8, 64, 64
            );
        }

        String title = "WATCHING YOU";
        int titleWidth = mc.font.width(title);
        event.drawContext.drawString(mc.font, title, centerX - titleWidth / 2, top + 22, 0xFFFF3333, true);

        int nameWidth = mc.font.width(alert.playerName);
        event.drawContext.drawString(mc.font, alert.playerName, centerX - nameWidth / 2, top + 47, 0xFFFFFFFF, true);

        String message = "ĐANG THEO DÕI BẠN!";
        int messageWidth = mc.font.width(message);
        event.drawContext.drawString(mc.font, message, centerX - messageWidth / 2, top + 68, 0xFFFF3333, true);
    }

    private static final class Alert {
        private final String playerName;
        private final ResourceLocation skinTexture;
        private int ticksLeft;

        private Alert(String playerName, ResourceLocation skinTexture, int ticksLeft) {
            this.playerName = playerName;
            this.skinTexture = skinTexture;
            this.ticksLeft = ticksLeft;
        }
    }
                                     }

