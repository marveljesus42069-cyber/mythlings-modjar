# Overdrive

Controller overhaul for Minecraft Java (Fabric). Formerly "Nimbus"; an existing `config/nimbus.json` is imported on first launch.

## Build
1. Fill in the `FILL_IN` values in `gradle.properties` (same as the Nimbus project).
2. `./gradlew build`

**Not yet compiled against Minecraft 26.2.** See "Verification status" below before building.

## Optional: vibration, lightbar, adaptive triggers
GLFW can't do output, so Overdrive loads SDL3 at runtime. Drop `SDL3.dll` (or `libSDL3.so` / `libSDL3.dylib`) into `config/overdrive/`. Without it everything else still works and the settings pages say so.

## What's in it
- **Look & Aiming**: master sensitivity, separate X/Y (or link Y to X with a ratio), log sliders 20 to 1500 deg/s (extended to 6000), independent normal / aim / vehicle-elytra / alternate sensitivity (hold or toggle a button), +/-10% sensitivity buttons, multipliers per held item (bow, crossbow, melee, tools, blocks) and per situation (sneak, sprint, swim, airborne, using item, attacking, fine aim), max turn speed, low-tilt floor, aim-only curve, linear / exponential / dynamic / custom (5-point) curves with live graph, aim slowdown with conditions, sneak / sprint / swim / fine-aim multipliers, acceleration and eased deceleration.
- **Sticks & Dead Zones** (per physical stick): circular or square, inner and outer, separate X/Y, live dial, input gain, anti-drift, drift detection with one-tap fix, per-axis curves, smoothing, median / jitter-gate filtering, swap sticks.
- **Calibration**: automatic and manual (centre, range, trigger pull), named calibration profiles per controller.
- **Triggers**: dead zone, max, press/release hysteresis, response exponent, live bars.
- **Adaptive triggers** (DualSense / Edge only, hidden otherwise): per-situation effect (bow, crossbow, weapon, attack recharge, mining, placing, using), start/end zone, resistance, snap, intensity, test button, saved presets.
- **Vibration**: global, left/right motor, per-event enable / strength / motor mix / duration for damage, fall, explosion, projectile hit and fire, melee, mining, low health, bow draw (impulse triggers only), test buttons, presets. Options are hidden when the controller reports no rumble.
- **Buttons & Layouts**: every action rebindable, combinations ("LB + A"), multiple layouts incl. automatic combat / building switching, hold-or-toggle, L3/R3 long-press or double-click, auto-sprint.
- **Radial hotbar**: size, opacity, sensitivity, rotation, direction, names, release-or-button select, live preview.
- **Interface**: Xbox / PlayStation / Nintendo / generic prompt names, animated button guide with chosen actions, menu navigation threshold / delay / repeat / acceleration / scroll speed, inventory slot navigation, title-screen navigation.
- **Profiles**: Casual Survival, Competitive PvP, Building, Precision Aiming plus your own; instant switching (settings, or View + LB/RB in game); per-controller auto profile; export to file, clipboard copy / paste, import.
- **Mod keybinds**: Buttons & Layouts > Mod & other keybinds lists every keybind registered in the game, including ones other mods add. Click one, press a controller button (or hold one and press another for a combo), and choose Hold, Tap or Toggle. Overdrive can't know what another mod's keys mean, so you bind them yourself. It presses the keybind itself, so it works with mods that read their keybind normally; mods that read the raw keyboard can't be reached. Bindings are per profile and kept if a mod is removed.
- **Polish**: drawn button icons in the guide (Xbox coloured discs, PlayStation symbols, Nintendo letters, bumpers, triggers, sticks, D-pad, menu buttons; no texture files), connect / disconnect pop-ups with queueing, a first-run hint, and a translation system.
- **Translations**: labels are looked up by English text. Bundled partial translations: Spanish, French, German, Brazilian Portuguese (core menus, about 65 strings, not reviewed by native speakers). To add or fix a language, put `<code>.json` (e.g. `es_es.json`) in `config/overdrive/lang/` as `{"English text": "translation"}`; no rebuild needed. Run with `-Doverdrive.dumpLang=true` and visit pages to get `config/overdrive/lang_template.json` listing every label seen. Text built from live values (for example "Active profile: X") stays English.
- **Advanced** (off by default): poll-rate cap, diagnostics overlay, live diagnostics screen.

Settings are saved to `config/overdrive.json`, so they persist across restarts.

## Verification status (please read)
Verified here:
- The math (curves, dead zones, filters, look speed, anti-drift, chord/combo resolution, click filters, profile sanitising, trigger-effect byte blocks, radial sectors): 80+ unit checks, see `tests/` (they pass).
- All sources type-check against hand-written stubs of the Minecraft / Fabric / GLFW APIs.

NOT verified:
- Compilation against real Minecraft 26.2 mappings. I can't see that API here. Lines most likely to need a tweak: `HudRenderCallback` (may be deprecated or replaced by `HudElementRegistry`), `KeyEvent` / `MouseButtonEvent` accessors, `DamageSource.getMsgId()` (in `Rumble.classify`), `MultiPlayerGameMode.handleInventoryMouseClick` and the `leftPos` / `topPos` reflection (in `SlotNav`), `Screen.mouseScrolled`, `ItemTags.SWORDS` etc.
- Any real controller. Not tested on DualSense, Xbox, Switch Pro or generic pads. The adaptive-trigger byte layout follows community documentation, not hardware testing, and SDL's behaviour over Bluetooth may differ from USB.
- Latency or performance: no claims are made. The diagnostics screen shows Overdrive's own per-frame cost and measured reads per second, nothing end-to-end.

Known limits: no virtual mouse cursor, so mod screens that only work with a mouse pointer can't be operated (arrow-key style navigation, Enter and Esc work on any screen, and container screens use slot navigation); icons are drawn shapes, not official artwork; inventory slot navigation doesn't cover the creative inventory; with two controllers connected, SDL features act on the first one SDL lists.
