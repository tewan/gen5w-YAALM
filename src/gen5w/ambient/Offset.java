// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/**
 * The offset set in the car (Driver Assistance, Speed Limit Offset). What the cluster tells the head unit is the posted limit
 * with it added, and the bare offset where nothing is posted (a 2022 EV6 set to 5: 5 while parked, 65 at a posted 60). So the
 * lowest number seen is the offset. The car's own setting is a code whose meaning isn't known (0 with 5 set); should it change,
 * this starts over.
 */
final class Offset {
    static final int MOST = 10;
    /** nobody drives this much over a posted 5 for long: then the number is the bare offset, set higher in the car */
    static final int TOO_FAST = 15;
    static final long HELD_MS = 5000;
    /** the car's code, and the offset it stands for; -1 not known */
    int code = -1, value = -1;
    private int low = -1;
    private boolean fast;
    private long since;

    /** "code value" */
    void load(String s) {
        try {
            String[] f = s.trim().split(" ");
            code = Integer.parseInt(f[0]);
            value = Integer.parseInt(f[1]);
        } catch (RuntimeException e) {
            code = value = -1;
        }
    }

    String save() { return code + " " + value; }

    /** shown: the number from the cluster, -1 for none; now: the car's code, -1 not readable; speed: in the car's unit. True: to be saved */
    boolean update(long t, int shown, int now, double speed) {
        boolean news = false;
        if (now >= 0 && now != code) {
            news = code >= 0 && value >= 0;
            code = now;
            if (news) value = -1;
            low = -1;
        }
        if (shown < 0 || shown > MOST) { low = -1; return news; }
        boolean higher = shown > value && speed > shown + TOO_FAST;
        if (shown != low || higher != fast) { low = shown; fast = higher; since = t; }
        if (t - since >= HELD_MS && (value < 0 || shown < value || higher)) { value = shown; news = true; }
        return news;
    }
}
