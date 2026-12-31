// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/** The most light changes there can be, whatever else goes wrong: some to hand, and then so many an hour. */
final class Budget {
    private double most = 75, everyMs = 24000, room = most;
    private long at = -1;
    int used;

    /** the owner's choice */
    void read(Settings s) {
        String l = s.get("changes", "default");
        double before = most;
        if (l.equals("safe")) set(40, 75);
        else if (l.equals("generous")) set(150, 300);
        else if (l.equals("always")) set(10, 7200);     // two a second
        else set(75, 150);
        if (most != before) room = most;
    }

    private void set(double hand, double hourly) {
        most = hand;
        everyMs = 3600000 / hourly;
    }

    boolean has(long now, int n) {
        if (at >= 0 && now > at) room = Math.min(most, room + (now - at) / everyMs);
        at = now;
        return room >= n;
    }

    void use(long now) {
        has(now, 1);
        room = Math.max(0, room - 1);
        used++;
    }
}
