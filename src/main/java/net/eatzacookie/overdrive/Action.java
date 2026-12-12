package net.eatzacookie.overdrive;

/** Every rebindable action. Defaults live here; layouts (see Profile.Layouts) override them. */
public enum Action {
    ATTACK("Attack / Mine", Codes.RT, true),
    USE("Use / Place", Codes.LT, true),
    HOLD_TO_OFFHAND("Held Item -> Offhand", Codes.NONE, false),
    SLOT_TO_OFFHAND("Slot -> Offhand (inventory)", Codes.L3, false),
    PICK_BLOCK("Pick Block", Codes.NONE, false),
    JUMP("Jump", Codes.A, false),
    SNEAK("Sneak", Codes.B, true),
    SPRINT("Sprint", Codes.L3, true),
    FINE_AIM("Fine Aim (hold)", Codes.NONE, true),
    SENS_ALT("Alternate Sensitivity", Codes.NONE, true),
    SENS_UP("Sensitivity +10%", Codes.NONE, false),
    SENS_DOWN("Sensitivity -10%", Codes.NONE, false),
    INVENTORY("Inventory", Codes.X, false),
    SWAP_OFFHAND("Swap Offhand", Codes.Y, false),
    HOTBAR_PREV("Hotbar Left", Codes.LB, false),
    HOTBAR_NEXT("Hotbar Right", Codes.RB, false),
    RADIAL("Radial Hotbar (hold)", Codes.D_LEFT, false),
    PERSPECTIVE("Perspective", Codes.D_UP, false),
    DROP("Drop Item", Codes.D_DOWN, false),
    CHAT("Chat", Codes.D_RIGHT, false),
    PLAYER_LIST("Player List (hold)", Codes.R3, true),
    SCREENSHOT("Screenshot", Codes.NONE, false),
    HUD_TOGGLE("Hide HUD", Codes.NONE, false),
    PAUSE("Pause", Codes.START, false),
    SETTINGS("Overdrive Settings", Codes.BACK, false),
    LAYOUT_CYCLE("Cycle Layout", Codes.NONE, false),
    PROFILE_NEXT("Next Profile", Codes.RB, false, Codes.BACK),
    PROFILE_PREV("Previous Profile", Codes.LB, false, Codes.BACK);

    public final String label;
    public final int defaultInput, defaultMod;
    /** True if the action can be switched between hold and toggle. */
    public final boolean togglable;

    Action(String label, int in, boolean togglable) { this(label, in, togglable, Codes.NONE); }
    Action(String label, int in, boolean togglable, int mod) {
        this.label = label; this.defaultInput = in; this.defaultMod = mod; this.togglable = togglable;
    }
}
