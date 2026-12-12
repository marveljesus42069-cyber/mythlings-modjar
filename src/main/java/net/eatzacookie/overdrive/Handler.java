package net.eatzacookie.overdrive;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Reads the controller once per rendered frame and drives the game. */
public final class Handler {
    private static final Look look = new Look();
    private static final Look.Ctx ctx = new Look.Ctx();
    private static final Chords chords = new Chords();
    private static final Action[] ACTIONS = Action.values();
    private static final boolean[] held = new boolean[ACTIONS.length], eff = new boolean[ACTIONS.length],
            edge = new boolean[ACTIONS.length], toggled = new boolean[ACTIONS.length], prev = new boolean[ACTIONS.length];
    private static final Profile.Bind[] binds = new Profile.Bind[ACTIONS.length];
    private static Profile.Bind[] allBinds = new Profile.Bind[ACTIONS.length];
    private static final Map<String, Boolean> keyState = new HashMap<>();
    private static final Map<String, KeyMapping> keyObj = new HashMap<>();
    private static final float[] turn = new float[2];

    private static long lastSerial = -1;
    public static long lastFrameMs = 0, lastActivityMs = 0;
    /** Exponentially averaged cost of one Handler.frame() in microseconds (diagnostics; our own work only). */
    public static float frameCostUs = 0;
    public static boolean radialOpen = false;
    public static int radialHover = -1;
    public static float[] pressAnim = new float[ACTIONS.length];
    private static long lastAnimNs = System.nanoTime();

    private Handler() {}

    public static boolean eff(Action a) { return eff[a.ordinal()]; }

    /** Clears per-profile runtime state. Called when the profile or calibration changes. */
    public static void resetState() {
        look.reset(); Pad.resetFilters();
        java.util.Arrays.fill(toggled, false);
        radialOpen = false; radialHover = -1;
    }

    public static void frame() {
        long t0 = System.nanoTime();
        Minecraft mc = Minecraft.getInstance();
        var d = Config.d;
        long now = System.currentTimeMillis();
        lastFrameMs = now;

        Haptics.ensure(now);
        if (!d.enabled || !Pad.refresh()) { radialOpen = false; releaseAll(); return; }
        Profile p = Config.p();
        boolean fresh = Pad.serial != lastSerial;
        lastSerial = Pad.serial;

        boolean inGame = mc.player != null && mc.gui.screen() == null;
        Config.layoutNow = resolveLayout(mc, p);

        if (fresh) {
            float dt = Pad.dt;
            float[] M = Pad.move(), R = Pad.look();
            var o = mc.options;

            // ---- resolve bindings (layout, modifiers, hold/toggle)
            for (int i = 0; i < ACTIONS.length; i++) binds[i] = Config.bind(ACTIONS[i]);
            int total = ACTIONS.length + p.modKeys.size();
            if (allBinds.length != total) allBinds = new Profile.Bind[total];
            System.arraycopy(binds, 0, allBinds, 0, ACTIONS.length);
            int mi = ACTIONS.length;
            for (Profile.ModKey mk : p.modKeys.values()) allBinds[mi++] = mk.bind;
            chords.update(Pad::down, allBinds, now);
            for (int i = 0; i < ACTIONS.length; i++) {
                Action a = ACTIONS[i];
                held[i] = chords.held(binds[i]);
                edge[i] = chords.tapOnly(binds[i]) ? chords.tapped(binds[i]) : held[i] && !prev[i];
                if (p.isToggle(a)) { if (inGame && edge[i]) toggled[i] = !toggled[i]; eff[i] = toggled[i]; }
                else { toggled[i] = false; eff[i] = held[i]; }
                prev[i] = held[i];
                float target = held[i] ? 1f : 0f;
                pressAnim[i] += (target - pressAnim[i]) * Math.min(1f, dt * 14f);
            }
            if (Pad.anyDown() >= 0 || Math.hypot(M[0], M[1]) > 0 || Math.hypot(R[0], R[1]) > 0) lastActivityMs = now;

            ModKeys.frame(mc, p, chords, inGame, now);
            if (inGame && edge(Action.SENS_UP)) nudgeMaster(p, 1.1f);
            if (inGame && edge(Action.SENS_DOWN)) nudgeMaster(p, 1f / 1.1f);
            if (edge(Action.SETTINGS) && mc.gui.screen() == null) mc.gui.setScreen(new SettingsScreen(null));
            if (edge(Action.PROFILE_NEXT)) Config.cycleProfile(1);
            if (edge(Action.PROFILE_PREV)) Config.cycleProfile(-1);
            if (edge(Action.LAYOUT_CYCLE)) cycleLayoutMode(p);

            if (!inGame && mc.gui.screen() != null && d.menuNav) MenuNav.frame(mc, now, dt);
            else MenuNav.idle();

            // ---- movement + held actions (only touched on change so the keyboard keeps working)
            key("w", o.keyUp, inGame && M[1] < -0.01f);
            key("s", o.keyDown, inGame && M[1] > 0.01f);
            key("a", o.keyLeft, inGame && M[0] < -0.01f);
            key("d", o.keyRight, inGame && M[0] > 0.01f);
            key("atk", o.keyAttack, inGame && eff(Action.ATTACK));
            key("use", o.keyUse, inGame && eff(Action.USE));
            boolean confirmByJump = p.radial.confirm == Profile.ConfirmMode.BUTTON && radialOpen;
            key("jmp", o.keyJump, inGame && eff(Action.JUMP) && !confirmByJump);
            key("plist", o.keyPlayerList, inGame && eff(Action.PLAYER_LIST));
            key("snk", o.keyShift, inGame && eff(Action.SNEAK));
            boolean auto = p.autoSprint && M[1] < -p.autoSprintAt;
            key("spr", o.keySprint, inGame && (eff(Action.SPRINT) || auto));

            if (inGame) {
                radial(mc, p, R);

                if (!radialOpen) {
                    fillCtx(mc, p, mc.player);
                    look.compute(R[0], R[1], dt, p.look, ctx, turn);
                    if (turn[0] != 0f || turn[1] != 0f) mc.player.turn(turn[0], turn[1]);
                } else look.reset();

                if (edge(Action.INVENTORY)) tap(o.keyInventory);
                if (edge(Action.SWAP_OFFHAND)) tap(o.keySwapOffhand);
                if (edge(Action.HOLD_TO_OFFHAND) && !mc.player.getMainHandItem().isEmpty()) tap(o.keySwapOffhand);   // only when holding something
                if (edge(Action.DROP)) tap(o.keyDrop);
                if (edge(Action.PICK_BLOCK)) tap(o.keyPickItem);
                if (edge(Action.PERSPECTIVE)) tap(o.keyTogglePerspective);
                if (edge(Action.CHAT)) tap(o.keyChat);
                if (edge(Action.SCREENSHOT)) tap(o.keyScreenshot);
                if (edge(Action.HUD_TOGGLE)) Util.toggleHud(mc);
                if (edge(Action.PAUSE)) mc.pauseGame(false);
                if (edge(Action.HOTBAR_PREV)) cycle(mc, -1);
                if (edge(Action.HOTBAR_NEXT)) cycle(mc, 1);
            } else { radialOpen = false; radialHover = -1; look.reset(); }
        }

        Rumble.frame(mc, now);
        Triggers.frame(mc, now);
        frameCostUs += ((System.nanoTime() - t0) / 1000f - frameCostUs) * 0.05f;
    }

