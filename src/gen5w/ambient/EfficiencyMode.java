// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import java.util.ArrayDeque;

/** The efficiency of the last few miles, and which step between the low and the high color it stands for. */
final class EfficiencyMode {
    static final double KM_PER_MILE = 1.609344;
    /**
     * The car's four totals leave out what is lost between the battery and them. Kilowatch found 10.5 % on an owner's drives;
     * it makes the mi/kWh here about those of the car. Compared with your average it cancels out.
     */
    static final double LOSSES = 1.105;
    /** before this much of a drive, the first hill says more than the driving */
    static final double ENOUGH_KM = 2 * KM_PER_MILE;
    /** how far, in steps, a reading has to be from the step shown before the next is due */
    static final double HOLD = 0.7;

    double low = 2.5, mid = 3.3, high = 4.2;    // mi/kWh
    int steps = 5;
    double windowKm = 5 * KM_PER_MILE;
    long gapMs = 120000;

    private final ArrayDeque<double[]> way = new ArrayDeque<double[]>();    // {km, Wh since it began}, one each 0.1 km
    private double km = Double.NaN, wh;
    private int[] was;
    private int step = -1;
    private long changed;

    void read(Settings s) {
        windowKm = s.number("eff_miles", 5) * KM_PER_MILE;
        gapMs = s.seconds("eff_gap", 2) * 60;
        int n = (int) s.number("eff_steps", 5);
        if (n != steps) { steps = n; step = -1; }
        double[] a = { s.number("eff_low", 2.5), s.number("eff_mid", 3.3), s.number("eff_high", 4.2) };
        java.util.Arrays.sort(a);
        range(a[0], a[1], a[2]);
    }

    private void range(double l, double m, double h) {
        low = l;
        mid = Math.max(m, l + 0.05);
        high = Math.max(h, mid + 0.05);
    }

    /** around an average (mi/kWh): that many percent worse, and better */
    void around(double usual, double worse, double better) { range(usual * (1 - worse / 100), usual, usual * (1 + better / 100)); }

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
                if (km - way.peekFirst()[0] < windowKm - 1e-6) { way.addFirst(a); break; }
                a = way.peekFirst();
            }
        }
    }

    /** mi/kWh over the window, or NaN for not known yet */
    double now() {
        if (way.isEmpty()) return Double.NaN;
        double far = km - way.peekFirst()[0], used = way.peekLast()[1] - way.peekFirst()[1];
        if (far < Math.min(ENOUGH_KM, windowKm) - 1e-6) return Double.NaN;
        return used <= 0 ? 99 : Math.min(99, far / KM_PER_MILE / (used * LOSSES / 1000));
    }

    /** the step the light shows already, as far as the lamp says: then the drive begins without a change */
    void begin(int shown) { step = shown; }

    /** 0 (low) to steps - 1 (high). It goes one step at a time, with gapMs between two */
    int update(long t) {
        double v = now();
        if (step < 0) { step = (steps - 1) / 2; changed = t; }
        if (Double.isNaN(v) || t - changed < gapMs) return step;
        double x = v <= mid ? (v - low) / (mid - low) : 1 + (v - mid) / (high - mid);
        double at = Math.max(0, Math.min(2, x)) * (steps - 1) / 2;
        if (Math.abs(at - step) >= HOLD) {
            step += at > step ? 1 : -1;
            changed = t;
        }
        return step;
    }
}
