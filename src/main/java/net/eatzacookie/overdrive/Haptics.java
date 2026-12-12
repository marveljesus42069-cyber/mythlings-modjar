package net.eatzacookie.overdrive;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static java.lang.foreign.ValueLayout.*;

/**
 * Rumble, lightbar and adaptive-trigger output through SDL3 (GLFW can't do any of it), loaded at runtime with the FFM API.
 * Put SDL3.dll / libSDL3.so / libSDL3.dylib in config/overdrive/ or set a path in overdrive.json.
 * If SDL3 isn't found everything here does nothing and the rest of the mod works.
 * Capabilities are read from the controller itself, so hardware-specific features are only offered when it reports them.
 */
public final class Haptics {
    public record Caps(String name, String type, String connection, boolean rumble, boolean triggerRumble,
                       boolean rgbLed, boolean playerLed, boolean adaptiveTriggers) {
        static final Caps NONE = new Caps("", "", "", false, false, false, false, false);
    }

    private static boolean tried, ready;
    private static String status = "Not started";
    private static MethodHandle INIT, PUMP, GET_PADS, OPEN, CLOSE, CONNECTED, RUMBLE, RUMBLE_TRIG, EFFECT, LED, TYPE, FREE,
            PROPS, GET_BOOL, GET_NAME, GET_CONN;
    private static MemorySegment pad = MemorySegment.NULL;
    private static int padType;
    private static Caps caps = Caps.NONE;
    private static long lastCheck;
    private static final int TYPE_PS5 = 6;

    private Haptics() {}

    public static String status() { return status; }
    public static boolean sdlLoaded() { return ready; }
    public static boolean hasPad() { return ready && !MemorySegment.NULL.equals(pad); }
    public static Caps caps() { return hasPad() ? caps : Caps.NONE; }
    /** True only for a DualSense / DualSense Edge that SDL reports as such. */
    public static boolean isDualSense() { return hasPad() && padType == TYPE_PS5; }

    public static Glyph.Family family() {
        if (!hasPad()) return Glyph.Family.UNKNOWN;
        return switch (padType) {
            case 2, 3 -> Glyph.Family.XBOX;
            case 4, 5, 6 -> Glyph.Family.PLAYSTATION;
            case 7, 8, 9, 10 -> Glyph.Family.NINTENDO;
            case 1 -> Glyph.Family.GENERIC;
            default -> Glyph.Family.UNKNOWN;
        };
    }

    /** Call every frame; cheap. Loads SDL3 once and re-checks the pad every 2 s. */
    public static void ensure(long nowMs) {
        if (!tried) { tried = true; load(); }
        if (!ready || nowMs - lastCheck < 2000) return;
        lastCheck = nowMs;
        try { refreshPad(); } catch (Throwable t) { status = "SDL3 error: " + t.getMessage(); }
    }

