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
    /** a reading this close to the edge of the step shown still belongs to it, so that one on the edge doesn't flicker */
    static final double EDGE = 0.02;
    /** the least time between two changes of color */
    static final long GAP_MS = 15000;

    private Levels levels = new Levels(false, 3.8, 10, 10);
    int steps = 5;

    /** the motors have used no more than this (Wh): the car has hardly moved since it was switched on */
    static final int HARDLY_MOVED = 60;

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

    void levels(Levels l) { levels = l; }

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
            // the car was on before the head unit was up: what it has used until then belongs to the drive
            int motors = (short) e[0] + (short) e[1];
            wh = Math.abs(motors) <= HARDLY_MOVED ? motors + e[2] + e[3] + e[4] : 0;
            stuck = false;
        } else wh += d;
        km = odoKm;
    }

    /** the car was switched on: a new drive */
    void newDrive() { was = null; km = from = 0; }

    /** for the diagnostics: km and Wh so far */
    String counted() { return String.format(java.util.Locale.US, "%.1f km, %.0f Wh", km - from, wh); }

    /** mi/kWh of this drive, or NaN for not known yet */
    double now() {
        if (was == null || stuck || km - from < ENOUGH_KM - 1e-6) return Double.NaN;
        return wh <= 0 ? 99 : Math.min(99, (km - from) / KM_PER_MILE / (wh * LOSSES / 1000));
    }

    /** the step the light shows already, as far as the lamp says: then the drive begins without a change */
    void begin(int shown) { step = shown; }

    /** the step for a number as it is shown, in tenths and in the unit of the levels: what the page says is what the light does */
    int stepFor(double v) {
        Levels l = levels;
        v = Levels.tenth(v);
        double up = (v - l.average) / (l.high - l.average), down = (v - l.average) / (l.low - l.average);
        double x = up >= 0 ? 1 + up : 1 - down;     // 0 at low, 1 at the average, 2 at high
        if (x <= 1e-6) return 0;
        if (x >= 2 - 1e-6) return steps - 1;
        return Math.min(steps - 2, 1 + (int) (x / 2 * (steps - 2) + 1e-6));     // those between, each with the same share
    }

    /** 0 (low) to steps - 1 (high), for so many mi/kWh, NaN for not known. Always straight to the right one */
    int update(long t, double v) {
        boolean first = step < 0 || guess;
        if (step < 0) step = (steps - 1) / 2;
        guess = first && Double.isNaN(v);
        if (Double.isNaN(v) || !first && t - changed < GAP_MS) return step;
        double shown = levels.metric ? Levels.other(v) : v;
        int to = stepFor(shown);
        if (to == step || !first && (stepFor(shown - EDGE) == step || stepFor(shown + EDGE) == step)) return step;
        changed = t;
        return step = to;
    }
}
