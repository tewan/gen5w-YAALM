// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/**
 * Which of three colors the speed calls for. Speeds are whole numbers in the unit the car shows.
 * Going over the upper limit shows after the grace time; everything else only after it has lasted the calm time.
 */
final class SpeedMode {
    static final int LOW = 0, WITHIN = 1, OVER = 2;
    /** at or under the upper limit this long counts as having slowed down, so hovering at it doesn't flicker */
    static final long BACK_MS = 3000;
    /** slower than this is a stop: at a traffic light the color stays */
    static final int STOPPED = 3;
    static final long LOST_MS = 15000;

    int under = 10, over = 5;
    long graceMs = 5000, giveUpMs = 60000, calmMs = 15000;     // giveUpMs 0: never

    private int color = WITHIN, wanted = WITHIN;
    private long wantedSince, overSince = -1, backSince = -1, seen = -1;
    private boolean ignored;

    void read(Settings s) {
        under = (int) s.number("speed_under", 10);
        over = (int) s.number("speed_over", 5);
        graceMs = s.seconds("speed_grace", 5);
        giveUpMs = "never".equals(s.get("speed_giveup", "60")) ? 0 : s.seconds("speed_giveup", 60);
        calmMs = s.seconds("speed_calm", 15);
    }

    /** over the limit for so long that the limit is taken to be wrong */
    boolean ignoring() { return ignored; }

    /** speed: -1 not known; limit: 0 none */
    int update(long now, int speed, int limit) {
        if (speed < 0) {
            if (color == OVER && now - seen > LOST_MS) forget();
            return color;
        }
        seen = now;
        if (limit <= 0) {
            overSince = backSince = -1;
            ignored = false;
            return color == OVER ? set(WITHIN) : calmly(now, WITHIN);
        }
        if (speed > limit + over) {
            backSince = -1;
            if (overSince < 0) overSince = now;
            long t = now - overSince;
            if (giveUpMs > 0 && t >= giveUpMs) ignored = true;
            if (ignored) return color == OVER ? set(WITHIN) : calmly(now, WITHIN);
            if (color == OVER || t >= graceMs) return set(OVER);
            return calmly(now, WITHIN);
        }
        if (backSince < 0) backSince = now;
        boolean back = now - backSince >= BACK_MS;
        if (!ignored || back) overSince = -1;
        if (back) ignored = false;
        if (color == OVER) return back ? set(WITHIN) : color;
        if (speed < STOPPED) {
            wanted = color;
            return color;
        }
        return calmly(now, speed < limit - under ? LOW : WITHIN);
    }

    private void forget() {
        overSince = backSince = -1;
        ignored = false;
        set(WITHIN);
    }

    private int set(int c) { return color = wanted = c; }

    private int calmly(long now, int c) {
        if (c == color) wanted = c;
        else if (c != wanted) { wanted = c; wantedSince = now; }
        else if (now - wantedSince >= calmMs) color = c;
        return color;
    }
}
