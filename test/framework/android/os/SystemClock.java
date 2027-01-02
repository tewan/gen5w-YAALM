// SPDX-License-Identifier: GPL-3.0-or-later
// A stand-in for the head unit, for DrivePulsesTest: only what DrivePulses needs, behaving as Android 4.4 does.
package android.os;

public final class SystemClock { public static long now = 50000; public static long elapsedRealtime() { return now; } }
