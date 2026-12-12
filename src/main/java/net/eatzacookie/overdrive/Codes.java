package net.eatzacookie.overdrive;

/** Controller input codes. 0-14 match GLFW's gamepad button ids, 100/101 are the analog triggers, -1 = unbound. */
public final class Codes {
    public static final int A = 0, B = 1, X = 2, Y = 3, LB = 4, RB = 5, BACK = 6, START = 7, GUIDE = 8,
            L3 = 9, R3 = 10, D_UP = 11, D_RIGHT = 12, D_DOWN = 13, D_LEFT = 14, BUTTON_COUNT = 15,
            LT = 100, RT = 101, NONE = -1;
    public static final int[] ALL = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, LT, RT};

    private Codes() {}

    public static boolean valid(int c) { return c == NONE || (c >= 0 && c < BUTTON_COUNT) || c == LT || c == RT; }
}
