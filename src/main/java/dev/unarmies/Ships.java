package dev.unarmies;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Airships and the tank of the addon. They are placed as in the addon (hull only, standing still); movement comes later. */
public final class Ships {
    static final String[][] KINDS = {
        {"ship_blimp", "blimp", "Cindercrest Blimp"}, {"ship_bomber", "bomber", "Mafia Bomber"},
        {"ship_skull", "skull", "Null Moving Skull"}, {"ship_tank", "tank", "Director Tank"},
    };
    // hull rotation k: 0 west, 1 north, 2 east, 3 south (same as the addon); forward vector of each
    static final int[][] FWD = {{-1, 0}, {0, -1}, {1, 0}, {0, 1}};

    static final class Ship {
        final String kind; final ServerLevel level; final int k; int x, y, z; final Structures.Data d; final UUID owner;
        boolean moving, placed, bomb; int acc, bombAcc;
        final List<ArmyEntity> crew = new ArrayList<>();
        Ship(String kind, ServerLevel level, int k, int x, int y, int z, Structures.Data d, UUID owner) {
            this.kind = kind; this.level = level; this.k = k; this.x = x; this.y = y; this.z = z; this.d = d; this.owner = owner;
        }
    }

    static final List<Ship> SHIPS = new ArrayList<>();
    static final int MAX_SHIPS = 4;

