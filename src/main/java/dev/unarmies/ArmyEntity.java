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

    private String key() { return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath(); }

    /** Skin variant: stable per entity (UUID based), computed identically on client and server. */
    public String skin() {
        JsonArray skins = ArmiesMod.DATA.get(key()).getAsJsonArray("skins");
        int i = Math.floorMod(getUUID().hashCode(), skins.size());
        return skins.get(i).getAsString();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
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
            BuiltInRegistries.ITEM.getOptional(Identifier.parse(pair.get(1).getAsString()))
                    .ifPresent(item -> setItemSlot(slot, new ItemStack(item)));
        }
        setPersistenceRequired();
        setCustomName(net.minecraft.network.chat.Component.literal(d.get("name").getAsString()));
        setCustomNameVisible(true);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }
}
