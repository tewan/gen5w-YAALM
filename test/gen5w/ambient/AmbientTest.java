// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import java.util.ArrayList;
import java.util.List;

/** Drives with a pretend car, on a PC. java -cp ... gen5w.ambient.AmbientTest */
public final class AmbientTest {
    static final int VIOLET = 0x881def, BLUE = 0x10a3fc, WHITE = 0xffffff, RED = 0xfe0145, OWNER = 0x9b21ef;
    static int checks;

    static void is(String what, Object got, Object want) {
        checks++;
        if (!String.valueOf(got).equals(String.valueOf(want))) throw new AssertionError(what + ": " + got + ", not " + want);
    }

    static final class Pretend implements Car {
        int shows = OWNER, drive = 2, sign, offset, code = 1, miles = 1, ready = 1, bright = 5, dim = 1;
        double mph, km = 1000;
        double[] wh = new double[5];
        double cluster = Double.NaN;
        double byCar = Double.NaN;
        public double driveAverage() { return byCar; }
        public double clusterAverage() { return cluster; }
        boolean answers = true, deaf, busy;
        String kept, log, learned;
        java.util.Map<String, String> rows = new java.util.HashMap<String, String>();
        List<Integer> sent = new ArrayList<Integer>();
        int writes;
        public int[] light() { return answers ? new int[] { shows, drive, bright, dim } : null; }
        String product = "CVEV.USA.0000.V015.012.260507";
        int[] low;              // the lower light's settings; null: none
        int lowerCalls, lowerFrom;
        boolean two;
        public int color(int rgb) {
            sent.add(rgb); writes++; if (!deaf) shows = rgb;
            if (!two) return 1;
            writes++; lowerCalls++;
            int m = (rgb >> 24) << 8;
            low[2] = (rgb >> 16 & 255) + m; low[3] = (rgb >> 8 & 255) + m; low[4] = (rgb & 255) + m;
            return 2;
        }
        int driven = -1;
        String popup;
        final java.util.List<long[]> pulses = new java.util.ArrayList<long[]>();
        final java.util.List<String> logged = new java.util.ArrayList<String>();
        public java.util.List<long[]> driveModes() { java.util.List<long[]> l = new java.util.ArrayList<long[]>(pulses); pulses.clear(); return l; }
        String driveKept;
        public String keptDriveMode() { return driveKept; }
        public void keepDriveMode(String s) { driveKept = s; }
        public String drivePopup(long since) { return popup == null ? "" : popup; }
        public int driveMode() { return driven; }
        public String product() { return product; }
        public int[] lower() { return low == null || lowerFrom-- > 0 ? null : low.clone(); }
        public int takeLower(int[] now) { int n = 0; if (now[1] == 2) { low[1] = 1; n++; } if (now[0] != 1) { low[0] = 1; n++; } two = true; writes += n; lowerCalls++; return n; }
        public void giveLowerBack(int[] own) { two = false; low = own.clone(); lowerCalls++; }
        public void driveModeColor(boolean on) { drive = on ? 2 : 1; writes++; }
        List<Integer> levels = new ArrayList<Integer>();
        public void brightness(int raw) { bright = raw; levels.add(raw); writes++; }
        public void dimInDark(boolean on) { dim = on ? 2 : 1; writes++; }
        public String offset() { return learned; }
        public void keepOffset(String s) { learned = s; }
        public int offsetCode() { return code; }
        public boolean page(String... v) { if (!busy) for (int i = 0; i < v.length; i += 2) rows.put(v[i], v[i + 1]); return !busy; }
        long wall = 1767182400000L + 86400000L * 370;      // early January 2027
        public long clock() { return wall; }
        public double speed() { return mph < 0 ? -1 : mph * 1.609344; }
        public int sign() { return sign < 0 ? -1 : sign + offset; }
        public int miles() { return miles; }
        public int ready() { return ready; }
        public double odometerKm() { return Math.floor(km * 10) / 10; }
        public int[] energy() {
            int[] o = new int[5];
            for (int i = 0; i < 5; i++) o[i] = (int) Math.floor(wh[i]) & (i < 2 ? 0xffff : -1);
            return o;
        }
        public String kilowatchLog() { return log; }
        public String kept() { return kept; }
        public void keep(String s) { kept = s; }
        public void log(String s) { logged.add(s); }
    }

    static final class Drive {
        final Pretend car = new Pretend();
        Engine e = new Engine(car);
        long t = 100000;
        Drive(String s) { e.settings(new Settings(s)); }
        /** the button as an EV6 tells it: the number, and 0 a tenth of a second later */
        void press(int number) { car.pulses.add(new long[] {t + 100, number}); car.pulses.add(new long[] {t + 200, 0}); }
        void quarters(int n) throws Exception { for (int i = 0; i < n; i++) { car.wall += 250; e.tick(t += 250); } }
        /** seconds at a speed, using so many mi/kWh */
        void go(int seconds, double mph, double eff) throws Exception {
            car.mph = mph;
            for (int i = 0; i < seconds; i++) {
                double mi = Math.max(0, mph) / 3600;
                car.km += mi * 1.609344;
                double w = mi / eff * 1000 / EfficiencyMode.LOSSES;
                car.wh[0] += w * .5; car.wh[1] += w * .3; car.wh[2] += w * .15; car.wh[3] += w * .05;
                car.wall += 1000;
                e.tick(t += 1000);
            }
        }
        void go(int seconds, double mph) throws Exception { go(seconds, mph, 3.3); }
        void restart(String s) { e = new Engine(car); e.settings(new Settings(s)); }
    }

    static String hex(int c) { return String.format("%06x", c); }

