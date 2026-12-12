package net.eatzacookie.overdrive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Bind controller buttons to any keybind in the game, including keybinds added by other mods.
 * Click a keybind, then press the controller input (hold one button and press another for a combo).
 * Right-click while listening, or on a bound row, to clear it. Each binding can Hold, Tap or Toggle the key.
 */
public class ModKeysScreen extends OptionScreen {
    private static boolean showVanilla = false;
    private String listening;
    private boolean armed;
    private int first = -1, second = -1;

    public ModKeysScreen(Screen parent) {
        super(parent, "Mod & other keybinds", "", null);
        withStatus(() -> listening == null ? "Click a keybind, then press a controller button"
                : "Press the controller button...  (right-click = clear, Esc = cancel)");
    }

    public boolean isListening() { return listening != null; }

    @Override
    protected List<Opt> buildRows() {
        List<Opt> r = new ArrayList<>();
        Profile p = Config.p();
        Map<String, net.minecraft.client.KeyMapping> all = ModKeys.all(Minecraft.getInstance());
        r.add(toggle("Include vanilla keybinds", () -> showVanilla, v -> showVanilla = v, true));
        notes(r, "Works with any mod that reads its keybind the normal way. Mods that read the raw keyboard can't be reached.", Hud.MUTED, 42);
        if (!p.modKeys.isEmpty()) r.add(button("Clear all bindings on this page", () -> p.modKeys.clear(), true));
        TreeMap<String, String> rows = new TreeMap<>();               // sorted by readable label
        for (String name : all.keySet()) if (showVanilla || !ModKeys.isVanilla(name)) rows.put(ModKeys.label(name) + "\u0000" + name, name);
        for (String name : p.modKeys.keySet()) if (!all.containsKey(name)) rows.put("(missing) " + name + "\u0000" + name, name);
        if (rows.isEmpty()) r.add(note("No modded keybinds found.", Hud.MUTED));
        for (var e : rows.entrySet()) {
            String name = e.getValue(), shown = e.getKey().substring(0, e.getKey().indexOf('\u0000'));
            Profile.ModKey mk = p.modKeys.get(name);
            String bound = mk == null ? "None" : Pad.label(mk.bind);
            r.add(button(shown + ": " + (name.equals(listening) ? "> press <" : bound), () -> { listening = name; armed = false; first = second = -1; }, true));
            if (mk != null && mk.bind.in != Codes.NONE)
                r.add(cycleEnum("    Mode", Profile.ModMode.values(), () -> mk.mode, v -> mk.mode = v));
        }
        return r;
    }

    @Override
    public void tick() {
        if (listening == null || !Pad.refresh()) return;
        boolean any = false;
        for (int c : Codes.ALL) {
            if (!Pad.rawDown(c)) continue;
            any = true;
            if (!armed) continue;
            if (first < 0) first = c; else if (c != first && second < 0) second = c;
        }
        if (!armed) { if (!any) armed = true; return; }
        if (!any && first >= 0) {
            Profile.ModKey mk = Config.p().modKeys.computeIfAbsent(listening, k -> new Profile.ModKey());
            mk.bind = second >= 0 ? new Profile.Bind(second, first) : new Profile.Bind(first, Codes.NONE);
            listening = null; first = second = -1;
            rebuild();
        }
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean dbl) {
        if (e.button() == 1) {
            if (listening != null) { Config.p().modKeys.remove(listening); listening = null; rebuild(); return true; }
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public void onClose() {
        if (listening != null) { listening = null; rebuild(); return; }
        super.onClose();
    }
}
