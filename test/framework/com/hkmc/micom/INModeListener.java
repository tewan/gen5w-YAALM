// SPDX-License-Identifier: GPL-3.0-or-later
// A stand-in for the head unit, for DrivePulsesTest: only what DrivePulses needs, behaving as Android 4.4 does.
package com.hkmc.micom;

import android.os.*;

public interface INModeListener extends IInterface {
    void onGForceDataReceived(byte[] b) throws RemoteException;
    void onIndividualDriveModeChanged(DriveMode m) throws RemoteException;

    abstract class Stub extends Binder implements INModeListener {
        static final int TRANSACTION_onGForceDataReceived = 1, TRANSACTION_onIndividualDriveModeChanged = 2;
        public static INModeListener asInterface(final IBinder b) {
            IInterface i = b.queryLocalInterface("com.hkmc.micom.INModeListener");
            if (i instanceof INModeListener) return (INModeListener) i;
            return new INModeListener() {
                @Override public IBinder asBinder() { return b; }
                @Override public void onGForceDataReceived(byte[] x) throws RemoteException { send(1, null); }
                @Override public void onIndividualDriveModeChanged(DriveMode m) throws RemoteException { send(2, m); }
                private void send(int code, DriveMode m) throws RemoteException {
                    Parcel d = Parcel.obtain(), r = Parcel.obtain();
                    d.writeInterfaceToken("com.hkmc.micom.INModeListener");
                    if (m != null) m.write(d);
                    b.transact(code, d, r, 0);
                    r.readException();
                }
            };
        }
    }
}