    static void speed() throws Exception {
        Drive d = new Drive("mode=speed\nspeed_none_same=0\n");       // the owner's car on 2026-12-31: 5 over set in it
        d.car.offset = 5;
        d.go(10, 0);
        is("parked, nothing posted", hex(d.car.shows), hex(VIOLET));
        is("the offset is found", d.car.learned, "1 5");
        d.car.sign = 60;
        d.go(3, 62);
        is("a sign comes, a second or two later", hex(d.car.shows), hex(WHITE));
        d.go(120, 65);
        is("65 at a posted 60 isn't over", hex(d.car.shows), hex(WHITE));
        d.go(4, 66);
        is("66, in the grace period", hex(d.car.shows), hex(WHITE));
        d.go(3, 66);
        is("66, after it", hex(d.car.shows), hex(RED));
        d.go(3, 65);
        is("back within a second or two", hex(d.car.shows), hex(WHITE));
        d.go(50, 66);
        is("66, before the minute", hex(d.car.shows), hex(RED));
        d.go(12, 66);
        is("after a minute: taken as wrong", hex(d.car.shows), hex(WHITE));
        d.go(600, 75);
        is("still over: still ignored", hex(d.car.shows), hex(WHITE));
        d.go(3, 65); d.go(7, 66);
        is("slowed down, then over again", hex(d.car.shows), hex(RED));
        d.go(3, 50);
        is("10 below isn't more than 10", hex(d.car.shows), hex(WHITE));
        d.go(3, 49);
        is("49", hex(d.car.shows), hex(BLUE));
        d.go(30, 0);
        is("a stop keeps it", hex(d.car.shows), hex(BLUE));
        d.car.sign = 0;
        d.go(4, 60);
        is("a sign that is gone counts a little longer", !hex(d.car.shows).equals(hex(VIOLET)), true);
        d.go(4, 60);
        is("then there is none", hex(d.car.shows), hex(VIOLET));

        d.car.offset = 10; d.car.code = 2; d.car.sign = 60;       // changed in the car, on the road
        d.go(10, 60);
        d.car.sign = 0; d.go(10, 60);
        is("changed in the car: found again", d.car.learned, "2 10");
        d.car.sign = 60; d.go(10, 66);
        is("and right", hex(d.car.shows), hex(RED));
        d.restart("mode=speed\n"); d.go(10, 66);
        is("kept over a restart", hex(d.car.shows), hex(RED));

        d = new Drive("mode=speed\nspeed_over_match=1\nspeed_over=20\n");       // the code stays 0, as in the owner's car
        d.car.code = 0; d.car.offset = 5; d.go(10, 0);
        is("matching: the page", d.car.rows.get("speed_text"), "No limit detected. At 60, for example: below at 49 or less, over at 66 or more.");
        d.car.sign = 60; d.go(60, 65); is("matching 5, 65", hex(d.car.shows), hex(WHITE));
        d.go(7, 66); is("matching 5, 66", hex(d.car.shows), hex(RED));
        d.car.offset = 10; d.car.sign = 0; d.go(10, 45);
        is("set higher in the car, seen on the road", d.car.learned, "0 10");
        d.car.sign = 60; d.go(40, 70); is("matching 10, 70", hex(d.car.shows), hex(WHITE));
        d.go(7, 71); is("matching 10, 71", hex(d.car.shows), hex(RED));
        d.car.offset = 5; d.car.sign = 0; d.go(10, 0);
        is("and lower again", d.car.learned, "0 5");
        d = new Drive("mode=speed\nspeed_over_match=1\nspeed_over=8\n");
        d.car.sign = 60; d.go(30, 68); is("not known yet: the owner's own", hex(d.car.shows), hex(WHITE));

        d = new Drive("mode=speed\nspeed_offset=5\n");
        d.car.offset = 5; d.car.code = -1; d.car.sign = 60;
        d.go(60, 65); is("offset by hand, 65", hex(d.car.shows), hex(WHITE));
        d.go(7, 66); is("offset by hand, 66", hex(d.car.shows), hex(RED));
        d = new Drive("mode=speed\n");
        d.car.sign = 25;
        d.go(10, 0); d.car.sign = 5; d.go(30, 5); d.car.sign = 0; d.go(10, 0);
        is("no offset, a real 5 before the first gap: put right", d.car.learned, "1 0");

        d = new Drive("mode=speed\nspeed_grace=0\nspeed_giveup=never\nspeed_over=0\n");
        d.car.sign = 60;
        d.go(1, 61);
        is("no grace", hex(d.car.shows), hex(RED));
        d.go(3600, 61);
        is("never given up", hex(d.car.shows), hex(RED));
        d.go(20, -1);
        is("no speed any more", hex(d.car.shows), hex(WHITE));

        d = new Drive("mode=speed\n");      // a car in kilometers
        d.car.sign = 100; d.car.miles = 0;
        d.go(60, 105 / 1.609344); is("105 km/h", hex(d.car.shows), hex(WHITE));
        d.go(8, 106 / 1.609344); is("106 km/h", hex(d.car.shows), hex(RED));
        is("the page, metric", d.car.rows.get("speed_text"), "Detected limit: 100 km/h. Below at 89 or less, over at 106 or more.");
        d = new Drive("mode=speed\nunits=km\n");      // metric here, miles in the car
        d.car.sign = 60;
        d.go(60, 101.5 / 1.609344); is("60 mph is 97 km/h: 102", hex(d.car.shows), hex(WHITE));
        d.go(8, 103 / 1.609344); is("103", hex(d.car.shows), hex(RED));

        d = new Drive("mode=speed\nspeed_grace=0\nspeed_giveup=never\n");     // the worst there can be
        d.car.sign = 60;
        for (int i = 0; i < 3600; i++) { d.go(1, 70); d.go(4, 60); }
        System.out.println("  worst case, 5 hours over and back every 5 s: " + d.car.writes + " writes");
        if (d.car.writes > 75 + 750 + 5) throw new AssertionError("too many");
        String[] names = { "safe", "generous", "always" };
        int[] most = { 40 + 75, 150 + 300, 7200 }, least = { 105, 430, 1400 };
        for (int i = 0; i < 3; i++) {
            Drive x = new Drive("mode=speed\nspeed_grace=0\nspeed_giveup=never\nchanges=" + names[i] + "\n");
            x.car.sign = 60;
            for (int k = 0; k < 720; k++) { x.go(1, 70); x.go(4, 60); }
            System.out.println("  one such hour, " + names[i] + ": " + x.car.writes + " writes");
            is(names[i], x.car.writes <= most[i] + 5 && x.car.writes >= least[i], true);
            x.go(600, 60);
            is(names[i] + " ends well", hex(x.car.shows), hex(WHITE));
        }
        Drive y = new Drive("mode=speed\nspeed_flash=always\nchanges=always\n");
        y.car.mph = 40; y.car.sign = 45; y.quarters(80); y.car.sign = 35; y.quarters(28);
        is("always has room for a flash", y.car.levels, "[1, 5, 1, 5]");
        d.go(600, 60);
        is("ends well", hex(d.car.shows), hex(WHITE));
    }

    static void brightness() throws Exception {
        String s = "mode=static\nstatic_color=#51e176\n";
        Drive d = new Drive(s);
        d.go(60, 30);
        is("not set: left alone", d.car.bright + " " + d.car.dim, "5 1");
        d.e.settings(new Settings(s + "bright_set=1\nbright=10\nbright_dim=1\n"));
        d.go(60, 30);
        is("level 10, dimmed", d.car.bright + " " + d.car.dim, "11 2");
        int w = d.car.writes;
        for (int i = 0; i < 20; i++) { d.restart(s + "bright_set=1\nbright=10\nbright_dim=1\n"); d.go(60, 30); }
        is("sent once", d.car.writes, w);
        d.e.settings(new Settings(s));
        d.go(5, 30);
        is("no longer set: the owner's", d.car.bright + " " + d.car.dim, "5 1");
        d.car.bright = 8;
        d.restart(s); d.go(5, 30);
        d.e.settings(new Settings(s + "bright_set=1\nbright=2\n")); d.go(5, 30);
        is("level 2", d.car.bright, 3);
        d.e.settings(new Settings("mode=off\n")); d.go(5, 30);
        is("off: what the owner had last, all of it", d.car.bright + " " + d.car.dim + " " + hex(d.car.shows) + " " + d.car.drive + " " + d.car.kept, "8 1 " + hex(OWNER) + " 2 null");
    }

