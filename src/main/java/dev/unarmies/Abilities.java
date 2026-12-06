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
        if (e.getMainHandItem().is(Items.MACE)) {
            eff(e, MobEffects.SLOW_FALLING, 0); // stands in for the original's Feather Falling IV boots
        }
    }

    /** Called every tick on the server: emergency healing like the original's golden apple eating. */
    public static void tick(ArmyEntity e) {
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
            return t != null && t.isAlive() && hasBow(mob);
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
}
