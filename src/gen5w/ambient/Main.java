// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import android.os.SystemClock;

import java.io.File;

/**
 * Started by svc/ambient.sh with Android's app_process, as root. "run" goes on for good, "restore" puts the owner's light back.
 * The state goes to a folder in memory, not to storage; bin/status.sh shows it.
 */
public final class Main {
    private static final File DIR = new File("/data/nemesis/yaalm"), RUN = new File("/dev/yaalm");
    private static final File SETTINGS = new File("/data/nemesis/settings/yaalm");

    private Main() { }

    public static void main(String[] args) throws Exception {
        DIR.mkdirs();
        RUN.mkdirs();
        RealCar car = new RealCar(DIR);
        if (args.length > 0 && args[0].equals("restore")) {
            Engine.giveBack(car);
            System.exit(0);         // Android's binder threads would keep it running
        }
        Engine engine = new Engine(car);
        String told = "", failed = "", found = "";
        Live live = new Live(car, new File(RUN, "open"));
        boolean there = false;
        for (long n = 0; ; n++) {
            try {
                if (n % 4 == 0 || !engine.quick()) {
                    String s = RealCar.read(SETTINGS);
                    if (s != null) { engine.settings(new Settings(s)); there = true; }
                }
                if (there) engine.tick(SystemClock.elapsedRealtime());
                String now = engine.status();
                if (!now.equals(told)) RealCar.write(new File(RUN, "status"), told = now, false);
                String f = there ? engine.found(SystemClock.elapsedRealtime()) : "";
                if (!f.equals(found)) RealCar.write(new File(RUN, "page"), found = f, false);
                live.show(f);
                if (n % 20 == 0) {
                    RealCar.write(new File(RUN, "raw"), car.raw(), false);
                    StringBuilder b = new StringBuilder();
                    for (String l : engine.notes) b.append(l).append('\n');
                    RealCar.write(new File(RUN, "drive"), b.toString(), false);
                }
                failed = "";
            } catch (Exception e) {
                String w = String.valueOf(e);
                if (!w.equals(failed)) car.log("failed: " + w);     // once, not every second
                failed = w;
                Thread.sleep(9000);
            }
            car.rest(engine.quick() ? 250 : 1000);
        }
    }
}
