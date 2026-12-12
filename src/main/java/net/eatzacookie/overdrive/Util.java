package net.eatzacookie.overdrive;

public final class Util {
    private Util() {}
    public static float clamp(float v, float lo, float hi) { if (Float.isNaN(v)) return lo; return v < lo ? lo : Math.min(v, hi); }
    public static int clamp(int v, int lo, int hi) { return v < lo ? lo : Math.min(v, hi); }
    public static float clamp01(float v) { return clamp(v, 0f, 1f); }
    public static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    // KeyMapping no longer exposes its bound key publicly in 26.2; read it reflectively (field name is stable: "key").
    private static java.lang.reflect.Field keyField;
    public static com.mojang.blaze3d.platform.InputConstants.Key keyOf(net.minecraft.client.KeyMapping km) {
        try {
            if (keyField == null) { keyField = net.minecraft.client.KeyMapping.class.getDeclaredField("key"); keyField.setAccessible(true); }
            return (com.mojang.blaze3d.platform.InputConstants.Key) keyField.get(km);
        } catch (ReflectiveOperationException | RuntimeException e) { return km.getDefaultKey(); }
    }

    // Toggle "hide GUI" (F1). Located reflectively until the exact 26.2 home of the flag is pinned down.
    public static void toggleHud(net.minecraft.client.Minecraft mc) {
        Object[] owners = { mc.options, mc.gui, mc.gui.hud };
        for (Object o : owners) {
            if (o == null) continue;
            for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                    if (f.getType() == boolean.class && f.getName().equalsIgnoreCase("hideGui")) {
                        try { f.setAccessible(true); f.setBoolean(o, !f.getBoolean(o)); return; } catch (ReflectiveOperationException ignored) { }
                    }
                }
            }
        }
    }
}