    private static void load() {
        List<String> names = new ArrayList<>();
        if (!Config.d.sdlPath.isBlank()) names.add(Config.d.sdlPath);
        for (String f : new String[]{"SDL3.dll", "libSDL3.so.0", "libSDL3.so", "libSDL3.0.dylib", "libSDL3.dylib"}) {
            Path p = Config.dir().resolve(f);
            if (Files.exists(p)) names.add(p.toString());
        }
        names.add("SDL3"); names.add("libSDL3.so.0"); names.add("libSDL3.0.dylib");
        Arena arena = Arena.global();
        for (String n : names) {
            try {
                SymbolLookup l = (n.contains("/") || n.contains("\\"))
                        ? SymbolLookup.libraryLookup(Path.of(n), arena) : SymbolLookup.libraryLookup(n, arena);
                Linker k = Linker.nativeLinker();
                INIT = h(k, l, "SDL_Init", FunctionDescriptor.of(JAVA_BOOLEAN, JAVA_INT));
                PUMP = h(k, l, "SDL_PumpEvents", FunctionDescriptor.ofVoid());
                GET_PADS = h(k, l, "SDL_GetGamepads", FunctionDescriptor.of(ADDRESS, ADDRESS));
                OPEN = h(k, l, "SDL_OpenGamepad", FunctionDescriptor.of(ADDRESS, JAVA_INT));
                CLOSE = h(k, l, "SDL_CloseGamepad", FunctionDescriptor.ofVoid(ADDRESS));
                CONNECTED = h(k, l, "SDL_GamepadConnected", FunctionDescriptor.of(JAVA_BOOLEAN, ADDRESS));
                RUMBLE = h(k, l, "SDL_RumbleGamepad", FunctionDescriptor.of(JAVA_BOOLEAN, ADDRESS, JAVA_SHORT, JAVA_SHORT, JAVA_INT));
                RUMBLE_TRIG = h(k, l, "SDL_RumbleGamepadTriggers", FunctionDescriptor.of(JAVA_BOOLEAN, ADDRESS, JAVA_SHORT, JAVA_SHORT, JAVA_INT));
                EFFECT = h(k, l, "SDL_SendGamepadEffect", FunctionDescriptor.of(JAVA_BOOLEAN, ADDRESS, ADDRESS, JAVA_INT));
                LED = h(k, l, "SDL_SetGamepadLED", FunctionDescriptor.of(JAVA_BOOLEAN, ADDRESS, JAVA_BYTE, JAVA_BYTE, JAVA_BYTE));
                TYPE = h(k, l, "SDL_GetGamepadType", FunctionDescriptor.of(JAVA_INT, ADDRESS));
                FREE = h(k, l, "SDL_free", FunctionDescriptor.ofVoid(ADDRESS));
                PROPS = h(k, l, "SDL_GetGamepadProperties", FunctionDescriptor.of(JAVA_INT, ADDRESS));
                GET_BOOL = h(k, l, "SDL_GetBooleanProperty", FunctionDescriptor.of(JAVA_BOOLEAN, JAVA_INT, ADDRESS, JAVA_BOOLEAN));
                GET_NAME = h(k, l, "SDL_GetGamepadName", FunctionDescriptor.of(ADDRESS, ADDRESS));
                GET_CONN = h(k, l, "SDL_GetGamepadConnectionState", FunctionDescriptor.of(JAVA_INT, ADDRESS));
                boolean ok = (boolean) INIT.invoke(0x2000);      // SDL_INIT_GAMEPAD
                ready = ok;
                status = ok ? "SDL3 loaded (no controller yet)" : "SDL3 loaded but init failed";
                return;
            } catch (Throwable t) { /* try next candidate */ }
        }
        status = "SDL3 not found. Put SDL3.dll in config/overdrive/ for vibration + adaptive triggers";
    }

    private static MethodHandle h(Linker k, SymbolLookup l, String n, FunctionDescriptor fd) {
        return k.downcallHandle(l.find(n).orElseThrow(), fd);
    }

    private static void refreshPad() throws Throwable {
        if (!MemorySegment.NULL.equals(pad)) {
            if ((boolean) CONNECTED.invoke(pad)) return;
            CLOSE.invoke(pad); pad = MemorySegment.NULL; padType = 0; caps = Caps.NONE;
        }
        PUMP.invoke();
        try (Arena a = Arena.ofConfined()) {
            MemorySegment cnt = a.allocate(JAVA_INT);
            MemorySegment arr = (MemorySegment) GET_PADS.invoke(cnt);
            int n = cnt.get(JAVA_INT, 0);
            if (n > 0 && !MemorySegment.NULL.equals(arr)) {
                int id = arr.reinterpret(4L * n).get(JAVA_INT, 0);
                pad = (MemorySegment) OPEN.invoke(id);
                if (!MemorySegment.NULL.equals(pad)) { padType = (int) TYPE.invoke(pad); caps = readCaps(a); }
            }
            if (!MemorySegment.NULL.equals(arr)) FREE.invoke(arr);
        }
        if (!hasPad()) { status = "SDL3 loaded (no controller yet)"; return; }
        status = caps.name() + (isDualSense() ? " (DualSense)" : "") + " via SDL3";
    }

