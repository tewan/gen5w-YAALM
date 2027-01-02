// SPDX-License-Identifier: GPL-3.0-or-later
// A stand-in for the head unit, for DrivePulsesTest: only what DrivePulses needs, behaving as Android 4.4 does.
package com.hkmc.micom;

import android.os.Parcel;
import android.os.Parcelable;

public class DriveMode implements Parcelable {
    public byte mASDMode, mIsValid, mCurrentDrviceMode;
    public static final Creator<DriveMode> CREATOR = new Creator<DriveMode>() {
        @Override public DriveMode createFromParcel(Parcel p) {
            DriveMode m = new DriveMode();
            m.mASDMode = p.readByte(); m.mIsValid = p.readByte(); m.mCurrentDrviceMode = p.readByte();
            return m;
        }
    };
    public void write(Parcel p) { p.writeInt(1); p.writeByte(mASDMode); p.writeByte(mIsValid); p.writeByte(mCurrentDrviceMode); }
}
