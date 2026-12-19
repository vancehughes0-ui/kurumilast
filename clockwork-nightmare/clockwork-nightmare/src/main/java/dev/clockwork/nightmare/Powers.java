package dev.clockwork.nightmare;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Original "time bullet" powers, keyed to clock numerals. */
public final class Powers {
    public enum Power {
        QUICKENING("I - Quickening (speed up your own time)", 60),
        SLOWING_SHOT("II - Slowing Shot (drag a target's time)", 40),
        REWIND("IV - Rewind (return to ~5s ago, mend wounds)", 200),
        STASIS("VII - Stasis (freeze nearby time)", 300),
        DISMISS("XII - Dismiss (return to mortal form)", 0);

        public final String label;
        public final int cooldown;

        Power(String label, int cooldown) {
            this.label = label;
            this.cooldown = cooldown;
        }
    }

    private record Snapshot(ServerLevel level, double x, double y, double z, float health) {}

    private static final Map<UUID, ArrayDeque<Snapshot>> HISTORY = new HashMap<>();
    private static final int MAX_SNAPSHOTS = 24; // every 5 ticks -> ~6 seconds

    private Powers() {}

    public static void registerTicks() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                if (!SpiritState.isSpirit(sp)) {
                    HISTORY.remove(sp.getUUID());
                    continue;
                }
                ServerLevel sl = (ServerLevel) sp.level();
                int t = sp.tickCount;

                if (t % 5 == 0) {
                    ArrayDeque<Snapshot> q = HISTORY.computeIfAbsent(sp.getUUID(), k -> new ArrayDeque<>());
                    q.addLast(new Snapshot(sl, sp.getX(), sp.getY(), sp.getZ(), sp.getHealth()));
                    while (q.size() > MAX_SNAPSHOTS) q.removeFirst();
                }
                if (t % 20 == 0) {
                    sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, true, false));
                }
                if (t % 4 == 0) {
                    sl.sendParticles(ParticleTypes.SMOKE, sp.getX(), sp.getY() + 1.0, sp.getZ(), 2, 0.3, 0.5, 0.3, 0.01);
                }
            }
        });
    }

    public static void transform(ServerPlayer sp, ServerLevel sl) {
        SpiritState.set(sp, 1);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5f, 0.5f);
        sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 0.5, 1.0, 0.5, 0.1);
        sp.displayClientMessage(Component.literal("Midnight strikes. You are the Hour Spirit."), true);
    }

    public static void cast(ServerPlayer sp, ServerLevel sl, Power power, ItemStack stack) {
        boolean ok = true;
        switch (power) {
            case QUICKENING -> {
                sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 3));
                sp.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, 2));
                sp.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 200, 1));
            }
            case SLOWING_SHOT -> ok = slowingShot(sp, sl);
            case REWIND -> ok = rewind(sp, sl);
            case STASIS -> stasis(sp, sl);
            case DISMISS -> {
                SpiritState.set(sp, 0);
                sp.displayClientMessage(Component.literal("The clock fades. You are mortal again."), true);
                return;
            }
        }
        if (ok) {
            sl.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1f, 1f);
            if (power.cooldown > 0) sp.getCooldowns().addCooldown(stack, power.cooldown);
        }
    }

    private static boolean slowingShot(ServerPlayer sp, ServerLevel sl) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle();
        LivingEntity hit = null;
        for (double d = 1.0; d <= 40.0 && hit == null; d += 0.5) {
            Vec3 p = eye.add(look.scale(d));
            BlockPos bp = BlockPos.containing(p);
            if (!sl.getBlockState(bp).getCollisionShape(sl, bp).isEmpty()) break;
            sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            AABB box = new AABB(p, p).inflate(0.6);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive())) {
                hit = e;
                break;
            }
        }
        if (hit == null) {
            sp.displayClientMessage(Component.literal("The bullet finds nothing."), true);
            return false;
        }
        hit.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 140, 5));
        hit.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 2));
        return true;
    }

    private static boolean rewind(ServerPlayer sp, ServerLevel sl) {
        ArrayDeque<Snapshot> q = HISTORY.get(sp.getUUID());
        if (q == null || q.isEmpty()) {
            sp.displayClientMessage(Component.literal("Not enough time has passed to rewind."), true);
            return false;
        }
        Snapshot s = q.peekFirst();
        if (s.level() != sl) {
            sp.displayClientMessage(Component.literal("Time cannot be rewound across dimensions."), true);
            return false;
        }
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, sp.getX(), sp.getY() + 1, sp.getZ(), 30, 0.4, 0.8, 0.4, 0.2);
        sp.teleportTo(s.x(), s.y(), s.z());
        sp.setHealth(Math.max(sp.getHealth(), s.health()));
        sp.fallDistance = 0;
        q.clear();
        return true;
    }

    private static void stasis(ServerPlayer sp, ServerLevel sl) {
        AABB box = sp.getBoundingBox().inflate(8.0);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 9));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 9));
        }
        for (int i = 0; i < 48; i++) {
            double a = i / 48.0 * Math.PI * 2;
            sl.sendParticles(ParticleTypes.END_ROD, sp.getX() + Math.cos(a) * 8, sp.getY() + 0.2, sp.getZ() + Math.sin(a) * 8, 1, 0, 0.1, 0, 0);
        }
    }
}
