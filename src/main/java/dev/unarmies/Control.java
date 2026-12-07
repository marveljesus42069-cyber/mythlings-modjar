package dev.unarmies;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Army control: punching something sends your soldiers after it, plus a clickable menu (/army or the Command Baton). */
public final class Control {
    private Control() {}

    /** Set by the client entrypoint: opens the control screen. Null on a dedicated server. */
    public static Runnable OPEN_MENU;

    static final double RANGE = 96.0;
    static final String PASSIVE = "unarmies_passive";
    /** owner -> the entity they last ordered an attack on */
    static final Map<UUID, UUID> FOCUS = new HashMap<>();
    /** owner -> which legion the menu currently controls ("" = all) */
    static final Map<UUID, String> SELECTED = new HashMap<>();

    public static boolean isFocus(ArmyEntity e, LivingEntity t) {
        UUID o = e.ownerId();
        return o != null && t.getUUID().equals(FOCUS.get(o));
    }

    static List<ArmyEntity> mine(ServerPlayer p) {
        String sel = SELECTED.getOrDefault(p.getUUID(), "");
        List<ArmyEntity> out = new ArrayList<>();
        for (Entity e : ((ServerLevel) p.level()).getEntities((Entity) null, p.getBoundingBox().inflate(RANGE), x -> x instanceof ArmyEntity)) {
            ArmyEntity a = (ArmyEntity) e;
            if (a.isOwnedBy(p) && (sel.isEmpty() || a.legion().equals(sel))) out.add(a);
        }
        return out;
    }

    static void order(ServerPlayer p, LivingEntity target) {
        FOCUS.put(p.getUUID(), target.getUUID());
        int n = 0;
        for (ArmyEntity a : mine(p)) { a.setTarget(target); n++; }
        if (n > 0) ArmyItems.msg(p, Component.literal(n + " soldiers attack " + target.getName().getString() + "."));
    }

