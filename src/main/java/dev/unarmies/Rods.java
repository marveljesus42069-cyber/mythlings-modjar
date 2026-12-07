package dev.unarmies;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** The utility rods of the addon: portals, strikes, auras, void, rain, roof and Happy Ghast rods. */
public final class Rods {
    /** rod item -> kind. Kinds ending in "@b" need a clicked block, the others work in the air. */
    public static final Map<String, String> KINDS = new LinkedHashMap<>();
    static {
        String[][] t = {
            {"rodstub_rain", "rain"}, {"rodstub_darkness", "darkness"}, {"rodstub_void", "void"},
            {"rodstub_arachnid", "thorns"}, {"rodstub_roof_zam", "roof"},
            {"rodstub_ghast_clown", "ghast:clown"}, {"rodstub_ghast_soul", "ghast:soul"},
            {"rodstub_megarod", "mega@b"},
            {"rodstub_portal_null_s", "portal:null:9:18@b"}, {"rodstub_portal_null_m", "portal:null:21:36@b"}, {"rodstub_portal_null", "portal:null:36:84@b"},
            {"rodstub_portal_nether_s", "portal:clown:9:18@b"}, {"rodstub_portal_nether_m", "portal:clown:21:36@b"}, {"rodstub_portal_nether", "portal:clown:36:84@b"},
            {"rodstub_strike_null", "strike@b"}, {"rodstub_strike_nether", "strike@b"},
        };
        for (String[] e : t) KINDS.put(e[0], e[1]);
    }