    static void flash() throws Exception {
        Drive x = new Drive("mode=speed\nspeed_flash=always\nspeed_grace=2\n");      // a color change at the same time
        x.car.mph = 60; x.car.sign = 60; x.quarters(80);
        x.car.sign = 45;
        int dark = 0, seen = 0;
        for (int i = 0; i < 40; i++) {
            int before = x.car.shows;
            x.quarters(1);
            if (x.car.bright == 1) dark++;
            if (x.car.shows != before) { seen++; is("the color changes in the dark", x.car.bright, 1); }
        }
        is("changes, and quarters of a second in the dark", seen + " " + dark, "1 8");
        is("over", hex(x.car.shows), hex(RED));
        for (String how : new String[] { "off", "lower", "always" }) {
            Drive d = new Drive("mode=speed\nspeed_flash=" + how + "\n");
            d.car.mph = 40; d.car.sign = 45;
            d.quarters(80);
            is(how + ": the first limit isn't a change", d.car.levels, "[]");
            d.car.sign = 35; d.quarters(28);
            String twice = "[1, 5, 1, 5]";
            is(how + ": lower", d.car.levels, how.equals("off") ? "[]" : twice);
            d.car.levels.clear();
            d.car.sign = 45; d.quarters(28);
            is(how + ": higher", d.car.levels, how.equals("always") ? twice : "[]");
            d.car.levels.clear();
            d.car.sign = 0; d.quarters(80); d.car.sign = 45; d.quarters(28);
            is(how + ": the same after a gap", d.car.levels, "[]");
            d.car.sign = 25; d.quarters(2); d.car.sign = 45; d.quarters(28);
            is(how + ": a misread half second", d.car.levels, "[]");
        }
        String s = "mode=speed\nspeed_flash=always\n";
        Drive d = new Drive(s);
        d.car.mph = 40; d.car.sign = 45; d.quarters(80);
        d.car.bright = 9;       // turned up in the car meanwhile
        d.car.sign = 35; d.quarters(28);
        is("back to what the owner has now", d.car.levels, "[1, 9, 1, 9]");
        d.car.sign = 45; while (d.car.bright != 1) d.quarters(1);
        d.restart(s); d.quarters(4);
        is("power gone in the dark: lit again", d.car.bright > 1, true);
        d.quarters(80); d.car.sign = 35; while (d.car.bright != 1) d.quarters(1);
        d.e.settings(new Settings("mode=efficiency\n")); d.quarters(1);
        is("another mode in the dark", d.car.bright > 1, true);
        d.e.settings(new Settings(s)); d.quarters(80); d.car.sign = 45; while (d.car.bright != 1) d.quarters(1);
        Engine.giveBack(d.car);
        is("uninstalled in the dark", d.car.bright > 1, true);
        d = new Drive(s + "bright_set=1\nbright=7\n");
        d.car.mph = 40; d.car.sign = 45; d.quarters(80); d.car.levels.clear(); d.car.sign = 35; d.quarters(28);
        is("with the brightness set here", d.car.levels, "[1, 8, 1, 8]");
        d = new Drive(s); d.car.bright = 1; d.car.mph = 40; d.car.sign = 45; d.quarters(80); d.car.sign = 35; d.quarters(28);
        is("a light that is off stays off", d.car.levels, "[]");
    }

    static int at(Drive d) { return Wheel.find(d.car.shows); }

    static boolean near(int a, int b) { int x = Math.abs(a - b); return Math.min(x, 64 - x) < ColorMode.APART || ColorMode.in(ColorMode.WHITES, a) && ColorMode.in(ColorMode.WHITES, b); }

    /** off for a while, then on: the car's totals start again */
    static void again(Drive d) throws Exception {
        d.car.ready = 0; d.go(30, 0); java.util.Arrays.fill(d.car.wh, 0); d.car.ready = 1; d.go(30, 0);
    }

