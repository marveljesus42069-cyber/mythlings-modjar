package net.eatzacookie.overdrive;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Button icons drawn from rectangles, so there are no texture files to ship.
 * Xbox: coloured A/B/X/Y discs. PlayStation: symbol discs. Nintendo: lettered discs (swapped positions).
 * Shoulders, triggers, sticks, D-pad and menu buttons are drawn for every style except Generic, which uses text.
 */
public final class Icons {
    private static final int[] DISC = {3, 7, 9, 9, 9, 9, 9, 7, 3};
    private static final String[] CROSS = {"         ", "  #   #  ", "   # #   ", "    #    ", "   # #   ", "  #   #  ", "         ", "         ", "         "};
    private static final String[] CIRCLE = {"         ", "   ###   ", "  #   #  ", " #     # ", " #     # ", " #     # ", "  #   #  ", "   ###   ", "         "};
    private static final String[] SQUARE = {"         ", " ####### ", " #     # ", " #     # ", " #     # ", " #     # ", " ####### ", "         ", "         "};
    private static final String[] TRIANGLE = {"         ", "    #    ", "   # #   ", "   # #   ", "  #   #  ", "  #   #  ", " ####### ", "         ", "         "};
    private static final String[] LINES3 = {"         ", "         ", " ####### ", "         ", " ####### ", "         ", " ####### ", "         ", "         "};
    private static final String[] LINES2 = {"         ", "         ", "         ", " ####### ", "         ", " ####### ", "         ", "         ", "         "};
    private static final String[] MINUS = {"         ", "         ", "         ", "         ", "  #####  ", "         ", "         ", "         ", "         "};
    private static final String[] PLUS = {"         ", "    #    ", "    #    ", "    #    ", "  #####  ", "    #    ", "    #    ", "    #    ", "         "};
    private static final String[] DOT = {"         ", "         ", "         ", "   ###   ", "   ###   ", "   ###   ", "         ", "         ", "         "};

    private Icons() {}

    private static Glyph.Family resolve(Profile.Glyphs style, Glyph.Family detected) {
        return switch (style) {
            case XBOX -> Glyph.Family.XBOX; case PLAYSTATION -> Glyph.Family.PLAYSTATION;
            case NINTENDO -> Glyph.Family.NINTENDO; case GENERIC -> Glyph.Family.GENERIC;
            default -> detected == Glyph.Family.UNKNOWN ? Glyph.Family.XBOX : detected;
        };
    }

    private static boolean wide(int c) { return c == Codes.LB || c == Codes.RB || c == Codes.LT || c == Codes.RT; }

    /** Width in pixels of the icon (or icon + icon for a combination). */
    public static int width(Font f, Profile.Bind b, Profile.Glyphs style, Glyph.Family detected) {
        if (b == null || b.in < 0) return f.width("None");
        int w = one(f, b.in, style, detected);
        return b.mod >= 0 ? one(f, b.mod, style, detected) + f.width("+") + 4 + w : w;
    }

    private static int one(Font f, int code, Profile.Glyphs style, Glyph.Family detected) {
        Glyph.Family fam = resolve(style, detected);
        if (fam == Glyph.Family.GENERIC) return f.width(Glyph.name(code, style, detected)) + 2;
        return wide(code) ? Math.max(11, f.width(Glyph.name(code, style, detected)) + 4) : 9;
    }

    /** Draws the icon with its top-left at (x, y); height is 9. Returns the width drawn. */
    public static int draw(GuiGraphicsExtractor g, Font f, Profile.Bind b, int x, int y, Profile.Glyphs style, Glyph.Family detected, float alpha) {
        if (b == null || b.in < 0) { g.text(f, "None", x, y + 1, Hud.argb(alpha, Hud.TEXT), false); return f.width("None"); }
        int x0 = x;
        if (b.mod >= 0) {
            x += draw1(g, f, b.mod, x, y, style, detected, alpha);
            g.text(f, "+", x + 2, y + 1, Hud.argb(alpha, Hud.TEXT), false);
            x += f.width("+") + 4;
        }
        x += draw1(g, f, b.in, x, y, style, detected, alpha);
        return x - x0;
    }

