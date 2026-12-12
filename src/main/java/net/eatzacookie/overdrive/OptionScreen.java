package net.eatzacookie.overdrive;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Scrolling option page built from rows. Rows are rebuilt from a supplier, so pages can show or hide options
 * (advanced mode, hardware capabilities, linked axes) on the fly. An optional live preview is drawn beside the list.
 */
public class OptionScreen extends Screen {
    /** The slider currently being edited with the controller (A toggles, left/right adjust). */
    public static FSlider editing;

    // ------------------------------------------------------------------ rows
    public abstract static class Opt {
        protected AbstractWidget make(OptionScreen host, int x, int y, int w) { return null; }
        protected void draw(GuiGraphicsExtractor g, Font f, int x, int y, int w) { }
        protected int height() { return 24; }
    }

    public static Opt section(String text) {
        return new Opt() {
            @Override protected int height() { return 18; }
            @Override protected void draw(GuiGraphicsExtractor g, Font f, int x, int y, int w) {
                g.text(f, T.tr(text), x, y + 8, Hud.ACCENT, false);
                g.fill(x, y + 6, x + w, y + 7, 0x553B82F6);
            }
        };
    }
    public static Opt note(String text, int color) {
        return new Opt() {
            @Override protected int height() { return 12; }
            @Override protected void draw(GuiGraphicsExtractor g, Font f, int x, int y, int w) { g.text(f, T.tr(text), x, y + 2, color, false); }
        };
    }
    public static Opt note(Supplier<String> text, int color) {
        return new Opt() {
            @Override protected int height() { return 12; }
            @Override protected void draw(GuiGraphicsExtractor g, Font f, int x, int y, int w) { g.text(f, text.get(), x, y + 2, color, false); }
        };
    }
    /** Splits a long message into several note rows. */
    public static void notes(List<Opt> out, String text, int color, int maxChars) {
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() + word.length() + 1 > maxChars && line.length() > 0) { out.add(note(line.toString(), color)); line.setLength(0); }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) out.add(note(line.toString(), color));
    }

    public static Opt toggle(String name, BooleanSupplier get, Consumer<Boolean> set) { return toggle(name, get, set, false); }
    public static Opt toggle(String name, BooleanSupplier get, Consumer<Boolean> set, boolean reflow) {
        return new Opt() {
            @Override protected AbstractWidget make(OptionScreen h, int x, int y, int w) {
                return Button.builder(Component.literal(T.tr(name) + ": " + T.tr(get.getAsBoolean() ? "On" : "Off")), b -> {
                    set.accept(!get.getAsBoolean());
                    if (reflow) h.rebuild(); else b.setMessage(Component.literal(T.tr(name) + ": " + T.tr(get.getAsBoolean() ? "On" : "Off")));
                }).bounds(x, y, w, 20).build();
            }
        };
    }

    /** Button that shows "name: value" and runs `next` when pressed (use for cycling through choices). */
    public static Opt cycle(String name, Supplier<String> value, Runnable next) {
        return new Opt() {
            @Override protected AbstractWidget make(OptionScreen h, int x, int y, int w) {
                return Button.builder(Component.literal(T.tr(name) + ": " + value.get()), b -> { next.run(); h.rebuild(); }).bounds(x, y, w, 20).build();
            }
        };
    }
    public static <E extends Enum<E>> Opt cycleEnum(String name, E[] values, Supplier<E> get, Consumer<E> set) {
        return cycle(name, () -> pretty(get.get().name()), () -> set.accept(values[(get.get().ordinal() + 1) % values.length]));
    }
    public static Opt cycleList(String name, Supplier<List<String>> list, Supplier<String> get, Consumer<String> set) {
        return cycle(name, get, () -> {
            List<String> l = list.get();
            if (l.isEmpty()) return;
            set.accept(l.get((Math.max(0, l.indexOf(get.get())) + 1) % l.size()));
        });
    }
    public static Opt button(String name, Runnable run) { return button(name, run, false); }
    public static Opt button(String name, Runnable run, boolean reflow) {
        return new Opt() {
            @Override protected AbstractWidget make(OptionScreen h, int x, int y, int w) {
                return Button.builder(Component.literal(T.tr(name)), b -> { run.run(); if (reflow) h.rebuild(); }).bounds(x, y, w, 20).build();
            }
        };
    }

    public static Opt slider(String name, float min, float max, Supplier<Float> get, Consumer<Float> set) {
        return slider(name, min, max, 0.01f, Fmt.F2, get, set);
    }
    public static Opt slider(String name, float min, float max, float step, Function<Float, String> fmt, Supplier<Float> get, Consumer<Float> set) {
        return new Opt() {
            @Override protected AbstractWidget make(OptionScreen h, int x, int y, int w) { return new FSlider(x, y, w, name, min, max, step, false, fmt, get.get(), set); }
        };
    }
    /** Logarithmic slider: fine control at the low end, still reaches very high values. */
    public static Opt logSlider(String name, float min, float max, Function<Float, String> fmt, Supplier<Float> get, Consumer<Float> set) {
        return new Opt() {
            @Override protected AbstractWidget make(OptionScreen h, int x, int y, int w) { return new FSlider(x, y, w, name, min, max, 0f, true, fmt, get.get(), set); }
        };
    }

    public static String pretty(String enumName) {
        String s = enumName.toLowerCase().replace('_', ' ');
        return T.tr(Character.toUpperCase(s.charAt(0)) + s.substring(1));
    }

    public static final class Fmt {
        public static final Function<Float, String> F2 = v -> String.format("%.2f", v), F1 = v -> String.format("%.1f", v),
                INT = v -> String.valueOf(Math.round(v)), PCT = v -> Math.round(v * 100f) + "%", MS = v -> Math.round(v) + " ms",
                DPS = v -> Math.round(v) + " deg/s", X = v -> String.format("x%.2f", v), DEG = v -> Math.round(v) + " deg", PX = v -> Math.round(v) + " px";
        private Fmt() {}
    }

    // ------------------------------------------------------------------ slider
    public static class FSlider extends AbstractSliderButton {
        private final String name; private final float min, max, step; private final boolean log;
        private final Function<Float, String> fmt; private final Consumer<Float> set;

        FSlider(int x, int y, int w, String name, float min, float max, float step, boolean log, Function<Float, String> fmt, float v, Consumer<Float> set) {
            super(x, y, w, 20, Component.empty(), norm(v, min, max, log));
            this.name = name; this.min = min; this.max = max; this.step = step; this.log = log; this.fmt = fmt; this.set = set;
            updateMessage();
        }
        private static double norm(float v, float min, float max, boolean log) {
            v = Util.clamp(v, min, max);
            return log ? Math.log(v / min) / Math.log(max / min) : (v - min) / (double) (max - min);
        }
        private float val() {
            float v = log ? (float) (min * Math.pow(max / min, value)) : min + (float) value * (max - min);
            if (!log && step > 0f) v = Util.clamp(Math.round(v / step) * step, min, max);
            return v;
        }
        @Override protected void updateMessage() {
            String t = T.tr(name) + ": " + fmt.apply(val());
            setMessage(Component.literal(editing == this ? "< " + t + " >" : t));
        }
        @Override protected void applyValue() { set.accept(val()); }

        /** Controller adjustment: one step per call (one step = the slider's step, or 2% on log sliders). */
        public void nudge(int dir, boolean first) {
            float v = val();
            v = log ? v * (1f + 0.02f * dir) : v + dir * (step > 0f ? step : (max - min) / 100f);
            this.value = norm(v, min, max, log);
            applyValue(); updateMessage();
        }
    }

    // ------------------------------------------------------------------ screen
    private final Screen parent;
    private final Supplier<List<Opt>> source;
    private final String subtitle;
    protected BiConsumer<GuiGraphicsExtractor, int[]> preview;
    protected Supplier<String> status = () -> "";
    private List<Opt> rows = new ArrayList<>();
    private final List<AbstractWidget> ws = new ArrayList<>();
    private final List<Integer> ys = new ArrayList<>();
    private Button done;
    private int scroll, contentH, viewTop = 58, viewBottom, colX, colW = 200, focusRow = -1;
    private int[] previewRect;

    public OptionScreen(Screen parent, String title, String subtitle, Supplier<List<Opt>> source) {
        super(Component.literal(T.tr(title)));
        this.parent = parent; this.subtitle = subtitle; this.source = source;
    }
    /** Subclasses with their own state override this instead of passing a supplier. */
    protected List<Opt> buildRows() { return source.get(); }
    public Font fontRef() { return font; }
    public OptionScreen withPreview(BiConsumer<GuiGraphicsExtractor, int[]> p) { this.preview = p; return this; }
    public OptionScreen withStatus(Supplier<String> s) { this.status = s; return this; }

    @Override
    protected void init() {
        boolean wide = preview != null && width >= 430;
        colW = wide ? 200 : Math.min(240, width - 20);
        colX = wide ? (width - 420) / 2 : (width - colW) / 2;
        viewBottom = height - 30;
        previewRect = wide ? new int[]{colX + 220, viewTop + 4, 200, viewBottom - viewTop - 8} : null;

        rows = buildRows();
        ws.clear(); ys.clear();
        int y = 0;
        for (Opt o : rows) {
            AbstractWidget w = o.make(this, colX, viewTop, colW);
            if (w != null) addRenderableWidget(w);
            ws.add(w); ys.add(y);
            y += o.height();
        }
        contentH = y;
        done = Button.builder(Component.literal(T.tr("Done")), b -> onClose()).bounds(width / 2 - 75, height - 26, 150, 20).build();
        addWidget(done);
        scroll = Util.clamp(scroll, 0, Math.max(0, contentH - (viewBottom - viewTop)));
        layout();
        if (focusRow >= 0 && focusRow < ws.size() && ws.get(focusRow) != null) setFocused(ws.get(focusRow));
        focusRow = -1;
    }

    /** Rebuilds the rows (after a setting changed what should be shown) while keeping scroll position and focus. */
    public void rebuild() {
        var f = getFocused();
        focusRow = f instanceof AbstractWidget w ? ws.indexOf(w) : -1;
        rebuildWidgets();
    }

    private void layout() {
        for (int i = 0; i < ws.size(); i++) if (ws.get(i) != null) ws.get(i).setY(viewTop + ys.get(i) - scroll);
    }

    private void scrollBy(float dy) {
        int max = Math.max(0, contentH - (viewBottom - viewTop));
        scroll = Util.clamp(Math.round(scroll + dy), 0, max);
        layout();
    }

    private void followFocus() {
        if (!(getFocused() instanceof AbstractWidget w)) return;
        int i = ws.indexOf(w);
        if (i < 0) return;
        int top = ys.get(i) - scroll, bottom = top + 24, viewH = viewBottom - viewTop;
        if (top < 0) scrollBy(top - 8); else if (bottom > viewH) scrollBy(bottom - viewH + 8);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scrollBy((float) (-sy * 22));
        return true;
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean dbl) {
        // widgets scrolled out of view are still alive underneath the header/footer: don't let clicks reach them
        if (!done.isMouseOver(e.x(), e.y()) && (e.y() < viewTop || e.y() > viewBottom)) return false;
        return super.mouseClicked(e, dbl);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        Pad.refresh();
        followFocus();
        g.fill(0, 0, width, height, 0xF00A0D14);
        for (int i = 0; i < rows.size(); i++) {
            int y = viewTop + ys.get(i) - scroll;
            if (y + rows.get(i).height() < viewTop || y > viewBottom) continue;
            g.enableScissor(0, viewTop, width, viewBottom);
            rows.get(i).draw(g, font, colX, y, colW);
            g.disableScissor();
        }
        g.enableScissor(0, viewTop, width, viewBottom);
        super.extractRenderState(g, mx, my, dt);
        g.disableScissor();
        // header + footer drawn last so they cover anything scrolled underneath
        g.fill(0, 0, width, viewTop - 1, 0xF00A0D14);
        g.fill(0, viewBottom, width, height, 0xF00A0D14);
        g.fill(width / 2 - 170, 30, width / 2 + 170, 32, Hud.ACCENT);
        g.centeredText(font, title.getString(), width / 2, 12, Hud.TEXT);
        g.centeredText(font, subtitle, width / 2, 36, Hud.MUTED);
        String st = status.get();
        if (!st.isEmpty()) g.centeredText(font, st, width / 2, 46, Hud.ACCENT);
        done.extractRenderState(g, mx, my, dt);
        int viewH = viewBottom - viewTop;
        if (contentH > viewH) {
            int bh = Math.max(12, viewH * viewH / contentH), by = viewTop + (viewH - bh) * scroll / Math.max(1, contentH - viewH);
            g.fill(colX + colW + 4, by, colX + colW + 6, by + bh, 0xFF2A4C8F);
        }
        if (previewRect != null && preview != null) preview.accept(g, previewRect);
    }

    @Override public void removed() { Config.save(); }
    @Override public void onClose() { editing = null; minecraft.gui.setScreen(parent); }
}
