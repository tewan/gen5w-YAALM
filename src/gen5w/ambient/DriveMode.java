// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/**
 * Which of YAALM's modes goes with the car's drive mode, where the owner wants that. The car's numbers are known from
 * egmp-aa-ev-feat and hu-gauges, seen there on an EV6 and an Ioniq 5. Any other, such as GT, leaves the mode the owner picked.
 */
final class DriveMode {
    static final int NORMAL = 1, SPORT = 2, ECO = 3, SNOW = 4;
    /** the button goes through the modes one by one: only one that is kept this long counts */
    static final long KEPT_MS = 2000;
    /** at the start, so long is waited for the car to say it */
    static final long WAIT_MS = 10000;

    private int now = -1, next = -1;
    private long since, asked = -1;

    /** car: its number, -1 not known; ready as in Car: with the car off, what it was stays */
    void update(long t, int car, int ready) {
        if (asked < 0) asked = t;
        if (car < 0 || ready == 0) { next = now; return; }
        if (car != next) { next = car; since = t; }
        if (now < 0 || t - since >= KEPT_MS) now = next;
    }

    boolean waiting(long t) { return now < 0 && t - asked < WAIT_MS; }

    void stop() { now = next = -1; asked = -1; }

    String name() { return now == NORMAL ? "Normal" : now == SPORT ? "Sport" : now == ECO ? "Eco" : now == SNOW ? "Snow" : now < 0 ? "Drive mode not known" : "Another drive mode"; }

    /** the mode for it. Off stays off, whatever is driven */
    String mode(Settings s) {
        String picked = s.mode();
        if (picked.equals("off")) return picked;
        return now == NORMAL ? s.get("drive_normal", "speed") : now == SPORT ? s.get("drive_sport", "speed")
                : now == ECO ? s.get("drive_eco", "efficiency") : now == SNOW ? s.get("drive_snow", "efficiency") : picked;
    }
}
