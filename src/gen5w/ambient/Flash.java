// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/** When the posted limit has changed, and the two flashes that say so: off, on, off, on, half a second each. */
final class Flash {
    static final long PHASE_MS = 500;
    /** light changes in one flash */
    static final int CHANGES = 4;

    private int last, next;         // posted limits, 0 none yet
    private long since, began = -1;

    /** forget what was posted: a number seen after this isn't a change */
    void forget() { last = next = 0; }

    /** a posted limit (0 none). True once a different one has lasted. A gap with none in between doesn't count as one */
    boolean changed(long now, int limit, long lasts, boolean onlyLower) {
        if (limit <= 0) { next = 0; return false; }
        if (limit != next) { next = limit; since = now; }
        if (now - since < lasts || limit == last) return false;
        int before = last;
        last = limit;
        return before > 0 && (limit < before || !onlyLower);
    }

    void start(long now) { began = now; }

    void stop() { began = -1; }

    boolean on() { return began >= 0; }

    /** true while the light is to be off. After the last phase on() is false */
    boolean dark(long now) {
        long phase = (now - began) / PHASE_MS;
        if (phase >= 3) began = -1;
        return phase == 0 || phase == 2;
    }
}
