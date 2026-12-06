package dev.unarmies;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ArmyItems {
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    static void msg(Player p, Component c) {
        if (p instanceof net.minecraft.server.level.ServerPlayer sp) sp.sendSystemMessage(c, true);
    }

    /** Trigger item -> legion prefix of the soldiers it summons (from the original addon's main.js). */
    static final Map<String, String> TRIGGERS = new LinkedHashMap<>();
    static {
        String[][] t = {
            {"totem_of_null", "null"}, {"totem_of_mafia", "mafia"}, {"purple_dye_toxic", "toxic"},
            {"flow_trim_of_director", "director"}, {"popped_chorus_of_end", "end"}, {"cyan_dye_d13", "d13"},
            {"dark_blue_dye_sleepy", "sleepy"}, {"slime_of_farlanders", "farl"}, {"book_of_eggchan", "egg"},
            {"emerald_of_soulkeepers", "soul"}, {"goat_horn_of_law", "law"}, {"clowns_mask", "clown"},
            {"enchanted_spider_eye", "spider"}, {"enchanted_breeze_rod", "mist"}, {"raw_gold_of_zam", "zam"},
            {"nautilus_shell_of_pirates", "pirate"}, {"parrots_feather", "parrot"}, {"raw_iron_of_warriors", "warrior"},
            {"diamond_of_bat", "bat"}, {"powder_of_cindercrest", "cinder"},
            {"rodstub_squad_bat", "bat"}, {"rodstub_squad_cinder", "cinder"}, {"rodstub_squad_clown", "clown"},
            {"rodstub_squad_d13", "d13"}, {"rodstub_squad_dir", "director"}, {"rodstub_squad_egg", "egg"},
            {"rodstub_squad_end", "end"}, {"rodstub_squad_farl", "farl"}, {"rodstub_squad_law", "law"},
            {"rodstub_squad_mafia", "mafia"}, {"rodstub_squad_mist", "mist"}, {"rodstub_squad_null", "null"},
            {"rodstub_squad_sleepy", "sleepy"}, {"rodstub_squad_soul", "soul"}, {"rodstub_squad_spider", "spider"},
            {"rodstub_squad_tox", "toxic"}, {"rodstub_squad_warrior", "warrior"}, {"rodstub_squad_zam", "zam"},
        };
        for (String[] e : t) TRIGGERS.put(e[0], e[1]);
    }

    /**
     * Right-click: summon a squad of the legion that is yours (follows you, attacks hostile mobs).
     * Sneak + right-click: dismiss your soldiers of that legion within 64 blocks.
     */
    static class SummonItem extends Item {
        final String prefix;
        final String fixed; // exact soldier type for rank rods, else null
        final int count;
        final boolean squad; // squad rod: 10 soldiers + one commander
        SummonItem(String prefix, String fixed, int count, boolean squad, Properties p) { super(p); this.prefix = prefix; this.fixed = fixed; this.count = count; this.squad = squad; }

        private static final JsonObject SQUADS = ArmiesMod.readJson("squads.json");
        private static String squadKey(String legion) { return legion.equals("toxic") ? "tox" : legion.equals("director") ? "dir" : legion; }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            if (player.isShiftKeyDown()) {
                int n = 0;
                AABB box = player.getBoundingBox().inflate(64);
                for (Entity e : server.getEntities((Entity) null, box, x -> x instanceof ArmyEntity)) {
                    ArmyEntity a = (ArmyEntity) e;
                    if (a.isOwnedBy(player) && a.legion().equals(prefix)) { a.discard(); n++; }
                }
                msg(player, Component.literal("Dismissed " + n + " soldiers."));
                return InteractionResult.SUCCESS;
            }
            List<String> pool = new ArrayList<>();
            String commander = null;
            JsonObject sq = SQUADS.has(squadKey(prefix)) ? SQUADS.getAsJsonObject(squadKey(prefix)) : null;
            if (fixed != null) pool.add(fixed);
            else if (sq != null && sq.getAsJsonArray("soldiers").size() > 0) {
                for (var el : sq.getAsJsonArray("soldiers")) pool.add(el.getAsString());
                if (squad && sq.getAsJsonArray("commanders").size() > 0) {
                    var cs = sq.getAsJsonArray("commanders");
                    commander = cs.get(server.getRandom().nextInt(cs.size())).getAsString();
                }
            }
            else for (String n : ArmiesMod.TYPES.keySet()) if (n.equals(prefix) || n.startsWith(prefix + "_")) pool.add(n);
            if (pool.isEmpty()) return InteractionResult.FAIL;
            Vec3 look = player.getLookAngle();
            for (int i = 0; i < count; i++) {
                EntityType<ArmyEntity> t = ArmiesMod.TYPES.get(pool.get(server.getRandom().nextInt(pool.size())));
                ArmyEntity e = t.create(server, EntitySpawnReason.MOB_SUMMONED);
                if (e == null) continue;
                double x = player.getX() + look.x * 3 + (i - count / 2.0) * 1.2;
                double z = player.getZ() + look.z * 3 + (i - count / 2.0) * 0.4;
                e.setPos(x, player.getY(), z);
                e.finalizeSpawn(server, server.getCurrentDifficultyAt(BlockPos.containing(x, player.getY(), z)),
                        EntitySpawnReason.MOB_SUMMONED, null);
                e.setOwner(player);
                server.addFreshEntity(e);
            }
            if (commander != null && ArmiesMod.TYPES.containsKey(commander)) {
                ArmyEntity c = ArmiesMod.TYPES.get(commander).create(server, EntitySpawnReason.MOB_SUMMONED);
                if (c != null) {
                    double cx = player.getX() + look.x * 5, cz = player.getZ() + look.z * 5;
                    c.setPos(cx, player.getY(), cz);
                    c.finalizeSpawn(server, server.getCurrentDifficultyAt(BlockPos.containing(cx, player.getY(), cz)), EntitySpawnReason.MOB_SUMMONED, null);
                    c.setOwner(player);
                    server.addFreshEntity(c);
                }
            }
            msg(player, Component.literal("Summoned " + count + (commander != null ? " soldiers and a commander." : " soldiers.") + " Right-click one to make it stay or follow."));
            return InteractionResult.SUCCESS;
        }
    }

    static final Map<String, String> CANNONS = new LinkedHashMap<>();
    static {
        CANNONS.put("rodstub_nuke", "nuke");
        CANNONS.put("rodstub_stab", "stab");
        CANNONS.put("rodstub_wither", "wither");
        CANNONS.put("rodstub_arrows", "arrows");
        CANNONS.put("rodstub_tntrod", "tnt");
        CANNONS.put("rodstub_orbital", "orbital");
        CANNONS.put("rodstub_wardenrod", "warden");
        CANNONS.put("rodstub_dogs", "dogs");
        CANNONS.put("rodstub_horse", "horse");
        CANNONS.put("rodstub_windrod", "wind");
    }

    /** Use on a block: the shot falls on that spot. The rod is used up (like the addon's rods breaking). */
    static class CannonItem extends Item {
        final String kind;
        CannonItem(String kind, Properties p) { super(p); this.kind = kind; }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            if (!(ctx.getLevel() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            BlockPos at = ctx.getClickedPos().above();
            Cannons.fire(kind, server, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, ctx.getPlayer());
            if (ctx.getPlayer() != null) {
                msg(ctx.getPlayer(), Component.literal("Cannon fired! Stand clear."));
                if (!ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Invisibility rods: your soldiers of that legion turn invisible for a minute. */
    static class InvisItem extends Item {
        final String prefix;
        InvisItem(String prefix, Properties p) { super(p); this.prefix = prefix; }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            int n = 0;
            for (Entity e : server.getEntities((Entity) null, player.getBoundingBox().inflate(64), x -> x instanceof ArmyEntity)) {
                ArmyEntity a = (ArmyEntity) e;
                if (a.isOwnedBy(player) && a.legion().equals(prefix)) {
                    a.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 0));
                    n++;
                }
            }
            msg(player, Component.literal(n + " soldiers vanished."));
            return InteractionResult.SUCCESS;
        }
    }

    public static void register() {
        Ships.register();
        JsonObject all = ArmiesMod.readJson("items.json");
        JsonObject RANKS = ArmiesMod.readJson("ranks.json");
        for (String name : all.keySet()) {
            JsonObject d = all.getAsJsonObject(name);
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ArmiesMod.id(name));
            Item.Properties props = new Item.Properties().setId(key).stacksTo(d.get("stack").getAsInt());
            if (d.get("glint").getAsBoolean()) props = props.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            String prefix = TRIGGERS.get(name);
            String rank = RANKS.has(name) ? RANKS.get(name).getAsString() : null;
            if (rank != null) { int u = rank.indexOf('_'); prefix = u < 0 ? rank : rank.substring(0, u); }
            if (name.startsWith("rodstub_invis_")) {
                String l = name.substring("rodstub_invis_".length());
                ITEMS.put(name, Registry.register(BuiltInRegistries.ITEM, key, new InvisItem(l, props)));
                continue;
            }
            if (Rods.KINDS.containsKey(name)) {
                ITEMS.put(name, Registry.register(BuiltInRegistries.ITEM, key, new Rods.RodItem(Rods.KINDS.get(name), props)));
                continue;
            }
            Item item = CANNONS.containsKey(name) ? new CannonItem(CANNONS.get(name), props) : prefix != null ? new SummonItem(prefix, rank, name.startsWith("rodstub_squad_") ? 10 : 5, name.startsWith("rodstub_squad_"), props) : new Item(props);
            ITEMS.put(name, Registry.register(BuiltInRegistries.ITEM, key, item));
        }
    }
}