    static void colors() throws Exception {
        String s = "mode=static\nstatic_kind=start\n";
        Drive d = new Drive(s);
        java.util.Set<Integer> seen = new java.util.HashSet<Integer>();
        for (int i = 0; i < 300; i++) {
            int before = at(d), w = d.car.sent.size();
            again(d);
            is("a new one at each start", d.car.sent.size() - w <= 1 + (i == 0 ? 1 : 0) && d.car.shows != OWNER, true);
            if (i > 0) is("not nearly the same", near(before, at(d)), false);
            is("vivid", ColorMode.in(ColorMode.ALL, at(d)) && !ColorMode.in(ColorMode.WHITES, at(d)), true);
            seen.add(at(d));
            if (i % 50 == 0) { int c = at(d), n = d.car.sent.size(); d.go(3600, 60); is("stays for the drive", at(d) + " " + d.car.sent.size(), c + " " + n);
                d.restart(s); d.go(60, 60); is("also over a restart on the road", at(d) + " " + d.car.sent.size(), c + " " + n);
                String note = "start_text=" + d.car.rows.get("start_text") + "\n"; Engine.giveBack(d.car); d.restart(s + note); d.go(60, 60);
                is("and over an update", at(d), c); }
        }
        is("all 24 come", seen.size(), 24);
        d.restart(s); java.util.Arrays.fill(d.car.wh, 0); int c0 = at(d); d.go(30, 0);
        is("the head unit starts with the car: a new one", near(c0, at(d)), false);

        String[] sets = { "reds", "greens", "blues", "primaries", "whites" };
        int[][] of = { ColorMode.REDS, ColorMode.GREENS, ColorMode.BLUES, ColorMode.PRIMARIES, ColorMode.WHITES };
        for (int k = 0; k < 5; k++) {
            d = new Drive("mode=static\nstatic_kind=timer\nstatic_every=1\nstatic_from=" + sets[k] + "\n");
            seen.clear();
            for (int i = 0; i < 60; i++) { int b = at(d); d.go(60, 30); is(sets[k], ColorMode.in(of[k], at(d)) && b != at(d), true); seen.add(at(d)); }
            is(sets[k] + ", all", seen.size(), of[k].length);
            is(sets[k] + ", an hour of minutes", d.car.sent.size() <= 62, true);
        }
        d = new Drive("mode=static\nstatic_kind=timer\nstatic_every=30\nstatic_from=own\nstatic_own=#fe0145,#51e176\n");
        d.go(6000, 30);
        is("two of one's own, every 30 minutes", d.car.sent.size(), 4);
        d = new Drive("mode=static\nstatic_kind=timer\nstatic_every=1\nstatic_from=own\nstatic_own=#fe0145\n");
        d.go(600, 30);
        is("one of one's own", hex(d.car.shows) + d.car.sent.size(), hex(RED) + 1);
        is("none ticked", ColorMode.colors(new Settings("static_from=own\nstatic_own=\n")).length, 24);

        s = "mode=static\nstatic_kind=day\nstatic_from=all\n";
        d = new Drive(s); d.car.wall = 86400000L * 20820 + 18 * 3600000L; d.go(60, 30);
        int day = at(d);
        for (int i = 0; i < 4; i++) again(d);
        d.restart(s); d.go(60, 30);
        is("the day's, at every start", at(d), day);
        Drive o = new Drive(s); o.car.wall = d.car.wall; o.go(60, 30);
        is("in every car", at(o), day);
        java.util.Calendar m = java.util.Calendar.getInstance(); m.setTimeInMillis(d.car.wall); m.add(java.util.Calendar.DATE, 1);
        m.set(java.util.Calendar.HOUR_OF_DAY, 0); m.set(java.util.Calendar.MINUTE, 0); m.set(java.util.Calendar.SECOND, 0);
        d.car.wall = m.getTimeInMillis() - 60000; d.go(600, 30);
        is("past midnight on the road: stays", at(d), day);
        again(d);
        is("at the next start: another", near(at(d), day), false);
        seen.clear();
        for (int i = 0; i < 400; i++) { int b = at(d); d.car.wall += 86400000L; again(d); is("never like the day before", near(at(d), b), false); seen.add(at(d)); }
        is("all 27 in a year", seen.size(), 27);
        d = new Drive(s); d.car.wall = 1000; d.go(60, 30);
        is("no clock yet: nothing", d.car.sent.size(), 0);
        d.car.wall = 86400000L * 20820 + 18 * 3600000L; d.go(5, 30);
        is("then the day's", at(d), day);

        for (int every : new int[] { 1, 15, 60, 120 }) {       // the timer and the hour's flash together
            Drive h = new Drive("mode=static\nstatic_hour=1\nstatic_kind=timer\nstatic_every=" + every + "\n");
            h.car.wall = m.getTimeInMillis() + 3600000L * 10 - 95000;
            h.quarters(4 * 90); h.car.levels.clear();
            int old = h.car.shows, sent = 0, dark = 0;
            for (int i = 0; i < 80; i++) {
                int b = h.car.shows;
                h.quarters(1);
                if (h.car.shows != b) { sent++; is(every + ": the new color comes in the dark", h.car.bright, 1); is("of the first blink", h.car.levels.size(), 1); }
            }
            is(every + ": one change, one flash", sent + " " + h.car.levels, "1 [1, 5, 1, 5]");
            is("another color", old != h.car.shows, true);
            int n = h.car.sent.size();
            h.go(3500, 30);
            is(every + ": changes in the next hour", h.car.sent.size() - n, every == 1 ? 58 : every == 15 ? 3 : 0);
        }
        d = new Drive("mode=static\nstatic_hour=1\n");
        d.go(5, 30); d.car.levels.clear();
        d.car.wall = m.getTimeInMillis() + 3600000L * 9 - 10000;    // the clock is set: that is no hour that struck
        d.quarters(8); is("the clock is set", d.car.levels, "[]");
        d.quarters(80); is("the hour strikes", d.car.levels, "[1, 5, 1, 5]");
        d.car.levels.clear(); d.go(3500, 30); is("once", d.car.levels, "[]");
        d.car.ready = 0; d.go(120, 0); is("not with the car off", d.car.levels, "[]");
    }

    static boolean hyundai(int c) { for (int x : Paint.HYUNDAI) if (x == c) return true; return false; }

    static void brands() throws Exception {
        is("EV6", new Paint("auto", "CVEV.USA.0000.V015.012.260507").kia, true);
        is("Niro EV", new Paint("auto", "SG2EV.CAN.S5W_M.V015").kia, true);
        for (String p : new String[] { "CEEV.USA.0000.V015.012.260507", "NEEV.USA.X", "NEEV23SE.USA.X", "", null }) is("no Kia " + p, new Paint("auto", p).kia, false);
        is("by hand", new Paint("kia", "NEEV.USA.X").kia + " " + new Paint("hyundai", "CVEV.USA.X").kia, "true false");
        Paint h = new Paint("hyundai", ""), k = new Paint("kia", "");
        for (int i = 0; i < 64; i++) is("a Kia's as they are", k.rgb(i), Wheel.RGB[i]);
        java.util.Set<Integer> looks = new java.util.HashSet<Integer>();
        for (int i : ColorMode.ALL) { looks.add(h.rgb(i)); is("found again", h.find(h.rgb(i)), i); is("without the mark", h.find(h.rgb(i) & 0xffffff), i); }
        is("27 different ones", looks.size(), 27);
        for (int steps = 3; steps <= 7; steps += 2) {
            looks.clear();
            for (int i : Wheel.blend(22, 30, 47, steps)) looks.add(h.rgb(i));
            is("steps all different", looks.size(), steps);
        }

        String[] all = { "mode=static\nstatic_kind=timer\nstatic_every=1\nstatic_from=all\n", "mode=speed\nspeed_grace=0\nspeed_flash=always\nspeed_none_same=0\n", "mode=efficiency\neff_steps=7\neff_average=3.8\n" };
        for (String s : all) for (int car = 0; car < 3; car++) {
            Drive d = new Drive("mode=off\n");
            if (car > 0) d.car.product = car == 1 ? "NEEV.USA.X" : "CEEV.USA.X";
            int[] owners = { 2, 2, 301, 302, 303 };
            if (car == 2) { d.car.low = owners.clone(); d.car.lowerFrom = 2; }     // it says so half a minute late
            d.car.shows = 0x1b7e4fc; d.car.drive = 2;
            d.e = new Engine(d.car); d.e.settings(new Settings(s));
            for (int i = 0; i < 40; i++) { d.car.sign = 25 + i % 4 * 10; d.go(60, 20 + i % 50, 2 + i % 7 * .6); }
            for (int c : d.car.sent) is("only its own colors", car == 0 ? Wheel.find(c) >= 0 : hyundai(c), true);
            if (car < 2) is("one light: the lower one's settings aren't touched", d.car.lowerCalls, 0);
            else {
                int c = d.car.shows, m = (c >> 24) << 8;
                is("both the same", d.car.low[0] + " " + d.car.low[1] + " " + d.car.low[2] + " " + d.car.low[3] + " " + d.car.low[4],
                        "1 1 " + ((c >> 16 & 255) + m) + " " + ((c >> 8 & 255) + m) + " " + ((c & 255) + m));
                is("kept", d.car.kept.split(" ").length, 10);
                if (s.startsWith("mode=eff")) { int w = d.car.writes; d.car.two = false; d.restart(s); d.car.mph = 0; d.e.tick(d.t += 1000); is("a restart sends nothing", d.car.writes, w); }
            }
            is("counted", d.car.writes - d.e.budget.used < 3 || d.e.budget.used < 3, true);
            d.e.settings(new Settings("mode=off\n")); d.go(2, 0);
            is("off: the owner's preset, with its mark", hex(d.car.shows) + d.car.drive, hex(0x1b7e4fc) + "2");
            if (car == 2) is("off: the lower light's", java.util.Arrays.toString(d.car.low), java.util.Arrays.toString(owners));
            if (car == 2) { d.e.settings(new Settings(s)); d.go(60, 0); Engine.giveBack(d.car); is("uninstalled", java.util.Arrays.toString(d.car.low), java.util.Arrays.toString(owners)); }
        }
        Drive d = new Drive("mode=static\n"); d.car.product = "CEEV.USA.X"; d.car.low = new int[] { 1, 1, 485, 498, 506 }; d.e = new Engine(d.car); d.e.settings(new Settings("mode=static\nstatic_color=#ffffff\n"));
        d.go(7200, 30);
        is("one color, two lights: written once", d.car.sent.size(), 1);
        is("white is the car's own preset", hex(d.car.shows), "1e5f2fa");
    }

