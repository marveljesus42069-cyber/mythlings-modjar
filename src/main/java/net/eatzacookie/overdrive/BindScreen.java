package net.eatzacookie.overdrive;

import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;

/**
 * Click an action, then press the controller input you want. Hold one button and press another to bind a combination
 * ("LB + A"). Right-click while listening to unbind. Each layout is edited separately.
 */
public class BindScreen extends OptionScreen {
    private static String layoutEdit = null;
    private Action listening;
    private boolean armed;
    private int first = -1, second = -1;

    public BindScreen(Screen parent) {
        super(parent, "Rebind buttons", "", null);
        if (layoutEdit == null || !Config.p().layouts.sets.containsKey(layoutEdit)) layoutEdit = Config.p().layouts.base;
        withStatus(() -> listening == null ? "Click an action, then press a button (hold one + press another = combo)"
                : "Press the new button...  (right-click = unbind, Esc = cancel)");
    }

    public boolean isListening() { return listening != null; }

    @Override
    protected List<Opt> buildRows() {
        List<Opt> r = new ArrayList<>();
        var layouts = Config.p().layouts;
        r.add(cycleList("Editing layout", () -> new ArrayList<>(layouts.sets.keySet()), () -> layoutEdit, n -> layoutEdit = n));
        r.add(button("New layout (copy of this one)", () -> layoutEdit = Config.newLayout(layoutEdit), true));
        r.add(button("Reset this layout", () -> Config.resetLayout(layoutEdit), true));
        r.add(button("Delete this layout", () -> { if (Config.deleteLayout(layoutEdit)) layoutEdit = layouts.base; }, true));
        r.add(section("Actions"));
        for (Action a : Action.values()) {
            r.add(button(a.label + ": " + (listening == a ? "> press <" : Pad.label(Config.p().layouts.get(layoutEdit, a))),
                    () -> { listening = a; armed = false; first = second = -1; }, true));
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
            Profile.Bind b = second >= 0 ? new Profile.Bind(second, first) : new Profile.Bind(first, Codes.NONE);
            Config.setBind(layoutEdit, listening, b);
            listening = null; first = second = -1;
            rebuild();
        }
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean dbl) {
        if (listening != null && e.button() == 1) {
            Config.setBind(layoutEdit, listening, new Profile.Bind(Codes.NONE, Codes.NONE));
            listening = null; rebuild();
            return true;
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public void onClose() {
        if (listening != null) { listening = null; rebuild(); return; }   // Esc cancels listening first
        super.onClose();
    }
}
