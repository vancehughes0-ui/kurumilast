package dev.clockwork.nightmare;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;

/**
 * 0 = normal human. 1..N = transformed, value-1 = index of the selected Power.
 * Synced to every client so everyone sees the clock behind a transformed player.
 */
public final class SpiritState {
    public static final AttachmentType<Integer> POWER = AttachmentRegistry.create(
            ClockworkNightmare.id("spirit_power"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

    private SpiritState() {}

    public static void init() {}

    public static int get(Entity e) {
        return e.getAttachedOrElse(POWER, 0);
    }

    public static void set(Entity e, int v) {
        e.setAttached(POWER, v);
    }

    public static boolean isSpirit(Entity e) {
        return get(e) > 0;
    }
}
