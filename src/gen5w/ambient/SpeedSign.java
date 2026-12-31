// SPDX-License-Identifier: GPL-3.0-or-later
// From Ambient+ (github.com/b1asa/ambient-plus, SpeedSign.java), Copyright (C) 2026 Ambient+ contributors. Shortened.
package gen5w.ambient;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.SystemClock;

/**
 * The speed limit the car shows on its cluster. No service of the car's can be asked for it, but the cluster keeps telling
 * the head unit what its sign shows, and the car's raw data service passes that on to whoever registers. This only listens.
 */
final class SpeedSign extends Binder {
    private static final String SERVICE = "com.hkmc.micom.IMicomDataService", CALLBACK = "com.hkmc.micom.IMicomDataCallback";
    /** the cluster's frames, and of those the one with the sign, by its two numbers; where in it the sign is */
    private static final byte CLUSTER = (byte) 0x8f, FRAME_HIGH = (byte) 0x8d, FRAME_LOW = 0x2d;
    private static final int SIGN = 14;
    /** the cluster repeats the frame several times a second: one this old says nothing any more */
    private static final long STALE_MS = 10000, AGAIN_MS = 10000;

    private IBinder car;
    private int register, event;
    private long tried = -AGAIN_MS;
    private volatile byte[] frame;
    private volatile long heard;
    private String wrong = "";

    /** -1: none */
    int number() {
        listen();
        byte[] f = frame;
        if (f == null || f.length <= SIGN || SystemClock.elapsedRealtime() - heard > STALE_MS) return -1;
        int v = f[SIGN] & 0xff;
        return v <= 170 && v % 5 == 0 ? v : -1;     // signs are in fives, whatever the unit
    }

    /** for the report: the whole frame */
    String frame() {
        byte[] f = frame;
        if (f == null) return wrong.isEmpty() ? "none" : wrong;
        StringBuilder b = new StringBuilder();
        for (byte x : f) b.append(String.format("%02x", x & 255));
        return b.toString();
    }

    private void listen() {
        long now = SystemClock.elapsedRealtime();
        if (car != null && car.isBinderAlive() || now - tried < AGAIN_MS) return;
        tried = now;
        car = null;
        frame = null;
        try {
            Class<?> hears = Class.forName(CALLBACK);
            register = RealCar.number(SERVICE, "registerCallback", boolean.class, String.class, byte.class, hears);
            event = RealCar.number(CALLBACK, "onEvent", void.class, byte.class, byte.class, byte.class, byte[].class);
            IBinder b = RealCar.service((String) Class.forName("com.hkmc.Service").getField("MICOMDATA_SERVICE").get(null));
            Parcel data = Parcel.obtain(), reply = Parcel.obtain();
            try {
                data.writeInterfaceToken(SERVICE);
                data.writeString("simple-ambient");
                data.writeByte(CLUSTER);
                data.writeStrongBinder(this);
                if (!b.transact(register, data, reply, 0)) throw new IllegalStateException("not answered");
                reply.readException();
                if (reply.readInt() == 0) throw new IllegalStateException("refused");
            } finally {
                data.recycle();
                reply.recycle();
            }
            car = b;
            wrong = "";
        } catch (Throwable t) {
            wrong = String.valueOf(t);
        }
    }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (event == 0 || code != event) return super.onTransact(code, data, reply, flags);
        data.enforceInterface(CALLBACK);
        byte from = data.readByte(), high = data.readByte(), low = data.readByte();
        if (from == CLUSTER && high == FRAME_HIGH && low == FRAME_LOW) {
            byte[] f = data.createByteArray();
            if (f != null) {
                heard = SystemClock.elapsedRealtime();
                frame = f;
            }
        }
        if (reply != null) reply.writeNoException();
        return true;
    }
}
