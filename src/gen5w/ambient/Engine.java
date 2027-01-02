// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/** Called a few times a second: decides on a color, and sends it only when it isn't the one the light has. */
final class Engine {
    /** a sign that goes out for a moment, at a junction or on a ramp, counts this much longer */
    static final long SIGN_MS = 5000;
    static final long AVERAGE_MS = 600000, PAGE_MS = 10000;
    private static final int RED = 22, AMBER = 30, WHITE = 35, GREEN = 47, BLUE = 60, VIOLET = 9;

    private final Car car;
    final Budget budget = new Budget();
    private final Offset offset = new Offset();
    private Settings s = new Settings("");
    private String mode = "";
    private SpeedMode speed = new SpeedMode();
    private final EfficiencyMode eff = new EfficiencyMode();
    private final Flash flash = new Flash();
    private ColorMode color = new ColorMode(System.nanoTime());
    private final DriveAverage drive = new DriveAverage();
    private long noteAt;
    private int used = -1, hour = -1;
    private long hourAt;
    private String saved = "";
    private boolean ours, fresh, touched;
    private int shown = -1, bright = -1, dim = -1;             // what the light has as far as known, -1 not known
    private int ownBright = -1, ownDim = -1;
    private int tries, wasReady = -1, limit;
    private long energyAt, tryAt, checkAt = -1, limitSeen, averageAt, pageAt;
    private double average = Double.NaN;        // Kilowatch's, mi/kWh
    private Levels levels;
    private Paint paint = new Paint("auto", "");
    private int[] ownLower;         // the owner's, once the car has said that it has one
    private boolean lowerOurs;
    private long lowerAt;
    private int lowerTries;
    private String status = "Starting.", light = "", paged = "";

    Engine(Car car) {
        this.car = car;
        offset.load(car.offset());
        driveKept = car.keptDriveMode();
        driveMode.load(driveKept);
    }

    void settings(Settings n) {
        if (n.text.equals(s.text) && !mode.isEmpty()) return;
        boolean began = mode.isEmpty();
        if (!n.mode().equals(picked)) {
            picked = n.mode();
            car.log("mode: " + picked);
        }
        s = n;
        String to = n.on("drive_on", false) ? driveMode.mode(n) : n.mode();
        if (!to.equals(mode)) {
            begin(to);
            color = new ColorMode(System.nanoTime());
        }
        averageAt = 0;
        pageAt = 0;
        flash.forget();
        speed.read(n);
        color.read(n, began);
        eff.read(n);
        budget.read(n);
        paint = new Paint(n.get("brand", "auto"), car.product());
        color.paint(paint);
        fresh = true;       // the owner is choosing: shown at once
    }

    private final DriveMode driveMode = new DriveMode();
    private int seenPaged = -1;
    private String picked = "";      // the mode the owner picked; mode is the one that counts now

    private void begin(String to) {
        speed = new SpeedMode();
        speed.atOnce = !mode.isEmpty();     // running already, so the speed and the limit are known
        mode = to;
        speed.read(s);
        eff.read(s);
        flash.forget();
    }

    String status() { return (s.on("drive_on", false) && !picked.equals("off") ? driveMode.name() + ": " : "") + status + (light.isEmpty() ? "" : " " + light) + " Light changes since start: " + budget.used + "."; }

    /** the drive so far, a line a minute, for the diagnostics. Kept in memory */
    final java.util.List<String> notes = new java.util.ArrayList<String>();

    private String note(int[] e) {
        java.util.Calendar w = java.util.Calendar.getInstance();
        w.setTimeInMillis(car.clock());
        return String.format(java.util.Locale.US, "%tH:%tM %s = %.2f | car: drive %.1f%s, recharge %.1f | %s", w, w, eff.counted(), eff.now(),
                car.driveAverage(), drive.live() ? " live" : "", car.clusterAverage(), java.util.Arrays.toString(e));
    }

    boolean quick() { return mode.equals("speed") || flash.on() || driveMode.pending(); }

