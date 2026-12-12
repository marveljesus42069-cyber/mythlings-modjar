package net.eatzacookie.overdrive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Switch, create, rename, delete, export and import profiles. Switching is instant (no restart). */
public class ProfilesScreen extends OptionScreen {
    private String nameText = "";
    private String message = "";

    public ProfilesScreen(Screen parent) {
        super(parent, "Profiles", "Switch any time. In-game: View + LB / RB", null);
        withStatus(() -> message);
    }

    private void say(String s) { message = s; }

    @Override
    protected List<Opt> buildRows() {
        List<Opt> r = new ArrayList<>();
        r.add(section("Your profiles (click to switch)"));
        for (String n : Config.profileNames()) {
            boolean act = n.equals(Config.d.active);
            r.add(button((act ? "> " : "   ") + n, () -> { Config.activate(n); say("Switched to " + n); }, true));
        }
        r.add(section("Manage"));
        r.add(new Opt() {
            @Override protected AbstractWidget make(OptionScreen h, int x, int y, int w) {
                EditBox b = new EditBox(h.fontRef(), x, y, w, 20, Component.literal("Name"));
                b.setMaxLength(32); b.setValue(nameText); b.setHint(Component.literal("Name (optional)"));
                b.setResponder(t -> nameText = t);
                return b;
            }
        });
        r.add(button("Save current settings as new profile", () -> { Config.saveActiveAs(nameText.isBlank() ? "Custom" : nameText.trim()); nameText = ""; say("Saved"); }, true));
        r.add(button("Rename active profile", () -> { if (!nameText.isBlank()) { Config.rename(Config.p(), nameText.trim()); nameText = ""; say("Renamed"); } else say("Type a name first"); }, true));
        r.add(button("Duplicate active profile", () -> { Config.duplicate(Config.p()); say("Duplicated"); }, true));
        r.add(button("Delete active profile", () -> say(Config.delete(Config.p()) ? "Deleted" : "Can't delete the last profile"), true));
        r.add(button("Reset built-in profiles to defaults", () -> { Config.resetBuiltins(); say("Built-in profiles reset"); }, true));
        if (Pad.connected) {
            String key = Pad.key();
            r.add(toggle("Auto-use for " + Pad.name(), () -> Config.p().name.equals(Config.d.controllerProfile.get(key)),
                    v -> { if (v) Config.d.controllerProfile.put(key, Config.p().name); else Config.d.controllerProfile.remove(key); }));
        }
        r.add(section("Share"));
        r.add(button("Export active profile to file", () -> {
            try { Path f = Config.exportFile(Config.p()); say("Saved " + f.getFileName() + " in config/overdrive/profiles"); }
            catch (Exception e) { say("Export failed: " + e.getMessage()); }
        }));
        r.add(button("Copy active profile to clipboard", () -> { Minecraft.getInstance().keyboardHandler.setClipboard(Config.toJson(Config.p())); say("Copied to clipboard"); }));
        r.add(button("Paste profile from clipboard", () -> {
            try { Profile p = Config.add(Config.fromJson(Minecraft.getInstance().keyboardHandler.getClipboard())); say("Imported " + p.name); }
            catch (Exception e) { say("Clipboard doesn't hold an Overdrive profile"); }
        }, true));
        List<Path> files = Config.importCandidates();
        if (!files.isEmpty()) r.add(section("Import from config/overdrive/profiles"));
        for (Path f : files) {
            r.add(button("Import " + f.getFileName(), () -> {
                try { Profile p = Config.importFile(f); say("Imported " + p.name); } catch (Exception e) { say("Couldn't import: " + e.getMessage()); }
            }, true));
        }
        return r;
    }
}
