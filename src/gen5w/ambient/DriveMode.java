// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/**
 * Which of YAALM's modes goes with the car's drive mode, where the owner wants that. The car tells it in two places, which
 * number it each in their own way:
 *   the body service   1 Normal, 2 Sport, 3 Eco, 4 Snow (seen on an EV6 and an Ioniq 5); 0 none of these
 *   the system service 0 Normal, 1 Sport, 2 Eco, 4 and 13 Custom, 6 N (seen on an Elantra N), 15 no answer
 * Known from egmp-aa-ev-feat, hu-gauges, Gen5WLauncher (DVWburner) and android-auto-overlay-palisade. The number of an
 * EV6 GT's GT mode isn't known: it's one of the others, unless it turns out to be N's.
 */
final class DriveMode {
    static final int NONE = 0, NORMAL = 1, SPORT = 2, ECO = 3, SNOW = 4, N = 5, CUSTOM = 6, OTHER = 7;
    private static final String[] NAMES = {"Another drive mode", "Normal", "Sport", "Eco", "Snow", "N", "Custom", "Another drive mode"};
    private static final String[] KEYS = {null, "drive_normal", "drive_sport", "drive_eco", "drive_snow", "drive_n", "drive_custom", "drive_other"};
    /** the button goes through the modes one by one: only one that is kept this long counts */
    static final long KEPT_MS = 2000;
    /** at the start, so long is waited for the car to say it */
    static final long WAIT_MS = 10000;

    private int now = -1, next = -1;
    private long since, asked = -1;
    private int lastBody = -1, lastSystem = -1;
    private boolean systemLast;
    /** the special ones this car has been in: 1 N, 2 Custom, 4 another. Only those have a row on the page */
    int seen;

    private static int ofSystem(int n) { return n == 0 ? NORMAL : n == 1 ? SPORT : n == 2 ? ECO : n == 6 ? N : n == 4 || n == 13 ? CUSTOM : n < 0 || n == 15 ? -1 : OTHER; }

    private static int ofBody(int n) { return n > 4 ? OTHER : n; }

    private static boolean plain(int m) { return m >= NORMAL && m <= ECO; }

    /** the two together, -1 for neither. Where both name a plain mode, the one that changed last is right: either can miss a change */
    private int of(int body, int system) {
        int b = ofBody(body), s = ofSystem(system);
        boolean bodyNew = b >= 0 && b != lastBody, systemNew = s >= 0 && s != lastSystem;
        if (bodyNew) systemLast = false;
        else if (systemNew && lastSystem >= 0) systemLast = true;
        if (bodyNew) lastBody = b;
        if (systemNew) lastSystem = s;
        if (b == SNOW) return b;
        if (s == N || s == CUSTOM) return s;
        if (plain(b) && plain(s)) return systemLast ? s : b;
        return plain(b) ? b : plain(s) ? s : b == OTHER || s == OTHER ? OTHER : b;
    }

    /** the two numbers, -1 not known; ready as in Car: with the car off, what it was stays. Whether it is another now */
    boolean update(long t, int body, int system, int ready) {
        if (asked < 0) asked = t;
        int car = of(body, system), was = now;
        if (car < 0 || ready == 0) { next = now; return false; }
        if (car != next) { next = car; since = t; }
        if (now < 0 && car != NONE || t - since >= KEPT_MS) now = next;
        if (now >= N) seen |= 1 << now - N;
        return now != was;
    }

    boolean waiting(long t) { return now < 0 && t - asked < WAIT_MS; }

    void stop() { now = next = lastBody = lastSystem = -1; asked = -1; systemLast = false; }

    String name() { return now < 0 ? "Drive mode not known" : NAMES[now]; }

    /** the mode for it. Off stays off, whatever is driven */
    String mode(Settings s) {
        String picked = s.mode();
        return picked.equals("off") || now < 0 || KEYS[now] == null ? picked : s.get(KEYS[now], now == ECO || now == SNOW ? "efficiency" : "speed");
    }
}