    void tick(long now) throws Exception {
        int ready = car.ready();
        hearDriveMode(now, ready);
        if (s.on("drive_on", false)) {
            String to = driveMode.mode(s);
            if (!to.equals(mode)) begin(to);
        }
        boolean efficiency = mode.equals("efficiency"), driving = mode.equals("speed");
        if (wasReady == 0 && ready == 1) {      // switched on again
            eff.newDrive();
            drive.newDrive();
            color.start();
            if (ours && checkAt < 0) checkAt = now;     // is it still our color
        }
        if (ready >= 0) wasReady = ready;
        if (ready != 0 && now - energyAt >= 1000) {      // in every mode, so that it is there when Efficiency is chosen
            energyAt = now;
            int[] e = car.energy();
            used = e == null ? -1 : e[2] + e[3];
            eff.add(car.odometerKm(), e);
            drive.add(car.driveAverage(), car.speed() > 5);
            if (now - noteAt >= 60000) {
                noteAt = now;
                notes.add(note(e));
                if (notes.size() > 240) notes.remove(0);
            }
        }
        watchLimit(now, ready);
        if (efficiency || picked.equals("efficiency")) levels(now);
        page(now);
        if (flash.on() && !driving && !mode.equals("static")) endFlash();
        if (!mode.equals("static") && !driving && !efficiency) {
            status = "Off. The car's own light.";
            light = "";
            if (ours || car.kept() != null) giveBack(car);
            ours = lowerOurs = false;
            ownLower = null;
            lowerTries = 0;
            lowerAt = 0;
            return;
        }
        if (!ours && !take(now)) return;
        if (!lowerOurs) lookForLower(now);

        int want, needs = 1;
        if (mode.equals("static")) {
            want = colorNow(now, ready);
        } else if (driving) {
            int z = speedZone(now, ready), within = s.color("speed_color_within", WHITE);
            want = z == SpeedMode.UNDECIDED ? -1 : z == SpeedMode.LOW ? s.color("speed_color_low", BLUE) : z == SpeedMode.OVER ? s.color("speed_color_over", RED)
                    : z == SpeedMode.NONE && !s.on("speed_none_same", true) ? s.color("speed_color_none", VIOLET) : within;
            if (z == SpeedMode.OVER) needs = 2;         // never over without the change back
        } else want = efficiencyColor(now, ready);

        if (flash.on()) flash(now);
        else brightness(now);
        int rgb = want < 0 ? shown : paint.rgb(want);
        boolean room = fresh || budget.has(now, lowerOurs ? 2 * needs : needs);
        boolean other = rgb >= 0 && !Paint.same(rgb, shown);
        if (other && !room) status += " Waiting: too many light changes this hour.";
        if (flash.on() && !flash.hidden(now) && !fresh) return;
        if (other && room) {
            boolean first = shown == -1 || budget.used < 4;
            for (int n = car.color(rgb); n > 0; n--) budget.use(now);
            shown = rgb;
            if (first) checkAt = now + 5000;
        } else if (checkAt >= 0 && now >= checkAt) check(now);
        fresh = false;
    }

    private void check(long now) throws Exception {
        checkAt = -1;
        int[] l = car.light();
        if (l == null) { light = ""; return; }
        if (l[1] == 2) { car.driveModeColor(false); budget.use(now); }
        light = Paint.same(l[0], shown) ? "The light confirms its color." : "The light reports another color.";
        if (!Paint.same(l[0], shown)) {
            car.log(String.format("the light reports %06x, not %06x: sent once more", l[0], shown));
            for (int n = car.color(shown); n > 0; n--) budget.use(now);
        }
    }

    /** only when the owner wants it set here; when no longer, the car's own goes back */
    private void brightness(long now) throws Exception {
        boolean set = s.on("bright_set", false);
        if (!set && !touched) return;
        int b = set ? (int) s.number("bright", 7) + 1 : ownBright, d = set ? s.on("bright_dim", true) ? 2 : 1 : ownDim;
        if (set && !touched) {
            touched = true;
            keep();
        }
        if (d > 0 && d != dim) { car.dimInDark(d == 2); budget.use(now); dim = d; }
        if (b > 0 && b != bright) { car.brightness(b); budget.use(now); bright = b; }
        if (!set) {
            touched = false;
            keep();
        }
    }

