// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import android.content.Intent;
import android.content.IntentFilter;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.SystemClock;

import java.lang.reflect.Method;

/**
 * The drive mode as the car's own settings app announces it to every app, by its name, with each change: what the car's popup
 * goes by. ccNC's popup gets its picture's name the same way, which is used where the first doesn't come. This only listens.
 * There is no app here that Android could hand its broadcasts to, so the activity manager is asked directly, as root may.
 */
final class DriveModeNews extends Binder {
    private static final String CAR = "com.hkmc.intent.action.DRIVE_MODE_CHANGED", CCNC = "SplitScreenViewDriveMode";
    private static final String RECEIVER = "android.content.IIntentReceiver", MANAGER = "android.app.IActivityManager";
    private static final long AGAIN_MS = 10000;

    private IBinder manager;
    private volatile int event;
    private long tried = -AGAIN_MS;
    private volatile String name;
    private volatile boolean byCar;
    private volatile String wrong = "";

    /** null: nothing heard yet */
    String name() {
        long now = SystemClock.elapsedRealtime();
        if (manager != null && manager.isBinderAlive() || now - tried < AGAIN_MS) return name;
        tried = now;
        manager = null;
        try {
            event = RealCar.number(RECEIVER, "performReceive", void.class, Intent.class, int.class, String.class, Bundle.class, boolean.class, boolean.class, int.class);
            Object me = Class.forName(RECEIVER + "$Stub").getMethod("asInterface", IBinder.class).invoke(null, this);
            IBinder b = RealCar.service("activity");
            IntentFilter f = new IntentFilter(CAR);
            f.addAction(CCNC);
            Method m = call("registerReceiver");
            Object[] args = new Object[m.getParameterTypes().length];       // without an app and a permission, for the first user
            for (int i = 0; i < args.length; i++) {
                Class<?> c = m.getParameterTypes()[i];
                args[i] = c == IntentFilter.class ? f : c == int.class ? 0 : c.getName().equals(RECEIVER) ? me : null;
            }
            Object last = m.invoke(activities(), args);
            manager = b;
            wrong = "";
            if (last != null) hear((Intent) last);          // one that was left for those who come later
        } catch (Throwable t) {
            wrong = " (" + (t.getCause() == null ? t : t.getCause()) + ")";
        }
        return name;
    }

    String told() { return name + wrong; }

    private static Object activities() throws Exception { return Class.forName("android.app.ActivityManagerNative").getMethod("getDefault").invoke(null); }

    private static Method call(String name) throws Exception {
        for (Method m : Class.forName(MANAGER).getMethods()) if (m.getName().equals(name)) return m;
        throw new NoSuchMethodException(name);
    }

    private void hear(Intent i) {
        try {
            boolean car = CAR.equals(i.getAction());
            if (!car && byCar) return;
            Bundle b = i.getExtras();
            Object v = b == null ? null : b.get(car ? "DriveMode" : "mDriveModeImg");
            if (v == null) {
                wrong = " (" + i.getAction() + " without it: " + (b == null ? "nothing" : b.keySet()) + ")";
                return;
            }
            byCar = car;
            name = String.valueOf(v);
        } catch (Throwable t) {
            wrong = " (" + t + ")";
        }
    }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (event == 0 || code != event) return super.onTransact(code, data, reply, flags);
        data.enforceInterface(RECEIVER);
        Intent i = data.readInt() != 0 ? Intent.CREATOR.createFromParcel(data) : null;
        int result = data.readInt();
        String text = data.readString();
        Bundle extras = data.readInt() != 0 ? Bundle.CREATOR.createFromParcel(data) : null;
        boolean ordered = data.readInt() != 0;
        if (i != null) hear(i);
        if (ordered) {          // the next one in line waits for this
            try {
                call("finishReceiver").invoke(activities(), this, result, text, extras, false);
            } catch (Throwable t) {
                wrong = " (" + t + ")";
            }
        }
        return true;
    }
}
