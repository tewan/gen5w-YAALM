// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import java.util.ArrayList;
import java.util.List;

/** Drives with a pretend car, on a PC. java -cp ... gen5w.ambient.AmbientTest */
public final class AmbientTest {
    static final int BLUE = 0x10a3fc, WHITE = 0xffffff, RED = 0xfe0145, OWNER = 0x881def;
    static int checks;

    static void is(String what, Object got, Object want) {
        checks++;
        if (!String.valueOf(got).equals(String.valueOf(want))) throw new AssertionError(what + ": " + got + ", not " + want);
    }

    static final class Pretend implements Car {
        int shows = OWNER, drive = 2, sign, miles = 1, ready = 1;
        double mph, km = 1000;
        double[] wh = new double[5];
        boolean answers = true, deaf;
        String kept, log;
        List<Integer> sent = new ArrayList<Integer>();
        int writes;
        public int[] light() { return answers ? new int[] { shows, drive } : null; }
        public void color(int rgb) { sent.add(rgb); writes++; if (!deaf) shows = rgb; }
        public void driveModeColor(boolean on) { drive = on ? 2 : 1; writes++; }
        public double speed() { return mph < 0 ? -1 : mph * 1.609344; }
        public int limit() { return sign; }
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
        public void log(String s) { }
    }

    static final class Drive {
        final Pretend car = new Pretend();
        Engine e = new Engine(car);
        long t = 100000;
        Drive(String s) { e.settings(new Settings(s)); }
        /** seconds at a speed, using so many mi/kWh */
        void go(int seconds, double mph, double eff) throws Exception {
            car.mph = mph;
            for (int i = 0; i < seconds; i++) {
                double mi = Math.max(0, mph) / 3600;
                car.km += mi * 1.609344;
                double w = mi / eff * 1000 / EfficiencyMode.LOSSES;
                car.wh[0] += w * .5; car.wh[1] += w * .3; car.wh[2] += w * .15; car.wh[3] += w * .05;
                e.tick(t += 1000);
            }
        }
        void go(int seconds, double mph) throws Exception { go(seconds, mph, 3.3); }
        void restart(String s) { e = new Engine(car); e.settings(new Settings(s)); }
    }

    static String hex(int c) { return String.format("%06x", c); }

