package dev.unarmies;

import com.google.gson.JsonObject;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ArmyItems {
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    /** A totem summons a small squad of its legion where it is used: totem_of_null -> null_*, totem_of_mafia -> mafia_*, ... */
    static class TotemItem extends Item {
        final String prefix;
        TotemItem(String prefix, Properties p) { super(p); this.prefix = prefix; }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            List<String> pool = new ArrayList<>();
            for (String n : ArmiesMod.TYPES.keySet()) if (n.startsWith(prefix + "_")) pool.add(n);
            if (pool.isEmpty()) return InteractionResult.FAIL;
            BlockPos at = ctx.getClickedPos().above();
            for (int i = 0; i < 5; i++) {
                EntityType<ArmyEntity> t = ArmiesMod.TYPES.get(pool.get(level.getRandom().nextInt(pool.size())));
                ArmyEntity e = t.create(level, EntitySpawnReason.MOB_SUMMONED);
                if (e == null) continue;
                e.setPos(at.getX() + 0.5 + (i - 2) * 1.2, at.getY(), at.getZ() + 0.5);
                e.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.MOB_SUMMONED, null);
                level.addFreshEntity(e);
            }
            if (ctx.getPlayer() != null && !ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
            return InteractionResult.SUCCESS;
        }
    }

    public static void register() {
        JsonObject all = ArmiesMod.readJson("items.json");
        for (String name : all.keySet()) {
            JsonObject d = all.getAsJsonObject(name);
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ArmiesMod.id(name));
            Item.Properties props = new Item.Properties().setId(key).stacksTo(d.get("stack").getAsInt());
            if (d.get("glint").getAsBoolean()) props = props.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            Item item = name.startsWith("totem_of_")
                    ? new TotemItem(name.substring("totem_of_".length()), props) : new Item(props);
            ITEMS.put(name, Registry.register(BuiltInRegistries.ITEM, key, item));
        }
    }
}
