package net.eatzacookie.overdrive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.inventory.ContainerInput;
import org.lwjgl.glfw.GLFW;

/**
 * Controller navigation for menus by feeding the screen keyboard events:
 * D-pad / left stick = arrows (with configurable delay, repeat rate and acceleration), A = confirm, B = back,
 * LB/RB = Tab / Shift+Tab, right stick = scroll. Sliders: A starts editing, left/right adjust, B or up/down finish.
 * Container screens use SlotNav instead of arrow keys.
 */
public final class MenuNav {
    private static long nextRepeat;
    private static int heldDir = -1, repeats;
    private static final boolean[] prev = new boolean[Codes.BUTTON_COUNT];
    private static float scrollAcc;
    private static boolean prevOff;

    private MenuNav() {}

    public static void idle() { sync(); heldDir = -1; OptionScreen.editing = null; }

    private static boolean pressed(int c) { return Pad.rawDown(c) && !prev[c]; }
    private static void sync() { for (int i = 0; i < Codes.BUTTON_COUNT; i++) prev[i] = Pad.rawDown(i); prevOff = offDown(); }

    /** The "Slot -> Offhand" binding (supports combos), read from the current layout. */
    private static boolean offDown() {
        Profile.Bind b = Config.bind(Action.SLOT_TO_OFFHAND);
        return b.in >= 0 && Pad.rawDown(b.in) && (b.mod < 0 || Pad.rawDown(b.mod));
    }

    public static void frame(Minecraft mc, long now, float dt) {
        Screen s = mc.gui.screen();
        if (s == null || (s instanceof BindScreen b && b.isListening()) || (s instanceof ModKeysScreen m && m.isListening()) || s instanceof CalibrationScreen) { sync(); return; }
        Profile.Ui ui = Config.p().ui;
        float[] st = Pad.calibrated(true);
        float dead = ui.navDead;
        var container = SlotNav.supports(s) ? (AbstractContainerScreen<?>) s : null;
        var slider = OptionScreen.editing;
        if (slider != null && s.getFocused() != slider) { OptionScreen.editing = slider = null; }

        int dir = -1;
        if (Pad.rawDown(Codes.D_UP) || st[1] < -dead) dir = GLFW.GLFW_KEY_UP;
        else if (Pad.rawDown(Codes.D_DOWN) || st[1] > dead) dir = GLFW.GLFW_KEY_DOWN;
        else if (Pad.rawDown(Codes.D_LEFT) || st[0] < -dead) dir = GLFW.GLFW_KEY_LEFT;
        else if (Pad.rawDown(Codes.D_RIGHT) || st[0] > dead) dir = GLFW.GLFW_KEY_RIGHT;

        boolean fire = false;
        if (dir != heldDir) { heldDir = dir; repeats = 0; nextRepeat = now + ui.navDelay; fire = dir >= 0; }
        else if (dir >= 0 && now >= nextRepeat) {
            repeats++;
            long gap = ui.navAccel && repeats > 6 ? Math.max(25, ui.navRepeat / 2) : ui.navRepeat;
            nextRepeat = now + gap; fire = true;
        }
        if (fire) {
            if (slider != null && (dir == GLFW.GLFW_KEY_LEFT || dir == GLFW.GLFW_KEY_RIGHT)) slider.nudge(dir == GLFW.GLFW_KEY_RIGHT ? 1 : -1, repeats == 0);
            else {
                if (slider != null) OptionScreen.editing = null;
                if (container != null) SlotNav.move(container, dir); else key(s, dir, 0);
            }
        }

        if (pressed(Codes.A)) {
            if (container != null) SlotNav.click(mc, container, 0, ContainerInput.PICKUP);
            else if (s.getFocused() instanceof OptionScreen.FSlider fs) OptionScreen.editing = OptionScreen.editing == fs ? null : fs;
            else key(s, GLFW.GLFW_KEY_ENTER, 0);
        }
        if (pressed(Codes.B)) {
            if (slider != null) OptionScreen.editing = null; else key(s, GLFW.GLFW_KEY_ESCAPE, 0);
        }
        if (container != null) {
            if (pressed(Codes.X)) SlotNav.click(mc, container, 1, ContainerInput.PICKUP);
            if (pressed(Codes.Y)) SlotNav.click(mc, container, 0, ContainerInput.QUICK_MOVE);
            if (pressed(Codes.R3)) SlotNav.click(mc, container, 0, ContainerInput.THROW);
            if (offDown() && !prevOff) SlotNav.click(mc, container, 40, ContainerInput.SWAP);   // button 40 = offhand, same as vanilla F
        }
        if (pressed(Codes.RB)) key(s, GLFW.GLFW_KEY_TAB, 0);
        if (pressed(Codes.LB)) key(s, GLFW.GLFW_KEY_TAB, GLFW.GLFW_MOD_SHIFT);

        // right stick scrolls lists
        float ry = Pad.calibrated(false)[1];
        if (Math.abs(ry) > 0.25f) {
            scrollAcc += -ry * dt * 12f * ui.scroll;
            int steps = (int) scrollAcc;
            if (steps != 0) { scrollAcc -= steps; s.mouseScrolled(s.width / 2.0, s.height / 2.0, 0.0, steps); }
        } else scrollAcc = 0f;
        sync();
    }

    private static void key(Screen s, int k, int mods) { s.keyPressed(new KeyEvent(k, 0, mods)); }
}
