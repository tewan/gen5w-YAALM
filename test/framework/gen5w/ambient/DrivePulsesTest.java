// SPDX-License-Identifier: GPL-3.0-or-later
package gen5w.ambient;

import android.os.Binder;
import android.os.SystemClock;
import com.hkmc.micom.DriveMode;
import com.hkmc.micom.INModeListener;
import com.hkmc.micom.ISystemService;

import java.util.List;

/** That the listener gets registered with the car's service and hears it, through the same calls as on the head unit. */
public final class DrivePulsesTest {
    static INModeListener registered;
    static DriveMode mode(int n) { DriveMode m = new DriveMode(); m.mASDMode = 15; m.mIsValid = 1; m.mCurrentDrviceMode = (byte) n; return m; }

    public static void main(String[] a) throws Exception {
        RealCar.there = Binder.far(new ISystemService.Stub() {
            @Override public void registerNModeListener(INModeListener l) { registered = l; }
            @Override public DriveMode getIndividualDriveMode() { return mode(0); }
        });
        DrivePulses p = new DrivePulses();
        if (!p.take().isEmpty()) throw new AssertionError("something before anything");
        if (registered == null) throw new AssertionError("not registered: " + p.told());
        registered.onGForceDataReceived(null);
        registered.onIndividualDriveModeChanged(mode(2));
        SystemClock.now += 100;
        registered.onIndividualDriveModeChanged(mode(0));
        List<long[]> l = p.take();
        if (l.size() != 2 || l.get(0)[1] != 2 || l.get(1)[1] != 0 || l.get(1)[0] - l.get(0)[0] != 100) throw new AssertionError("heard something else: " + p.told());
        final DrivePulses q = p;
        long began = System.nanoTime();
        q.rest(60);
        if (System.nanoTime() - began < 50000000L) throw new AssertionError("no rest");
        new Thread() { @Override public void run() { try { Thread.sleep(50); registered.onIndividualDriveModeChanged(mode(1)); } catch (Exception e) { } } }.start();
        began = System.nanoTime();
        q.rest(5000);
        if (System.nanoTime() - began > 2000000000L || q.take().size() != 1) throw new AssertionError("not woken by the button");
        String line = "01-02 06:31:39.170 D/SystemService(  836): SYS_DRIVE_MODE_DATA_M_RESP: 0x0f 0x01 0x03 0x00 0x20 0x00 0xff 0xff";
        if (DrivePulses.inLog(line) != 3 || DrivePulses.inLog(line.replace("0x01", "0x00")) != -1 || DrivePulses.inLog("01-02 06:31:39.170 D/SystemService(  836): else") != -1) throw new AssertionError("the log's line");
        System.out.println("the drive mode listener is registered and hears: " + p.told());
    }
}
