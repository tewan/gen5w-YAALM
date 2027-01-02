// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

/** One color, or one picked at random: at each start of the car, for the day, or every so often. */
final class ColorMode {
    /** the colors the settings page offers, by their places on the wheel */
    static final int[] ALL = { 22, 24, 26, 29, 30, 31, 33, 35, 37, 40, 43, 47, 49, 51, 54, 57, 59, 60, 62, 0, 3, 6, 9, 12, 15, 18, 20 };
    static final int[] WHITES = { 33, 35, 37 }, REDS = { 24, 22, 20, 18, 15 }, GREENS = { 40, 43, 47, 49, 51 }, BLUES = { 57, 59, 60, 62, 0, 3 },
            PRIMARIES = { 22, 47, 0 };
    /** so far apart on the wheel, two colors don't look nearly the same */
    static final int APART = 5;
    /** climate and electronics have used no more than this (Wh) when the head unit is up after a start of the car */
    static final int JUST_ON = 100;

    private final Random random;
    private Paint paint = new Paint("kia", "");
    private String kind = "one", from = "";
    private int[] set = {};
    private boolean wide;           // enough different ones to leave out those nearly the same
    private int now = -1;
    private long pickedAt, everyMs;
    private int slot = -1;          // which stretch of the day it is, for a timer that goes by the clock
    private boolean due, known;     // a new one is due; whether this start of the car is a new one is known

    ColorMode(long seed) { random = new Random(seed); }

    void paint(Paint p) { paint = p; }

    int color() { return now; }

    boolean onStart() { return kind.equals("start"); }

    /** began: this program, or the mode, has only just started. Otherwise the owner changed something: a new color shows it */
    void read(Settings s, boolean began) {
        String k = s.get("static_kind", "one"), f = s.get("static_from", "vivid") + s.get("static_own", "");
        int[] to = colors(s);
        if (!k.equals(kind) || !f.equals(from) && !in(to, now)) {
            due = !began;
            if (due) known = true;
            now = -1;
        }
        kind = k;
        from = f;
        set = to;
        wide = to.length > 8;
        everyMs = Math.round(s.number("static_every", 15) * 60000);
        if (kind.equals("one")) now = s.color("static_color", 60);
    }

    static int[] colors(Settings s) {
        String f = s.get("static_from", "vivid");
        if (f.equals("reds")) return REDS;
        if (f.equals("greens")) return GREENS;
        if (f.equals("blues")) return BLUES;
        if (f.equals("primaries")) return PRIMARIES;
        if (f.equals("whites")) return WHITES;
        List<Integer> l = new ArrayList<Integer>();
        if (f.equals("own")) for (String c : s.get("static_own", "").split(",")) {
            try {
                int i = Wheel.find(Integer.parseInt(c.trim().replace("#", ""), 16));
                if (i >= 0) l.add(i);
            } catch (NumberFormatException e) {
                // none ticked
            }
        }
        if (l.isEmpty()) for (int c : ALL) if (f.equals("all") || !in(WHITES, c)) l.add(c);
        int[] o = new int[l.size()];
        for (int i = 0; i < o.length; i++) o[i] = l.get(i);
        return o;
    }

    static boolean in(int[] a, int v) {
        for (int x : a) if (x == v) return true;
        return false;
    }

    /** at the start of this program: what the light shows, or what was picked for this start of the car. Kept if it can be */
    void begin(int shows) { if (!kind.equals("one") && in(set, shows)) now = shows; }

    /** the car was switched on */
    void start() {
        known = true;
        if (kind.equals("start") || kind.equals("day")) due = true;
    }

    /**
     * The color, -1 for none to say yet. t: a clock that only goes on; wall: the head unit's; ready as in Car; used: Wh by climate
     * and electronics on this drive, -1 not known; clock: the timer changes at the full hour, quarter and so on, so that a change
     * on the hour falls together with the flash
     */
    int update(long t, long wall, int ready, int used, boolean clock) {
        if (kind.equals("one")) return now;
        if (!known && ready != 0 && (used >= 0 || t - pickedAt > 60000)) {      // this program began with the car on already
            known = true;
            if (kind.equals("day") || kind.equals("start") && (now < 0 || used >= 0 && used <= JUST_ON)) due = true;
        }
        if (kind.equals("timer")) {
            int at = clock ? slot(wall) : -1;
            if (now < 0 || ready != 0 && (clock ? slot >= 0 && at != slot : t - pickedAt >= everyMs)) due = true;
            if (ready != 0 || !clock) slot = at;
        }
        if (!due) return now;
        if (kind.equals("day")) {
            int d = day(wall);
            if (d < 0) return now;      // the clock isn't set yet
            now = ofDay(d);
        } else now = other(random, now);
        due = false;
        pickedAt = t;
        return now;
    }

    private int slot(long wall) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(wall);
        return (int) ((c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)) / Math.max(1, everyMs / 60000));
    }

    /** t: when the wait for the first reading, or the first interval, began */
    void from(long t) { pickedAt = t; }

    private int other(Random r, int than) {
        List<Integer> l = new ArrayList<Integer>();
        for (int c : set) if (than < 0 || !alike(c, than)) l.add(c);
        if (l.isEmpty()) for (int c : set) if (c != than) l.add(c);
        return l.isEmpty() ? set[0] : l.get(r.nextInt(l.size()));
    }

    private boolean alike(int a, int b) {
        int d = Math.abs(a - b);
        return a == b || paint.rgb(a) == paint.rgb(b) || wide && (Math.min(d, 64 - d) < APART || in(WHITES, a) && in(WHITES, b));
    }

    /** days since the start of 2026, -1 before it: then the clock isn't set */
    static int day(long wall) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(wall);
        int y = c.get(Calendar.YEAR), d = c.get(Calendar.DAY_OF_YEAR) - 1;
        if (y < 2026 || y > 2100) return -1;
        for (int i = 2026; i < y; i++) d += i % 4 == 0 && i != 2100 ? 366 : 365;
        return d;
    }

    /** the same for everybody with the same choice, and never like the day before: worked out from the first day on */
    private int ofDay(int day) {
        int c = -1;
        for (int i = 0; i <= day; i++) c = other(new Random(i * 7919L + 104729), c);
        return c;
    }
}
