package net.eatzacookie.overdrive;

import java.util.Arrays;

/**
 * Resolves bindings that use modifiers ("LB + A").
 * Rules: a combo only fires when its modifier is held; a plain binding on the same button is suppressed
 * while a combo that uses it is active; a plain action on a button that is also used as a modifier
 * fires as a quick TAP on release (and only if no combo was used), so it doesn't fire when you meant the combo.
 */
public final class Chords {
    public interface Source { boolean down(int code); }
    public static final long TAP_MS = 350;
    private static final int N = 128;
    private final boolean[] isMod = new boolean[N], comboUsed = new boolean[N], was = new boolean[N],
            tap = new boolean[N], shadow = new boolean[N], cur = new boolean[N];
    private final long[] downAt = new long[N];

    public void update(Source src, Profile.Bind[] binds, long now) {
        Arrays.fill(isMod, false); Arrays.fill(shadow, false);
        for (Profile.Bind b : binds) if (b != null && b.in >= 0 && b.mod >= 0) isMod[b.mod] = true;
        for (int c : Codes.ALL) {
            boolean d = src.down(c);
            tap[c] = false;
            if (d && !was[c]) { downAt[c] = now; comboUsed[c] = false; }
            else if (!d && was[c]) { tap[c] = isMod[c] && !comboUsed[c] && now - downAt[c] < TAP_MS; comboUsed[c] = false; }
            was[c] = d; cur[c] = d;
        }
        for (Profile.Bind b : binds)
            if (b != null && b.in >= 0 && b.mod >= 0 && cur[b.mod] && cur[b.in]) { shadow[b.in] = true; comboUsed[b.mod] = true; }
    }

    public boolean held(Profile.Bind b) {
        if (b == null || b.in < 0) return false;
        if (b.mod >= 0) return cur[b.mod] && cur[b.in];
        if (isMod[b.in]) return cur[b.in] && !comboUsed[b.in];
        return cur[b.in] && !shadow[b.in];
    }

    /** True for plain bindings sitting on a modifier button; those use {@link #tapped} for one-shot actions. */
    public boolean tapOnly(Profile.Bind b) { return b != null && b.in >= 0 && b.mod < 0 && isMod[b.in]; }
    public boolean tapped(Profile.Bind b) { return b != null && b.in >= 0 && tap[b.in]; }
}