    private static final Set<UUID> DARK = new HashSet<>();
    private static final Set<UUID> THORNS = new HashSet<>();
    private static final Map<UUID, List<BlockPos>> ROOFS = new HashMap<>();
    private static int tick = 0;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tick % 20 != 0) return;
            for (ServerLevel l : server.getAllLevels()) {
                for (UUID id : DARK) {
                    Player p = l.getPlayerByUUID(id);
                    if (p == null) continue;
                    for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(100), x -> enemy(x, p)))
                        e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
                }
                for (UUID id : THORNS) {
                    Player p = l.getPlayerByUUID(id);
                    if (p == null) continue;
                    for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(50), x -> enemy(x, p)))
                        e.hurtServer(l, l.damageSources().magic(), 4.0f);
                }
            }
        });
    }

    static boolean enemy(LivingEntity x, Player p) {
        if (x == p || x instanceof Player) return false;
        if (x instanceof ArmyEntity a) return !p.getUUID().equals(a.ownerId());
        return x instanceof Monster;
    }

    static void msg(Player p, String s) {
        if (p instanceof ServerPlayer sp) sp.sendSystemMessage(Component.literal(s), true);
    }

    static ArmyEntity soldier(ServerLevel l, String type, double x, double y, double z, Player owner, boolean slowFall) {
        EntityType<ArmyEntity> t = ArmiesMod.TYPES.get(type);
        if (t == null) return null;
        ArmyEntity e = t.create(l, EntitySpawnReason.MOB_SUMMONED);
        if (e == null) return null;
        e.setPos(x, y, z);
        e.finalizeSpawn(l, l.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), EntitySpawnReason.MOB_SUMMONED, null);
        if (owner != null) e.setOwner(owner);
        if (slowFall) e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0));
        l.addFreshEntity(e);
        return e;
    }

    static List<String> legion(String prefix) {
        List<String> pool = new ArrayList<>();
        for (String n : ArmiesMod.TYPES.keySet()) if (n.equals(prefix) || n.startsWith(prefix + "_")) pool.add(n);
        return pool;
    }

    public static class RodItem extends Item {
        final String kind;
        final boolean needsBlock;
        public RodItem(String kind, Properties p) {
            super(p);
            this.needsBlock = kind.endsWith("@b");
            this.kind = kind.replace("@b", "");
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (needsBlock) return InteractionResult.PASS;
            if (level instanceof ServerLevel l) run(l, player, null, hand);
            return InteractionResult.SUCCESS;
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            if (!needsBlock) return InteractionResult.PASS;
            if (ctx.getLevel() instanceof ServerLevel l && ctx.getPlayer() != null) {
                run(l, ctx.getPlayer(), ctx.getClickedPos().above(), ctx.getHand());
                if (!ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
            }
            return InteractionResult.SUCCESS;
        }

        private void run(ServerLevel l, Player p, BlockPos at, InteractionHand hand) {
            var rnd = l.getRandom();
            String[] k = kind.split(":");
            switch (k[0]) {
                case "rain" -> {
                    l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack(), "weather rain");
                    msg(p, "The weather turns to rain.");
                    if (!p.isCreative()) p.getItemInHand(hand).shrink(1);
                }
                case "darkness" -> toggle(DARK, p, "Darkness aura");
                case "thorns" -> toggle(THORNS, p, "Thorns aura");
                case "void" -> {
                    Vec3 look = p.getLookAngle();
                    LivingEntity best = null;
                    double bestDist = 1e9;
                    for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(50),
                            x -> x != p && !(x instanceof ArmyEntity a && p.getUUID().equals(a.ownerId())))) {
                        Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0).subtract(p.getEyePosition());
                        double d = to.length();
                        if (d > 0.1 && to.normalize().dot(look) > 0.97 && d < bestDist) { best = e; bestDist = d; }
                    }
                    if (best == null) { msg(p, "Look at someone first."); return; }
                    best.setPos(best.getX(), -250.0, best.getZ());
                    msg(p, "They fell into the void.");
                }
                case "roof" -> {
                    List<BlockPos> old = ROOFS.remove(p.getUUID());
                    if (old != null) {
                        for (BlockPos b : old) if (l.getBlockState(b).is(Blocks.OBSIDIAN)) l.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
                        msg(p, "The roof is torn down.");
                    } else {
                        List<BlockPos> placed = new ArrayList<>();
                        int y = p.blockPosition().getY() + 12;
                        for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) {
                            BlockPos b = new BlockPos(p.blockPosition().getX() + dx, y, p.blockPosition().getZ() + dz);
                            if (l.getBlockState(b).isAir()) { l.setBlock(b, Blocks.OBSIDIAN.defaultBlockState(), 3); placed.add(b); }
                        }
                        ROOFS.put(p.getUUID(), placed);
                        msg(p, "An obsidian roof covers you.");
                    }
                }
                case "ghast" -> {
                    List<ArmyEntity> mine = new ArrayList<>();
                    for (Entity e : l.getEntities((Entity) null, p.getBoundingBox().inflate(64), x -> x instanceof ArmyEntity))
                        if (((ArmyEntity) e).isOwnedBy(p) && ((ArmyEntity) e).legion().equals(k[1])) mine.add((ArmyEntity) e);
                    EntityType<?> gt = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse("minecraft:happy_ghast")).orElse(null);
                    if (gt == null || mine.isEmpty()) { msg(p, "No soldiers of that legion near you."); return; }
                    int ghasts = Math.min(10, (mine.size() + 3) / 4), idx = 0;
                    for (int g = 0; g < ghasts; g++) {
                        Entity ghast = gt.create(l, EntitySpawnReason.MOB_SUMMONED);
                        if (ghast == null) continue;
                        ghast.setPos(p.getX() + (g - ghasts / 2.0) * 5, p.getY() + 4, p.getZ() + 4);
                        l.addFreshEntity(ghast);
                        for (int s = 0; s < 4 && idx < mine.size(); s++, idx++) mine.get(idx).startRiding(ghast, true, true);
                    }
                    msg(p, ghasts + " Happy Ghasts arrived.");
                    if (!p.isCreative()) p.getItemInHand(hand).shrink(1);
                }
                case "mega" -> {
                    for (int i = 0; i < 60; i++) {
                        final int ii = i;
                        double a = rnd.nextDouble() * Math.PI * 2, r = 1 + rnd.nextDouble() * 4;
                        Cannons.later(l, 10 + ii, () -> soldier(l, "null", at.getX() + 0.5 + Math.cos(a) * r, at.getY(), at.getZ() + 0.5 + Math.sin(a) * r, p, false));
                    }
                    msg(p, "60 Null sprint out of the portal.");
                }
                case "portal" -> {
                    int lo = Integer.parseInt(k[2]), hi = Integer.parseInt(k[3]);
                    int portals = lo + rnd.nextInt(hi - lo + 1);
                    List<String> pool = legion(k[1]);
                    if (pool.isEmpty()) return;
                    for (int i = 0; i < portals; i++) {
                        double a = rnd.nextDouble() * Math.PI * 2, r = 3 + rnd.nextDouble() * 22;
                        double px = at.getX() + 0.5 + Math.cos(a) * r, pz = at.getZ() + 0.5 + Math.sin(a) * r;
                        Cannons.later(l, 5 + i, () -> {
                            l.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL, px, at.getY() + 20, pz, 60, 0.8, 1.2, 0.8, 0.5);
                            l.playSound(null, net.minecraft.core.BlockPos.containing(px, at.getY() + 20, pz), net.minecraft.sounds.SoundEvents.PORTAL_TRIGGER, net.minecraft.sounds.SoundSource.HOSTILE, 0.4f, 1.4f);
                            for (int s = 0; s < 2; s++) soldier(l, pool.get(rnd.nextInt(pool.size())), px + s * 0.8, at.getY() + 20, pz, p, true);
                        });
                    }
                    msg(p, portals + " portals open above.");
                }
                case "strike" -> {
                    int n = 8 + rnd.nextInt(9);
                    for (int i = 0; i < n; i++) {
                        double dx = (rnd.nextDouble() - 0.5) * 20, dz = (rnd.nextDouble() - 0.5) * 20;
                        Cannons.later(l, 10 + i * 2, () -> Cannons.spawnAt(l, "minecraft:tnt_minecart", at.getX() + 0.5 + dx, at.getY() + 60, at.getZ() + 0.5 + dz, -1.5));
                    }
                    msg(p, "Portals open in the sky. Stand clear.");
                }
                default -> { }
            }
        }

        private static void toggle(Set<UUID> set, Player p, String name) {
            if (!set.remove(p.getUUID())) { set.add(p.getUUID()); msg(p, name + " ON"); } else msg(p, name + " OFF");
        }
    }
}
