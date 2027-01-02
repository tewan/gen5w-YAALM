// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import android.os.SystemClock;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps the rows of the Status page up to date while it can be on the screen: for three minutes after it was opened, which
 * bin/found.sh notes in a file. NEMESIS stores every value it is given, so at no other time.
 */
final class Live {
    static final long SHOWN_MS = 180000, EVERY_MS = 2000;

    private final RealCar car;
    private final File open;
    private final Map<String, String> there = new HashMap<String, String>();
    private long noted, until = -1, next;
    private volatile boolean busy;

    Live(RealCar car, File open) { this.car = car; this.open = open; noted = open.lastModified(); }

    /** the lines, each key=value */
    void show(String lines) {
        long now = SystemClock.elapsedRealtime(), at = open.lastModified();
        if (at != noted) {
            noted = at;
            until = now + SHOWN_MS;
            there.clear();
        }
        if (now >= until || now < next || busy) return;
        next = now + EVERY_MS;
        final List<String> change = changes(there, lines);
        if (change.isEmpty()) return;
        busy = true;
        Thread t = new Thread() {
            @Override public void run() {
                car.page(change.toArray(new String[0]));
                busy = false;
            }
        };
        t.setDaemon(true);
        t.start();
    }

    /** key, value, key, value of those that are others than in there, which then has them */
    static List<String> changes(Map<String, String> there, String lines) {
        List<String> l = new ArrayList<String>();
        for (String line : lines.split("\n")) {
            int i = line.indexOf('=');
            if (i < 1) continue;
            String k = line.substring(0, i), v = line.substring(i + 1);
            if (v.equals(there.put(k, v))) continue;
            l.add(k);
            l.add(v);
        }
        return l;
    }
}