    static void speed() throws Exception {
        Drive d = new Drive("mode=speed\n");
        d.car.sign = 60;
        d.go(120, 65);
        is("65 in a 60 with 5 isn't over", hex(d.car.shows), hex(WHITE));
        d.go(4, 66);
        is("66, in the grace period", hex(d.car.shows), hex(WHITE));
        d.go(3, 66);
        is("66, after it", hex(d.car.shows), hex(RED));
        d.go(50, 66);
        is("66, before the minute", hex(d.car.shows), hex(RED));
        d.go(5, 66);
        is("66, after a minute: taken as wrong", hex(d.car.shows), hex(WHITE));
        d.go(600, 75);
        is("still over: still ignored", hex(d.car.shows), hex(WHITE));
        d.go(1, 65); d.go(20, 66);
        is("a second at 65 isn't slowing down", hex(d.car.shows), hex(WHITE));
        d.go(5, 65); d.go(7, 66);
        is("slowed down, then over again", hex(d.car.shows), hex(RED));
        d.go(5, 64);
        is("back", hex(d.car.shows), hex(WHITE));
        d.go(3, 80); d.go(3, 60); d.go(3, 80);
        is("passing someone, shorter than the grace period", hex(d.car.shows), hex(WHITE));
        d.go(60, 50);
        is("10 below isn't more than 10", hex(d.car.shows), hex(WHITE));
        d.go(10, 49);
        is("49, not for long yet", hex(d.car.shows), hex(WHITE));
        d.go(10, 49);
        is("49", hex(d.car.shows), hex(BLUE));
        d.go(7, 70);
        is("from below to over at once", hex(d.car.shows), hex(RED));
        d.car.sign = 0;
        d.go(10, 70);
        is("a sign that is gone counts a little longer", hex(d.car.shows), hex(RED));
        d.go(15, 70);
        is("then there is none", hex(d.car.shows), hex(WHITE));

        d = new Drive("mode=speed\n");      // a town: from light to light
        d.car.sign = 35;
        for (int i = 0; i < 40; i++) { d.go(4, 15); d.go(4, 28); d.go(40, 35); d.go(4, 18); d.go(45, 0); }
        is("40 traffic lights, light changes", d.car.sent.size(), 1);

        d = new Drive("mode=speed\nspeed_grace=0\nspeed_giveup=never\nspeed_over=0\n");
        d.car.sign = 60;
        d.go(1, 61);
        is("no grace", hex(d.car.shows), hex(RED));
        d.go(3600, 61);
        is("never given up", hex(d.car.shows), hex(RED));
        d.go(20, -1);
        is("no speed any more", hex(d.car.shows), hex(WHITE));

        d = new Drive("mode=speed\n");      // kilometers
        d.car.sign = 100; d.car.miles = 0;
        d.go(60, 105 / 1.609344); is("105 km/h", hex(d.car.shows), hex(WHITE));
        d.go(8, 106 / 1.609344); is("106 km/h", hex(d.car.shows), hex(RED));

        d = new Drive("mode=speed\nspeed_grace=0\nspeed_giveup=never\nspeed_calm=5\n");     // the worst there can be
        d.car.sign = 60;
        for (int i = 0; i < 3600; i++) { d.go(1, 70); d.go(4, 60); }
        if (d.car.writes > 30 + 150 + 5) throw new AssertionError(d.car.writes + " changes in 5 hours of jumping about");
        d.go(600, 60);
        is("ends well", hex(d.car.shows), hex(WHITE));
        System.out.println("  worst case, 5 hours over and back every 5 s: " + d.car.writes + " writes");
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
        is("the owner's light is kept", d.car.kept, OWNER + " 2");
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
        String s = "mode=efficiency\neff_compare=kilowatch\neff_steps=5\n";
        int[] c = Wheel.blend(22, 30, 47, 5);
        Drive d = new Drive(s);
        d.car.log = log(10, 40, 3.0);
        d.go(110, 60, 2.0);
        is("before two miles: the middle", hex(d.car.shows), hex(Wheel.RGB[c[2]]));
        d.go(130, 60, 2.0);
        is("one step first", hex(d.car.shows), hex(Wheel.RGB[c[1]]));
        d.go(600, 60, 2.0);
        is("33 % worse", hex(d.car.shows), hex(RED));
        d.go(1500, 60, 3.0);
        is("your average", hex(d.car.shows), hex(Wheel.RGB[c[2]]));
        d.go(1500, 60, 3.35);
        is("12 % better", hex(d.car.shows), hex(Wheel.RGB[c[3]]));
        d.go(1500, 60, 4.0);
        is("33 % better", hex(d.car.shows), hex(Wheel.RGB[c[4]]));
        if (Math.abs(d.e.status().indexOf("4.0 mi/kWh")) != 0) throw new AssertionError(d.e.status());
        int w = d.car.writes;
        d.restart(s);
        java.util.Arrays.fill(d.car.wh, 0);
        d.go(3600, 60, 4.0);
        is("the next drive goes on from the color there is", d.car.writes, w);

        d = new Drive(s + "eff_low=2\neff_mid=3\neff_high=4\n");      // no Kilowatch
        d.go(1500, 60, 4.0);
        is("amounts", hex(d.car.shows), hex(Wheel.RGB[c[4]]));
        d.car.wh[0] = 32760; d.car.wh[1] = 30000;
        d.go(3000, 60, 4.0);        // the motor's 16 bits go round
        is("round", hex(d.car.shows), hex(Wheel.RGB[c[4]]));

        java.util.Random r = new java.util.Random(1);       // a real drive goes up and down
        d = new Drive(s);
        d.car.log = log(10, 40, 3.0);
        for (int i = 0; i < 240; i++) d.go(60, 20 + r.nextInt(55), 1.6 + 3 * r.nextDouble());
        System.out.println("  4 hours of uneven driving: " + d.car.writes + " writes");
        if (d.car.writes > 60) throw new AssertionError("too many");
        is("none without enough of a log", Kilowatch.usual(log(1, 20, 3)), Double.NaN);
        is("nor from another format", Kilowatch.usual("a,b,c\n{\"x\":1}\n,,,,,,,,,,,,,\n"), Double.NaN);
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
        wheel(); speed(); modes(); efficiency();
        System.out.println(checks + " checks passed");
    }
}
