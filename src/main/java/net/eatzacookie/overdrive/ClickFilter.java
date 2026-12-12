package net.eatzacookie.overdrive;

/** Debounces stick clicks: normal, long-press only, or double-click only. */
public final class ClickFilter {
    private boolean raw, out, armed;
    private long downAt, lastRelease = -100_000;

    public boolean update(boolean down, Profile.ClickMode mode, int holdMs, int dblMs, long now) {
        switch (mode) {
            case LONG_PRESS -> { if (down && !raw) downAt = now; out = down && now - downAt >= holdMs; }
            case DOUBLE_CLICK -> {
                if (down && !raw) armed = now - lastRelease <= dblMs;
                if (!down && raw) lastRelease = now;
                if (!down) armed = false;
                out = down && armed;
            }
            default -> out = down;
        }
        raw = down;
        return out;
    }
}
