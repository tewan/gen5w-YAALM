// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import java.util.Locale;

/** Called once a second: decides on a color, and sends it only when it isn't the one the light has. */
final class Engine {
    /** a sign that goes out, at a junction or on a ramp, counts this much longer */
    static final long SIGN_MS = 20000;
    static final long AVERAGE_MS = 600000;

    private final Car car;
    final Budget budget = new Budget();
    private Settings s = new Settings("");
    private String mode = "";
    private SpeedMode speed;
    private EfficiencyMode eff;
    private boolean ours, fresh;
    private int shown = -1;             // the light's color as far as known, -1 not known
    private int tries;
    private long tryAt, checkAt = -1, limitSeen, averageAt;
    private int limit;
    private double average = Double.NaN;
    private int wasReady = -1;
    private String status = "Starting", light = "";

    Engine(Car car) { this.car = car; }

    void settings(Settings n) {
        if (n.text.equals(s.text) && !mode.isEmpty()) return;
        s = n;
        if (!n.mode().equals(mode)) {
            mode = n.mode();
            speed = new SpeedMode();
            eff = new EfficiencyMode();
            limit = 0;
            averageAt = 0;
            car.log("mode: " + mode);
        }
        speed.read(n);
        eff.read(n);
        fresh = true;       // the owner is choosing: shown at once
    }

    String status() { return status + (light.isEmpty() ? "" : " " + light) + " Light changes since start: " + budget.used + "."; }

    void tick(long now) throws Exception {
        if (!mode.equals("static") && !mode.equals("speed") && !mode.equals("efficiency")) {
            status = "Off. The car's own light.";
            light = "";
            if (ours || car.kept() != null) giveBack(car);
            ours = false;
            shown = -1;
            return;
        }
        if (!ours && !take(now)) return;
        int ready = car.ready();
        if (wasReady == 0 && ready == 1 && checkAt < 0) checkAt = now;      // switched on again: is it still our color
        wasReady = ready;

        int want;
        boolean soon = fresh;
        int needs = 1;
        if (mode.equals("static")) {
            want = s.color("static_color", 60);
            status = "Static.";
            soon = true;
        } else if (mode.equals("speed")) {
            int z = speedZone(now, ready);
            want = z == SpeedMode.LOW ? s.color("speed_color_low", 60) : z == SpeedMode.OVER ? s.color("speed_color_over", 22)
                    : s.color("speed_color_within", 35);
            if (z == SpeedMode.OVER) needs = 2;         // never red without the change back
        } else want = efficiencyColor(now, ready);

        int rgb = Wheel.RGB[want];
        if (rgb != shown && (soon || budget.has(now, needs))) {
            car.color(rgb);
            budget.use(now);
            boolean first = budget.used <= 2;
            shown = rgb;
            if (first) checkAt = now + 5000;
        } else if (checkAt >= 0 && now >= checkAt) {
            checkAt = -1;
            int[] l = car.light();
            if (l == null) light = "";
            else {
                if (l[1] == 2) { car.driveModeColor(false); budget.use(now); }
                light = l[0] == shown ? "The light confirms its color." : "The light reports another color.";
                if (l[0] != shown) {
                    car.log(String.format("the light reports %06x, not %06x: sent once more", l[0], shown));
                    car.color(shown);
                    budget.use(now);
                }
            }
        }
        fresh = false;
    }

    /** keeps the owner's light, once. What the light shows already isn't sent again, so a restart changes nothing */
    private boolean take(long now) throws Exception {
        if (now < tryAt) return false;
        int[] l = car.light();
        if (l == null && ++tries < 6) {
            status = "Waiting for the light to answer.";
            tryAt = now + 5000;
            return false;
        }
        if (car.kept() == null) {
            car.keep(l == null ? "-" : l[0] + " " + l[1]);
            car.log(l == null ? "the light doesn't say what it shows: it can't be put back later"
                    : String.format("kept the car's own light: %06x, drive mode color %s", l[0], l[1] == 2 ? "on" : "off"));
        }
        if (l == null || l[1] == 2) { car.driveModeColor(false); budget.use(now); shown = -1; }
        else shown = l[0];
        ours = true;
        tries = 0;
        if (mode.equals("efficiency") && shown >= 0) {
            int[] c = colors();
            for (int i = 0; i < c.length; i++) if (Wheel.RGB[c[i]] == shown) { eff.begin(i); break; }
        }
        return true;
    }

    static void giveBack(Car car) throws Exception {
        String k = car.kept();
        if (k == null) return;
        String[] f = k.trim().split(" ");
        if (f.length == 2) {
            car.driveModeColor(false);
            car.color(Integer.parseInt(f[0]));
            if (f[1].equals("2")) car.driveModeColor(true);
            car.log("the car's own light is back");
        }
        car.keep(null);
    }

    private int speedZone(long now, int ready) {
        int miles = car.miles();
        double kmh = ready == 0 ? -1 : car.speed();
        int v = kmh < 0 || miles < 0 ? -1 : (int) Math.round(miles == 1 ? kmh / EfficiencyMode.KM_PER_MILE : kmh);
        int sign = car.limit();
        if (sign > 0) { limit = sign; limitSeen = now; }
        else if (now - limitSeen > SIGN_MS) limit = 0;
        int z = speed.update(now, v, limit);
        String unit = miles == 1 ? " mph" : " km/h";
        status = v < 0 ? "No speed from the car." : "Speed " + v + unit + ", limit " + (limit > 0 ? limit + unit : "not shown") + ": "
                + (speed.ignoring() ? "over for so long that the limit is ignored." : z == SpeedMode.OVER ? "over." : z == SpeedMode.LOW ? "below." : "within range.");
        return z;
    }

    private int[] colors() {
        return Wheel.blend(s.color("eff_color_low", 22), s.color("eff_color_mid", 30), s.color("eff_color_high", 47), eff.steps);
    }

    private int efficiencyColor(long now, int ready) {
        boolean compare = "kilowatch".equals(s.get("eff_compare", "kilowatch"));
        if (compare && (averageAt == 0 || now - averageAt > AVERAGE_MS)) {
            averageAt = Math.max(1, now);
            average = Kilowatch.usual(car.kilowatchLog());
        }
        boolean usual = compare && !Double.isNaN(average);
        if (usual) eff.around(average, s.number("eff_worse", 20), s.number("eff_better", 20));
        else eff.read(s);
        if (ready != 0) eff.add(car.odometerKm(), car.energy());
        double v = eff.now();
        int i = eff.update(now);
        status = (Double.isNaN(v) ? "Not enough driven yet." : v >= 99 ? "Using no energy." : String.format(Locale.US, "%.1f mi/kWh.", v))
                + " " + (usual ? String.format(Locale.US, "Kilowatch average %.1f.", average) : compare ? "No Kilowatch average: your amounts." : "Your amounts.")
                + " Step " + (i + 1) + " of " + eff.steps + ".";
        return colors()[i];
    }
}