    private static Caps readCaps(Arena a) throws Throwable {
        MemorySegment nm = (MemorySegment) GET_NAME.invoke(pad);
        String name = MemorySegment.NULL.equals(nm) ? "Controller" : cstring(nm.reinterpret(256));
        int props = (int) PROPS.invoke(pad);
        boolean rumble = bool(a, props, "SDL.joystick.cap.rumble");
        boolean trig = bool(a, props, "SDL.joystick.cap.trigger_rumble");
        boolean rgb = bool(a, props, "SDL.joystick.cap.rgb_led");
        boolean player = bool(a, props, "SDL.joystick.cap.player_led");
        int conn = (int) GET_CONN.invoke(pad);
        String c = conn == 1 ? "Wired" : conn == 2 ? "Wireless" : "Unknown";
        String type = switch (padType) {
            case 1 -> "Standard"; case 2 -> "Xbox 360"; case 3 -> "Xbox One / Series"; case 4 -> "PlayStation 3";
            case 5 -> "PlayStation 4"; case 6 -> "PlayStation 5 (DualSense)"; case 7 -> "Switch Pro"; case 8, 9, 10 -> "Joy-Con";
            default -> "Unknown";
        };
        return new Caps(name, type, c, rumble, trig, rgb, player, padType == TYPE_PS5);
    }

    private static String cstring(MemorySegment seg) {
        int n = 0;
        while (n < seg.byteSize() && seg.get(JAVA_BYTE, n) != 0) n++;
        byte[] b = new byte[n];
        MemorySegment.copy(seg, JAVA_BYTE, 0, b, 0, n);
        return new String(b, StandardCharsets.UTF_8);
    }

    private static boolean bool(Arena a, int props, String key) throws Throwable {
        byte[] b = key.getBytes(StandardCharsets.UTF_8);
        MemorySegment s = a.allocate(b.length + 1);
        MemorySegment.copy(b, 0, s, JAVA_BYTE, 0, b.length);
        s.set(JAVA_BYTE, b.length, (byte) 0);
        return (boolean) GET_BOOL.invoke(props, s, false);
    }

    // ------------------------------------------------------------------ output
    public static void rumble(float low, float high, int ms) {
        if (!hasPad() || !caps.rumble()) return;
        try { boolean b = (boolean) RUMBLE.invoke(pad, (short) toU16(low), (short) toU16(high), ms); } catch (Throwable ignored) {}
    }

    /** Xbox One style impulse triggers only (not DualSense adaptive triggers). */
    public static void rumbleTriggers(float left, float right, int ms) {
        if (!hasPad() || !caps.triggerRumble()) return;
        try { boolean b = (boolean) RUMBLE_TRIG.invoke(pad, (short) toU16(left), (short) toU16(right), ms); } catch (Throwable ignored) {}
    }

    public static void led(int r, int g, int b) {
        if (!hasPad() || !caps.rgbLed()) return;
        try { boolean ok = (boolean) LED.invoke(pad, (byte) r, (byte) g, (byte) b); } catch (Throwable ignored) {}
    }

    public static void sendEffect(byte[] data) {
        if (!isDualSense()) return;
        try (Arena a = Arena.ofConfined()) {
            MemorySegment seg = a.allocate(data.length);
            MemorySegment.copy(data, 0, seg, JAVA_BYTE, 0, data.length);
            boolean ok = (boolean) EFFECT.invoke(pad, seg, data.length);
        } catch (Throwable ignored) {}
    }

    private static int toU16(float v) { return Math.round(Math.max(0f, Math.min(1f, v)) * 65535f) & 0xFFFF; }
}
