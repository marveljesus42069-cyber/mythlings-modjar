package net.eatzacookie.overdrive;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Persistent settings: global options, profiles, calibrations, presets. Saved to config/overdrive.json. */
public final class Config {
    private Config() {}

    public static final class Data {
        public int version = 2;
        public boolean enabled = true, menuNav = true, advancedUi = false, extendedSens = false, welcomed = false;
        public String sdlPath = "";
        /** 0 = poll every rendered frame, otherwise at most this many polls per second. */
        public int pollHz = 0;
        public String active = "Casual Survival";
        public List<Profile> profiles = new ArrayList<>();
        /** Controller name -> profile that is switched to automatically when that controller connects. */
        public Map<String, String> controllerProfile = new LinkedHashMap<>();
        public Map<String, Calib> calibs = new LinkedHashMap<>();
        /** Controller name -> which saved calibration it uses (defaults to a calibration named after it). */
        public Map<String, String> calibFor = new LinkedHashMap<>();
        public Map<String, Profile.Vib> vibPresets = new LinkedHashMap<>();
        public Map<String, Profile.Adaptive> adaptPresets = new LinkedHashMap<>();
    }

    public static Data d = new Data();
    private static Profile active = Presets.profile("Casual Survival");
    /** Name of the layout currently in force (set every frame by Handler). */
    public static String layoutNow = "Default";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("overdrive.json"); }
    public static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("overdrive"); }
    public static Path profilesDir() { return dir().resolve("profiles"); }

    public static Profile p() { return active; }

    // ------------------------------------------------------------------ load / save
    public static void load() {
        try {
            if (Files.exists(file())) {
                Data n = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Data.class);
                if (n != null) d = n;
            } else {
                Data migrated = Migrate.fromNimbus(FabricLoader.getInstance().getConfigDir().resolve("nimbus.json"));
                if (migrated != null) d = migrated;
            }
        } catch (Exception e) {
            System.err.println("[Overdrive] Could not read overdrive.json, keeping a backup and starting fresh: " + e);
            try { Files.copy(file(), file().resolveSibling("overdrive.json.broken"), StandardCopyOption.REPLACE_EXISTING); } catch (Exception ignored) {}
            d = new Data();
        }
        sanitizeAll();
        save();
    }

    private static void sanitizeAll() {
        if (d.profiles == null) d.profiles = new ArrayList<>();
        d.profiles.removeIf(java.util.Objects::isNull);
        if (d.controllerProfile == null) d.controllerProfile = new LinkedHashMap<>();
        if (d.calibs == null) d.calibs = new LinkedHashMap<>();
        if (d.calibFor == null) d.calibFor = new LinkedHashMap<>();
        if (d.vibPresets == null) d.vibPresets = new LinkedHashMap<>();
        if (d.adaptPresets == null) d.adaptPresets = new LinkedHashMap<>();
        d.pollHz = d.pollHz <= 0 ? 0 : Util.clamp(d.pollHz, 30, 2000);
        if (d.sdlPath == null) d.sdlPath = "";
        List<String> seen = new ArrayList<>();
        for (Profile p : d.profiles) {
            p.sanitize();
            String base = p.name; int i = 2;
            while (seen.contains(p.name)) p.name = base + " " + i++;
            seen.add(p.name);
        }
        for (String n : Presets.PROFILES) if (find(n) == null && d.profiles.isEmpty()) d.profiles.add(Presets.profile(n));
        if (d.profiles.isEmpty()) d.profiles.add(Presets.profile("Casual Survival"));
        d.calibs.values().removeIf(java.util.Objects::isNull);
        d.calibs.forEach((k, c) -> { c.sanitize(); c.name = k; });
        d.vibPresets.values().removeIf(java.util.Objects::isNull);
        d.vibPresets.values().forEach(Profile.Vib::sanitize);
        d.adaptPresets.values().removeIf(java.util.Objects::isNull);
        d.adaptPresets.values().forEach(Profile.Adaptive::sanitize);
        Profile a = find(d.active);
        if (a == null) a = d.profiles.get(0);
        active = a; d.active = a.name;
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Path tmp = file().resolveSibling("overdrive.json.tmp");
            Files.writeString(tmp, GSON.toJson(d), StandardCharsets.UTF_8);
            try { Files.move(tmp, file(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (Exception e) { Files.move(tmp, file(), StandardCopyOption.REPLACE_EXISTING); }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ------------------------------------------------------------------ profiles
    public static Profile find(String name) {
        for (Profile p : d.profiles) if (p.name.equals(name)) return p;
        return null;
    }
    public static List<String> profileNames() { List<String> l = new ArrayList<>(); for (Profile p : d.profiles) l.add(p.name); return l; }

    /** Switches profile instantly (no restart). */
    public static void activate(String name) {
        Profile f = find(name);
        if (f == null) return;
        active = f; d.active = f.name;
        Handler.resetState();
        Hud.toast("Profile: " + f.name);
        save();
    }
    public static void cycleProfile(int dir) {
        List<String> n = profileNames();
        if (n.size() < 2) return;
        activate(n.get(Math.floorMod(n.indexOf(d.active) + dir, n.size())));
    }

    public static Profile copy(Profile p) { return GSON.fromJson(GSON.toJson(p), Profile.class).sanitize(); }

    private static String unique(String base) {
        String n = base == null || base.isBlank() ? "Custom" : base.trim(); int i = 2; String t = n;
        while (find(t) != null) t = n + " " + i++;
        return t;
    }
    public static Profile add(Profile p) { p.sanitize(); p.name = unique(p.name); d.profiles.add(p); save(); return p; }
    /** Saves the active profile's current settings under a new name and switches to it. */
    public static Profile saveActiveAs(String name) { Profile c = copy(active); c.name = name == null || name.isBlank() ? "Custom" : name; add(c); activate(c.name); return c; }
    public static Profile duplicate(Profile p) { Profile c = copy(p); c.name = p.name + " copy"; return add(c); }
    public static void rename(Profile p, String name) {
        if (name == null || name.isBlank()) return;
        String old = p.name;
        p.name = "\u0000";                       // step aside so renaming to the same name doesn't clash with itself
        p.name = unique(name.trim());
        for (var e : d.controllerProfile.entrySet()) if (e.getValue().equals(old)) e.setValue(p.name);
        if (old.equals(d.active)) d.active = p.name;
        save();
    }
    public static boolean delete(Profile p) {
        if (d.profiles.size() <= 1) return false;
        d.profiles.remove(p);
        d.controllerProfile.values().removeIf(v -> v.equals(p.name));
        if (p == active) activate(d.profiles.get(0).name); else save();
        return true;
    }
    public static void resetBuiltins() {
        for (String n : Presets.PROFILES) {
            Profile fresh = Presets.profile(n), old = find(n);
            if (old == null) d.profiles.add(fresh);
            else { int i = d.profiles.indexOf(old); d.profiles.set(i, fresh); if (old == active) active = fresh; }
        }
        Handler.resetState(); save();
    }

    // ------------------------------------------------------------------ export / import
    public static String toJson(Profile p) {
        JsonObject o = new JsonObject();
        o.addProperty("format", "overdrive-profile"); o.addProperty("version", 1);
        o.add("profile", GSON.toJsonTree(p));
        return GSON.toJson(o);
    }
    public static Profile fromJson(String json) {
        try {
            JsonObject o = JsonParser.parseString(json.trim()).getAsJsonObject();
            if (!o.has("format") || !"overdrive-profile".equals(o.get("format").getAsString())) throw new JsonParseException("not an Overdrive profile");
            Profile p = GSON.fromJson(o.get("profile"), Profile.class);
            if (p == null) throw new JsonParseException("empty profile");
            return p.sanitize();
        } catch (RuntimeException e) { throw new JsonParseException("Invalid profile: " + e.getMessage()); }
    }
    public static Path exportFile(Profile p) throws IOException {
        Files.createDirectories(profilesDir());
        String safe = p.name.replaceAll("[^A-Za-z0-9 _.-]", "_");
        Path f = profilesDir().resolve(safe + ".json");
        Files.writeString(f, toJson(p), StandardCharsets.UTF_8);
        return f;
    }
    public static List<Path> importCandidates() {
        List<Path> out = new ArrayList<>();
        try (Stream<Path> s = Files.exists(profilesDir()) ? Files.list(profilesDir()) : Stream.empty()) {
            s.filter(f -> f.toString().endsWith(".json")).forEach(out::add);
        } catch (IOException ignored) {}
        Collections.sort(out);
        return out;
    }
    public static Profile importFile(Path f) throws IOException { return add(fromJson(Files.readString(f, StandardCharsets.UTF_8))); }

    // ------------------------------------------------------------------ layouts / bindings
    public static Profile.Bind bind(Action a) { return active.layouts.get(layoutNow, a); }

    public static void setBind(String layout, Action a, Profile.Bind b) {
        Map<String, Profile.Bind> m = active.layouts.sets.computeIfAbsent(layout, k -> new LinkedHashMap<>());
        Profile.Bind old = active.layouts.get(layout, a);
        for (Action o : Action.values())
            if (o != a && b.in >= 0 && active.layouts.get(layout, o).equals(b)) m.put(o.name(), old.copy());   // swap duplicates
        m.put(a.name(), b);
    }
    public static void resetLayout(String layout) {
        Profile.Layouts defaults = Profile.Layouts.defaults();
        Map<String, Profile.Bind> src = defaults.sets.get(layout);
        Map<String, Profile.Bind> fresh = new LinkedHashMap<>();
        for (Action a : Action.values()) {
            Profile.Bind b = src != null && src.get(a.name()) != null ? src.get(a.name()) : new Profile.Bind(a.defaultInput, a.defaultMod);
            fresh.put(a.name(), b.copy());
        }
        active.layouts.sets.put(layout, fresh);
    }
    public static String newLayout(String from) {
        String n = "Custom"; int i = 1;
        while (active.layouts.sets.containsKey(n + " " + i)) i++;
        n = n + " " + i;
        Map<String, Profile.Bind> m = new LinkedHashMap<>();
        for (Action a : Action.values()) m.put(a.name(), active.layouts.get(from, a).copy());
        active.layouts.sets.put(n, m);
        return n;
    }
    public static boolean deleteLayout(String name) {
        var l = active.layouts;
        if (l.sets.size() <= 1 || name.equals(l.base) || name.equals(l.combat) || name.equals(l.build)) return false;
        l.sets.remove(name);
        return true;
    }

    // ------------------------------------------------------------------ calibration
    public static Calib calib() {
        String key = Pad.key(), n = d.calibFor.getOrDefault(key, key);
        Calib c = d.calibs.get(n);
        if (c == null) { c = new Calib(); c.name = n; d.calibs.put(n, c); }
        return c;
    }
    public static List<String> calibNames() { return new ArrayList<>(d.calibs.keySet()); }
    public static void useCalib(String name) { if (d.calibs.containsKey(name)) { d.calibFor.put(Pad.key(), name); Pad.resetFilters(); save(); } }
    public static void storeCalib(Calib c) { Calib s = c.copy().sanitize(); d.calibs.put(s.name, s); d.calibFor.put(Pad.key(), s.name); Pad.resetFilters(); save(); }
    public static void deleteCalib(String name) {
        if (d.calibs.size() <= 1) return;
        d.calibs.remove(name); d.calibFor.values().removeIf(v -> v.equals(name)); save();
    }

    // ------------------------------------------------------------------ presets (vibration / adaptive triggers)
    public static List<String> vibPresetNames() { List<String> l = new ArrayList<>(Presets.VIB); for (String k : d.vibPresets.keySet()) if (!l.contains(k)) l.add(k); return l; }
    public static Profile.Vib vibPreset(String n) { Profile.Vib v = d.vibPresets.get(n); return (v != null ? v.copy() : Presets.vib(n)); }
    public static void saveVibPreset(String n) { d.vibPresets.put(n, active.vib.copy()); save(); }
    public static void deleteVibPreset(String n) { d.vibPresets.remove(n); save(); }
    public static List<String> adaptPresetNames() { List<String> l = new ArrayList<>(Presets.ADAPTIVE); for (String k : d.adaptPresets.keySet()) if (!l.contains(k)) l.add(k); return l; }
    public static Profile.Adaptive adaptPreset(String n) { Profile.Adaptive a = d.adaptPresets.get(n); return (a != null ? a.copy() : Presets.adaptive(n)); }
    public static void saveAdaptPreset(String n) { d.adaptPresets.put(n, active.adaptive.copy()); save(); }
    public static void deleteAdaptPreset(String n) { d.adaptPresets.remove(n); save(); }

    // ------------------------------------------------------------------ controller-specific profiles
    /** Called by Pad when a different controller connects. */
    public static void controllerChanged(String key) {
        String assigned = d.controllerProfile.get(key);
        if (assigned != null && find(assigned) != null && !assigned.equals(d.active)) activate(assigned);
    }
}