    static void driveModes() throws Exception {
        String s = "mode=static\nstatic_kind=start\ndrive_on=1\ndrive_other=static\neff_average=3.8\nspeed_none_same=0\n";
        int green = 0x51e176;
        Drive d = new Drive(s);
        d.car.sign = 60; d.car.driven = DriveMode.ECO;
        d.go(600, 62, 5.0);
        is("Eco: efficiency", hex(d.car.shows), hex(green));
        is("it says so", d.e.status().startsWith("Eco: 5.0 mi/kWh"), true);
        is("nothing else before it", d.car.sent.size() <= 2, true);
        int w = d.car.writes;
        d.car.driven = DriveMode.NORMAL; d.go(1, 62, 5.0); d.car.driven = DriveMode.SPORT; d.go(1, 62, 5.0); d.car.driven = DriveMode.SNOW; d.go(1, 62, 5.0); d.car.driven = DriveMode.ECO; d.go(20, 62, 5.0);
        is("through all of them and back: nothing", d.car.writes, w);
        d.car.driven = DriveMode.NORMAL; d.go(6, 62, 5.0);
        is("Normal: speed", hex(d.car.shows) + (d.car.writes - w), hex(WHITE) + 1);
        d.car.driven = DriveMode.ECO; d.go(20, 62, 5.0); w = d.car.writes;
        d.car.driven = DriveMode.SPORT; d.go(6, 40, 5.0);
        is("Sport, below: straight there", hex(d.car.shows) + (d.car.writes - w), hex(BLUE) + 1);
        d.go(20, 70, 5.0);
        is("Sport, over", hex(d.car.shows), hex(RED));
        d.car.driven = DriveMode.SNOW; d.go(6, 62, 5.0);
        is("Snow: efficiency", hex(d.car.shows), hex(green));
        d.car.driven = 7; d.go(6, 62, 5.0);
        int random = d.car.shows;
        is("another one", d.e.status().startsWith("Another drive mode: A random color"), true);
        d.car.driven = DriveMode.NORMAL; d.go(6, 62, 5.0); d.car.driven = 7; d.go(6, 62, 5.0);
        is("the same random color as before on this drive", hex(d.car.shows), hex(random));
        w = d.car.writes;
        d.car.ready = 0; d.car.driven = DriveMode.NORMAL; d.go(20, 0, 5.0);
        is("with the car off it stays", d.car.writes, w);

        d = new Drive(s + "drive_eco=off\ndrive_sport=static\n");
        d.car.sign = 60; d.car.driven = DriveMode.ECO; d.go(20, 62);
        is("Eco off: the owner's", d.car.writes, 0);
        d.car.driven = DriveMode.SPORT; d.go(6, 62); random = d.car.shows;
        is("Sport: a color", random != OWNER, true);
        d.car.driven = DriveMode.ECO; d.go(6, 62);
        is("Eco: the owner's again", hex(d.car.shows) + d.car.drive, hex(OWNER) + "2");
        d.car.driven = DriveMode.SPORT; d.go(6, 62);
        is("Sport: the same color", hex(d.car.shows), hex(random));
        d.e.settings(new Settings(s.replace("mode=static", "mode=off"))); d.go(6, 62);
        is("Off is off, whatever is driven", hex(d.car.shows) + d.car.kept, hex(OWNER) + "null");

        d = new Drive("mode=speed\nspeed_none_same=0\ndrive_on=1\n");       // a car that never says it
        d.car.sign = 60; d.go(20, 62); is("not known: the one picked", hex(d.car.shows), hex(WHITE));
        d = new Drive("mode=efficiency\neff_average=3.8\ndrive_on=1\n");
        d.car.driven = DriveMode.NORMAL; d.go(30, 62);
        is("the page has the rows of the one picked", d.car.rows.get("view") + (d.car.rows.get("eff_text") != null), "mitrue");
        d = new Drive("mode=speed\n"); d.car.driven = DriveMode.ECO; d.car.sign = 60; d.go(30, 62);
        is("not turned on: no matter", hex(d.car.shows) + d.e.status().startsWith("Speed 62"), hex(WHITE) + "true");
    }

