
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
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.GameType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class SpectatorWatcher {
    private static final double RANGE = 64.0;
    private static final int ALERT_TICKS = 80;

    private final Minecraft mc = Minecraft.getInstance();

    private final Map<UUID, Alert> alerts = new HashMap<>();
    private final Set<UUID> detected = new HashSet<>();

    public SpectatorWatcher() {
        MeteorClient.EVENT_BUS.subscribe(this);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null || mc.getConnection() == null) {
            alerts.clear();
            detected.clear();
            return;
        }

        Set<UUID> current = new HashSet<>();

        for (AbstractClientPlayer player : mc.level.players()) {
            if (player == mc.player || player.isRemoved()) continue;
            if (mc.player.distanceTo(player) > RANGE) continue;

            PlayerInfo info =
                mc.getConnection().getPlayerInfo(player.getUUID());

            if (info == null || info.getGameMode() != GameType.SPECTATOR) {
                continue;
            }

            UUID id = player.getUUID();
            current.add(id);

            if (!detected.contains(id)) {
                String name = player.getName().getString();

                alerts.put(id, new Alert(
                    name,
                    player.getSkin().body().texturePath(),
                    ALERT_TICKS
                ));

                mc.player.displayClientMessage(
                    Component.literal("[VxAddon] WATCHING YOU: " + name),
                    false
                );

                mc.player.playSound(
                    SoundEvents.ELDER_GUARDIAN_CURSE,
                    1.0F,
                    1.0F
                );
            }
        }

        detected.clear();
        detected.addAll(current);

        alerts.values().removeIf(a -> --a.ticks <= 0);
    }

    @EventHandler
    private void onRender(Render2DEvent event) {
        if (mc.player == null || alerts.isEmpty()) return;

        Alert alert = alerts.values().iterator().next();

        int x = event.drawContext.guiWidth() / 2;
        int y = event.drawContext.guiHeight() / 2 - 58;

        event.drawContext.fill(
            x - 112, y - 8,
            x + 112, y + 91,
            0x88000000
        );

        if (alert.skin != null) {
            event.drawContext.blit(
                RenderPipelines.GUI_TEXTURED,
                alert.skin,
                x - 16, y - 2,
                8, 8,
                8, 8,
                64, 64
            );
        }

        drawCentered(event, "WATCHING YOU", x, y + 22, 0xFFFF3333);
        drawCentered(event, alert.name, x, y + 47, 0xFFFFFFFF);
        drawCentered(event, "ĐANG THEO DÕI BẠN!", x, y + 68, 0xFFFF3333);
    }

    private void drawCentered(
        Render2DEvent event,
        String text,
        int centerX,
        int y,
        int color
    ) {
        int width = mc.font.width(text);

        event.drawContext.drawString(
            mc.font,
            text,
            centerX - width / 2,
            y,
            color,
            true
        );
    }

    private static final class Alert {
        final String name;
        final Identifier skin;
        int ticks;

        Alert(String name, Identifier skin, int ticks) {
            this.name = name;
            this.skin = skin;
            this.ticks = ticks;
        }
    }
}
