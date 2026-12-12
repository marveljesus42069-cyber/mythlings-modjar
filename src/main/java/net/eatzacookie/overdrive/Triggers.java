package net.eatzacookie.overdrive;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;

/**
 * DualSense adaptive triggers + lightbar. Only active when SDL3 reports a DualSense / DualSense Edge.
 * The effect for each gameplay situation is user-configurable (Profile.Adaptive). Whichever physical trigger is bound to
 * Attack / Use in the current layout receives the matching effect.
 * The byte layout follows the community-documented DualSense output report and has not been verified on hardware.
 */
public final class Triggers {
    public enum Kind { BOW, CROSSBOW, MELEE, TOOL, BLOCK, OTHER }

    private static byte[] sentL, sentR;
    private static long forceUntil;
    private static Events.Situation forced;
    private static int lastLed = -1;

    private Triggers() {}

    /** Hold-to-feel test: applies one situation's effect for 3 seconds. */
    public static void test(Events.Situation s) { forced = s; forceUntil = System.currentTimeMillis() + 3000; }

    public static Kind kind(ItemStack s) {
        if (s.isEmpty()) return Kind.OTHER;
        if (s.is(Items.BOW)) return Kind.BOW;
        if (s.is(Items.CROSSBOW)) return Kind.CROSSBOW;
        if (s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES) || s.is(Items.TRIDENT) || s.is(Items.MACE)) return Kind.MELEE;
        if (s.is(ItemTags.PICKAXES) || s.is(ItemTags.SHOVELS) || s.is(ItemTags.HOES)) return Kind.TOOL;
        if (s.getItem() instanceof BlockItem) return Kind.BLOCK;
        return Kind.OTHER;
    }

    public static void frame(Minecraft mc, long now) {
        if (!Haptics.isDualSense()) { sentL = sentR = null; lastLed = -1; return; }
        Profile.Adaptive a = Config.p().adaptive;
        var p = mc.player;

        if (a.lightbar && Haptics.caps().rgbLed()) {
            int c = p != null && p.getHealth() <= 6f ? 0xE5484D : 0x3B82F6;
            if (c != lastLed) { Haptics.led((c >> 16) & 255, (c >> 8) & 255, c & 255); lastLed = c; }
        }

        Events.Situation atk = null, use = null;
        if (a.enabled && p != null && mc.gui.screen() == null) {
            ItemStack held = p.getMainHandItem();
            Kind k = kind(held);
            if (k == Kind.BOW) use = Events.Situation.BOW;
            else if (k == Kind.CROSSBOW) use = Events.Situation.CROSSBOW;
            else if (p.isUsingItem()) use = Events.Situation.USE_ITEM;
            else if (k == Kind.BLOCK) use = Events.Situation.PLACE_BLOCK;

            if (mc.gameMode != null && mc.gameMode.isDestroying()) atk = Events.Situation.MINING;
            else if (k == Kind.MELEE) atk = p.getAttackStrengthScale(0f) < 0.9f ? Events.Situation.CHARGED_ATTACK : Events.Situation.MELEE;
        }
        if (now < forceUntil && forced != null) { if (forced.attackSide()) atk = forced; else use = forced; }

        byte[] left = new byte[11], right = new byte[11];
        left[0] = right[0] = 0x05;
        int ain = Config.bind(Action.ATTACK).in, uin = Config.bind(Action.USE).in;
        place(a, atk, ain, left, right);
        place(a, use, uin, left, right);

        if (!Arrays.equals(left, sentL) || !Arrays.equals(right, sentR)) {
            sentL = left; sentR = right;
            byte[] pkt = new byte[47];
            pkt[0] = 0x04 | 0x08;                           // enable right + left trigger effects
            System.arraycopy(right, 0, pkt, 10, 11);
            System.arraycopy(left, 0, pkt, 21, 11);
            Haptics.sendEffect(pkt);
        }
    }

    private static void place(Profile.Adaptive a, Events.Situation s, int input, byte[] left, byte[] right) {
        if (s == null) return;
        byte[] dst = input == Codes.LT ? left : input == Codes.RT ? right : null;
        if (dst == null) return;                            // action isn't on a trigger: nothing to feel
        byte[] b = block(a.get(s), a.master);
        System.arraycopy(b, 0, dst, 0, 11);
    }

    /** Builds the 11-byte trigger-effect block for one configured effect. */
    static byte[] block(Profile.TFx fx, float master) {
        byte[] b = new byte[11];
        int s = Math.round(fx.strength * fx.intensity * master);
        if (!fx.on || s < 1) { b[0] = 0x05; return b; }
        s = Math.min(8, s);
        switch (fx.mode) {
            case FEEDBACK -> {                               // constant resistance from `start` to full pull
                int active = 0; long str = 0;
                for (int i = fx.start; i <= 9; i++) { active |= 1 << i; str |= (long) ((s - 1) & 7) << (3 * i); }
                b[0] = 0x21; b[1] = (byte) active; b[2] = (byte) (active >> 8);
                for (int i = 0; i < 4; i++) b[3 + i] = (byte) (str >> (8 * i));
            }
            case WEAPON -> {                                 // resistance that snaps through between start and end
                int zones = (1 << fx.start) | (1 << fx.end);
                b[0] = 0x25; b[1] = (byte) zones; b[2] = (byte) (zones >> 8); b[3] = (byte) (s - 1);
            }
            case BOW -> {                                    // draw resistance with a release snap
                int zones = (1 << fx.start) | (1 << fx.end);
                int pair = ((s - 1) & 7) | (((Math.max(1, Math.min(8, fx.snap)) - 1) & 7) << 3);
                b[0] = 0x22; b[1] = (byte) zones; b[2] = (byte) (zones >> 8); b[3] = (byte) pair; b[4] = (byte) (pair >> 8);
            }
        }
        return b;
    }
}
