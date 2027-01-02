// SPDX-License-Identifier: GPL-3.0-or-later
// A stand-in for the head unit, for DrivePulsesTest: only what DrivePulses needs, behaving as Android 4.4 does.
package android.os;

public class Binder implements IBinder {
    private IInterface owner;
    private String descriptor;
    public void attachInterface(IInterface o, String d) { owner = o; descriptor = d; }
    /** as in Android 4.4: fails on a binder that attachInterface was never called for */
    @Override public IInterface queryLocalInterface(String d) { return descriptor.equals(d) ? owner : null; }
    @Override public boolean isBinderAlive() { return true; }
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException { return false; }
    @Override public final boolean transact(int code, Parcel data, Parcel reply, int flags) throws RemoteException { return onTransact(code, data, reply, flags); }

    /** how another process has it */
    public static IBinder far(final Binder b) {
        return new IBinder() {
            @Override public boolean transact(int code, Parcel data, Parcel reply, int flags) throws RemoteException { return b.transact(code, data, (flags & FLAG_ONEWAY) != 0 ? null : reply, flags); }
            @Override public boolean isBinderAlive() { return true; }
            @Override public IInterface queryLocalInterface(String d) { return null; }
        };
    }
}
