package net.eatzacookie.overdrive;

/** Button naming for prompts. Text labels per controller family (icon textures are out of scope). */
public final class Glyph {
    private Glyph() {}

    public enum Family { UNKNOWN, XBOX, PLAYSTATION, NINTENDO, GENERIC }

    public static String name(int code, Profile.Glyphs style, Family detected) {
        if (code == Codes.NONE) return "None";
        Family f = switch (style) {
            case XBOX -> Family.XBOX; case PLAYSTATION -> Family.PLAYSTATION;
            case NINTENDO -> Family.NINTENDO; case GENERIC -> Family.GENERIC;
            default -> detected == Family.UNKNOWN ? Family.XBOX : detected;
        };
        return switch (f) {
            case PLAYSTATION -> ps(code);
            case NINTENDO -> ns(code);
            case GENERIC -> generic(code);
            default -> xbox(code);
        };
    }

    public static String name(Profile.Bind b, Profile.Glyphs style, Family detected) {
        if (b == null || b.in == Codes.NONE) return "None";
        return b.mod >= 0 ? name(b.mod, style, detected) + "+" + name(b.in, style, detected) : name(b.in, style, detected);
    }

    private static String dpad(int c) {
        return switch (c) { case Codes.D_UP -> "D-Up"; case Codes.D_RIGHT -> "D-Right"; case Codes.D_DOWN -> "D-Down"; case Codes.D_LEFT -> "D-Left"; default -> "?"; };
    }
    private static String xbox(int c) {
        return switch (c) {
            case Codes.A -> "A"; case Codes.B -> "B"; case Codes.X -> "X"; case Codes.Y -> "Y";
            case Codes.LB -> "LB"; case Codes.RB -> "RB"; case Codes.LT -> "LT"; case Codes.RT -> "RT";
            case Codes.BACK -> "View"; case Codes.START -> "Menu"; case Codes.GUIDE -> "Guide";
            case Codes.L3 -> "L3"; case Codes.R3 -> "R3"; default -> dpad(c);
        };
    }
    private static String ps(int c) {
        return switch (c) {
            case Codes.A -> "Cross"; case Codes.B -> "Circle"; case Codes.X -> "Square"; case Codes.Y -> "Triangle";
            case Codes.LB -> "L1"; case Codes.RB -> "R1"; case Codes.LT -> "L2"; case Codes.RT -> "R2";
            case Codes.BACK -> "Create"; case Codes.START -> "Options"; case Codes.GUIDE -> "PS";
            case Codes.L3 -> "L3"; case Codes.R3 -> "R3"; default -> dpad(c);
        };
    }
    private static String ns(int c) {
        // Nintendo face buttons sit in swapped positions compared with the Xbox layout GLFW reports.
        return switch (c) {
            case Codes.A -> "B"; case Codes.B -> "A"; case Codes.X -> "Y"; case Codes.Y -> "X";
            case Codes.LB -> "L"; case Codes.RB -> "R"; case Codes.LT -> "ZL"; case Codes.RT -> "ZR";
            case Codes.BACK -> "-"; case Codes.START -> "+"; case Codes.GUIDE -> "Home";
            case Codes.L3 -> "LS"; case Codes.R3 -> "RS"; default -> dpad(c);
        };
    }
    private static String generic(int c) {
        return switch (c) {
            case Codes.A -> "South"; case Codes.B -> "East"; case Codes.X -> "West"; case Codes.Y -> "North";
            case Codes.LB -> "L-Bumper"; case Codes.RB -> "R-Bumper"; case Codes.LT -> "L-Trigger"; case Codes.RT -> "R-Trigger";
            case Codes.BACK -> "Back"; case Codes.START -> "Start"; case Codes.GUIDE -> "Guide";
            case Codes.L3 -> "L-Stick"; case Codes.R3 -> "R-Stick"; default -> dpad(c);
        };
    }
}
