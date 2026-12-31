// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/**
 * The car has a number called the average of the drive. Whether it goes along with the drive or is that of the last one isn't
 * known. The last one's changes once at most when a new drive begins, so it is believed after the second change on the road.
 */
final class DriveAverage {
    static final int CHANGES = 2;
    private double last = Double.NaN;
    private int changes;

    void newDrive() { last = Double.NaN; changes = 0; }

    /** v: mi/kWh, NaN for none */
    void add(double v, boolean moving) {
        if (Double.isNaN(v)) return;
        if (moving && !Double.isNaN(last) && Math.abs(v - last) > 0.01) changes++;
        last = v;
    }

    boolean live() { return changes >= CHANGES; }

    /** NaN until it is known to go along */
    double now() { return live() ? last : Double.NaN; }
}
