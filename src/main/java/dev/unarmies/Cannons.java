package dev.unarmies;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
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

    public static void init() {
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

    private static void later(ServerLevel l, int delay, Runnable r) { TASKS.add(new Task(l, now + delay, r)); }

    private static void boom(ServerLevel l, double x, double y, double z, float power) {
        l.explode(null, x, y, z, power, Level.ExplosionInteraction.TNT);
    }

    private static Entity make(ServerLevel l, String id) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).orElse(null);
        return type == null ? null : type.create(l, EntitySpawnReason.MOB_SUMMONED);
    }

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
                for (int i = 0; i < 12; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 8, dz = (rnd.nextDouble() - 0.5) * 8;
                    later(l, 5 + i * 3, () -> {
                        Entity e = make(l, "minecraft:tnt");
                        if (e == null) return;
                        e.setPos(x + dx, y + 25, z + dz);
                        if (e instanceof PrimedTnt t) t.setFuse(60);
                        l.addFreshEntity(e);
                    });
                }
            }
            case "dogs", "horse" -> {
                String id = kind.equals("dogs") ? "minecraft:wolf" : "minecraft:horse";
                int n = kind.equals("dogs") ? 10 : 6;
                for (int i = 0; i < n; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 10, dz = (rnd.nextDouble() - 0.5) * 10;
                    later(l, 10 + i * 4, () -> spawn(l, id, x + dx, y + 30, z + dz, -0.5));
                }
            }
            case "wind" -> {
                for (int i = 0; i < 40; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 14, dz = (rnd.nextDouble() - 0.5) * 14;
                    later(l, 10 + i * 2, () -> spawn(l, "minecraft:wind_charge", x + dx, y + 30, z + dz, -1.5));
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
            case "warden" -> {
                for (int i = 0; i < 25; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 8, dz = (rnd.nextDouble() - 0.5) * 8;
                    later(l, 20 + i * 2, () -> boom(l, x + dx, y, z + dz, 4.5f));
                }
            }
            case "spiders" -> {
                for (int i = 0; i < 15; i++) {
                    double dx = (rnd.nextDouble() - 0.5) * 10, dz = (rnd.nextDouble() - 0.5) * 10;
                    later(l, 10 + i * 3, () -> spawn(l, "minecraft:cave_spider", x + dx, y + 25, z + dz, -0.5));
                }
            }
            default -> { return false; }
        }
        return true;
    }
}
