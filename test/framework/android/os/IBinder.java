// SPDX-License-Identifier: GPL-3.0-or-later
// A stand-in for the head unit, for DrivePulsesTest: only what DrivePulses needs, behaving as Android 4.4 does.
package android.os;

public interface IBinder {
    int FIRST_CALL_TRANSACTION = 1, LAST_CALL_TRANSACTION = 0xffffff, INTERFACE_TRANSACTION = 0x5f4e5446, FLAG_ONEWAY = 1;
    boolean transact(int code, Parcel data, Parcel reply, int flags) throws RemoteException;
    boolean isBinderAlive();
    IInterface queryLocalInterface(String descriptor);
}