    private static java.lang.reflect.Field rcd;
    private static boolean rcdFailed;

    private static int lastSlot = -1;

    /** Runs at the start of every client tick: hold-across-switch and faster block placing. */
    public static void tick(Minecraft mc) {
        Profile p = Config.p();
        if (mc.player == null) { lastSlot = -1; return; }
        int slot = mc.player.getInventory().getSelectedSlot();
        boolean switched = lastSlot >= 0 && slot != lastSlot;
        lastSlot = slot;
        if (!Config.d.enabled || !Pad.connected || mc.gui.screen() != null || rcdFailed || !eff(Action.USE)) return;
        // The key itself stays down through a switch, but vanilla cancels the item being used and waits out its delay.
        // Dropping the delay to 0 makes the newly selected item start straight away while Use is still held.
        if (p.keepHold && switched) limitUseDelay(mc, 0);
        if (p.fastPlace && Triggers.kind(mc.player.getMainHandItem()) == Triggers.Kind.BLOCK) limitUseDelay(mc, p.fastPlaceTicks);
    }

    private static void limitUseDelay(Minecraft mc, int max) {
        try {
            if (rcd == null) { rcd = Minecraft.class.getDeclaredField("rightClickDelay"); rcd.setAccessible(true); }
            if (rcd.getInt(mc) > max) rcd.setInt(mc, max);
        } catch (ReflectiveOperationException | RuntimeException e) { rcdFailed = true; }
    }

    private static void nudgeMaster(Profile p, float factor) {
        p.look.master = Util.clamp(p.look.master * factor, 0.05f, 5f);
        Hud.toast("Sensitivity " + Math.round(p.look.master * 100f) + "%");
        Config.save();
    }

    private static boolean edge(Action a) { return edge[a.ordinal()]; }

