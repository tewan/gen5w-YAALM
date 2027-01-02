// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

/**
 * Which of YAALM's modes goes with the car's drive mode, where the owner wants that. The system service numbers it in two ways:
 *   an EV6 (2022, US) says a mode only as it is chosen, and 0 one or two tenths of a second later:
 *     1 Normal, 2 Eco, 3 Sport, 6 Snow, whose popup has the picture named custom
 *   an Elantra N keeps the number (known from DVWburner's Gen5WLauncher): 0 Normal, 1 Sport, 2 Eco, 4 and 13 Custom, 6 N
 * 15 is no answer. So a 0 soon after another number tells which kind of car it is.
 * For a number that isn't here, the picture that the car takes for its popup has the mode in its name.
 * A car of the first kind doesn't say its mode at a start. By the EV6's manual that is Eco where it was Eco, and Normal after any other.
 * The body service has numbers of its own, 1 Normal, 2 Sport, 3 Eco, 4 Snow. An EV6 never says any: only for a car without the first.
 */
final class DriveMode {
    static final int NORMAL = 1, SPORT = 2, ECO = 3, SNOW = 4, N = 5, CUSTOM = 6, OTHER = 7;
    private static final String[] NAMES = {"", "Normal", "Sport", "Eco", "Snow", "N", "Custom", "Another drive mode"};
    private static final String[] KEYS = {"", "drive_normal", "drive_sport", "drive_eco", "drive_snow", "drive_n", "drive_custom", "drive_other"};
    /** the button goes through the modes one by one: only one that is kept this long counts */
    static final long KEPT_MS = 1500;
    /** a 0 within this after another number is the button let go */
    static final long PULSE_MS = 1000;

    private int now = -1, next = -1, body = -1;
    private long since, pulseAt = -1;
    private int pulse;
    private boolean told, gt, pulses, guessed;
    /** the special ones this car has been in: 1 N, 2 Custom, 4 another. Only those have a row on the page */
    int seen;

    private static int ofPulse(int n) { return n == 1 ? NORMAL : n == 2 ? ECO : n == 3 ? SPORT : n == 4 || n == 6 ? SNOW : OTHER; }

    private static int ofKept(int n) {
        return n == 0 ? NORMAL : n == 1 ? SPORT : n == 2 ? ECO : n == 6 ? N : n == 4 || n == 13 ? CUSTOM : n < 0 || n == 15 ? -1 : OTHER;
    }

    /** of a name such as ECO, or of the car's picture for it, such as split_bg_mode_eco_n_sedan_ev. -1 for none */
    static int ofName(String name) {
        String s = name == null ? "" : name.trim().toUpperCase(java.util.Locale.US).replace("+", "PLUS").replaceAll("[ _-]+", "_");
        if (s.isEmpty() || s.matches("[0-9]+|NULL|NONE|INVALID|UNKNOWN|DEFAULT")) return -1;
        if (s.contains("SNOW")) return SNOW;
        if (s.contains("CUSTOM") || s.matches("MY_?DRIVE.*") || s.contains("INDIVIDUAL")) return CUSTOM;
        if (s.matches("N|(.*_)?N_?MODE(_.*)?")) return N;
        if (s.matches(".*SPORTS?_?PLUS.*")) return OTHER;
        return s.contains("SPORT") ? SPORT : s.matches("(.*_)?ECO.*") ? ECO : s.contains("NORMAL") || s.contains("COMFORT") || s.contains("COMPORT") ? NORMAL : OTHER;
    }

    /** a number from the system service, with its time. Whether it is a choice of the driver's */
    boolean hear(long t, int number) {
        if (number < 0 || number == 15) return false;
        told = true;
        if (number == 0) {
            if (pulseAt >= 0 && t - pulseAt <= PULSE_MS) {
                pulses = true;
                next = ofPulse(pulse);
                pulseAt = -1;
                return false;
            }
            if (pulses) return false;
        }
        pulse = number;
        pulseAt = number == 0 ? -1 : t;
        next = pulses ? ofPulse(number) : ofKept(number);
        since = t;
        return true;
    }

    /** for the next start: only a car that doesn't say it then needs it. null for nothing to keep */
    String keep() { return !pulses || now < 0 ? null : now == ECO ? "eco" : "normal"; }

    void load(String kept) {
        if (kept == null) return;
        pulses = told = guessed = true;
        now = next = kept.trim().equals("eco") ? ECO : NORMAL;
    }

    /** the car is switched on again */
    void restart() {
        if (!pulses || now < 0) return;
        load(keep());
        pulseAt = -1;
    }

    /** a number is heard and not let go yet: a 0 now belongs to it */
    boolean pulsing() { return pulseAt >= 0; }

    /** not a number known here: the popup's picture can tell */
    boolean odd() { return next == OTHER; }

    /** one is chosen and not kept for long enough yet */
    boolean pending() { return next != now; }

    /** the name of the popup's picture for what was heard last; null for none */
    void popup(String name) {
        int m = ofName(name);
        if (m < 0) return;
        gt = name.toUpperCase(java.util.Locale.US).contains("GT");
        next = m;
    }

    /** the body service's number, -1 not known. Whether the mode is another now */
    boolean update(long t, int fromBody) {
        int was = now;
        if (!told && fromBody > 0 && fromBody != body) {
            body = fromBody;
            next = fromBody > 4 ? OTHER : fromBody;
            since = t;
            if (now < 0) now = next;
        }
        if (next >= 0 && t - since >= KEPT_MS) {
            if (next != now) guessed = false;
            now = next;
        }
        if (now >= N) seen |= 1 << now - N;
        return now != was;
    }

    String name() { return now < 0 ? "Drive mode not known" : now == OTHER && gt ? "GT" : NAMES[now]; }

    /** as it must be since the start, not heard yet */
    boolean guessed() { return guessed; }

    boolean known() { return now >= 0; }

    /** the mode for it. Off stays off, whatever is driven */
    String mode(Settings s) {
        String picked = s.mode();
        return picked.equals("off") || now < 0 ? picked : s.get(KEYS[now], now == ECO || now == SNOW ? "efficiency" : "speed");
    }
}
