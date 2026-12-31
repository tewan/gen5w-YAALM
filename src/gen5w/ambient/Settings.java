// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import java.util.HashMap;
import java.util.Map;

/** The owner's choices, from the file NEMESIS keeps them in: key=value lines. What each means is in pkg/NEMESIS.data. */
final class Settings {
    private final Map<String, String> v = new HashMap<String, String>();
    final String text;

    Settings(String text) {
        this.text = text == null ? "" : text;
        for (String l : this.text.split("\n")) {
            int eq = l.indexOf('=');
            if (eq > 0 && l.charAt(0) != '#') v.put(l.substring(0, eq).trim(), l.substring(eq + 1).trim());
        }
    }

    String get(String key, String otherwise) {
        String s = v.get(key);
        return s == null || s.isEmpty() ? otherwise : s;
    }

    double number(String key, double otherwise) {
        try {
            return Double.parseDouble(get(key, ""));
        } catch (NumberFormatException e) {
            return otherwise;
        }
    }

    long seconds(String key, long otherwise) { return Math.round(number(key, otherwise) * 1000); }

    /** a place on the wheel */
    int color(String key, int otherwise) {
        try {
            int i = Wheel.find(Integer.parseInt(get(key, "").replace("#", ""), 16));
            return i < 0 ? otherwise : i;
        } catch (NumberFormatException e) {
            return otherwise;
        }
    }

    String mode() { return get("mode", "off"); }
}
