// SPDX-License-Identifier: GPL-3.0-or-later
// A stand-in for the head unit, for DrivePulsesTest: only what DrivePulses needs, behaving as Android 4.4 does.
package gen5w.ambient;

import android.os.IBinder;
import java.lang.reflect.Field;

final class RealCar {
    static IBinder there;
    static IBinder service(String name) throws Exception { if (there == null) throw new Exception("no " + name); return there; }
    static int number(String itf, String name, Class<?> returns, Class<?>... args) throws Exception {
        if (Class.forName(itf).getMethod(name, args).getReturnType() != returns) throw new NoSuchMethodException(name);
        Field f = Class.forName(itf + "$Stub").getDeclaredField("TRANSACTION_" + name);
        f.setAccessible(true);
        return f.getInt(null);
    }
    static long logTime(String line) { return -1; }
}
