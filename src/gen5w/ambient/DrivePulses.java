// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.RemoteException;
import android.os.SystemClock;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Hears every drive mode the car reports to its system service, with the time. An EV6 reports a mode only for the tenth of a
 * second in which it is chosen, so looking now and then misses it. This only listens: nothing is sent to the car.
 */
final class DrivePulses extends Binder {
    private static final String SERVICE = "com.hkmc.micom.ISystemService", CALLBACK = "com.hkmc.micom.INModeListener", MODE = "com.hkmc.micom.DriveMode";
    private static final long AGAIN_MS = 10000;

    private final Binder token = new Binder();
    private final List<long[]> heard = new ArrayList<long[]>();
    private final Object lock = new Object();
    private IBinder car;
    private volatile int event;
    private long tried = -AGAIN_MS;
    private volatile String wrong = "not asked";
    private volatile int count, last = -1;
    private int failed;
    private volatile Process log;

    /** without a name of its own, Android's asInterface fails on a binder */
    DrivePulses() { attachInterface(null, CALLBACK); }

    /** those since the last time: when, in Android's running time, and its number */
    List<long[]> take() {
        listen();
        synchronized (lock) {
            List<long[]> l = new ArrayList<long[]>(heard);
            heard.clear();
            return l;
        }
    }

    /** so long, or until there is one */
    void rest(long ms) throws InterruptedException {
        synchronized (lock) { if (heard.isEmpty()) lock.wait(ms); }
    }

    String told() { return count + " heard" + (log == null ? "" : " in the system log") + ", last " + last + (wrong.isEmpty() ? "" : " (" + wrong + ")"); }

    private void listen() {
        long now = SystemClock.elapsedRealtime();
        if (car != null && car.isBinderAlive() || now - tried < AGAIN_MS) return;
        tried = now;
        car = null;
        try {
            Class<?> hears = Class.forName(CALLBACK);
            event = RealCar.number(CALLBACK, "onIndividualDriveModeChanged", void.class, Class.forName(MODE));
            IBinder b = RealCar.service("com.hkmc.micom.system");
            Object service = Class.forName(SERVICE + "$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            Object me = Class.forName(CALLBACK + "$Stub").getMethod("asInterface", IBinder.class).invoke(null, this);
            Method m = null;
            for (Method x : Class.forName(SERVICE).getMethods()) if (x.getName().equals("registerNModeListener")) m = x;
            if (m == null) throw new NoSuchMethodException("registerNModeListener");
            Class<?>[] p = m.getParameterTypes();
            Object[] args = new Object[p.length];
            for (int i = 0; i < p.length; i++) {
                if (p[i] != hears && p[i] != IBinder.class && p[i] != String.class) throw new NoSuchMethodException("registerNModeListener is another call here");
                args[i] = p[i] == hears ? me : p[i] == IBinder.class ? token : "yaalm";
            }
            if (Boolean.FALSE.equals(m.invoke(service, args))) throw new IllegalStateException("refused");
            car = b;
            wrong = "";
            failed = 0;
            if (log != null) { log.destroy(); log = null; }
            // a car that keeps its mode there: what it is now. 0 can be "nothing chosen just now" as well
            int v = of(Class.forName(SERVICE).getMethod("getIndividualDriveMode").invoke(service));
            if (v > 0) add(v);
        } catch (Throwable t) {
            wrong = String.valueOf(t.getCause() == null ? t : t.getCause());
            if (++failed >= 3 && log == null) follow();
        }
    }

    private static final String LINE = "SYS_DRIVE_MODE_DATA_M_RESP: ";

    /** where the service can't be listened to: it writes each report to the system's log as well */
    private void follow() {
        try {
            final Process p = new ProcessBuilder("/system/bin/logcat", "-v", "time", "-b", "system", "-b", "main", "-s", "SystemService:D").redirectErrorStream(true).start();
            log = p;
            final long began = System.currentTimeMillis();
            Thread t = new Thread() {
                @Override public void run() {
                    try {
                        BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
                        for (String l; (l = in.readLine()) != null; ) {
                            int v = inLog(l);
                            long at = v < 0 ? -1 : RealCar.logTime(l);
                            if (at >= began) add(v, SystemClock.elapsedRealtime() - Math.max(0, System.currentTimeMillis() - at));
                        }
                    } catch (Exception e) {
                        wrong = String.valueOf(e);
                    }
                    p.destroy();
                    if (log == p) log = null;
                }
            };
            t.setDaemon(true);
            t.start();
        } catch (Exception e) {
            wrong = String.valueOf(e);
        }
    }

    /** the number in such a line: the third, where the second says that it is valid. -1 for another line */
    static int inLog(String line) {
        int i = line.indexOf(LINE);
        if (i < 0) return -1;
        String[] f = line.substring(i + LINE.length()).trim().split("\\s+");
        try {
            return f.length < 3 || Integer.decode(f[1]) == 0 ? -1 : Integer.decode(f[2]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static int of(Object mode) throws Exception {
        if (mode == null || mode.getClass().getField("mIsValid").getByte(mode) == 0) return -1;
        return mode.getClass().getField("mCurrentDrviceMode").getByte(mode) & 0xff;        // spelled so
    }

    private void add(int v) { add(v, SystemClock.elapsedRealtime()); }

    private void add(int v, long at) {
        last = v;
        count++;
        synchronized (lock) {
            heard.add(new long[] { at, v });
            if (heard.size() > 100) heard.remove(0);
            lock.notifyAll();
        }
    }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code < FIRST_CALL_TRANSACTION || code > LAST_CALL_TRANSACTION) return super.onTransact(code, data, reply, flags);
        if (event != 0 && code == event) {
            try {
                data.enforceInterface(CALLBACK);
                int v = data.readInt() == 0 ? -1 : of(((Parcelable.Creator<?>) Class.forName(MODE).getField("CREATOR").get(null)).createFromParcel(data));
                if (v >= 0) add(v);
            } catch (Exception e) {
                wrong = String.valueOf(e);
            }
        }
        if (reply != null && (flags & FLAG_ONEWAY) == 0) reply.writeNoException();       // the service's other news, all without an answer
        return true;
    }
}
