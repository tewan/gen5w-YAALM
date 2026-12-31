// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/** The most light changes there can be, whatever else goes wrong: 30 to hand, and one more every two minutes. */
final class Budget {
    static final double ROOM = 30, REFILL_MS = 120000;
    private double room = ROOM;
    private long at = -1;
    int used;

    boolean has(long now, int n) {
        if (at >= 0 && now > at) room = Math.min(ROOM, room + (now - at) / REFILL_MS);
        at = now;
        return room >= n;
    }

    void use(long now) {
        has(now, 1);
        room = Math.max(0, room - 1);
        used++;
    }
}