    /** One step: the hull moves one block forward, everything standing on it is carried along. */
    static void step(Ship s) {
        int fx = FWD[s.k][0], fz = FWD[s.k][1];
        ServerLevel l = s.level;
        Structures.Data d = s.d;
        AABB box = new AABB(s.x, s.y, s.z, s.x + d.sx, s.y + d.sy + 2, s.z + d.sz);
        for (Entity e : l.getEntities((Entity) null, box, x -> !x.isRemoved())) {
            if (e instanceof ServerPlayer sp) sp.connection.teleport(sp.getX() + fx, sp.getY(), sp.getZ() + fz, sp.getYRot(), sp.getXRot());
            else e.setPos(e.getX() + fx, e.getY(), e.getZ() + fz);
        }
        int minX = Math.min(s.x, s.x + fx), maxX = Math.max(s.x, s.x + fx) + d.sx - 1;
        int minZ = Math.min(s.z, s.z + fz), maxZ = Math.max(s.z, s.z + fz) + d.sz - 1;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) for (int y = s.y; y < s.y + d.sy; y++) for (int z = minZ; z <= maxZ; z++) {
            int o = d.at(x - s.x, y - s.y, z - s.z);
            int n = d.at(x - s.x - fx, y - s.y, z - s.z - fz);
            if (o == n) continue;
            mp.set(x, y, z);
            l.setBlock(mp, n >= 0 ? d.state(n) : Blocks.AIR.defaultBlockState(), n >= 0 && d.needsUpdate(n) ? 3 : 2);
        }
        s.x += fx; s.z += fz;
    }

    static java.nio.file.Path saveFile(net.minecraft.server.MinecraftServer srv) { return srv.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("unstableunits_ships.json"); }

    static void saveShips(net.minecraft.server.MinecraftServer srv) {
        try {
            com.google.gson.JsonArray a = new com.google.gson.JsonArray();
            for (Ship s : SHIPS) {
                com.google.gson.JsonObject o = new com.google.gson.JsonObject();
                o.addProperty("kind", s.kind); o.addProperty("dim", s.level.dimension().identifier().toString());
                o.addProperty("k", s.k); o.addProperty("x", s.x); o.addProperty("y", s.y); o.addProperty("z", s.z);
                o.addProperty("owner", s.owner.toString()); o.addProperty("placed", s.placed); o.addProperty("bomb", s.bomb);
                a.add(o);
            }
            java.nio.file.Files.writeString(saveFile(srv), a.toString());
        } catch (Exception ex) { /* best effort */ }
    }

    static void loadShips(net.minecraft.server.MinecraftServer srv) {
        try {
            java.nio.file.Path f = saveFile(srv);
            if (!java.nio.file.Files.exists(f)) return;
            SHIPS.clear();
            for (var el : com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonArray()) {
                var o = el.getAsJsonObject();
                ServerLevel lv = null;
                for (ServerLevel l : srv.getAllLevels()) if (l.dimension().identifier().toString().equals(o.get("dim").getAsString())) lv = l;
                if (lv == null) continue;
                String kind = o.get("kind").getAsString(); int k = o.get("k").getAsInt();
                Ship sh = new Ship(kind, lv, k, o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt(), Structures.load(kind + "_" + k), UUID.fromString(o.get("owner").getAsString()));
                sh.placed = o.get("placed").getAsBoolean(); sh.bomb = o.get("bomb").getAsBoolean();
                SHIPS.add(sh);
            }
        } catch (Exception ex) { /* best effort */ }
    }

    static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(Ships::loadShips);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(Ships::saveShips);
        ServerTickEvents.END_SERVER_TICK.register(server -> { if (server.getTickCount() % 600 == 0) saveShips(server); });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (Ship s : SHIPS) {
                if (s.bomb && s.placed && ++s.bombAcc >= 25) { s.bombAcc = 0; dropBombs(s); }
                if (!s.moving || !s.placed) continue;
                int every = s.kind.equals("tank") ? 12 : 8;
                if (++s.acc >= every) { s.acc = 0; step(s); }
            }
        });
    }

    private static Ship nearest(ServerPlayer p) {
        Ship best = null; double bd = 1e18;
        for (Ship s : SHIPS) {
            if (s.level != p.level() || !p.getUUID().equals(s.owner)) continue;
            double dd = p.distanceToSqr(s.x + s.d.sx / 2.0, s.y + s.d.sy / 2.0, s.z + s.d.sz / 2.0);
            if (dd < bd) { bd = dd; best = s; }
        }
        return best;
    }

    static void commands(CommandDispatcher<CommandSourceStack> disp) {
        // /banner <design>: plants one of the addon's 61 banner designs (0-50 or p_red, p_blue, ...) where you stand
        disp.register(Commands.literal("banner").then(Commands.argument("design", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String d = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "design");
            if (ArmiesMod.class.getResource("/structures/banner_" + d + ".json.gz") == null) { c.getSource().sendFailure(Component.literal("No such banner design.")); return 0; }
            Structures.place((ServerLevel) p.level(), "banner_" + d, p.getBlockX(), p.getBlockY(), p.getBlockZ());
            return 1;
        })));
        disp.register(Commands.literal("ship")
            .then(Commands.literal("start").executes(c -> control(c.getSource(), "start")))
            .then(Commands.literal("stop").executes(c -> control(c.getSource(), "stop")))
            .then(Commands.literal("remove").executes(c -> control(c.getSource(), "remove")))
            .then(Commands.literal("left").executes(c -> control(c.getSource(), "left")))
            .then(Commands.literal("right").executes(c -> control(c.getSource(), "right")))
            .then(Commands.literal("bomb").executes(c -> control(c.getSource(), "bomb")))
            .then(Commands.literal("drop").executes(c -> control(c.getSource(), "drop")))
            .then(Commands.literal("fire").executes(c -> control(c.getSource(), "fire")))
            .then(Commands.literal("list").executes(c -> control(c.getSource(), "list"))));
    }

    private static int control(CommandSourceStack src, String what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        Ship s = nearest(p);
        String out;
        if (what.equals("list")) {
            StringBuilder b = new StringBuilder();
            for (Ship q : SHIPS) if (p.getUUID().equals(q.owner)) b.append(q.kind).append(" at ").append(q.x).append(' ').append(q.y).append(' ').append(q.z).append(q.moving ? " (moving)" : "").append("; ");
            out = b.length() == 0 ? "You have no ships." : b.toString();
        } else if (s == null) out = "You have no ship in this dimension.";
        else if (what.equals("start")) { s.moving = true; out = "Ship started."; }
        else if (what.equals("stop")) { s.moving = false; out = "Ship stopped."; }
        else if (what.equals("bomb")) { s.bomb = !s.bomb; out = s.kind.equals("bomber") ? (s.bomb ? "Bombs away." : "Bombing stopped.") : "Only the Mafia bomber has bombs."; if (!s.kind.equals("bomber")) s.bomb = false; }
        else if (what.equals("drop")) out = drop(s);
        else if (what.equals("left") || what.equals("right")) out = turn(s, p, what.equals("right") ? 1 : 3);
        else if (what.equals("fire")) out = fire(s);
        else {
            s.moving = false;
            for (int x = 0; x < s.d.sx; x++) for (int y = 0; y < s.d.sy; y++) for (int z = 0; z < s.d.sz; z++)
                if (s.d.at(x, y, z) >= 0) s.level.setBlock(new BlockPos(s.x + x, s.y + y, s.z + z), Blocks.AIR.defaultBlockState(), 2);
            for (ArmyEntity c : s.crew) if (!c.isRemoved()) c.discard();
            SHIPS.remove(s);
            out = "Ship removed.";
        }
        final String msg = out;
        src.sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    static class ShipItem extends Item {
        final String kind;
        ShipItem(String kind, Properties p) { super(p); this.kind = kind; }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(level instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            Vec3 v = player.getLookAngle();
            int k = Math.abs(v.x) >= Math.abs(v.z) ? (v.x < 0 ? 0 : 2) : (v.z < 0 ? 1 : 3);
            String name = kind + "_" + k;
            Structures.Data d = Structures.load(name);
            int maxY = l.dimension() == Level.NETHER ? 120 : 316;
            double px = player.getX(), pz = player.getZ();
            int x, z, y;
            if (kind.equals("tank")) {
                // on the ground, its tail 5 blocks in front of the player, centred sideways
                y = (int) Math.floor(player.getY());
                int hx = FWD[k][0], hz = FWD[k][1];
                if (hx != 0) {
                    x = hx > 0 ? (int) Math.floor(px) + 5 : (int) Math.floor(px) - 5 - d.sx + 1;
                    z = (int) Math.floor(pz - d.sz / 2.0);
                } else {
                    z = hz > 0 ? (int) Math.floor(pz) + 5 : (int) Math.floor(pz) - 5 - d.sz + 1;
                    x = (int) Math.floor(px - d.sx / 2.0);
                }
                if (y + d.sy > maxY) { ArmyItems.msg(player, Component.literal("Not enough room above you for the tank.")); return InteractionResult.FAIL; }
            } else {
                x = (int) Math.floor(px - d.sx / 2.0);
                z = (int) Math.floor(pz - d.sz / 2.0);
                y = (int) Math.floor(player.getY()) + (kind.equals("skull") ? 20 : 50);
                if (y + d.sy > maxY) y = maxY - d.sy;
            }
            if (SHIPS.size() >= MAX_SHIPS) { ArmyItems.msg(player, Component.literal("There are already " + MAX_SHIPS + " ships. /ship remove one first.")); return InteractionResult.FAIL; }
            Ship ship = new Ship(kind, l, k, x, y, z, d, player.getUUID());
            SHIPS.add(ship);
            Structures.place(l, name, x, y, z, () -> { ship.placed = true; boardCrew(ship, player); });
            ArmyItems.msg(player, Component.literal("Placing the ship. When it is built, use /ship start (and /ship stop)."));
            if (!player.isCreative()) player.getItemInHand(hand).shrink(1);
            return InteractionResult.SUCCESS;
        }
    }

    static void register() {
        for (String[] s : KINDS) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ArmiesMod.id(s[0]));
            Item.Properties props = new Item.Properties().setId(key).stacksTo(1);
            ArmyItems.ITEMS.put(s[0], Registry.register(BuiltInRegistries.ITEM, key, new ShipItem(s[1], props)));
        }
    }

    // ---- crews, bombs, hatch and cannon -------------------------------------------------
    private static final com.google.gson.JsonObject SHIPDATA = ArmiesMod.readJson("shipdata.json");

    private static com.google.gson.JsonObject sd(Ship s) { return SHIPDATA.getAsJsonArray(s.kind).get(s.k).getAsJsonObject(); }

    private static int[] ints(com.google.gson.JsonObject o, String key) {
        if (!o.has(key)) return new int[0];
        var a = o.getAsJsonArray(key); int[] r = new int[a.size()];
        for (int i = 0; i < r.length; i++) r[i] = (int) Math.floor(a.get(i).getAsDouble());
        return r;
    }

    private static String[] crewTypes(String kind) {
        return switch (kind) {
            case "blimp" -> new String[]{"cinder_member"};
            case "bomber" -> new String[]{"mafia_copper", "mafia_iron", "mafia_gold"};
            case "skull" -> new String[]{"null"};
            default -> new String[]{"director_member"};
        };
    }

    private static void boardCrew(Ship s, Player owner) {
        if (!ArmiesMod.TYPES.containsKey(crewTypes(s.kind)[0])) return;
        com.google.gson.JsonObject o = sd(s);
        int[] spots;
        if (s.kind.equals("tank")) {
            int[] f = ints(o, "fire");
            if (f.length < 3) return;
            spots = new int[]{f[0], f[1], f[2], f[0] + 1, f[1], f[2], f[0] - 1, f[1], f[2], f[0], f[1], f[2] + 1};
        } else if (s.kind.equals("blimp")) {
            var p = o.getAsJsonArray("pilot");
            int px = (int) Math.floor(p.get(0).getAsDouble()), py = (int) Math.floor(p.get(1).getAsDouble()), pz = (int) Math.floor(p.get(2).getAsDouble());
            spots = new int[]{px, py, pz, px + 1, py, pz, px - 1, py, pz, px, py, pz + 1, px, py, pz - 1};
        } else spots = ints(o, "inside");
        int n = Math.min(spots.length / 3, 8);
        String[] types = crewTypes(s.kind);
        for (int i = 0; i < n; i++) {
            int idx = (i * (spots.length / 3) / n) * 3;
            ArmyEntity e = ArmiesMod.TYPES.get(types[i % types.length]).create(s.level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
            if (e == null) continue;
            double x = s.x + spots[idx] + 0.5, y = s.y + spots[idx + 1] + 1.0, z = s.z + spots[idx + 2] + 0.5;
            e.setPos(x, y, z);
            e.finalizeSpawn(s.level, s.level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED, null);
            e.setOwner(owner);
            e.addTag("unarmies_stay");
            s.level.addFreshEntity(e);
            s.crew.add(e);
        }
        ArmyItems.msg(owner, Component.literal(s.crew.size() + " crew members are on board."));
    }

    private static void dropBombs(Ship s) {
        if (!s.kind.equals("bomber")) return;
        int[] b = ints(sd(s), "bombs");
        int miny = (int) sd(s).get("miny").getAsInt();
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(net.minecraft.resources.Identifier.parse("minecraft:tnt")).orElse(null);
        if (type == null || b.length < 2) return;
        for (int i = 0; i < 3; i++) {
            int j = s.level.getRandom().nextInt(b.length / 2) * 2;
            Entity t = type.create(s.level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if (t == null) continue;
            t.setPos(s.x + b[j] + 0.5, s.y + miny - 1.5, s.z + b[j + 1] + 0.5);
            s.level.addFreshEntity(t);
        }
    }

    private static String drop(Ship s) {
        if (s.kind.equals("blimp")) {
            int[] h = ints(sd(s), "hatch");
            for (int i = 0; i + 2 < h.length; i += 3) s.level.setBlock(new BlockPos(s.x + h[i], s.y + h[i + 1], s.z + h[i + 2]), Blocks.AIR.defaultBlockState(), 3);
        }
        int n = 0;
        for (ArmyEntity c : s.crew) {
            if (c.isRemoved()) continue;
            c.removeTag("unarmies_stay");
            c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 600, 0));
            if (s.kind.equals("blimp")) { // walk to the hatch and fall through
                int[] h = ints(sd(s), "hatch");
                if (h.length >= 3) c.setPos(s.x + h[0] + 0.5, s.y + h[1] + 0.5, s.z + h[2] + 0.5);
            }
            n++;
        }
        s.crew.clear();
        return n + " soldiers dropped from the ship.";
    }

    private static String fire(Ship s) {
        if (!s.kind.equals("tank")) return "Only the Director tank has a cannon.";
        int[] f = ints(sd(s), "fire");
        if (f.length < 3) return "This tank has no cannon data.";
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(net.minecraft.resources.Identifier.parse("minecraft:fireball")).orElse(null);
        Entity t = type == null ? null : type.create(s.level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        if (!(t instanceof net.minecraft.world.entity.projectile.Projectile pr)) return "Cannot fire.";
        pr.setPos(s.x + f[0] + 0.5, s.y + f[1] + 0.5, s.z + f[2] + 0.5);
        pr.shoot(FWD[s.k][0], 0.05, FWD[s.k][1], 2.0f, 0f);
        s.level.addFreshEntity(pr);
        return "Fired.";
    }

    /** Turns a ship a quarter turn about its centre: the old hull is removed and the rotated one placed. Crew standing inside is dropped. */
    private static String turn(Ship s, ServerPlayer p, int add) {
        if (!s.placed) return "The ship is still being built.";
        s.moving = false;
        int cx = s.x + s.d.sx / 2, cz = s.z + s.d.sz / 2;
        for (int x = 0; x < s.d.sx; x++) for (int y = 0; y < s.d.sy; y++) for (int z = 0; z < s.d.sz; z++)
            if (s.d.at(x, y, z) >= 0) s.level.setBlock(new BlockPos(s.x + x, s.y + y, s.z + z), Blocks.AIR.defaultBlockState(), 2);
        for (ArmyEntity c : s.crew) if (!c.isRemoved()) { c.removeTag("unarmies_stay"); c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 400, 0)); }
        s.crew.clear();
        int k = (s.k + add) % 4;
        Structures.Data nd = Structures.load(s.kind + "_" + k);
        Ship n = new Ship(s.kind, s.level, k, cx - nd.sx / 2, s.y, cz - nd.sz / 2, nd, s.owner);
        n.bomb = s.bomb;
        SHIPS.set(SHIPS.indexOf(s), n);
        Structures.place(s.level, s.kind + "_" + k, n.x, n.y, n.z, () -> n.placed = true);
        return "Turning the ship. Crew was dropped; wait until it is rebuilt before /ship start.";
    }
}
