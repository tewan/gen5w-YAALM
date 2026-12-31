// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/** The most light changes there can be, whatever else goes wrong: some to hand, and then so many an hour. */
final class Budget {
    private double most = 60, everyMs = 30000, room = most;
    private long at = -1;
    int used;

    /** the owner's choice */
    void read(Settings s) {
        String l = s.get("changes", "default");
        double before = most;
        if (l.equals("safe")) set(30, 60);
        else if (l.equals("generous")) set(120, 240);
        else if (l.equals("always")) set(10, 7200);     // two a second
        else set(60, 120);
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
