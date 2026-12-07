package dev.unarmies;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerLevel;

import java.util.EnumSet;

/** Soldier abilities ported (in simplified form) from the addon's ai.js: tier buffs, spies, self-healing, ranged weapons. */
public final class Abilities {
    private Abilities() {}

    private static void eff(ArmyEntity e, Holder<MobEffect> m, int amp) {
        e.addEffect(new MobEffectInstance(m, MobEffectInstance.INFINITE_DURATION, amp, false, true));
    }

    /** Permanent buffs, applied once when a soldier spawns. Commanders (60 hp) get the Law commander set, the Director (80 hp) more. */
    public static void onSpawn(ArmyEntity e) {
        String k = e.key();
        double hp = e.getMaxHealth();
        if (hp >= 80) {
            eff(e, MobEffects.RESISTANCE, 1); eff(e, MobEffects.STRENGTH, 1); eff(e, MobEffects.REGENERATION, 0);
            eff(e, MobEffects.SPEED, 0); eff(e, MobEffects.FIRE_RESISTANCE, 0);
        } else if (hp >= 60) {
            eff(e, MobEffects.RESISTANCE, 0); eff(e, MobEffects.STRENGTH, 0);
            eff(e, MobEffects.SPEED, 1); eff(e, MobEffects.FIRE_RESISTANCE, 0);
        } else if (k.startsWith("cinder_") && hp >= 40) {
            eff(e, MobEffects.STRENGTH, 0); eff(e, MobEffects.SPEED, 1); eff(e, MobEffects.FIRE_RESISTANCE, 0);
        } else if (k.startsWith("toxic_") || k.startsWith("tox_")) {
            switch (Math.floorMod(k.hashCode(), 4)) {
                case 0 -> eff(e, MobEffects.STRENGTH, 1);
                case 1 -> { eff(e, MobEffects.SPEED, 1); eff(e, MobEffects.WEAVING, 0); }
                case 2 -> eff(e, MobEffects.REGENERATION, 2);
                default -> eff(e, MobEffects.WATER_BREATHING, 0);
            }
        }
        // Spies and the Mafia stay invisible (armour still shows, like the original's hidden skins)
        if (k.contains("spy") || k.startsWith("mafia_dmem") || k.endsWith("_dmem")) eff(e, MobEffects.INVISIBILITY, 0);
        // Totems of Undying: vanilla pops them from either hand for any living entity
        boolean totemUser = k.equals("soul_sharpness") || k.equals("end_timedeo") || k.equals("warrior_phantom") || k.equals("pirate_wemmbu");
        if (totemUser || (hp >= 60 && e.getOffhandItem().isEmpty())) e.setItemSlot(EquipmentSlot.OFFHAND, new net.minecraft.world.item.ItemStack(Items.TOTEM_OF_UNDYING));
    }

    static final java.util.Set<String> ELYTRA = java.util.Set.of("elytra_commander", "cinder_shoebilly", "clown_shoebilly", "law_venthatguy",
            "mist_mistrul", "spider_wemmbu", "pirate_wemmbu", "d13_wemmbu", "egg_wemmbu", "parrot_minutetech", "mafia_marlowww");

    static boolean noFall(ArmyEntity e) { return ELYTRA.contains(e.key()) || e.getMainHandItem().is(Items.MACE); }