    // ---- one color, or random ones ----
    private int colorNow(long now, int ready) throws Exception {
        String k = s.get("static_kind", "one");
        int c = color.update(now, car.clock(), ready, used, s.on("static_hour", false));
        status = k.equals("start") ? "A random color for this start." : k.equals("day") ? "The color of the day."
                : k.equals("timer") ? "A random color, every so often." : "One color.";
        if (c < 0) status += " Waiting for the car or its clock.";
        java.util.Calendar w = java.util.Calendar.getInstance();
        w.setTimeInMillis(car.clock());
        int h = w.get(java.util.Calendar.HOUR_OF_DAY);
        // only when the clock went on to it: not when it was set, nor on starting
        if (s.on("static_hour", false) && ready == 1 && hour >= 0 && h != hour && now - hourAt < 5000 && w.get(java.util.Calendar.MINUTE) == 0 && !flash.on())
            beginFlash(now);
        hour = h;
        hourAt = now;
        return c;
    }

    // ---- the flash ----
    private int lit;        // the brightness to come back to

    private void beginFlash(long now) throws Exception {
        if (!budget.has(now, Flash.CHANGES + 2)) return;
        if (!s.on("bright_set", false)) {       // the owner may have changed it in the car since
            int[] l = car.light();
            if (l != null) bright = l[2];
        }
        if (bright <= 1) return;                // not known, or off as it is
        lit = bright;
        flash.start(now);
    }

    private void flash(long now) throws Exception {
        int b = flash.dark(now) ? 1 : lit;
        if (b != bright) { car.brightness(b); budget.use(now); bright = b; }
    }

    private void endFlash() throws Exception {
        flash.stop();
        if (bright != lit) { car.brightness(lit); bright = lit; }
    }

    // ---- the owner's own light: "color drive-mode brightness dimmed touched", "-" when it didn't say ----
    private String own;

    /** and for a car with two lights, the five numbers of Car.lower */
    private void keep() throws Exception {
        StringBuilder b = new StringBuilder(own + " " + ownBright + " " + ownDim + " " + (touched ? 1 : 0));
        if (ownLower != null) for (int v : ownLower) b.append(' ').append(v);
        car.keep(b.toString());
    }

    private static int[] lowerOf(String[] kept) {
        if (kept.length != 10) return null;
        int[] l = new int[5];
        for (int i = 0; i < 5; i++) l[i] = Integer.parseInt(kept[5 + i]);
        return l;
    }

    /** the car's settings can be up later than its light (Light Studio saw that on an Ioniq 6), so it is asked for 5 minutes */
    private void lookForLower(long now) throws Exception {
        if (lowerTries >= 20 || now < lowerAt) return;
        lowerTries++;
        lowerAt = now + 15000;
        int[] l = car.lower();
        if (l == null) return;
        if (ownLower == null) {
            ownLower = l;
            keep();
            car.log("this car has a lower light too: it shows the same color");
        }
        lowerOurs = true;
        for (int n = car.takeLower(l); n > 0; n--) budget.use(now);
        int c = shown < 0 ? -1 : shown & 0xffffff, mark = shown < 0 ? 0 : (shown >> 24) << 8;
        // after a restart it may show our color already
        if (c < 0 || l[2] != (c >> 16 & 255) + mark || l[3] != (c >> 8 & 255) + mark || l[4] != (c & 255) + mark) shown = -1;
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
        String[] k = car.kept() == null ? null : car.kept().trim().split(" ");
        if (k == null || k.length != 5 && k.length != 10) {
            own = l == null ? "- 0" : l[0] + " " + l[1];
            ownBright = l == null ? -1 : l[2];
            ownDim = l == null ? -1 : l[3];
            touched = false;
            keep();
            car.log(l == null ? "the light doesn't say what it shows: it can't be put back later"
                    : String.format("kept the car's own light: %06x, drive mode color %s, brightness %d, dimmed in dark %s", l[0], l[1] == 2 ? "on" : "off", l[2] - 1, l[3] == 2 ? "on" : "off"));
        } else {
            own = k[0] + " " + k[1];
            ownBright = Integer.parseInt(k[2]);
            ownDim = Integer.parseInt(k[3]);
            touched = k[4].equals("1");
            ownLower = lowerOf(k);
            if (!touched && l != null && l[2] == 1 && ownBright > 1 && (!s.get("speed_flash", "off").equals("off") || s.on("static_hour", false))) {
                car.brightness(ownBright);      // switched off in the middle of a flash
                budget.use(now);
                l[2] = ownBright;
            }
            if (!touched && l != null && (l[2] != ownBright || l[3] != ownDim)) {      // the owner changed it in the car since
                ownBright = l[2];
                ownDim = l[3];
                keep();
            }
        }
        bright = l == null ? -1 : l[2];
        dim = l == null ? -1 : l[3];
        shown = l == null || l[1] == 2 ? -1 : l[0];
        if (l == null || l[1] == 2) { car.driveModeColor(false); budget.use(now); }
        ours = true;
        tries = 0;
        color.from(now);
        if (mode.equals("static") && color.color() < 0) {        // after an update the light is the owner's again: then what was noted for this start
            int was = shown < 0 ? -1 : paint.find(shown);
            color.begin(was);
            if (color.color() < 0 && color.onStart()) color.begin(s.color("start_text", -1));
        }
        if (mode.equals("efficiency") && shown >= 0) {
            int[] c = colors();
            for (int i = 0; i < c.length; i++) if (Paint.same(paint.rgb(c[i]), shown)) { eff.begin(i); break; }
        }
        return true;
    }

