// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import java.util.ArrayList;
import java.util.List;

/**
 * The 64 colors a Kia's ambient light takes, in the order of the car's own color wheel (it runs round: the last is next
 * to the first). The light ignores any other color, so everything here ends in one of these.
 */
final class Wheel {
    static final int[] RGB = {
        0x1043f4, 0x102ef2, 0x1020ef, 0x211cef, 0x2f1cef, 0x401cef, 0x521cef, 0x641cef,
        0x781cef, 0x881def, 0x9b21ef, 0xa923ef, 0xb723ea, 0xc121e0, 0xcc1fd2, 0xd51bc0,
        0xdd17ae, 0xe41399, 0xeb0e99, 0xef0a74, 0xf60660, 0xfa0451, 0xfe0145, 0xff321d,
        0xff4423, 0xff5027, 0xff6930, 0xff7835, 0xff8f3e, 0xffa646, 0xffc358, 0xffcd76,
        0xffda9e, 0xffe8c8, 0xfef3e6, 0xffffff, 0xf6fff6, 0xe9ffdd, 0xdcffbc, 0xcafc93,
        0xa6e25b, 0xa8f362, 0x95eb62, 0x84e562, 0x75df62, 0x68dd62, 0x5dde69, 0x51e176,
        0x47e785, 0x3eee98, 0x35f5a9, 0x2cfabd, 0x25facf, 0x1efae1, 0x19faed, 0x14faf9,
        0x10f4fc, 0x10e6fc, 0x10d2fc, 0x10bbfc, 0x10a3fc, 0x108afc, 0x106ffc, 0x1059f8 };

    private Wheel() { }

    /** the place of a color on the wheel, -1 if it isn't on it */
    static int find(int rgb) {
        for (int i = 0; i < 64; i++) if (RGB[i] == rgb) return i;
        return -1;
    }

    /** close to white: never a color in between, unless the owner picked it */
    static boolean pale(int i) {
        int c = RGB[i];
        return Math.min(c >> 16 & 255, Math.min(c >> 8 & 255, c & 255)) > 130;
    }

    /** n colors from a to b, both included, evenly along the shorter way round the wheel */
    private static int[] walk(int a, int b, int n) {
        int d = ((b - a) % 64 + 64) % 64;
        if (d > 32) d -= 64;
        List<Integer> way = new ArrayList<Integer>();
        way.add(a);
        for (int k = 1; k < Math.abs(d); k++) {
            int i = ((a + (d > 0 ? k : -k)) % 64 + 64) % 64;
            if (!pale(i)) way.add(i);
        }
        way.add(b);
        int[] out = new int[n];
        for (int i = 0; i < n; i++) out[i] = way.get((int) Math.round(i * (way.size() - 1) / (double) (n - 1)));
        return out;
    }

    /** 3, 5 or 7 colors from low over middle to high */
    static int[] blend(int low, int mid, int high, int steps) {
        int half = (steps - 1) / 2;
        int[] a = walk(low, mid, half + 1), b = walk(mid, high, half + 1), out = new int[steps];
        System.arraycopy(a, 0, out, 0, half + 1);
        System.arraycopy(b, 0, out, half, half + 1);
        return out;
    }
}
