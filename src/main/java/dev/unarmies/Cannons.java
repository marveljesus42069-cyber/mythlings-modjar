package dev.unarmies;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Orbital cannons rebuilt from the addon's descriptions: the rod is used on a block and the shot falls on that spot. */
public final class Cannons {
    private record Task(ServerLevel level, long at, Runnable run) { }

    private static final List<Task> TASKS = new ArrayList<>();
    private static long now = 0;

    private static final String WARD = "unarmies_ward_";
    private static final class Ward {
        final Entity e; final UUID owner; int quiet = 0;
        Ward(Entity e, UUID owner) { this.e = e; this.owner = owner; }
    }
    private static final List<Ward> WARDS = new ArrayList<>();

    static UUID wardOwner(Entity e) {
        for (String t : e.entityTags()) if (t.startsWith(WARD)) {
            try { return UUID.fromString(t.substring(WARD.length())); } catch (IllegalArgumentException ignored) { }
        }
        return null;
    }

    private static boolean wardEnemy(LivingEntity x, UUID owner) {
        if (wardOwner(x) != null || x instanceof ArmyEntity a && owner != null && owner.equals(a.ownerId())) return false;
        if (x instanceof Player p) return !p.getUUID().equals(owner);
        return x instanceof Monster;
    }

    public static void init() {
        // wardens/dogs of the cannons never hurt the one who called them or their soldiers
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) -> {
            Entity attacker = source.getEntity();
            if (attacker == null) return true;
            UUID o = wardOwner(attacker);
            if (o == null) return true;
            if (victim instanceof Player p && p.getUUID().equals(o)) return false;
            if (victim instanceof ArmyEntity a && o.equals(a.ownerId())) return false;
            return wardOwner(victim) == null;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (now % 100 != 0) return;
            for (Ward w : new ArrayList<>(WARDS)) {
                if (w.e.isRemoved()) { WARDS.remove(w); continue; }
                if (!(w.e.level() instanceof ServerLevel wl)) continue;
                List<LivingEntity> foes = wl.getEntitiesOfClass(LivingEntity.class, w.e.getBoundingBox().inflate(48), x -> wardEnemy(x, w.owner));
                if (!foes.isEmpty()) {
                    w.quiet = 0;
                    if (w.e instanceof Mob m) m.setTarget(foes.get(0));
                } else if ((w.quiet += 100) >= 1200) { w.e.discard(); WARDS.remove(w); }
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            now++;
            List<Task> due = new ArrayList<>();
            for (Task t : TASKS) if (t.at <= now) due.add(t);
            TASKS.removeAll(due);
            for (Task t : due) {
                try { t.run.run(); } catch (RuntimeException ignored) { }
            }
        });
    }

    static void later(ServerLevel l, int delay, Runnable r) { TASKS.add(new Task(l, now + delay, r)); }

    private static void boom(ServerLevel l, double x, double y, double z, float power) {
        l.explode(null, x, y, z, power, Level.ExplosionInteraction.TNT);
    }

    private static Entity make(ServerLevel l, String id) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).orElse(null);
        return type == null ? null : type.create(l, EntitySpawnReason.MOB_SUMMONED);
    }

    static void spawnAt(ServerLevel l, String id, double x, double y, double z, double dy) { spawn(l, id, x, y, z, dy); }

    private static void spawn(ServerLevel l, String id, double x, double y, double z, double dy) {
        Entity e = make(l, id);
        if (e == null) return;
        e.setPos(x, y, z);
        e.setDeltaMovement(0.0, dy, 0.0);
        l.addFreshEntity(e);
    }

    /** kind: nuke | stab | wither | arrows | tnt. Returns false for an unknown kind. */
    public static boolean fire(String kind, ServerLevel l, double x, double y, double z, net.minecraft.world.entity.player.Player owner) {
        var rnd = l.getRandom();
        switch (kind) {
            case "nuke" -> {
                for (int i = 0; i < 60; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 36, dz = (rnd.nextDouble() - 0.5) * 36;
                    later(l, 20 + i, () -> boom(l, x + dx, y, z + dz, 6.0f));
                }
            }
            case "stab" -> {
                for (int k = 0; k < 60; k++) {
                    final int kk = k;
                    later(l, 20 + k, () -> boom(l, x, y - kk * 2.5, z, 5.0f));
                }
            }
            case "wither" -> {
                for (int i = 0; i < 30; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 14, dz = (rnd.nextDouble() - 0.5) * 14;
                    later(l, 10 + i * 3, () -> spawn(l, "minecraft:wither_skull", x + dx, y + 40, z + dz, -1.2));
                }
            }
            case "arrows" -> {
                for (int i = 0; i < 80; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 16, dz = (rnd.nextDouble() - 0.5) * 16;
                    later(l, 10 + i, () -> spawn(l, "minecraft:arrow", x + dx, y + 35, z + dz, -2.5));
                }
            }
            case "tnt" -> {
                for (int i = 0; i < 8; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 6, dz = (rnd.nextDouble() - 0.5) * 6;
                    later(l, 5, () -> spawn(l, "minecraft:tnt_minecart", x + dx, y + 30, z + dz, -1.5));
                }
            }
            case "horse" -> {
                for (int i = 0; i < 6; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 10, dz = (rnd.nextDouble() - 0.5) * 10;
                    later(l, 10 + i * 4, () -> spawn(l, "minecraft:horse", x + dx, y + 30, z + dz, -0.5));
                }
            }
            case "dogs" -> {
                // 50 tamed, armoured wolves (Strength, Speed, Fire Resistance) fight for you for 5 minutes
                for (int i = 0; i < 50; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 14, dz = (rnd.nextDouble() - 0.5) * 14;
                    later(l, 5 + i / 2, () -> {
                        Entity d = make(l, "minecraft:wolf");
                        if (d == null) return;
                        d.setPos(x + dx, y + 30, z + dz);
                        if (d instanceof TamableAnimal t && owner != null) t.tame(owner);
                        if (d instanceof LivingEntity le) {
                            BuiltInRegistries.ITEM.getOptional(Identifier.parse("minecraft:wolf_armor"))
                                    .ifPresent(it -> le.setItemSlot(EquipmentSlot.BODY, new ItemStack(it)));
                            le.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 6000, 0));
                            le.addEffect(new MobEffectInstance(MobEffects.SPEED, 6000, 0));
                            le.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0));
                            le.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0));
                        }
                        l.addFreshEntity(d);
                        later(l, 6000, () -> { if (!d.isRemoved()) d.discard(); });
                    });
                }
            }
            case "warden" -> {
                // 30 friendly Wardens drop in one big ring (radius 30); they leave after a minute without enemies
                for (int i = 0; i < 30; i++) {
                    double a = i * Math.PI * 2 / 30;
                    later(l, i / 3, () -> {
                        Entity w = make(l, "minecraft:warden");
                        if (w == null) return;
                        w.setPos(x + Math.cos(a) * 30, y + 30, z + Math.sin(a) * 30);
                        if (owner != null) w.addTag(WARD + owner.getUUID());
                        if (w instanceof LivingEntity le) le.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0));
                        l.addFreshEntity(w);
                        WARDS.add(new Ward(w, owner == null ? null : owner.getUUID()));
                    });
                }
            }
            case "orbital" -> {
                // the original loads 25-60 Null and fires them to the aimed block: they arrive as YOUR soldiers
                EntityType<ArmyEntity> t = ArmiesMod.TYPES.get("null");
                if (t == null) return false;
                int n = 25 + rnd.nextInt(36);
                for (int i = 0; i < n; i++) {
                    double a = rnd.nextDouble() * Math.PI * 2, r = 1.5 + rnd.nextDouble() * 5;
                    double dx = Math.cos(a) * r, dz = Math.sin(a) * r;
                    later(l, 10 + i, () -> {
                        ArmyEntity e = t.create(l, EntitySpawnReason.MOB_SUMMONED);
                        if (e == null) return;
                        e.setPos(x + dx, y + 1, z + dz);
                        e.finalizeSpawn(l, l.getCurrentDifficultyAt(net.minecraft.core.BlockPos.containing(x + dx, y + 1, z + dz)),
                                EntitySpawnReason.MOB_SUMMONED, null);
                        if (owner != null) e.setOwner(owner);
                        l.addFreshEntity(e);
                    });
                }
            }
            default -> { return false; }
        }
        return true;
    }
}