    public static void init() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp) || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (entity instanceof LivingEntity t && !(entity instanceof ArmyEntity a && a.isOwnedBy(sp)) && t != sp && t.isAlive()) order(sp, t);
            return InteractionResult.PASS;
        });
        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((d, ra, env) -> commands(d));
    }

    // ---- the menu ----
    private static MutableComponent btn(String label, String cmd, int color) {
        return Component.literal("[" + label + "] ").setStyle(Style.EMPTY.withColor(color).withBold(true).withClickEvent(new ClickEvent.RunCommand(cmd)));
    }

    static void menu(ServerPlayer p) {
        String sel = SELECTED.getOrDefault(p.getUUID(), "");
        int n = mine(p).size();
        ArmyItems.msg(p, Component.literal("=== Army control: " + (sel.isEmpty() ? "all armies" : sel) + " (" + n + " soldiers nearby) ===").withStyle(net.minecraft.ChatFormatting.GOLD));
        p.sendSystemMessage(Component.empty().append(btn("Follow me", "/army follow", 0x55FF55)).append(btn("Stay here", "/army stay", 0xFFAA00)).append(btn("Come to me", "/army come", 0x55FFFF)));
        p.sendSystemMessage(Component.empty().append(btn("Attack nearest enemy", "/army attack", 0xFF5555)).append(btn("Stop fighting", "/army stop", 0xAAAAAA)));
        p.sendSystemMessage(Component.empty().append(btn("Aggressive (default)", "/army aggressive", 0xFF5555)).append(btn("Passive (only what I punch)", "/army passive", 0x55AAFF)));
        p.sendSystemMessage(Component.empty().append(btn("Heal all", "/army heal", 0xFF55FF)).append(btn("Dismiss", "/army dismiss", 0xAA0000)));
        MutableComponent pick = Component.literal("Control: ").withStyle(net.minecraft.ChatFormatting.GRAY).append(btn("ALL", "/army select all", 0xFFFFFF));
        java.util.TreeSet<String> legions = new java.util.TreeSet<>();
        for (ArmyEntity a : mine(p)) legions.add(a.legion());
        for (String l : legions) pick.append(btn(l, "/army select " + l, 0xFFFF55));
        p.sendSystemMessage(pick);
        p.sendSystemMessage(Component.literal("Tip: punch any mob and your soldiers go after it.").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }

    private static int run(CommandSourceStack src, String what, String arg) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (what.equals("menu")) { menu(p); return 1; }
        if (what.equals("select")) {
            SELECTED.put(p.getUUID(), arg == null || arg.equals("all") ? "" : arg.toLowerCase());
            menu(p);
            return 1;
        }
        List<ArmyEntity> list = mine(p);
        int n = list.size();
        switch (what) {
            case "follow" -> { for (ArmyEntity a : list) a.removeTag("unarmies_stay"); ArmyItems.msg(p, Component.literal(n + " soldiers follow you.")); }
            case "stay" -> { for (ArmyEntity a : list) { a.addTag("unarmies_stay"); a.getNavigation().stop(); } ArmyItems.msg(p, Component.literal(n + " soldiers hold their position.")); }
            case "come" -> {
                int i = 0;
                for (ArmyEntity a : list) { double ang = i++ * 0.7; a.teleportTo(p.getX() + Math.cos(ang) * (2 + i / 8), p.getY(), p.getZ() + Math.sin(ang) * (2 + i / 8)); }
                ArmyItems.msg(p, Component.literal(n + " soldiers rally to you."));
            }
            case "attack" -> {
                LivingEntity best = null; double bd = 1e18;
                for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(40), x -> x.isAlive() && x != p && !(x instanceof ArmyEntity a && a.isOwnedBy(p)) && !(x instanceof Player))) {
                    double dd = t.distanceToSqr(p);
                    if (dd < bd) { bd = dd; best = t; }
                }
                if (best == null) ArmyItems.msg(p, Component.literal("No enemy nearby.")); else order(p, best);
            }
            case "stop" -> { FOCUS.remove(p.getUUID()); for (ArmyEntity a : list) a.setTarget(null); ArmyItems.msg(p, Component.literal(n + " soldiers stand down.")); }
            case "passive" -> { for (ArmyEntity a : list) { a.addTag(PASSIVE); a.setTarget(null); } ArmyItems.msg(p, Component.literal(n + " soldiers are passive: they only fight what you punch (or what hits them).")); }
            case "aggressive" -> { for (ArmyEntity a : list) a.removeTag(PASSIVE); ArmyItems.msg(p, Component.literal(n + " soldiers attack enemies on sight.")); }
            case "heal" -> { for (ArmyEntity a : list) a.setHealth(a.getMaxHealth()); ArmyItems.msg(p, Component.literal(n + " soldiers healed.")); }
            case "dismiss" -> { for (ArmyEntity a : list) a.discard(); ArmyItems.msg(p, Component.literal(n + " soldiers dismissed.")); }
            default -> { }
        }
        return n;
    }

    static void commands(CommandDispatcher<CommandSourceStack> d) {
        var root = Commands.literal("army").executes(c -> run(c.getSource(), "menu", null));
        for (String w : new String[]{"menu", "follow", "stay", "come", "attack", "stop", "passive", "aggressive", "heal", "dismiss"})
            root.then(Commands.literal(w).executes(c -> run(c.getSource(), w, null)));
        root.then(Commands.literal("select").then(Commands.argument("legion", StringArgumentType.word()).executes(c -> run(c.getSource(), "select", StringArgumentType.getString(c, "legion")))));
        d.register(root);
    }

    // ---- the Command Baton item ----
    static class Baton extends Item {
        Baton(Properties p) { super(p); }
        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) { if (OPEN_MENU != null && !player.isShiftKeyDown()) OPEN_MENU.run(); }
            else if (player instanceof ServerPlayer sp && (player.isShiftKeyDown() || OPEN_MENU == null)) menu(sp);
            return InteractionResult.SUCCESS;
        }
    }

    static void register() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ArmiesMod.id("command_baton"));
        ArmyItems.ITEMS.put("command_baton", Registry.register(BuiltInRegistries.ITEM, key, new Baton(new Item.Properties().setId(key).stacksTo(1))));
    }
}
