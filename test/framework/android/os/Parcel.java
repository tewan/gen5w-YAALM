// SPDX-License-Identifier: GPL-3.0-or-later
// A stand-in for the head unit, for DrivePulsesTest: only what DrivePulses needs, behaving as Android 4.4 does.
package android.os;

import java.util.ArrayDeque;

public final class Parcel {
    private final ArrayDeque<Object> q = new ArrayDeque<Object>();
    public static Parcel obtain() { return new Parcel(); }
    public void recycle() { q.clear(); }
    public void writeInterfaceToken(String s) { q.add(s); }
    public void enforceInterface(String s) { if (!s.equals(q.remove())) throw new SecurityException("wrong interface"); }
    public void writeStrongBinder(IBinder b) { q.add(b); }
    public IBinder readStrongBinder() { return (IBinder) q.remove(); }
    public void writeInt(int i) { q.add(i); }
    public int readInt() { return (Integer) q.remove(); }
    public void writeByte(byte b) { writeInt(b); }
    public byte readByte() { return (byte) readInt(); }
    public void writeNoException() { writeInt(0); }
    public void readException() { if (readInt() != 0) throw new IllegalStateException(); }
}
