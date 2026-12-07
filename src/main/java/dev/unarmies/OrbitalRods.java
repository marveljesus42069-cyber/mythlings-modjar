package dev.unarmies;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Java version of the datapack's 200 "new orbital" rods. The datapack's own bobber detection does not work reliably in 26.2,
 * so the mod watches the fishing hook itself: cast arms the rod, reeling in fires the strike where you look,
 * by running the datapack's payload function at the impact point.
 */
public final class OrbitalRods {
    private OrbitalRods() {}

    private static final Map<UUID, Integer> ARMED = new HashMap<>();

    static int rodId(ItemStack s) {
        if (s.isEmpty() || !s.is(Items.FISHING_ROD)) return 0;
        var cd = s.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return 0;
        return cd.copyTag().getIntOr("osc_new", 0);
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                boolean hooked = p.fishing != null;
                int held = rodId(p.getMainHandItem());
                Integer armed = ARMED.get(p.getUUID());
                if (hooked && armed == null && held > 0) ARMED.put(p.getUUID(), held);
                else if (!hooked && armed != null) {
                    ARMED.remove(p.getUUID());
                    if (held == armed) fire(server, p, armed);
                }
            }
        });
    }

    private static void fire(net.minecraft.server.MinecraftServer server, ServerPlayer p, int id) {
        ServerLevel lv = (ServerLevel) p.level();
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(350));
        var hit = lv.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() != HitResult.Type.BLOCK) {
            p.sendSystemMessage(Component.literal("The orbital cannon found no target: aim at a block."));
            return;
        }
        Vec3 at = hit.getLocation();
        var src = server.createCommandSourceStack().withEntity(p).withLevel(lv).withPosition(at).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(src, "function orbital_strike_cannon:payload/new/o" + String.format("%02d", id));
        p.getMainHandItem().shrink(1);
        lv.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.SHIELD_BREAK.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1f);
    }
}
