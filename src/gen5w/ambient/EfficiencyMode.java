// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/**
 * Which step between the low and the high color an efficiency stands for. And the efficiency of this drive, from the car's own
 * totals of energy and its odometer.
 */
final class EfficiencyMode {
    static final double KM_PER_MILE = 1.609344;
    /**
     * The car's four totals leave out what is lost between the battery and them. Kilowatch found 10.5 % on an owner's drives;
     * it makes the mi/kWh here about those of the car. Compared with your average it cancels out.
     */
    static final double LOSSES = 1.105;
    /** before half a mile the odometer, in tenths of a km, is too coarse */
    static final double ENOUGH_KM = 0.8;
    /** back towards the average, a reading has to be this much of a step past the edge */
    static final double HOLD = 0.15;
    static final long GAP_MS = 120000;

    double low = 2.5, mid = 3.3, high = 4.2;    // mi/kWh
    int steps = 5;

    private double from, km, wh;        // since the drive began, or since this was started in the middle of it
    private boolean stuck;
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
        // seen on an Ioniq 6: past 32,767 Wh a motor's total stands still. Then nothing is known until the next drive
        for (int i = 0; !first && i < 2; i++) if (e[i] >= 32700 && e[i] <= 32767 && e[i] == was[i] && odoKm > km) stuck = true;
        was = e.clone();
        if (first) {
            from = odoKm;
            wh = 0;
            stuck = false;
        } else wh += d;
        km = odoKm;
    }

    /** the car was switched on: a new drive */
    void newDrive() { was = null; km = from = 0; }

    /** mi/kWh of this drive, or NaN for not known yet */
    double now() {
        if (was == null || stuck || km - from < ENOUGH_KM - 1e-6) return Double.NaN;
        return wh <= 0 ? 99 : Math.min(99, (km - from) / KM_PER_MILE / (wh * LOSSES / 1000));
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