    static void giveBack(Car car) throws Exception {
        String k = car.kept();
        if (k == null) return;
        String[] f = k.trim().split(" ");
        if (f.length == 5 || f.length == 10) {
            if (f[4].equals("1")) {
                if (Integer.parseInt(f[3]) > 0) car.dimInDark(f[3].equals("2"));
                if (Integer.parseInt(f[2]) > 0) car.brightness(Integer.parseInt(f[2]));
            } else if (Integer.parseInt(f[2]) > 1) {        // stopped in the middle of a flash
                int[] l = car.light();
                if (l != null && l[2] == 1) car.brightness(Integer.parseInt(f[2]));
            }
            if (!f[0].equals("-")) {
                car.driveModeColor(false);
                car.color(Integer.parseInt(f[0]));
                if (lowerOf(f) != null) car.giveLowerBack(lowerOf(f));
                if (f[1].equals("2")) car.driveModeColor(true);
                car.log("the car's own light is back");
            } else if (lowerOf(f) != null) car.giveLowerBack(lowerOf(f));
        }
        car.keep(null);
    }

    // ---- units: as the car shows, unless the owner picked one ----
    private boolean kilometers() {
        String u = s.get("units", "car");
        return u.equals("km") || u.equals("car") && car.miles() == 0;
    }

    private static int convert(int v, boolean fromKm, boolean toKm) {
        return fromKm == toKm ? v : (int) Math.round(toKm ? v * EfficiencyMode.KM_PER_MILE : v / EfficiencyMode.KM_PER_MILE);
    }

    /** the upper limit: the owner's, or the offset set in the car once that is known */
    private int over(int off, boolean carKm, boolean km) {
        return s.on("speed_over_match", false) && off >= 0 ? convert(off, carKm, km) : (int) s.number("speed_over", 5);
    }

    private int signOffset = -1, signPosted, speedNow = -1;

    /** in every mode, for the Status page and to know the offset */
    private void watchLimit(long now, int ready) throws Exception {
        int miles = car.miles();
        boolean km = kilometers();
        double kmh = ready == 0 ? -1 : car.speed();
        speedNow = kmh < 0 ? -1 : (int) Math.round(km ? kmh : kmh / EfficiencyMode.KM_PER_MILE);
        int sign = miles < 0 ? -1 : car.sign();
        if (offset.update(now, sign, car.offsetCode(), kmh < 0 ? -1 : miles == 1 ? kmh / EfficiencyMode.KM_PER_MILE : kmh)) { car.keepOffset(offset.save()); pageAt = 0; flash.forget(); }
        String set = s.get("speed_offset", "auto");
        int off = set.equals("auto") ? offset.value : (int) s.number("speed_offset", 0);
        // the bare offset is no sign. As long as the offset isn't known, neither is a number that could be one
        signOffset = off;
        int posted = signPosted = sign < 0 || off < 0 && sign <= Offset.MOST ? 0 : sign - Math.max(0, off);
        if (posted > 0) { limit = convert(posted, miles == 0, km); limitSeen = now; }
        else if (now - limitSeen > SIGN_MS) limit = 0;
    }

