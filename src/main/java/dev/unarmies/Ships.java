package dev.unarmies;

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
            Structures.place(l, name, x, y, z);
            ArmyItems.msg(player, Component.literal("Placing the ship (it appears over a few seconds). It stands still."));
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
