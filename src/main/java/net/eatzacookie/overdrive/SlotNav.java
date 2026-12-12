package net.eatzacookie.overdrive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;

/**
 * Controller navigation for container screens (inventory, chests, furnaces, crafting...).
 * Moves a highlight between slots in the direction you push and sends the clicks directly to the container,
 * so no mouse cursor is needed. The creative inventory isn't supported (it uses client-side slot logic).
 * Everything touching container internals is wrapped so a failure just falls back to plain arrow-key navigation.
 */
public final class SlotNav {
    private static int cur = -1;
    private static Screen lastScreen;
    private static Field leftF, topF;
    private static boolean reflectFailed;

    private SlotNav() {}

    public static boolean supports(Screen s) {
        return Config.p().ui.slotNav && s instanceof AbstractContainerScreen<?> && !(s instanceof CreativeModeInventoryScreen) && !reflectFailed;
    }

    private static int[] origin(AbstractContainerScreen<?> s) {
        try {
            if (leftF == null) {
                leftF = AbstractContainerScreen.class.getDeclaredField("leftPos"); leftF.setAccessible(true);
                topF = AbstractContainerScreen.class.getDeclaredField("topPos"); topF.setAccessible(true);
            }
            return new int[]{leftF.getInt(s), topF.getInt(s)};
        } catch (ReflectiveOperationException | RuntimeException e) { reflectFailed = true; return null; }
    }

    private static void sync(AbstractContainerScreen<?> s) {
        if (s != lastScreen) { lastScreen = s; cur = -1; }
        var slots = s.getMenu().slots;
        if (cur < 0 || cur >= slots.size() || !slots.get(cur).isActive()) {
            cur = -1;
            for (int i = 0; i < slots.size(); i++) if (slots.get(i).isActive()) { cur = i; break; }
        }
    }

    /** Moves the highlight to the nearest slot in the pressed direction (GLFW arrow key code). */
    public static void move(AbstractContainerScreen<?> s, int dirKey) {
        sync(s);
        var slots = s.getMenu().slots;
        if (cur < 0) return;
        Slot c = slots.get(cur);
        int best = -1; float bestScore = Float.MAX_VALUE;
        for (int i = 0; i < slots.size(); i++) {
            Slot o = slots.get(i);
            if (i == cur || !o.isActive()) continue;
            float dx = o.x - c.x, dy = o.y - c.y, along, across;
            switch (dirKey) {
                case GLFW.GLFW_KEY_UP -> { along = -dy; across = Math.abs(dx); }
                case GLFW.GLFW_KEY_DOWN -> { along = dy; across = Math.abs(dx); }
                case GLFW.GLFW_KEY_LEFT -> { along = -dx; across = Math.abs(dy); }
                default -> { along = dx; across = Math.abs(dy); }
            }
            if (along < 4f) continue;
            float score = along + across * 2.5f;
            if (score < bestScore) { bestScore = score; best = i; }
        }
        if (best >= 0) cur = best;
    }

    /** Sends a click on the highlighted slot. button 0 = left, 1 = right. */
    public static void click(Minecraft mc, AbstractContainerScreen<?> s, int button, ContainerInput type) {
        sync(s);
        if (cur < 0 || mc.gameMode == null || mc.player == null) return;
        try { mc.gameMode.handleContainerInput(s.getMenu().containerId, s.getMenu().slots.get(cur).index, button, type, mc.player); }
        catch (RuntimeException e) { reflectFailed = true; }
    }

    public static void render(GuiGraphicsExtractor g, Screen scr) {
        if (!(scr instanceof AbstractContainerScreen<?> s) || !supports(scr) || !Pad.connected || !Config.d.menuNav) return;
        int[] o = origin(s);
        if (o == null) return;
        sync(s);
        if (cur < 0) return;
        Slot sl = s.getMenu().slots.get(cur);
        int x = o[0] + sl.x, y = o[1] + sl.y;
        int c = Hud.ACCENT;
        g.fill(x - 1, y - 1, x + 17, y, c); g.fill(x - 1, y + 16, x + 17, y + 17, c);
        g.fill(x - 1, y, x, y + 16, c); g.fill(x + 16, y, x + 17, y + 16, c);
        g.fill(x, y, x + 16, y + 16, 0x403B82F6);
        String hint = Pad.label(Codes.A) + " pick up   " + Pad.label(Codes.X) + " place one   " + Pad.label(Codes.Y) + " quick move   " + Pad.label(Config.bind(Action.SLOT_TO_OFFHAND)) + " offhand   " + Pad.label(Codes.R3) + " drop   " + Pad.label(Codes.B) + " close";
        var f = Minecraft.getInstance().font;
        g.centeredText(f, hint, g.guiWidth() / 2, g.guiHeight() - 12, Hud.MUTED);
    }
}