    // ------------------------------------------------------------------ layout
    private static String resolveLayout(Minecraft mc, Profile p) {
        var l = p.layouts;
        switch (l.mode) {
            case COMBAT: return l.combat;
            case BUILD: return l.build;
            case AUTO: {
                if (mc.player == null || mc.gui.screen() != null) return l.base;
                ItemStack s = mc.player.getMainHandItem();
                Triggers.Kind k = Triggers.kind(s);
                if (k == Triggers.Kind.BOW || k == Triggers.Kind.CROSSBOW || k == Triggers.Kind.MELEE) return l.combat;
                if (k == Triggers.Kind.BLOCK) return l.build;
                return l.base;
            }
            default: return l.base;
        }
    }

    private static void cycleLayoutMode(Profile p) {
        var l = p.layouts;
        Profile.LayoutMode next = Profile.LayoutMode.values()[(l.mode.ordinal() + 1) % Profile.LayoutMode.values().length];
        l.mode = next;                    // AUTO switches by held item; the others pin a layout
        Hud.toast("Layout: " + (next == Profile.LayoutMode.AUTO ? "Auto" : next == Profile.LayoutMode.BASE ? l.base : next == Profile.LayoutMode.COMBAT ? l.combat : l.build));
        Config.save();
    }

    // ------------------------------------------------------------------ look context
    private static void fillCtx(Minecraft mc, Profile p, Player pl) {
        var lk = p.look;
        boolean usingBow = pl.isUsingItem() && Triggers.kind(pl.getUseItem()) == Triggers.Kind.BOW;
        boolean usingAny = pl.isUsingItem();
        boolean attackHeld = eff(Action.ATTACK);
        ctx.aiming = (lk.aimOnUse && (lk.aimBowOnly ? usingBow : usingAny)) || (lk.aimOnAttack && attackHeld);
        ctx.vehicle = pl.isPassenger() || pl.isFallFlying();
        ctx.sneaking = pl.isShiftKeyDown();
        ctx.sprinting = pl.isSprinting();
        ctx.swimming = pl.isSwimming() || pl.isUnderWater();
        ctx.fine = eff(Action.FINE_AIM);
        ctx.onTarget = mc.crosshairPickEntity != null;
        ctx.attacking = attackHeld;
        ctx.usingItem = usingAny;
        ctx.airborne = !pl.onGround() && !ctx.vehicle && !ctx.swimming;
        ctx.alt = eff(Action.SENS_ALT);
        ctx.itemMult = switch (Triggers.kind(pl.getMainHandItem())) {
            case BOW -> lk.multBow; case CROSSBOW -> lk.multCrossbow; case MELEE -> lk.multMelee;
            case TOOL -> lk.multTool; case BLOCK -> lk.multBlock; default -> 1f;
        };
    }

    // ------------------------------------------------------------------ radial hotbar
    private static void radial(Minecraft mc, Profile p, float[] R) {
        var r = p.radial;
        if (r.enabled && eff(Action.RADIAL)) {
            radialOpen = true;
            if (Math.hypot(R[0], R[1]) > r.sens) radialHover = sectorAt(R[0], R[1], r);
            else if (r.confirm == Profile.ConfirmMode.RELEASE) { /* keep last hover until released */ }
            if (r.confirm == Profile.ConfirmMode.BUTTON && edge(Action.JUMP) && radialHover >= 0) mc.player.getInventory().setSelectedSlot(radialHover);
        } else if (radialOpen) {
            if (r.confirm == Profile.ConfirmMode.RELEASE && radialHover >= 0) mc.player.getInventory().setSelectedSlot(radialHover);
            radialOpen = false; radialHover = -1;
        }
    }

    /** Hotbar slot for a stick direction, honouring the radial rotation and direction settings. */
    public static int sectorAt(float x, float y, Profile.Radial r) {
        double ang = Math.atan2(x, -y) - Math.toRadians(r.rotate);
        double sector = Math.PI * 2 / 9;
        int i = (int) Math.floorMod(Math.round(ang / sector), 9L);
        return r.reverse ? (9 - i) % 9 : i;
    }

    // ------------------------------------------------------------------ key helpers
    private static void key(String id, KeyMapping k, boolean want) {
        keyObj.put(id, k);
        if (keyState.getOrDefault(id, false) != want) { keyState.put(id, want); k.setDown(want); }
    }
    private static void releaseAll() {
        ModKeys.releaseAll();
        for (var e : keyState.entrySet()) if (e.getValue()) { KeyMapping k = keyObj.get(e.getKey()); if (k != null) k.setDown(false); e.setValue(false); }
    }
    private static void tap(KeyMapping k) { KeyMapping.click(Util.keyOf(k)); }
    private static void cycle(Minecraft mc, int dir) {
        var inv = mc.player.getInventory();
        inv.setSelectedSlot(Math.floorMod(inv.getSelectedSlot() + dir, 9));
    }
}
