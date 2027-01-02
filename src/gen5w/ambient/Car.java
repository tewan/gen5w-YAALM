// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/** What the engine needs of the car. RealCar is the car; the tests have one of their own. */
interface Car {
    /** the light as it reports itself: {rgb, drive-mode color 1 off or 2 on, brightness 1 to 11, dimmed in the
        dark 1 off or 2 on}; null without an answer */
    int[] light();
    /** both lights of a car that has two. How many settings of the car it changed */
    int color(int rgb) throws Exception;
    /** what the car is, as in Paint */
    String product();
    /**
     * The lower light of a car that has one (Ioniq 6): {1 one color for both or 2 two, brightness by speed 1 off or 2 on, red, green,
     * blue}. Null for a car without it, or before it says so.
     */
    int[] lower();
    /** one color for both, and no brightness by speed; now is what lower() said. How many settings it changed */
    int takeLower(int[] now) throws Exception;
    void giveLowerBack(int[] own) throws Exception;
    /** the car's "ambient color follows the drive mode", which hides every other color */
    void driveModeColor(boolean on) throws Exception;

    /** 1 is off, 2 to 11 the car's levels 1 to 10 */
    void brightness(int raw) throws Exception;
    void dimInDark(boolean on) throws Exception;

    /** the head unit's clock */
    long clock();

    /** km/h, -1 not known */
    double speed();
    /** what the system service told of the drive mode since the last time: when and its number (DriveMode) */
    java.util.List<long[]> driveModes();
    /** what keepDriveMode kept, null for none */
    String keptDriveMode();
    void keepDriveMode(String s) throws Exception;
    /** the name of the picture the car took for its drive mode popup at that time or after. It takes a few seconds to find:
     *  null until then, and empty for none */
    String drivePopup(long since);
    /** the drive mode as the body service numbers it, -1 not known */
    int driveMode();
    /** the number the cluster tells for its sign, -1 for none. It has the offset set in the car added (Offset) */
    int sign();
    /** the car's code for that offset, -1 not readable */
    int offsetCode();
    /** 1 the car shows miles, 0 kilometers, -1 not known */
    int miles();
    /** 1 ready to drive, 0 not, -1 not known */
    int ready();
    double odometerKm();
    /** the average efficiency the cluster shows, in mi/kWh; NaN for none */
    double clusterAverage();
    /** what the car calls the average of the drive, in mi/kWh; NaN for none. See DriveAverage */
    double driveAverage();
    /** see EfficiencyMode.add */
    int[] energy();
    String kilowatchLog();

    /** the owner's own light, kept until it is put back */
    String kept();
    void keep(String s) throws Exception;
    /** what Offset has found */
    String offset();
    void keepOffset(String s) throws Exception;
    /** fills in rows of the package's own on its page: key, value, key, value. False: not now, NEMESIS is busy with it */
    boolean page(String... values);
    void log(String s);
}
