// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import java.util.Locale;

/** An average efficiency and the two ends around it, to the nearest tenth, in the unit shown: mi/kWh or kWh/100 km. */
final class Levels {
    final boolean metric;
    final double low, average, high;    // as shown. In kWh/100 km the low efficiency is the higher number

    Levels(boolean metric, double average, double worse, double better) {
        this.metric = metric;
        this.average = tenth(average);
        int way = metric ? -1 : 1;
        low = tenth(this.average * (100 - way * worse) / 100);
        high = tenth(this.average * (100 + way * better) / 100);
    }

    static double tenth(double v) { return Math.round(v * 10 + 1e-6) / 10.0; }

    /** mi/kWh to kWh/100 km, and back */
    static double other(double v) { return 100 / EfficiencyMode.KM_PER_MILE / v; }

    double milesPerKwh(double v) { return metric ? other(v) : v; }

    String unit() { return metric ? "kWh/100 km" : "mi/kWh"; }

    static String n(double v) { return String.format(Locale.US, "%.1f", v); }

    String text() {
        return "Inefficient at " + n(low) + (metric ? " or more" : " or less") + ", average " + n(average) + ", efficient at " + n(high)
                + (metric ? " or less" : " or more") + " " + unit();
    }
}