    private int speedZone(long now, int ready) throws Exception {
        boolean km = kilometers();
        int v = speedNow, off = signOffset;
        String f = s.get("speed_flash", "off");
        if (!f.equals("off") && ready != 0 && flash.changed(now, signPosted > 0 ? limit : 0, speed.responseMs, f.equals("lower")) && !flash.on()) beginFlash(now);
        speed.over = over(off, car.miles() == 0, km);
        int z = speed.update(now, v, limit);
        String unit = km ? " km/h" : " mph";
        status = v < 0 ? "No speed from the car." : "Speed " + v + unit + ", posted " + (limit > 0 ? limit + unit : "none") + ", car's offset " + (off < 0 ? "not known yet" : off) + ": "
                + (speed.ignoring() ? "over for so long that the limit is ignored." : z == SpeedMode.OVER ? "over." : z == SpeedMode.LOW ? "below."
                : z == SpeedMode.NONE ? "no posted limit." : z == SpeedMode.UNDECIDED ? "one moment." : "within range.");
        return z;
    }

    // ---- efficiency ----
    private int[] colors() {
        return Wheel.blend(s.color("eff_color_low", RED), s.color("eff_color_mid", AMBER), s.color("eff_color_high", GREEN), eff.steps);
    }

    private void levels(long now) {
        if (averageAt == 0 || now - averageAt > AVERAGE_MS) {
            averageAt = Math.max(1, now);
            average = s.on("eff_kilowatch", false) ? Kilowatch.usual(car.kilowatchLog()) : Double.NaN;
        }
        boolean km = kilometers();
        double a = !Double.isNaN(average) ? km ? Levels.other(average) : average : km ? s.number("eff_average_km", 16.4) : s.number("eff_average", 3.8);
        levels = new Levels(km, a, s.number("eff_worse", 10), s.number("eff_better", 10));
        eff.levels(levels);
    }

    private int efficiencyColor(long now, int ready) {
        boolean recharge = s.get("eff_follow", "drive").equals("recharge");
        double v = ready == 0 ? Double.NaN : recharge ? car.clusterAverage() : drive.live() ? drive.now() : eff.now();
        int i = eff.update(now, v);
        status = (Double.isNaN(v) ? recharge ? "The car gives no average." : "Less than half a mile driven yet." : v >= 99 ? "Using no energy." : Levels.n(levels.metric ? Levels.other(v) : v) + " " + levels.unit() + (recharge ? " since recharge." : drive.live() ? " this drive, by the car." : " this drive, worked out here."))
                + " Step " + (i + 1) + " of " + eff.steps + ".";
        return colors()[i];
    }

    // ---- the drive mode. Also heard without the option, to know it once that is turned on ----
    private long heardAt = -1, readySince = -1;
    private String heard = "", driveKept;

    private void hearDriveMode(long now, int ready) throws Exception {
        if (wasReady == 0 && ready == 1) driveMode.restart();
        if (ready == 0) readySince = -1;
        else if (readySince < 0) readySince = now;
        for (long[] e : car.driveModes()) {
            // as the car wakes up, a 0 is no choice of the driver's
            if (readySince < 0 || e[1] == 0 && e[0] - readySince < 5000 && !driveMode.pulsing()) continue;
            heard += (heard.isEmpty() ? "" : ", ") + e[1];
            if (driveMode.hear(e[0], (int) e[1])) heardAt = e[0];
        }
        if (heardAt >= 0 && now - heardAt >= 500) {
            String p = driveMode.odd() ? car.drivePopup(heardAt) : "";
            if (p != null) {
                driveMode.popup(p);
                car.log("drive mode heard: " + heard + (p.isEmpty() ? "" : ", popup " + p));
                heardAt = -1;
                heard = "";
            }
        }
        if (driveMode.update(now, readySince < 0 ? -1 : car.driveMode())) car.log("drive mode: " + driveMode.name());
        String k = driveMode.keep();
        if (k != null && !k.equals(driveKept)) car.keepDriveMode(driveKept = k);
    }

