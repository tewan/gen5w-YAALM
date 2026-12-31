// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/**
 * Your average from the drive log of Kilowatch (github.com/zpoon/gen5w-kilowatch), if it is installed. The log is only read.
 * Kilowatch doesn't offer this to other apps, so its format may change: whatever doesn't look right is left out, and without
 * enough of it there is no average. The places in it are skipped.
 */
final class Kilowatch {
    static final String LOG = "/data/data/com.nemesis.kilowatch/files/drives.csv";
    /** as Kilowatch does for its "usual": the last 480 km, and none from under 30 */
    static final double MOST_KM = 480, LEAST_KM = 30;

    private Kilowatch() { }

    /** mi/kWh, NaN for none. Of a line: 2 and 3 are the odometer in km, 6 to 9 motors, climate, electronics, battery care in Wh */
    static double usual(String log) {
        if (log == null) return Double.NaN;
        String[] lines = log.split("\n");
        double km = 0, wh = 0;
        for (int i = lines.length - 1; i >= 0 && km < MOST_KM; i--) {
            String[] f = lines[i].trim().split(",", -1);
            if (f.length < 14) continue;
            try {
                double k = Double.parseDouble(f[3]) - Double.parseDouble(f[2]), w = 0;
                for (int n = 6; n < 10; n++) w += Double.parseDouble(f[n]);
                if (!(k > 0 && k < 2000) || !(Math.abs(w) < 400000)) continue;
                km += k;
                wh += w;
            } catch (NumberFormatException e) {
                continue;
            }
        }
        if (km < LEAST_KM || wh <= 0) return Double.NaN;
        double v = km / EfficiencyMode.KM_PER_MILE / (wh * EfficiencyMode.LOSSES / 1000);
        return v > 0.5 && v < 12 ? v : Double.NaN;
    }
}
