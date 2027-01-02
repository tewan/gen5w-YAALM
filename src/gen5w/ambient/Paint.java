// SPDX-License-Identifier: GPL-3.0-or-later
// The Hyundai colors and the list of Kias are known from Gen5W Light Studio (github.com/DeFlight/gen5w-light-studio, MIT) and
// Ambient+ (github.com/b1asa/ambient-plus).
package gen5w.ambient;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * What is sent for a place on the Wheel. A Kia takes the wheel's colors as they are. A Hyundai has 64 others, and six presets of
 * its own, which carry a mark (0x1000000); its light ignores a Kia's. So each place has the Hyundai color that looks most like it.
 */
final class Paint {
    static final int PRESET = 0x1000000;
    static final int[] HYUNDAI = {
        0x0003eff, 0x0003eff, 0x01900ff, 0x01900ff, 0x03700ff, 0x05100ff, 0x05100ff, 0x06d2aff,
        0x07d19ff, 0x08f00ff, 0x09c00ff, 0x0b000ff, 0x0c300fe, 0x0cd00fe, 0x0e800fe, 0x0ff00c3,
        0x0ff00c3, 0x0ff009e, 0x0ff009e, 0x0ff0075, 0x0fe005f, 0x0ff0048, 0x0ff0048, 0x0ff3017,
        0x0ff3c2a, 0x0ff4131, 0x0ff4131, 0x0ff896b, 0x0ffa06f, 0x0ffb16c, 0x0ffbf7b, 0x0fecf8a,
        0x0ffd893, 0x1f4e9df, 0x1f4e9df, 0x1e5f2fa, 0x1e5f2fa, 0x0e6feba, 0x0d2ffbc, 0x0d2ffbc,
        0x0d2ffbc, 0x0d2ffbc, 0x0affebf, 0x0affebf, 0x0affebf, 0x0affebf, 0x17ed715, 0x17ed715,
        0x17ed715, 0x077fec4, 0x077fec4, 0x03affc6, 0x03affc6, 0x00affeb, 0x00affeb, 0x00affeb,
        0x00affeb, 0x000d9f5, 0x000d9f5, 0x000b4ff, 0x000a1ff, 0x0008cff, 0x00073fe, 0x00063ff };

    private static final Set<String> KIAS = new HashSet<String>(Arrays.asList(("BDPE CKPE CKPE22 CKPE23 CVEV DE20EV DE22EV DE22HEV DE22PHEV "
            + "DEEVPBV DEPEHEV DEPEPHEV DL3 DL322 DL3HEV DL3HEV22 HMPE2 JAPE JAPE22 KA4 KA423 MQ4 MQ422 MQ422HEV MQ4HEV MQ4PHEV NQ5 NQ5HEV "
            + "NQ5PHEV ON ON22 ONPE SG225EV SG2EV SG2HEV SG2PHEV SK3 SK321 SK322 SK3EPE SK3EV SK3EV21 SK3EV22 SK3PE SP2 SP221 SP222 SP2PE "
            + "TAM TAM22 YGPE YGPEHEV").split(" ")));

    private final int[] rgb;
    final boolean kia;

    /** brand: the owner's choice, kia, hyundai or genesis, or anything else to go by product, such as CVEV.USA.0000.V015.012.260507 */
    Paint(String brand, String product) {
        kia = brand.equals("kia") || !brand.equals("hyundai") && !brand.equals("genesis") && kia(product);
        rgb = kia ? Wheel.RGB : HYUNDAI;
    }

    static boolean kia(String product) {
        String m = product == null ? "" : product.trim().toUpperCase(Locale.US);
        return KIAS.contains(m.indexOf('.') > 0 ? m.substring(0, m.indexOf('.')) : m);
    }

    /** by the car's code. What colors a Genesis takes isn't known: it gets a Hyundai's */
    static String brand(String product) {
        String m = product == null ? "" : product.trim().toUpperCase(Locale.US);
        return m.isEmpty() ? "Not known" : kia(m) ? "Kia" : m.matches("(IK|RG3|JK1|JX1|JW1|RS4).*") ? "Genesis" : "Hyundai";
    }

    /** whether two are the same to the eye; -1 is not known, and like nothing. The mark doesn't count: the light may leave it out */
    static boolean same(int a, int b) { return a >= 0 && b >= 0 && ((a ^ b) & 0xffffff) == 0; }

    int rgb(int place) { return rgb[place]; }

    /** the place of what the light shows, -1 for none. Of several with one color, one that the settings page offers */
    int find(int shows) {
        int at = -1;
        for (int i = 0; i < 64; i++) if (same(rgb[i], shows) && (at < 0 || ColorMode.in(ColorMode.ALL, i))) at = i;
        return at;
    }
}
