package dev.unarmies;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** One class for all 210 soldiers; stats, skins and gear come from armies.json. They fight hostile mobs and anything that hurts them. */
public class ArmyEntity extends PathfinderMob {
    public ArmyEntity(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes(JsonObject d) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, d.get("hp").getAsDouble())
                .add(Attributes.ATTACK_DAMAGE, d.get("atk").getAsDouble())
                .add(Attributes.MOVEMENT_SPEED, d.get("speed").getAsDouble())
                .add(Attributes.FOLLOW_RANGE, d.get("follow").getAsDouble());
    }

    String key() { return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath(); }

    /** Skin variant: stable per entity (UUID based), computed identically on client and server. */
    public String skin() {
        JsonArray skins = ArmiesMod.DATA.get(key()).getAsJsonArray("skins");
        int i = Math.floorMod(getUUID().hashCode(), skins.size());
        return skins.get(i).getAsString();
    }

    static void msg(Player p, Component c) {
        if (p instanceof net.minecraft.server.level.ServerPlayer sp) sp.sendSystemMessage(c, true);
    }

    private static final String OWNER_TAG = "unarmies_owner_";
    private static final String STAY_TAG = "unarmies_stay";

    /** Legion prefix, e.g. "null" for null_bat_spy, "d13" for d13_*. */
    public String legion() {
        String k = key();
        int i = k.indexOf('_');
        return i < 0 ? k : k.substring(0, i);
    }

    public void setOwner(Player p) { addTag(OWNER_TAG + p.getUUID()); }

    public UUID ownerId() {
        for (String t : entityTags()) if (t.startsWith(OWNER_TAG)) {
            try { return UUID.fromString(t.substring(OWNER_TAG.length())); } catch (IllegalArgumentException ignored) { }
        }
        return null;
    }

    public boolean isOwnedBy(Player p) { UUID o = ownerId(); return o != null && o.equals(p.getUUID()); }
    public boolean isStaying() { return entityTags().contains(STAY_TAG); }

    boolean othersNear;

    /** The Null commander carries a few wither skull rods and drops them when he dies. */
    @Override
    protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        if (key().equals("commander")) {
            var rod = ArmyItems.ITEMS.get("rodstub_wither");
            if (rod != null) spawnAtLocation(level, new ItemStack(rod, 2 + random.nextInt(3)));
        }
    }

    /** Null and Soulkeepers leave each other alone while anyone else (monsters or other armies) is still around; about 1 in 10 ignore the truce. */
    boolean truceWith(LivingEntity t) {
        if (!(t instanceof ArmyEntity a) || !othersNear) return false;
        String x = legion(), y = a.legion();
        boolean pair = (x.equals("null") && y.equals("soul")) || (x.equals("soul") && y.equals("null"));
        return pair && Math.floorMod(getUUID().hashCode(), 10) != 0;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (truceWith(target)) return false;
        if (Control.isFocus(this, target) && !(target instanceof ArmyEntity a0 && ownerId() != null && ownerId().equals(a0.ownerId()))) return true;
        if (entityTags().contains(Control.PASSIVE) && getTarget() != target && getLastHurtByMob() != target) return false;
        UUID o = ownerId();
        if (o != null) {
            if (target.getUUID().equals(o)) return false;
            if (target instanceof ArmyEntity a && o.equals(a.ownerId()) && !Abilities.civil(o, legion(), a.legion())) return false;
        }
        if (target instanceof Player pl) return Abilities.hostilePlayer(this, pl) && super.canAttack(target);
        return super.canAttack(target);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isOwnedBy(player) && hand == InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty()) {
            if (!level().isClientSide()) {
                if (isStaying()) removeTag(STAY_TAG); else addTag(STAY_TAG);
                msg(player, Component.literal(isStaying() ? "Staying here." : "Following you."));
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    /** Keeps owned soldiers near their owner unless told to stay. */
    static class FollowOwnerGoal extends Goal {
        private final ArmyEntity mob;
        private Player owner;
        FollowOwnerGoal(ArmyEntity mob) { this.mob = mob; setFlags(EnumSet.of(Flag.MOVE)); }

        @Override public boolean canUse() {
            UUID id = mob.ownerId();
            if (id == null || mob.isStaying() || mob.getTarget() != null) return false;
            owner = mob.level().getPlayerByUUID(id);
            return owner != null && mob.distanceToSqr(owner) > 36.0;
        }
        @Override public boolean canContinueToUse() {
            return owner != null && !mob.isStaying() && mob.getTarget() == null && mob.distanceToSqr(owner) > 9.0;
        }
        @Override public void tick() {
            if (mob.distanceToSqr(owner) > 1024.0) mob.setPos(owner.getX(), owner.getY(), owner.getZ());
            else mob.getNavigation().moveTo(owner, 1.2);
        }
        @Override public void stop() { mob.getNavigation().stop(); owner = null; }
    }

    /** Vanilla hostile mobs (zombies, skeletons, ...) have no goal to attack custom mobs, so we point idle ones at the nearest soldier. */
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) Abilities.tick(this);
        if (!level().isClientSide() && tickCount % 20 == 3 && (legion().equals("null") || legion().equals("soul"))) {
            othersNear = !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(64.0),
                    x -> x != this && x.isAlive() && !(x instanceof Player) && (x instanceof Monster || (x instanceof ArmyEntity a && !a.legion().equals("null") && !a.legion().equals("soul")))).isEmpty();
            if (!othersNear && getTarget() instanceof ArmyEntity) { /* only the two factions left: the truce is over */ }
            else if (othersNear && truceWith(getTarget())) setTarget(null);
        }
        if (!level().isClientSide() && tickCount % 40 == 0 && getTarget() == null && ownerId() != null) {
            // rival armies: soldiers of different players and different legions fight each other (a simple stand-in for the original's wars)
            for (ArmyEntity a : level().getEntitiesOfClass(ArmyEntity.class, getBoundingBox().inflate(20.0),
                    x -> x != this && x.isAlive() && x.ownerId() != null && (x.ownerId().equals(ownerId()) ? Abilities.civil(ownerId(), legion(), x.legion()) : true) && (x.ownerId().equals(ownerId()) || (Abilities.atWar(x.ownerId(), ownerId()) || !Abilities.allied(x.ownerId(), ownerId())) && (Abilities.atWar(x.ownerId(), ownerId()) || !x.legion().equals(legion())) && !truceWith(x)))) {
                setTarget(a);
                break;
            }
        }
        if (!level().isClientSide() && tickCount % 20 == 0) Abilities.huntTick(this);
        if (!level().isClientSide() && tickCount % 20 == 0) {
            for (Monster m : level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(16.0),
                    x -> x.getTarget() == null && x.isAlive() && Cannons.wardOwner(x) == null)) {
                m.setTarget(this);
            }
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(3, new FollowOwnerGoal(this));
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Abilities.RangedGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        EntitySpawnReason reason, SpawnGroupData data) {
        JsonObject d = ArmiesMod.DATA.get(key());
        for (JsonElement e : d.getAsJsonArray("equip")) {
            JsonArray pair = e.getAsJsonArray();
            EquipmentSlot slot = switch (pair.get(0).getAsString()) {
                case "head" -> EquipmentSlot.HEAD;
                case "chest" -> EquipmentSlot.CHEST;
                case "legs" -> EquipmentSlot.LEGS;
                case "feet" -> EquipmentSlot.FEET;
                case "offhand" -> EquipmentSlot.OFFHAND;
                default -> EquipmentSlot.MAINHAND;
            };
            ItemStack made = null;
            if (pair.size() > 2 && level instanceof net.minecraft.server.level.ServerLevel sl) {
                // armour trims and enchantments from the addon's loot tables, parsed as an item stack
                try {
                    JsonObject st = new JsonObject();
                    st.addProperty("id", pair.get(1).getAsString());
                    st.addProperty("count", 1);
                    st.add("components", pair.get(2).getAsJsonObject());
                    made = ItemStack.CODEC.parse(net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, sl.registryAccess()), st).result().orElse(null);
                } catch (Exception ex) { made = null; }
            }
            if (made == null) {
                var opt = BuiltInRegistries.ITEM.getOptional(Identifier.parse(pair.get(1).getAsString()));
                if (opt.isEmpty()) continue;
                made = new ItemStack(opt.get());
            }
            setItemSlot(slot, made);
        }
        setPersistenceRequired();
        Abilities.onSpawn(this);
        setCustomName(net.minecraft.network.chat.Component.literal(d.get("name").getAsString()));
        setCustomNameVisible(true);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }
}