    /** as an EV6 and an Elantra N tell it */
    static void pulsedModes() throws Exception {
        String[][] names = {{"ECO", "3"}, {"NORMAL", "1"}, {"Comfort", "1"}, {"SPORT", "2"}, {"SNOW", "4"}, {"SPORT+", "7"}, {"SPORT_PLUS", "7"}, {"N", "5"}, {"N_MODE", "5"}, {"N CUSTOM", "6"},
                {"CUSTOM1", "6"}, {"MY_DRIVE", "6"}, {"GT", "7"}, {"SMART", "7"}, {"", "-1"}, {null, "-1"}, {"INVALID", "-1"}, {"3", "-1"}, {"split_bg_mode_eco_n_sedan_ev", "3"},
                {"split_bg_mode_comfort_n_suv_ev", "1"}, {"split_bg_mode_sport_suv_ev", "2"}, {"split_bg_mode_snow_suv", "4"}, {"split_bg_mode_nmode_n_suv_ev", "5"}, {"split_bg_gtmode_suv", "7"},
                {"split_bg_mode_sportsplus_hatch", "7"}, {"split_bg_mode_custom_n_suv", "6"}};
        for (String[] n : names) is("name " + n[0], "" + DriveMode.ofName(n[0]), n[1]);

        String s = "mode=speed\nspeed_none_same=0\neff_average=3.8\ndrive_on=1\ndrive_n=efficiency\n";
        Drive d = new Drive(s);
        d.car.sign = 60; d.go(600, 62, 5.0);
        is("nothing heard: the one picked", d.e.status().startsWith("Drive mode not known: Speed"), true);
        is("and the page says what to do", d.e.found(0).contains("drive_text=Not known yet: change it once in the car\n"), true);
        int w = d.car.writes;
        d.press(2); d.go(5, 62, 5.0);           // the user's log of 01-02 06:31: 2, 6, 2, 1, 3
        is("Eco, for a tenth of a second", d.e.status().matches("Eco: [45]\\.[09] mi/kWh.*") + hex(d.car.shows) + (d.car.writes - w), "true" + hex(0x51e176) + 1);
        is("the page has it", d.e.found(0).contains("drive_text=Eco, so Efficiency\n"), true);
        is("the log has what was heard", d.car.logged.contains("drive mode heard: 2, 0"), true);
        d.car.popup = "split_bg_mode_custom_n_suv_ev"; d.press(6); d.go(5, 62, 5.0); d.car.popup = null; is("Snow, whatever its picture is called", d.e.status().startsWith("Snow: ") + "" + d.car.rows.get("drive_had"), "truenull");
        d.press(2); d.go(600, 62, 5.0); is("Eco again, and it stays", d.e.status().startsWith("Eco: "), true);
        d.press(1); d.go(5, 62, 5.0);
        is("Normal", d.e.status().startsWith("Normal: Speed 62") + hex(d.car.shows), "true" + hex(WHITE));
        d.press(2); d.go(20, 62, 5.0); w = d.car.writes;
        d.press(1); d.go(2, 70, 5.0);
        is("2 seconds after the button, and already over: straight to it", hex(d.car.shows) + (d.car.writes - w), hex(RED) + 1);
        d.press(3); d.go(5, 62, 5.0); is("Sport", d.e.status().startsWith("Sport: Speed 62"), true);
        w = d.car.writes;
        d.press(2); d.go(1, 62, 5.0); d.press(1); d.go(1, 62, 5.0); d.press(3); d.go(6, 62, 5.0);
        is("all the way around: nothing", d.car.writes, w);
        for (int k = 0; k < 6; k++) d.car.pulses.add(new long[] {d.t + 10 + k * 150, new int[] {3, 0, 2, 0, 1, 0}[k]});
        d.go(5, 62, 5.0);
        is("three within one look: the last", d.e.status().startsWith("Normal: "), true);
        d.car.pulses.add(new long[] {d.t + 10, 0}); d.go(5, 62, 5.0);
        is("a 0 alone says nothing here", d.e.status().startsWith("Normal: "), true);
        d.car.popup = "split_bg_mode_sport_n_suv_ev"; d.press(9); d.go(5, 62, 5.0);
        is("the popup's picture is right", d.e.status().startsWith("Sport: "), true);
        d.car.popup = "split_bg_gtmode_suv_ev"; d.press(9); d.go(70, 62, 5.0);
        is("GT by its picture, and its row", d.e.status().startsWith("GT: Speed") + d.car.rows.get("drive_had"), "true4");
        d.car.popup = null;
        d.press(3); d.go(5, 62, 5.0);
        d.car.ready = 0; d.press(2); d.go(20, 0, 5.0);
        d.car.ready = 1; d.press(0); d.go(20, 0, 5.0);
        is("off in Sport: Normal at the next start", d.e.found(0).contains("drive_text=Normal since the start, so Speed Limit\n"), true);
        d.press(2); d.go(5, 62, 5.0);
        d.restart(s); d.go(1, 0, 5.0);
        is("off in Eco: Eco, from the first moment", d.e.status().startsWith("Eco: ") + "" + d.e.found(0).contains("drive_text=Eco since the start, so Efficiency\n"), "truetrue");
        d.press(3); d.go(5, 62, 5.0); d.restart(s); d.go(1, 0, 5.0);
        is("the head unit restarted after Sport: Normal", d.e.status().startsWith("Normal: "), true);
        d.press(2); d.go(5, 62, 5.0);
        is("heard now, no longer since the start", d.e.found(0).contains("drive_text=Eco, so"), true);

        d = new Drive(s); d.car.pulses.add(new long[] {d.t, 15}); d.go(1, 0, 5.0); d.press(6); d.go(4, 0, 5.0);      // the user's log of 01-02 07:33
        is("the button right after the service started", d.e.status().startsWith("Snow: "), true);

        d = new Drive(s); d.car.sign = 60; d.go(700, 62, 5.0);          // an Elantra N keeps it
        d.car.pulses.add(new long[] {d.t, 6}); d.go(70, 62, 5.0);
        is("N: as picked", hex(d.car.shows) + d.e.status().startsWith("N: "), hex(0x51e176) + "true");
        is("its row", d.car.rows.get("drive_had"), "1");
        d.car.pulses.add(new long[] {d.t, 15}); d.go(10, 62, 5.0);
        is("no answer: stays", d.e.status().startsWith("N: "), true);
        d.car.pulses.add(new long[] {d.t, 0}); d.go(10, 62, 5.0);
        is("Normal again", d.e.status().startsWith("Normal: "), true);
        d.car.pulses.add(new long[] {d.t, 13}); d.go(10, 62, 5.0);
        is("Custom", d.e.status().startsWith("Custom: "), true);
        d.e.settings(new Settings("drive_had=3\n" + s.replace("drive_on=1", "drive_on=0"))); d.go(70, 62, 5.0);
        is("turned off: the rows go, it's still known", d.car.rows.get("drive_had") + d.e.status().startsWith("Speed 62"), "11true");
        d.car.pulses.add(new long[] {d.t, 2}); d.go(6, 62, 5.0);
        is("the Status page still knows it", d.e.found(0).contains("drive_text=Eco. Change by Drive Mode is off\n"), true);
        d.e.settings(new Settings("drive_had=11\n" + s)); d.go(70, 62, 5.0);
        is("on again: known at once, the rows are back", d.e.status().startsWith("Eco: ") + d.car.rows.get("drive_had"), "true3");
        is("a row the package fills in is no change of the owner's", new Settings("drive_had=1\nlimit_text=x\n" + s).text.equals(new Settings(s).text), true);

        d = new Drive("mode=speed\nspeed_under=10\nspeed_over_match=1\n"); d.car.offset = 5; d.go(10, 0); d.car.sign = 30; d.go(10, 30);
        is("the range for what is posted", d.e.found(0).contains("limit_text=Detected limit: 30 mph. Below at 19 or less, over at 36 or more.\n"), true);
        d.car.sign = -1;
        d = new Drive("mode=efficiency\n"); d.car.sign = 45; d.car.offset = 0; d.go(700, 45, 4.0);
        is("also with another mode", d.e.found(0).contains("limit_text=Detected limit: 45 mph. Below at 34 or less, over at 51 or more.\n"), true);
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("MM-dd HH:mm:ss.SSS");
        long at = 1000 * (System.currentTimeMillis() / 1000) + 190;
        is("the time of a line in the system log", RealCar.logTime(f.format(new java.util.Date(at)) + " D/SystemService(  836): x"), at);
        is("a line without one", RealCar.logTime("--------- beginning of /dev/log/main"), -1L);
        java.util.Map<String, String> there = new java.util.HashMap<String, String>();
        is("all rows at first", "" + Live.changes(there, "a_text=1\nb_text=x=y\n"), "[a_text, 1, b_text, x=y]");
        is("then what changed", "" + Live.changes(there, "a_text=2\nb_text=x=y\n") + Live.changes(there, "a_text=2\nb_text=x=y\n"), "[a_text, 2][]");
        is("brands", Paint.brand("CVEV.USA.0000.V015.012.260507") + Paint.brand("NEEV.USA.1") + Paint.brand("IKFL.CAN.0000.V016.010.260903") + Paint.brand(""), "KiaHyundaiGenesisNot known");
        is("a Genesis gets Hyundai's", new Paint("genesis", "CVEV.USA").kia || new Paint("auto", "IKFL.CAN").kia, false);
        for (String l : d.e.found(0).split("\n")) is("a row's line: " + l, l.matches("[a-z]+_text=.{1,255}"), true);
    }

