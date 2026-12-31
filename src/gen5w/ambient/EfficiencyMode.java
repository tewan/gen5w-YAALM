// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import java.util.ArrayDeque;

/**
 * Which step between the low and the high color an efficiency stands for. And the efficiency of the last few miles, worked out
 * here for a car whose cluster doesn't tell its own.
 */
final class EfficiencyMode {
    static final double KM_PER_MILE = 1.609344;
    /**
     * The car's four totals leave out what is lost between the battery and them. Kilowatch found 10.5 % on an owner's drives;
     * it makes the mi/kWh here about those of the car. Compared with your average it cancels out.
     */
    static final double LOSSES = 1.105;
    /** before this much of a drive, the first hill says more than the driving */
    static final double ENOUGH_KM = 2 * KM_PER_MILE;
    /** back towards the average, a reading has to be this much of a step past the edge */
    static final double HOLD = 0.15;
    static final double WINDOW_KM = 5 * KM_PER_MILE;
    static final long GAP_MS = 120000;

    double low = 2.5, mid = 3.3, high = 4.2;    // mi/kWh
    int steps = 5;

    private final ArrayDeque<double[]> way = new ArrayDeque<double[]>();    // {km, Wh since it began}, one each 0.1 km
    private double km = Double.NaN, wh;
    private int[] was;
    private int step = -1;
    private boolean guess;      // the middle, for want of a reading
    private long changed;

    void read(Settings s) {
        int n = (int) s.number("eff_steps", 5);
        steps = n;
        step = -1;      // the owner is choosing: straight to the right color
    }

    void levels(Levels l) {
        low = l.milesPerKwh(l.low);
        mid = l.milesPerKwh(l.average);
        high = l.milesPerKwh(l.high);
    }

    /**
     * A reading. e: the car's totals of this drive, {motor 1, motor 2, climate, electronics, battery care} in Wh, or null.
     * The motors' come as 16 bits with a sign and go round.
     */
    void add(double odoKm, int[] e) {
        if (e == null || !(odoKm > 0)) return;
        boolean first = was == null || e[2] + e[3] < was[2] + was[3] || odoKm < km - 0.05 || odoKm > km + 5;
        double d = 0;
        for (int i = 0; !first && i < 5; i++) {
            int x = i < 2 ? (short) (e[i] - was[i]) : e[i] - was[i];
            if (Math.abs(x) > 3000) first = true;       // no car uses that between two readings
            d += x;
        }
        // seen on an Ioniq 6: past 32,767 Wh a motor's total stands still. Then nothing is known
        for (int i = 0; !first && i < 2; i++) if (e[i] >= 32700 && e[i] <= 32767 && e[i] == was[i]) first = true;
        was = e.clone();
        if (first) {
            way.clear();
            wh = 0;
        } else wh += d;
        if (first || odoKm > km) {
            km = odoKm;
            way.addLast(new double[] { km, wh });
            double[] a = way.peekFirst();
            while (way.size() > 2) {        // the first is the last one that is a whole window back
                way.pollFirst();
                if (km - way.peekFirst()[0] < WINDOW_KM - 1e-6) { way.addFirst(a); break; }
                a = way.peekFirst();
            }
        }
    }

    /** mi/kWh over the window, or NaN for not known yet */
    double now() {
        if (way.isEmpty()) return Double.NaN;
        double far = km - way.peekFirst()[0], used = way.peekLast()[1] - way.peekFirst()[1];
        if (far < ENOUGH_KM - 1e-6) return Double.NaN;
        return used <= 0 ? 99 : Math.min(99, far / KM_PER_MILE / (used * LOSSES / 1000));
    }

    /** the step the light shows already, as far as the lamp says: then the drive begins without a change */
    void begin(int shown) { step = shown; }

    /** 0 (low) to steps - 1 (high), for so many mi/kWh. Straight there at first, then one step at a time, GAP_MS between two */
    int update(long t, double v) {
        boolean first = step < 0 || guess;
        if (step < 0) step = (steps - 1) / 2;
        guess = first && Double.isNaN(v);
        if (Double.isNaN(v) || !first && t - changed < GAP_MS) return step;
        // the outer colors from low and high on; between them the others, each with the same share
        v = Levels.tenth(v * 10) / 10;
        double x = v <= mid ? (v - low) / (mid - low) : 1 + (v - mid) / (high - mid);
        double at = 1 + x / 2 * (steps - 2);
        double middle = steps / 2.0;
        int to = x <= 1e-6 ? 0 : x >= 2 - 1e-6 ? steps - 1 : Math.min(steps - 2, (int) at);
        if (first) {
            changed = t;
            return step = to;
        }
        boolean inward = to > step && step < middle - 1 || to < step && step > middle;
        double past = to > step ? at - (step + 1) : step - at;
        if (to != step && !(inward && past < HOLD)) {
            step += to > step ? 1 : -1;
            changed = t;
        }
        return step;
    }
}
