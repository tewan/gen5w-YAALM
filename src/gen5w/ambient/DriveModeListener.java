// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.SystemClock;

/**
 * Hears the drive mode from the car's body service, which tells it to whoever registers, once at that and then with every
 * change. Its getDriveMode isn't called: that asks the car and can bring up the car's popup.
 */
final class DriveModeListener extends Binder {
    private static final String SERVICE = "com.hkmc.bcm.IBCMService", CALLBACK = "com.hkmc.bcm.IBCMListener";
    private static final long AGAIN_MS = 10000;

    private final Binder token = new Binder();
    private IBinder car;
    private volatile int event;
    private long tried = -AGAIN_MS;
    private volatile int mode = -1;
    private String wrong = "";

    int mode() {
        long now = SystemClock.elapsedRealtime();
        if (car != null && car.isBinderAlive() || now - tried < AGAIN_MS) return mode;
        tried = now;
        car = null;
        try {
            int register = RealCar.number(SERVICE, "registerBCMListener", void.class, Class.forName(CALLBACK), IBinder.class);
            event = RealCar.number(CALLBACK, "onDriveModeChanged", void.class, int.class);
            IBinder b = RealCar.service((String) Class.forName("com.hkmc.Service").getField("BCM_SERVICE").get(null));
            Parcel d = Parcel.obtain(), r = Parcel.obtain();
            try {
                d.writeInterfaceToken(SERVICE);
                d.writeStrongBinder(this);
                d.writeStrongBinder(token);
                if (!b.transact(register, d, r, 0)) throw new IllegalStateException("not answered");
                r.readException();
            } finally {
                d.recycle();
                r.recycle();
            }
            car = b;
            wrong = "";
        } catch (Throwable t) {
            wrong = " (" + t + ")";
        }
        return mode;
    }

    String told() { return mode + wrong; }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code < FIRST_CALL_TRANSACTION || code > LAST_CALL_TRANSACTION) return super.onTransact(code, data, reply, flags);
        if (event != 0 && code == event) {
            data.enforceInterface(CALLBACK);
            mode = data.readInt();
        }
        if (reply != null) reply.writeNoException();        // the service's other news, all without an answer
        return true;
    }
}