    static void modes() throws Exception {
        Drive d = new Drive("mode=off\n");
        d.go(600, 60);
        is("off: nothing is sent", d.car.writes, 0);
        String s = "mode=static\nstatic_color=#51e176\n";
        d.e.settings(new Settings(s));
        d.go(7200, 60);
        is("static: the drive mode switch and one color", d.car.writes, 2);
        for (int i = 0; i < 50; i++) { d.restart(s); d.go(300, 30); }
        is("static, 50 restarts later", d.car.writes, 2);
        is("the owner's light is kept", d.car.kept, OWNER + " 2 5 1 0");
        d.car.ready = 0; d.go(5, 0); d.car.shows = BLUE; d.car.ready = 1; d.go(5, 0);
        is("changed by something else while off", hex(d.car.shows), hex(0x51e176));
        d.e.settings(new Settings("mode=off\n"));
        d.go(5, 0);
        is("off: the owner's color", hex(d.car.shows) + d.car.drive + d.car.kept, hex(OWNER) + "2null");

        d = new Drive(s);
        d.car.answers = false;
        d.go(60, 30);
        is("no answer: shown all the same", hex(d.car.shows), hex(0x51e176));
        d = new Drive(s);
        d.car.deaf = true;
        d.go(3600, 30);
        is("a light that ignores it is told twice, not for ever", d.car.sent.size(), 2);
    }

    static String log(int drives, double km, double miKwh) {
        StringBuilder b = new StringBuilder();
        double wh = km / 1.609344 / miKwh * 1000 / EfficiencyMode.LOSSES;
        for (int i = 0; i < drives; i++)
            b.append("1,2,").append(100 + i * km).append(',').append(100 + (i + 1) * km).append(",80.0,70.0,").append(Math.round(wh * .8)).append(',')
                    .append(Math.round(wh * .15)).append(',').append(Math.round(wh * .05)).append(",0,20.0,0.1500,Home,Work,1.0,0.0,x,900\n");
        return b.toString();
    }