    public static void init() {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
            if (!(victim instanceof net.minecraft.server.level.ServerPlayer dead) || !(source.getEntity() instanceof ArmyEntity hunter)) return;
            java.util.UUID o = hunter.ownerId();
            if (o == null || !dead.getUUID().equals(BOUNTY.get(o)) || !(dead.level() instanceof ServerLevel lv)) return;
            double x = dead.getX(), y = dead.getY(), z = dead.getZ();
            BOUNTY.remove(o);
            Cannons.later(lv, 3, () -> {
                var owner = lv.getServer().getPlayerList().getPlayer(o);
                int n = 0;
                for (var it : lv.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(x - 6, y - 4, z - 6, x + 6, y + 4, z + 6))) {
                    var stack = it.getItem().copy();
                    if (owner == null) break;
                    n += stack.getCount();
                    it.discard();
                    if (!owner.getInventory().add(stack) && !stack.isEmpty()) owner.drop(stack, false);
                }
                if (owner != null) owner.sendSystemMessage(net.minecraft.network.chat.Component.literal("Your bounty hunters hand over the target's gear: " + n + " items."));
            });
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) ->
                !(victim instanceof ArmyEntity a && noFall(a) && source.is(net.minecraft.tags.DamageTypeTags.IS_FALL)));
    }

    /** Elytra mace technique: launch toward a distant target, then dive onto it (the mace smashes using the fall distance). */
    static void elytraTick(ArmyEntity e) {
        var t = e.getTarget();
        if (t == null || !ELYTRA.contains(e.key()) || !e.getMainHandItem().is(Items.MACE)) return;
        double d = e.distanceTo(t);
        if (e.tickCount % 120 == 0 && e.onGround() && d > 6 && d < 40) {
            double dx = t.getX() - e.getX(), dz = t.getZ() - e.getZ(), len = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
            e.setDeltaMovement(dx / len * 0.9, 1.5, dz / len * 0.9);
            e.hurtMarked = true;
            e.level().playSound(null, e.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.NEUTRAL, 1f, 1f);
        } else if (!e.onGround() && e.getDeltaMovement().y < 0.1 && d < 40) {
            // glide toward the target and dive onto it
            double dx = t.getX() - e.getX(), dz = t.getZ() - e.getZ(), len = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
            var m = e.getDeltaMovement();
            e.setDeltaMovement(m.x * 0.8 + dx / len * 0.12, m.y - 0.04, m.z * 0.8 + dz / len * 0.12);
        }
    }

    /** Called every tick on the server: emergency healing like the original's golden apple eating. */
    public static void tick(ArmyEntity e) {
        elytraTick(e);
        if (e.key().equals("commander") && e.tickCount % 240 == 100 && e.getTarget() != null && e.distanceTo(e.getTarget()) < 50 && e.level() instanceof ServerLevel sl) {
            var t = e.getTarget(); // the Null commander uses his wither skull rods on his enemy
            Cannons.fire("wither", sl, t.getX(), t.getY(), t.getZ(), null);
            e.level().playSound(null, e.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.5f, 0.8f);
        }
        if (e.tickCount % 200 == 0 && e.getHealth() < e.getMaxHealth() * 0.5f && e.getTarget() != null) {
            e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1));
            e.level().playSound(null, e.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 1f, 1f);
        }
    }

    public static boolean hasBow(LivingEntity e) {
        var s = e.getMainHandItem();
        return s.is(Items.CROSSBOW) || s.is(Items.BOW);
    }

    /** Shoots arrows at the target from range when holding a bow or crossbow; otherwise melee goal takes over. */
    public static class RangedGoal extends Goal {
        private final ArmyEntity mob;
        private int cooldown;
        public RangedGoal(ArmyEntity mob) { this.mob = mob; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            LivingEntity t = mob.getTarget();
            return t != null && t.isAlive() && (hasBow(mob) || mob.isPassenger());
        }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) return;
            double d = mob.distanceTo(t);
            mob.getLookControl().setLookAt(t, 30f, 30f);
            if (d > 14 || !mob.getSensing().hasLineOfSight(t)) mob.getNavigation().moveTo(t, 1.1);
            else if (d < 5) mob.getNavigation().moveTo(mob.getX() + (mob.getX() - t.getX()), mob.getY(), mob.getZ() + (mob.getZ() - t.getZ()), 1.1);
            else mob.getNavigation().stop();
            if (--cooldown <= 0 && d < 24 && mob.getSensing().hasLineOfSight(t)) {
                cooldown = 25;
                if (mob.level() instanceof ServerLevel sl) {
                    EntityType<?> at = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(net.minecraft.resources.Identifier.parse("minecraft:arrow")).orElse(null);
                    var made = at == null ? null : at.create(sl, EntitySpawnReason.TRIGGERED);
                    if (made instanceof AbstractArrow arrow) {
                        arrow.setPos(mob.getX(), mob.getEyeY() - 0.1, mob.getZ());
                        arrow.setOwner(mob);
                        double dx = t.getX() - mob.getX(), dz = t.getZ() - mob.getZ();
                        double dy = t.getY(0.33) - arrow.getY() + Math.sqrt(dx * dx + dz * dz) * 0.05;
                        arrow.shoot(dx, dy, dz, 2.0f, 1.5f);
                        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                        sl.addFreshEntity(arrow);
                        sl.playSound(null, mob.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.HOSTILE, 1f, 1f);
                    }
                }
            }
        }
    }

    // ---- alliances: /ally <player> toggles peace between your army and theirs (kept in memory until the server stops) ----
    static final java.util.Set<String> ALLIES = new java.util.HashSet<>();
    static String pair(java.util.UUID a, java.util.UUID b) { return a.compareTo(b) < 0 ? a + "_" + b : b + "_" + a; }
    public static boolean allied(java.util.UUID a, java.util.UUID b) { return ALLIES.contains(pair(a, b)); }

    public static void commands(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> d) {
        d.register(net.minecraft.commands.Commands.literal("ally").then(net.minecraft.commands.Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> {
            var me = c.getSource().getPlayerOrException();
            var other = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
            if (me == other) return 0;
            String k = pair(me.getUUID(), other.getUUID());
            boolean on = ALLIES.add(k);
            if (!on) ALLIES.remove(k);
            String m = on ? "Your armies are now allied with " + other.getName().getString() + "." : "Alliance with " + other.getName().getString() + " ended.";
            c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(m), false);
            return 1;
        })));
    }

    // ---- wars and bounties (in memory until the server stops) ----
    static final java.util.Set<String> WARS = new java.util.HashSet<>();
    static final java.util.Map<java.util.UUID, java.util.UUID> BOUNTY = new java.util.HashMap<>();
    public static boolean atWar(java.util.UUID a, java.util.UUID b) { return WARS.contains(pair(a, b)); }

    /** True when this soldier may attack that player: they are at war with the soldier's owner, or the player is the owner's bounty target. */
    public static boolean hostilePlayer(ArmyEntity e, net.minecraft.world.entity.player.Player p) {
        java.util.UUID o = e.ownerId();
        if (o == null || o.equals(p.getUUID())) return false;
        return atWar(o, p.getUUID()) || p.getUUID().equals(BOUNTY.get(o));
    }

    /** Called every second from ArmyEntity.tick(): hunt the bounty target or the war enemies' players. */
    static void huntTick(ArmyEntity e) {
        java.util.UUID o = e.ownerId();
        if (o == null || e.getTarget() != null) return;
        for (var p : e.level().getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, e.getBoundingBox().inflate(48.0), x -> x.isAlive() && !x.isCreative() && !x.isSpectator() && hostilePlayer(e, x))) {
            e.setTarget(p);
            return;
        }
    }

    // civil wars: two of YOUR armies fight each other (not Null, which never has civil wars)
    static final java.util.Set<String> CIVIL = new java.util.HashSet<>();
    static String civKey(java.util.UUID o, String a, String b) { return o + "|" + (a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a); }
    public static boolean civil(java.util.UUID o, String a, String b) { return !a.equals(b) && !a.equals("null") && !b.equals("null") && CIVIL.contains(civKey(o, a, b)); }

    public static void civilCommands(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> d) {
        var str = com.mojang.brigadier.arguments.StringArgumentType.word();
        d.register(net.minecraft.commands.Commands.literal("civilwar")
            .then(net.minecraft.commands.Commands.argument("army1", str).then(net.minecraft.commands.Commands.argument("army2", str).executes(c -> {
                var me = c.getSource().getPlayerOrException();
                String a = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "army1").toLowerCase(), b = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "army2").toLowerCase();
                if (a.equals("null") || b.equals("null")) { c.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Null never has civil wars.")); return 0; }
                if (a.equals(b)) return 0;
                boolean ok1 = false, ok2 = false;
                for (String k : ArmiesMod.TYPES.keySet()) { ok1 |= k.startsWith(a + "_"); ok2 |= k.startsWith(b + "_"); }
                if (!ok1 || !ok2) { c.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Unknown army. Use the legion name, e.g. law, cinder, mafia, soul.")); return 0; }
                String k = civKey(me.getUUID(), a, b);
                boolean on = CIVIL.add(k);
                if (!on) CIVIL.remove(k);
                String m = on ? "Civil war: your " + a + " and " + b + " soldiers now fight each other." : "Civil war between " + a + " and " + b + " is over.";
                c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(m), false);
                return 1;
            }))));
    }

    public static void warCommands(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> d) {
        d.register(net.minecraft.commands.Commands.literal("war").then(net.minecraft.commands.Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> {
            var me = c.getSource().getPlayerOrException();
            var other = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
            if (me == other) return 0;
            String k = pair(me.getUUID(), other.getUUID());
            boolean on = WARS.add(k);
            if (on) ALLIES.remove(k); else WARS.remove(k);
            String m = on ? "War declared on " + other.getName().getString() + ": your armies attack theirs and them." : "Peace with " + other.getName().getString() + ".";
            c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(m), true);
            other.sendSystemMessage(net.minecraft.network.chat.Component.literal(on ? me.getName().getString() + " declared war on you." : me.getName().getString() + " made peace with you."));
            return 1;
        })));
        d.register(net.minecraft.commands.Commands.literal("bounty")
            .then(net.minecraft.commands.Commands.literal("clear").executes(c -> {
                BOUNTY.remove(c.getSource().getPlayerOrException().getUUID());
                c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("Bounty cancelled."), false);
                return 1;
            }))
            .then(net.minecraft.commands.Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> {
                var me = c.getSource().getPlayerOrException();
                var other = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
                if (me == other) return 0;
                BOUNTY.put(me.getUUID(), other.getUUID());
                c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("Your soldiers now hunt " + other.getName().getString() + ". /bounty clear to call them off."), false);
                return 1;
            })));
    }
}
