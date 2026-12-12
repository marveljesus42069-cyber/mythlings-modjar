package net.eatzacookie.overdrive;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lets any game keybind, including ones added by other mods, be driven from the controller.
 * Overdrive can't know what another mod's keys mean, so you bind them yourself (Buttons & Layouts > Mod keybinds).
 * It works by pressing the keybind itself, so it works with every mod that reads its keybind normally
 * (isDown / consumeClick). Mods that listen to raw keyboard events instead can't be reached this way.
 */
public final class ModKeys {
    private static final class State {
        KeyMapping km; boolean prev, on, down; long pulseEnd;
        boolean heldBefore() { return prev; }
        void setHeldBefore(boolean b) { prev = b; }
    }
    private static final Map<String, State> states = new HashMap<>();
    private static Map<String, KeyMapping> cache = new LinkedHashMap<>();
    private static int cacheLen = -1;

    private ModKeys() {}

    /** Every keybind currently registered (vanilla and modded), by internal name. Rebuilt if a mod registers more later. */
    public static Map<String, KeyMapping> all(Minecraft mc) {
        KeyMapping[] arr = mc.options.keyMappings;
        if (arr.length != cacheLen) {
            cacheLen = arr.length;
            cache = new LinkedHashMap<>();
            for (KeyMapping k : arr) cache.put(k.getName(), k);
        }
        return cache;
    }

    /** "key.examplemod.open" -> "examplemod". Vanilla keys ("key.jump", "key.hotbar.1") -> "minecraft". */
    public static String namespace(String name) {
        if (name == null || !name.startsWith("key.")) return "minecraft";
        String[] p = name.split("\\.");
        return p.length >= 3 && !p[1].equals("hotbar") ? p[1] : "minecraft";
    }
    public static boolean isVanilla(String name) { return namespace(name).equals("minecraft"); }

    public static String label(String name) {
        String t = I18n.get(name);
        return isVanilla(name) ? t : "[" + namespace(name) + "] " + t;
    }

    /** Applies the profile's extra bindings for this frame. Called after Chords.update. */
    public static void frame(Minecraft mc, Profile p, Chords chords, boolean inGame, long now) {
        Map<String, KeyMapping> keys = all(mc);
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (var e : p.modKeys.entrySet()) {
            KeyMapping km = keys.get(e.getKey());
            if (km == null) continue;                                // that mod isn't installed: keep the entry for later
            seen.add(e.getKey());
            Profile.ModKey mk = e.getValue();
            State st = states.computeIfAbsent(e.getKey(), k -> new State());
            st.km = km;
            boolean held = inGame && chords.held(mk.bind);
            boolean edge = inGame && (chords.tapOnly(mk.bind) ? chords.tapped(mk.bind) : held && !st.heldBefore());
            st.setHeldBefore(held);
            boolean want;
            switch (mk.mode) {
                case TAP -> { if (edge) { KeyMapping.click(Util.keyOf(km)); st.pulseEnd = now + 90; } want = now < st.pulseEnd; }
                case TOGGLE -> { if (edge) st.on = !st.on; want = inGame && st.on; }
                default -> want = held;
            }
            apply(st, want, mk.mode != Profile.ModMode.TAP);
        }
        Iterator<Map.Entry<String, State>> it = states.entrySet().iterator();
        while (it.hasNext()) {                                       // entries removed from the profile: let go
            var e = it.next();
            if (!seen.contains(e.getKey())) { apply(e.getValue(), false, false); it.remove(); }
        }
    }

    private static void apply(State st, boolean want, boolean clickOnPress) {
        if (want == st.down) return;
        st.down = want;
        if (want && clickOnPress) KeyMapping.click(Util.keyOf(st.km));  // mods that use consumeClick() need the click as well
        st.km.setDown(want);
    }

    public static void releaseAll() {
        for (State s : states.values()) { if (s.down && s.km != null) s.km.setDown(false); s.down = false; s.on = false; s.setHeldBefore(false); }
    }
}