    static void efficiency() throws Exception {
        Levels l = new Levels(false, 3.8, 10, 10);
        is("the owner's example", l.low + " " + l.average + " " + l.high, "3.4 3.8 4.2");
        l = new Levels(true, 16.4, 10, 10);
        is("metric", l.text(), "Inefficient at 18.0 or more, average 16.4, efficient at 14.8 or less kWh/100 km");
        String s = "mode=efficiency\neff_average=3.8\neff_worse=10\neff_better=10\neff_steps=";
        for (int steps = 3; steps <= 7; steps += 2) {
            int[] c = Wheel.blend(22, 30, 47, steps);
            double[] at = { 3.0, 3.4, 3.8, 4.2, 5.0 };
            int[] want = { 0, 0, steps / 2, steps - 1, steps - 1 };
            for (int i = 0; i < at.length; i++) {
                Drive d = new Drive(s + steps + "\n");
                d.go(2400, 60, at[i]);
                is(steps + " steps at " + at[i], hex(d.car.shows), hex(Wheel.RGB[c[want[i]]]));
                if (steps == 3) { d = new Drive(s + "3\n"); d.go(2400, 60, 3.5); is("3.5 isn't inefficient", hex(d.car.shows), hex(Wheel.RGB[30])); }
            }
        }
        s += "5\n";
        Drive o = new Drive("mode=speed\n");       // as the owner did: Efficiency chosen late in a drive
        o.go(600, 60, 5.0);
        o.e.settings(new Settings(s)); o.go(2, 60, 5.0);
        is("chosen late, no cluster average: there at once", hex(o.car.shows), hex(Wheel.RGB[47]));
        o.car.cluster = 2.9;        // the owner's numbers: idling since the recharge, a good drive now
        o.go(60, 60, 5.0);
        is("this drive", hex(o.car.shows) + o.e.status().startsWith("5.0 mi/kWh this drive, worked out here. Step 5 of 5."), hex(Wheel.RGB[47]) + "true");
        String re = s + "eff_follow=recharge\n";
        o.e.settings(new Settings(re)); o.go(2, 60, 5.0);
        is("since recharge, at once", hex(o.car.shows) + o.e.status().startsWith("2.9 mi/kWh since recharge. Step 1 of 5."), hex(RED) + "true");
        o.car.cluster = 3.8; o.go(20, 60); is("the average", hex(o.car.shows), hex(Wheel.RGB[30]));
        o = new Drive(re); o.go(5, 30); o.car.cluster = 4.5; o.go(2, 30);
        is("the first number of a drive", hex(o.car.shows), hex(Wheel.RGB[47]));
        o = new Drive("mode=off\n"); o.go(600, 60, 5.0);
        is("counting while off sends nothing", o.car.writes, 0);
        o.e.settings(new Settings(s)); o.go(2, 60, 5.0);
        is("and is there when chosen", hex(o.car.shows), hex(Wheel.RGB[47]));
        // the owner's report: a poor start, then a good drive. The color has to be that of the number, all along
        for (int steps = 3; steps <= 7; steps += 2) for (int km = 0; km < 2; km++) {
            int[] w = Wheel.blend(22, 30, 47, steps);
            o = new Drive("mode=efficiency\neff_average=3.8\neff_average_km=16.4\neff_steps=" + steps + "\n" + (km == 1 ? "units=km\n" : ""));
            o.go(80, 30, 1.6);
            EfficiencyMode m = new EfficiencyMode();
            m.steps = steps; m.levels(new Levels(km == 1, km == 1 ? 16.4 : 3.8, 10, 10));
            int wrong = 0, longest = 0;
            for (int i = 0; i < 1600; i++) {        // second by second: how long it is behind the number
                o.go(1, 55, i < 1000 ? 5.2 : 2);
                double n = Double.parseDouble(o.e.status().split(" ")[0]);
                String has = hex(o.car.shows);
                boolean fits = false;
                for (double off = -EfficiencyMode.EDGE - .05; off <= EfficiencyMode.EDGE + .05; off += .01) fits |= has.equals(hex(Wheel.RGB[w[m.stepFor(n + off)]]));
                wrong = fits ? 0 : wrong + 1;
                longest = Math.max(longest, wrong);
            }
            is(steps + " steps: never behind the number for more than 15 seconds, but " + longest, longest <= 15, true);
        }
        for (int steps = 3; steps <= 7; steps += 2) for (int from = 30; from <= 46; from++) for (int to = 30; to <= 46; to++) {
            if (from == to) continue;       // whole tenths, as the car gives them: never left on the color before
            o = new Drive("mode=efficiency\neff_average=3.8\neff_follow=recharge\neff_steps=" + steps + "\n");
            o.car.cluster = from / 10.0; o.go(20, 30);
            o.car.cluster = to / 10.0; o.go(20, 30);
            EfficiencyMode m = new EfficiencyMode(); m.steps = steps;
            is(steps + " steps, " + from + " to " + to, hex(o.car.shows), hex(Wheel.RGB[Wheel.blend(22, 30, 47, steps)[m.stepFor(to / 10.0)]]));
        }
        // the car's own number for the drive: that of the last drive stays, or changes once. A live one is taken over
        Drive l1 = new Drive(s);
        l1.car.byCar = 3.3; l1.go(300, 40, 5.0); l1.car.byCar = 3.6; l1.go(300, 40, 5.0);
        is("the last drive's isn't taken", l1.e.status().startsWith("5.0 mi/kWh this drive, worked out here."), true);
        for (int i = 0; i < 5; i++) { l1.car.byCar = 3.6 + i / 10.0; l1.go(30, 40, 5.0); }
        is("a live one is", l1.e.status().startsWith("4.0 mi/kWh this drive, by the car."), true);
        l1.car.ready = 0; l1.go(5, 0); java.util.Arrays.fill(l1.car.wh, 0); l1.car.ready = 1; l1.go(200, 40, 5.0);
        is("and has to show it again on the next drive", l1.e.status().contains("worked out here"), true);
        is("the notes", l1.e.notes.size() > 10 && l1.e.notes.get(5).contains(" Wh = "), true);
        // the car warmed up for a while before the head unit was there: that counts, as on the cluster
        l1 = new Drive(s); l1.car.wh[2] = 150; l1.car.wh[3] = 30; l1.go(300, 40, 5.0);
        double mi = 300 * 40 / 3600.0, kwh = mi / 5.0 + 0.18 * EfficiencyMode.LOSSES;
        is("used before: " + l1.e.status(), Math.abs(Double.parseDouble(l1.e.status().split(" ")[0]) - mi / kwh) < 0.11, true);
        // but started in the middle of a drive, whose start isn't known, only what comes after
        l1 = new Drive(s); l1.car.wh[0] = 9000; l1.car.wh[2] = 900; l1.go(300, 40, 5.0);
        is("in the middle", l1.e.status().startsWith("5.0 mi/kWh"), true);

        int[] c = Wheel.blend(22, 30, 47, 5);
        Drive d = new Drive(s);
        d.go(25, 60, 2.0);
        is("before half a mile: the middle", hex(d.car.shows), hex(Wheel.RGB[c[2]]));
        d.go(15, 60, 2.0);
        is("straight to it", hex(d.car.shows), hex(Wheel.RGB[c[0]]));
        is("the page", d.car.rows.get("eff_text"), "Inefficient at 3.4 or less, average 3.8, efficient at 4.2 or more mi/kWh");
        is("which rows", d.car.rows.get("view"), "mi");
        d.car.ready = 0; d.go(5, 0); java.util.Arrays.fill(d.car.wh, 0); d.car.ready = 1;
        d.go(2400, 60, 5.0);
        is("a new drive starts over", d.e.status().startsWith("5.0 mi/kWh this drive"), true);
        int w = d.car.writes;
        d.restart(s);
        java.util.Arrays.fill(d.car.wh, 0);
        d.go(3600, 60, 5.0);
        is("the next drive goes on from the color there is", d.car.writes, w);
        d.car.wh[0] = 32760; d.car.wh[1] = 30000;
        d.go(3000, 60, 5.0);        // the motor's 16 bits go round
        is("round", hex(d.car.shows), hex(Wheel.RGB[c[4]]));

        d = new Drive(s + "eff_kilowatch=1\n");
        d.go(5, 0);
        is("no Kilowatch: yours", d.car.rows.get("view") + ": " + d.car.rows.get("eff_text"), "mi: Inefficient at 3.4 or less, average 3.8, efficient at 4.2 or more mi/kWh. Kilowatch has no average yet, so yours counts");
        d = new Drive(s + "eff_kilowatch=1\n");
        d.car.log = log(30, 40, 3.0); d.car.busy = true;
        d.go(15, 0);
        d.car.busy = false;
        d.go(15, 0);
        is("Kilowatch, once NEMESIS has time", d.car.rows.get("view") + ": " + d.car.rows.get("eff_text"), "kilowatch: Inefficient at 2.7 or less, average 3.0, efficient at 3.3 or more mi/kWh. From Kilowatch");
        d.go(2400, 60, 3.4);
        is("better than that", hex(d.car.shows), hex(Wheel.RGB[c[4]]));

        java.util.Random r = new java.util.Random(1);       // a real drive goes up and down
        d = new Drive(s);
        for (int i = 0; i < 240; i++) d.go(60, 20 + r.nextInt(55), 2.3 + 3 * r.nextDouble());
        System.out.println("  4 hours of uneven driving: " + d.car.writes + " writes");
        if (d.car.writes > 90) throw new AssertionError("too many");
        is("none without enough of a log", Kilowatch.usual(log(1, 20, 3)), Double.NaN);
        is("nor from another format", Kilowatch.usual("a,b,c\n{\"x\":1}\n,,,,,,,,,,,,,\n"), Double.NaN);
        is("rows of our own are no change by the owner", new Settings("mode=off\nview=mi\neff_text=x\n").text, "mode=off\n");
    }

    static void wheel() {
        for (int steps = 3; steps <= 7; steps += 2)
            for (int a = 0; a < 64; a++) for (int b = 0; b < 64; b++) {
                int[] c = Wheel.blend(a, b, a, steps);
                is("ends", c[0] + " " + c[steps / 2] + " " + c[steps - 1] + " " + c.length, a + " " + b + " " + a + " " + steps);
            }
        StringBuilder o = new StringBuilder("  red, amber, green in 7:");
        for (int i : Wheel.blend(22, 30, 47, 7)) o.append(' ').append(hex(Wheel.RGB[i]));
        System.out.println(o);
    }

    public static void main(String[] a) throws Exception {
        wheel(); speed(); flash(); brightness(); colors(); brands(); driveModes(); pulsedModes(); modes(); efficiency();
        System.out.println(checks + " checks passed");
    }
}
