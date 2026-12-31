// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/**
 * The offset set in the car (Driver Assistance, Speed Limit Offset). What the cluster tells the head unit is the posted limit
 * with it added, and the bare offset where nothing is posted (a 2022 EV6 set to 5: 5 while parked, 65 at a posted 60). So the
 * lowest number seen is the offset. The car's own setting is a code whose meaning isn't known; it only tells when it was
 * changed, and then this starts over.
 */
final class Offset {
    static final int MOST = 10;
    static final long HELD_MS = 5000;
    /** the car's code, and the offset it stands for; -1 not known */
    int code = -1, value = -1;
    private int low = -1;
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

    /** shown: the number from the cluster, -1 for none; now: the car's code, -1 not readable. True: to be saved */
    boolean update(long t, int shown, int now) {
        boolean news = false;
        if (now >= 0 && now != code) {
            news = code >= 0 && value >= 0;
            code = now;
            if (news) value = -1;
            low = -1;
        }
        if (shown < 0 || shown > MOST) { low = -1; return news; }
        if (shown != low) { low = shown; since = t; }
        if (t - since >= HELD_MS && (value < 0 || shown < value)) { value = shown; news = true; }
        return news;
    }
}
