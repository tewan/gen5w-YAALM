// SPDX-License-Identifier: GPL-3.0-or-later
// A stand-in for the head unit, for DrivePulsesTest: only what DrivePulses needs, behaving as Android 4.4 does.
package com.hkmc.micom;

import android.os.*;

public interface ISystemService extends IInterface {
    void registerNModeListener(INModeListener l) throws RemoteException;
    DriveMode getIndividualDriveMode() throws RemoteException;

    abstract class Stub extends Binder implements ISystemService {
        public Stub() { attachInterface(this, "com.hkmc.micom.ISystemService"); }
        @Override public IBinder asBinder() { return this; }
        @Override protected boolean onTransact(int code, Parcel d, Parcel r, int flags) throws RemoteException {
            d.enforceInterface("com.hkmc.micom.ISystemService");
            if (code == 1) { registerNModeListener(INModeListener.Stub.asInterface(far((Binder) d.readStrongBinder()))); r.writeNoException(); }
            else { DriveMode m = getIndividualDriveMode(); r.writeNoException(); m.write(r); }
            return true;
        }
        public static ISystemService asInterface(final IBinder b) {
            IInterface i = b.queryLocalInterface("com.hkmc.micom.ISystemService");
            if (i instanceof ISystemService) return (ISystemService) i;
            return new ISystemService() {
                @Override public IBinder asBinder() { return b; }
                @Override public void registerNModeListener(INModeListener l) throws RemoteException {
                    Parcel d = Parcel.obtain(), r = Parcel.obtain();
                    d.writeInterfaceToken("com.hkmc.micom.ISystemService");
                    d.writeStrongBinder(l == null ? null : l.asBinder());
                    b.transact(1, d, r, 0);
                    r.readException();
                }
                @Override public DriveMode getIndividualDriveMode() throws RemoteException {
                    Parcel d = Parcel.obtain(), r = Parcel.obtain();
                    d.writeInterfaceToken("com.hkmc.micom.ISystemService");
                    b.transact(2, d, r, 0);
                    r.readException();
                    return r.readInt() == 0 ? null : DriveMode.CREATOR.createFromParcel(r);
                }
            };
        }
    }
}
