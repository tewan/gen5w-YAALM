// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/**
 * Which color the speed calls for. Speeds are whole numbers in one unit. Going over the upper limit shows after the grace
 * time, everything else after the response time.
 */
final class SpeedMode {
    static final int LOW = 0, WITHIN = 1, OVER = 2, NONE = 3;
    /** only just begun: the light stays as it is until the first answer */
    static final int UNDECIDED = -1;
    /** slower than this is a stop: at a traffic light the color stays */
    static final int STOPPED = 3;
    static final long LOST_MS = 15000;

    int under = 10, over = 5;
    long graceMs = 5000, giveUpMs = 60000, responseMs = 1000;     // giveUpMs 0: never

    /** the first answer counts without any delay: chosen on the road, by the drive mode */
    boolean atOnce;

    private int color = UNDECIDED, wanted = UNDECIDED;
    private long wantedSince, overSince = -1, backSince = -1, seen = -1;
    private boolean ignored;

    void read(Settings s) {
        under = (int) s.number("speed_under", 10);
        over = (int) s.number("speed_over", 5);
        graceMs = s.seconds("speed_grace", 5);
        giveUpMs = "never".equals(s.get("speed_giveup", "60")) ? 0 : s.seconds("speed_giveup", 60);
        responseMs = s.seconds("speed_response", 1);
    }

    /** over the limit for so long that the limit is taken to be wrong */
    boolean ignoring() { return ignored; }

    /** speed: -1 not known; limit: 0 none */
    int update(long now, int speed, int limit) {
        if (speed < 0) {
            if (seen < 0) seen = now;
            if ((color == OVER || color == UNDECIDED) && now - seen > LOST_MS) {
                overSince = backSince = -1;
                ignored = false;
                color = wanted = WITHIN;
            }
            return color;
        }
        seen = now;
        if (limit <= 0) {
            overSince = backSince = -1;
            ignored = false;
            return after(now, NONE);
        }
        if (speed > limit + over) {
            backSince = -1;
            if (overSince < 0) overSince = now;
            long t = now - overSince;
            if (giveUpMs > 0 && t >= giveUpMs) ignored = true;
            if (ignored && color == OVER) return color = wanted = WITHIN;
            if (!ignored && (color == OVER || atOnce && color == UNDECIDED || t >= graceMs)) return color = wanted = OVER;
            return after(now, WITHIN);
        }
        if (backSince < 0) backSince = now;
        boolean back = now - backSince >= responseMs;
        if (!ignored || back) overSince = -1;
        if (back) ignored = false;
        if (speed < STOPPED && color != OVER && color != NONE && color != UNDECIDED) return wanted = color;
        return after(now, speed < limit - under && speed >= STOPPED ? LOW : WITHIN);
    }

    private int after(long now, int c) {
        if (c == color || atOnce && color == UNDECIDED) color = wanted = c;
        else {
            if (c != wanted) { wanted = c; wantedSince = now; }
            if (now - wantedSince >= responseMs) color = c;
        }
        return color;
    }
}