    // ---- the Status page and the range. NEMESIS reads them when the page opens ----
    private double logged = Double.NaN;
    private long loggedAt = -1;

    private static String perUnit(double v, boolean km) {
        return !(v > 0) || v >= 99 ? "not known yet" : Levels.n(km ? Levels.other(v) : v) + (km ? " kWh/100 km" : " mi/kWh");
    }

    private static String title(String mode) { return mode.equals("static") ? "Color" : mode.equals("speed") ? "Speed Limit" : mode.equals("efficiency") ? "Efficiency" : "Off"; }

    String found(long now) {
        if (loggedAt < 0 || now - loggedAt >= 60000) { logged = Kilowatch.usual(car.kilowatchLog()); loggedAt = now; }
        boolean km = kilometers(), on = s.on("drive_on", false);
        int miles = car.miles();
        String range = range(limit);
        return "now_text=" + status()
                + "\ndrive_text=" + (driveMode.known() ? driveMode.name() + (driveMode.guessed() ? " since the start" : "") + (on ? ", so " + title(driveMode.mode(s)) : ". Change by Drive Mode is off") : "Not known yet: change it once in the car")
                + "\nspeed_text=" + range + "\nlimit_text=" + range
                + "\noffset_text=" + (offset.value < 0 ? "Not known yet" : offset.value + (miles == 0 ? " km/h" : " mph"))
                + "\ntrip_text=This drive: " + perUnit(drive.live() ? drive.now() : eff.now(), km) + ". Since recharge: " + perUnit(car.clusterAverage(), km)
                + "\nkilowatch_text=" + (Double.isNaN(logged) ? "None: Kilowatch is not installed or has too few drives" : perUnit(logged, km))
                + "\nbrand_text=" + Paint.brand(car.product())
                + "\nunits_text=" + (miles == 1 ? "Miles" : miles == 0 ? "Metric" : "Not known yet") + "\n";
    }

    /** for the limit posted now, or an example where none is */
    private String range(int posted) {
        boolean km = kilometers();
        String set = s.get("speed_offset", "auto");
        SpeedMode m = new SpeedMode();
        m.read(s);
        m.over = over(set.equals("auto") ? offset.value : (int) s.number("speed_offset", 0), car.miles() == 0, km);
        int p = posted > 0 ? posted : km ? 100 : 60;
        return (posted > 0 ? "Detected limit: " + p + (km ? " km/h. Below" : " mph. Below") : "No limit detected. At " + p + ", for example: below") + " at " + Math.max(0, p - m.under - 1) + " or less, over at " + (p + m.over + 1) + " or more.";
    }

    // ---- the page: rows that say what the settings come to. Stored by NEMESIS, so only when one changes ----
    private void page(long now) {
        if (now < pageAt) return;
        pageAt = now + PAGE_MS;
        if (mode.equals("static") && color.onStart() && color.color() >= 0) {
            String c = String.format("#%06x", Wheel.RGB[color.color()]);
            if (!c.equals(saved) && car.page("start_text", c)) saved = c;
        }
        // 8 more with the option off: so its rows are hidden, and it is still known which there are
        int had = (int) s.number("drive_had", 0);
        driveMode.seen |= had & 7;
        int rows = driveMode.seen | (s.on("drive_on", false) ? 0 : 8);
        if (rows != had && driveMode.seen != 0 && rows != seenPaged && car.page("drive_had", "" + rows)) seenPaged = rows;
        String view = "", text = "", key = null;
        boolean km = kilometers();
        // the page shows the settings of the mode that was picked, whatever the drive mode makes of it
        if (picked.equals("efficiency")) {
            boolean wanted = s.on("eff_kilowatch", false), have = !Double.isNaN(average);
            view = have ? "kilowatch" : km ? "km" : "mi";
            key = "eff_text";
            text = levels.text() + (have ? ". From Kilowatch" : wanted ? ". Kilowatch has no average yet, so yours counts" : "");
        } else if (picked.equals("speed")) {
            key = "speed_text";
            text = range(0);
        }
        String all = view + "|" + key + "|" + text;
        if (all.equals(paged)) return;
        if (key == null ? car.page("view", view) : car.page("view", view, key, key.equals("speed_text") ? range(limit) : text)) paged = all;
    }
}
