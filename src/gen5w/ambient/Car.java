// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/** What the engine needs of the car. RealCar is the car; the tests have one of their own. */
interface Car {
    /** the light as it reports itself: {rgb, drive-mode color 1 off or 2 on}; null without an answer */
    int[] light();
    void color(int rgb) throws Exception;
    /** the car's "ambient color follows the drive mode", which hides every other color */
    void driveModeColor(boolean on) throws Exception;

    /** km/h, -1 not known */
    double speed();
    /** the number on the sign the car shows, 0 for none */
    int limit();
    /** 1 the car shows miles, 0 kilometers, -1 not known */
    int miles();
    /** 1 ready to drive, 0 not, -1 not known */
    int ready();
    double odometerKm();
    /** see EfficiencyMode.add */
    int[] energy();
    String kilowatchLog();

    /** the owner's own light, kept until it is put back */
    String kept();
    void keep(String s) throws Exception;
    void log(String s);
}