    private static int draw1(GuiGraphicsExtractor g, Font f, int c, int x, int y, Profile.Glyphs style, Glyph.Family detected, float a) {
        Glyph.Family fam = resolve(style, detected);
        String label = Glyph.name(c, style, detected);
        int w = one(f, c, style, detected);
        int text = Hud.argb(a, 0xE6EEFF), dark = Hud.argb(a, 0x101418);
        if (fam == Glyph.Family.GENERIC) { g.text(f, label, x + 1, y + 1, text, false); return w; }
        switch (c) {
            case Codes.A, Codes.B, Codes.X, Codes.Y -> {
                if (fam == Glyph.Family.PLAYSTATION) {
                    disc(g, x, y, Hud.argb(a, 0x222B3B));
                    int col = c == Codes.A ? 0x7AA2F7 : c == Codes.B ? 0xF7768E : c == Codes.X ? 0xE0A4D6 : 0x73DACA;
                    bmp(g, x, y, c == Codes.A ? CROSS : c == Codes.B ? CIRCLE : c == Codes.X ? SQUARE : TRIANGLE, Hud.argb(a, col));
                } else if (fam == Glyph.Family.NINTENDO) {
                    disc(g, x, y, Hud.argb(a, 0x2F3B52));
                    g.text(f, label, x + (9 - f.width(label)) / 2, y + 1, text, false);
                } else {
                    int col = c == Codes.A ? 0x4CAF50 : c == Codes.B ? 0xE5484D : c == Codes.X ? 0x3B82F6 : 0xF5C542;
                    disc(g, x, y, Hud.argb(a, col));
                    g.text(f, label, x + (9 - f.width(label)) / 2, y + 1, dark, false);
                }
            }
            case Codes.LB, Codes.RB, Codes.LT, Codes.RT -> {
                g.fill(x, y, x + w, y + 9, Hud.argb(a, c == Codes.LT || c == Codes.RT ? 0x1F3A6B : 0x2A4C8F));
                g.text(f, label, x + (w - f.width(label)) / 2, y + 1, text, false);
            }
            case Codes.L3, Codes.R3 -> {
                disc(g, x, y, Hud.argb(a, 0x2F3B52));
                String l = c == Codes.L3 ? "L" : "R";
                g.text(f, l, x + (9 - f.width(l)) / 2, y + 1, text, false);
            }
            case Codes.D_UP, Codes.D_DOWN, Codes.D_LEFT, Codes.D_RIGHT -> {
                int base = Hud.argb(a, 0x55637F), hi = Hud.argb(a, 0xE6EEFF);
                g.fill(x + 3, y, x + 6, y + 9, base); g.fill(x, y + 3, x + 9, y + 6, base);
                switch (c) {
                    case Codes.D_UP -> g.fill(x + 3, y, x + 6, y + 4, hi);
                    case Codes.D_DOWN -> g.fill(x + 3, y + 5, x + 6, y + 9, hi);
                    case Codes.D_LEFT -> g.fill(x, y + 3, x + 4, y + 6, hi);
                    default -> g.fill(x + 5, y + 3, x + 9, y + 6, hi);
                }
            }
            case Codes.BACK, Codes.START -> {
                g.fill(x, y + 1, x + 9, y + 8, Hud.argb(a, 0x2F3B52));
                String[] sym = fam == Glyph.Family.NINTENDO ? (c == Codes.BACK ? MINUS : PLUS) : (c == Codes.BACK ? LINES2 : LINES3);
                bmp(g, x, y, sym, text);
            }
            default -> { disc(g, x, y, Hud.argb(a, 0x2F3B52)); bmp(g, x, y, DOT, text); }
        }
        return w;
    }

    private static void disc(GuiGraphicsExtractor g, int x, int y, int color) {
        for (int r = 0; r < 9; r++) { int off = (9 - DISC[r]) / 2; g.fill(x + off, y + r, x + off + DISC[r], y + r + 1, color); }
    }

    private static void bmp(GuiGraphicsExtractor g, int x, int y, String[] rows, int color) {
        for (int r = 0; r < rows.length; r++) {
            int run = -1;
            for (int c = 0; c <= 9; c++) {
                boolean on = c < 9 && rows[r].charAt(c) == '#';
                if (on && run < 0) run = c;
                if (!on && run >= 0) { g.fill(x + run, y + r, x + c, y + r + 1, color); run = -1; }
            }
        }
    }
}
