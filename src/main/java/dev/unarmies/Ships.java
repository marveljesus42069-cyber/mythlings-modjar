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
        boolean moving, placed; int acc;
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

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (Ship s : SHIPS) {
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
        disp.register(Commands.literal("ship")
            .then(Commands.literal("start").executes(c -> control(c.getSource(), "start")))
            .then(Commands.literal("stop").executes(c -> control(c.getSource(), "stop")))
            .then(Commands.literal("remove").executes(c -> control(c.getSource(), "remove")))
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
        else {
            s.moving = false;
            for (int x = 0; x < s.d.sx; x++) for (int y = 0; y < s.d.sy; y++) for (int z = 0; z < s.d.sz; z++)
                if (s.d.at(x, y, z) >= 0) s.level.setBlock(new BlockPos(s.x + x, s.y + y, s.z + z), Blocks.AIR.defaultBlockState(), 2);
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
            Structures.place(l, name, x, y, z, () -> ship.placed = true);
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
}
