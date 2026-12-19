package dev.clockwork.nightmare.client;

import dev.clockwork.nightmare.SpiritState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.DustParticleOptions;

/**
 * Draws a spectral clock (ring, 12 numeral marks, hour + minute hands) behind every
 * transformed player, using dust particles so no custom renderer is needed.
 */
public class ClockworkNightmareClient implements ClientModInitializer {
    private static final DustParticleOptions GOLD = new DustParticleOptions(0xD4AF37, 1.0f);
    private static final DustParticleOptions MARK = new DustParticleOptions(0xFFE9A0, 1.4f);
    private static final DustParticleOptions CRIMSON = new DustParticleOptions(0x8B0000, 1.2f);

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(ClockworkNightmareClient::tick);
    }

    private static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused()) return;
        long t = level.getGameTime();
        for (AbstractClientPlayer p : level.players()) {
            if (SpiritState.isSpirit(p)) drawClock(level, p, t);
        }
    }

    private static void drawClock(ClientLevel level, AbstractClientPlayer p, long t) {
        double yaw = Math.toRadians(p.yBodyRot);
        double backX = Math.sin(yaw), backZ = -Math.cos(yaw);   // behind the player
        double rightX = Math.cos(yaw), rightZ = Math.sin(yaw);  // screen-right for a viewer in front
        double r = 1.3;
        double cx = p.getX() + backX * 1.1;
        double cy = p.getY() + 1.5;
        double cz = p.getZ() + backZ * 1.1;

        if (t % 3 == 0) {
            for (int i = 0; i < 40; i++) {
                double a = i / 40.0 * Math.PI * 2;
                plot(level, GOLD, cx, cy, cz, rightX, rightZ, Math.sin(a) * r, Math.cos(a) * r);
            }
        }
        for (int h = 0; h < 12; h++) {
            if ((t + h) % 3 != 0) continue;
            double a = h / 12.0 * Math.PI * 2;
            plot(level, MARK, cx, cy, cz, rightX, rightZ, Math.sin(a) * r * 0.85, Math.cos(a) * r * 0.85);
        }
        double minute = (t % 600) / 600.0 * Math.PI * 2;
        double hour = (t % 7200) / 7200.0 * Math.PI * 2;
        for (int i = 1; i <= 6; i++) {
            double d = i / 6.0 * r * 0.8;
            plot(level, CRIMSON, cx, cy, cz, rightX, rightZ, Math.sin(minute) * d, Math.cos(minute) * d);
        }
        for (int i = 1; i <= 4; i++) {
            double d = i / 4.0 * r * 0.5;
            plot(level, CRIMSON, cx, cy, cz, rightX, rightZ, Math.sin(hour) * d, Math.cos(hour) * d);
        }
    }

    private static void plot(ClientLevel level, DustParticleOptions o, double cx, double cy, double cz,
                             double rx, double rz, double sx, double sy) {
        level.addParticle(o, cx + rx * sx, cy + sy, cz + rz * sx, 0, 0, 0);
    }
}
