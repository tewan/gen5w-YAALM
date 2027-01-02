// SPDX-License-Identifier: GPL-3.0-or-later
// How the light is called is known from Gen5W Light Studio (github.com/DeFlight/gen5w-light-studio, MIT) and Ambient+
// (github.com/b1asa/ambient-plus); the energy readings from Kilowatch (github.com/zpoon/gen5w-kilowatch).
package gen5w.ambient;

import android.os.IBinder;
import android.os.Parcel;
import android.os.SystemClock;

import dalvik.system.PathClassLoader;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * The car's own services on the head unit. Every call is looked up by name on the unit and its arguments checked, so other
 * software that numbers them differently can't make this send something else. Sent are only the ambient light's settings.
 */
final class RealCar implements Car {
    private static final String LIGHT = "com.hkmc.micom.system", LIGHT_IF = "com.hkmc.micom.ISystemService";
    /** a service that isn't there, or failed, is looked for again only after this */
    private static final long REST_MS = 10000;

    private final File kept, offset, driveKept;
    private final int askLight, setConfig, setColor;
    private final Source speed = new Source("tm_hscan_service", "com.hkmc.telematics.hscan.tm_interface.ITM_HSCANService$Stub",
            "/system/framework/com.hkmc.ext.hcan.jar", "getCarSpeed", new Class<?>[] { byte.class }, (byte) 0);
    private final SpeedSign sign = new SpeedSign();
    private final Hev hev = new Hev();

    RealCar(File dir) throws Exception {
        kept = new File(dir, "saved");
        offset = new File(dir, "offset");
        driveKept = new File(dir, "drivemode");
        while (find(LIGHT) == null) Thread.sleep(2000);       // the car's services come up after Android
        askLight = number(LIGHT_IF, "requestSMLStatus", void.class);
        setConfig = number(LIGHT_IF, "setSMLConfiguration", void.class, int.class, int.class);
        setColor = number(LIGHT_IF, "setSMLRGB", void.class, byte[].class, byte[].class, byte[].class);
    }

    // ---- services ----
    static IBinder find(String name) throws Exception {
        return (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, name);
    }

    static IBinder service(String name) throws Exception {
        IBinder b = find(name);
        if (b == null) throw new IOException("no " + name);
        return b;
    }

    /** a call's number on this unit, once the method is what it's taken for */
    static int number(String itf, String name, Class<?> returns, Class<?>... args) throws Exception {
        if (Class.forName(itf).getMethod(name, args).getReturnType() != returns) throw new NoSuchMethodException(name + " is another call here");
        Field f = Class.forName(itf + "$Stub").getDeclaredField("TRANSACTION_" + name);
        f.setAccessible(true);
        return f.getInt(null);
    }

    private static void send(int call, Object... args) throws Exception {
        IBinder b = service(LIGHT);
        Parcel d = Parcel.obtain(), r = Parcel.obtain();
        try {
            d.writeInterfaceToken(LIGHT_IF);
            for (Object a : args) {
                if (a instanceof byte[]) d.writeByteArray((byte[]) a);
                else d.writeInt((Integer) a);
            }
            if (!b.transact(call, d, r, 0)) throw new IOException("the light service didn't take call " + call);
            r.readException();
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    private static final class Source {
        final String service, stub, jar, method;
        final Class<?>[] types;
        final Object[] args;
        Object proxy;
        Method call;
        long restUntil;

        Source(String service, String stub, String jar, String method, Class<?>[] types, Object... args) {
            this.service = service; this.stub = stub; this.jar = jar; this.method = method; this.types = types; this.args = args;
        }

        Number read() {
            long now = SystemClock.elapsedRealtime();
            if (now < restUntil) return null;
            try {
                if (proxy == null) {
                    IBinder b = service(service);
                    Class<?> c;
                    try {
                        c = Class.forName(stub);
                    } catch (ClassNotFoundException e) {
                        c = Class.forName(stub, true, new PathClassLoader(jar, RealCar.class.getClassLoader()));
                    }
                    call = c.getMethod(method, types);
                    call.setAccessible(true);
                    proxy = c.getMethod("asInterface", IBinder.class).invoke(null, b);
                }
                return (Number) call.invoke(proxy, args);
            } catch (Throwable t) {
                proxy = null;
                restUntil = now + REST_MS;
                return null;
            }
        }
    }

    /** the car's EV service: getHEVStatus(number), the numbers by their names */
    private static final class Hev {
        private Object proxy;
        private Method status;
        private Class<?> flags;
        private long restUntil;

        /** -1 for none */
        int read(String flag) {
            long now = SystemClock.elapsedRealtime();
            if (now < restUntil) return -1;
            try {
                if (proxy == null) {
                    IBinder b = service((String) Class.forName("com.hkmc.Service").getField("HEV_SERVICE").get(null));
                    status = Class.forName("com.hkmc.hev.IHEVService").getMethod("getHEVStatus", int.class);
                    flags = Class.forName("com.hkmc.hev.HEVManager$HEVFlag");
                    proxy = Class.forName("com.hkmc.hev.IHEVService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
                }
                Field f;
                try {
                    f = flags.getField(flag);
                } catch (NoSuchFieldException e) {
                    return -1;
                }
                return (Integer) status.invoke(proxy, f.getInt(null));
            } catch (Throwable t) {
                proxy = null;
                restUntil = now + REST_MS;
                return -1;
            }
        }
    }

    // ---- the light ----
    /** asked for, the light says what it shows in the system log: red, green, blue (two bytes each), brightness, dimmed, drive mode */
    @Override public int[] light() {
        try {
            String before = lastReply();
            send(askLight);
            for (int i = 0; i < 4; i++) {
                Thread.sleep(400);
                String r = lastReply();
                if (r == null || r.equals(before)) continue;
                String[] f = r.substring(r.indexOf(REPLY) + REPLY.length()).trim().split("\\s+");
                if (f.length < 9) return null;
                int[] v = new int[9];
                for (int k = 0; k < 9; k++) v[k] = Integer.parseInt(f[k].replace("0x", ""), 16) & 255;
                return new int[] { v[0] << 24 | v[1] << 16 | v[3] << 8 | v[5], v[8], v[6], v[7] };
            }
        } catch (Exception e) {
            log("the light can't be asked: " + e);
        }
        return null;
    }

    private static final String REPLY = "SYS_SML_STATUS_M_RESP:";

    /** the whole line, with its time: that tells a new one from an old one */
    private static String lastReply() throws Exception {
        String last = null;
        Process p = new ProcessBuilder("/system/bin/logcat", "-d", "-v", "time", "-b", "system", "-b", "main", "-s", "SystemService:D")
                .redirectErrorStream(true).start();
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
            for (String l; (l = in.readLine()) != null; ) if (l.contains(REPLY + " 0x")) last = l;
            p.waitFor();
        } finally {
            p.destroy();
        }
        return last;
    }

    @Override public int color(int rgb) throws Exception {
        byte top = (byte) (rgb >> 24);      // 0 for the wheel's colors; the car marks some presets of its own with 1
        send(setColor, new byte[] { top, (byte) (rgb >> 16) }, new byte[] { top, (byte) (rgb >> 8) }, new byte[] { top, (byte) rgb });
        if (!two) return 1;
        int mark = (rgb >> 24) << 8;        // the presets' values are 256 higher; the car, too, sends both lights theirs
        usm(setLower, 2, (rgb >> 16 & 255) + mark, (rgb >> 8 & 255) + mark, (rgb & 255) + mark);
        return 2;
    }

    @Override public String product() {
        try {
            return (String) Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, "ro.build.product");
        } catch (Exception e) {
            return "";
        }
    }

    // ---- the lower light: settings of the car, known from Light Studio and Ambient+ ----
    private boolean two, asked;
    private int setLower, setColors, setBySpeed, getMode, getColors, getBySpeed, getRed, getGreen, getBlue;
    private String lowerSaid = "not asked";

    private static int usm(int call, int... with) throws Exception {
        Parcel d = Parcel.obtain(), r = Parcel.obtain();
        try {
            d.writeInterfaceToken(USM_IF);
            for (int v : with) d.writeInt(v);
            if (!service(USM).transact(call, d, r, 0)) throw new IOException("the car's settings didn't take call " + call);
            r.readException();
            return r.dataAvail() < 4 ? 0 : r.readInt();
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    @Override public int[] lower() {
        try {
            if (!asked) {
                Class<?> i = int.class;
                setLower = number(USM_IF, "setDualLightALL", void.class, i, i, i, i);
                setColors = number(USM_IF, "setDualLight_Color", void.class, i);
                setBySpeed = number(USM_IF, "setDualLight_Speed", void.class, i);
                getMode = number(USM_IF, "getDualLight_Mode", i);
                getColors = number(USM_IF, "getDualLight_Color", i);
                getBySpeed = number(USM_IF, "getDualLight_Speed", i);
                getRed = number(USM_IF, "getDualLight_BottomRed", i);
                getGreen = number(USM_IF, "getDualLight_BottomGreen", i);
                getBlue = number(USM_IF, "getDualLight_BottomBlue", i);
                asked = true;
            }
            int mode = usm(getMode), colors = usm(getColors);
            lowerSaid = "mode " + mode + ", colors " + colors;
            if (mode <= 0 && colors <= 0) return null;      // an EV6 says 0 and 0
            int[] l = { colors, usm(getBySpeed), usm(getRed), usm(getGreen), usm(getBlue) };
            lowerSaid += ", by speed " + l[1] + ", " + l[2] + " " + l[3] + " " + l[4];
            return l;
        } catch (Throwable t) {
            lowerSaid = String.valueOf(t);
            return null;
        }
    }

    @Override public int takeLower(int[] now) throws Exception {
        int n = 0;
        if (now[1] == 2) { usm(setBySpeed, 1); n++; }
        if (now[0] != 1) { usm(setColors, 1); n++; }
        two = true;
        return n;
    }

    @Override public void giveLowerBack(int[] o) throws Exception {
        two = false;
        if (!asked && lower() == null && !asked) throw new IOException("the lower light can't be told: " + lowerSaid);
        if (o[2] > 0 || o[3] > 0 || o[4] > 0) usm(setLower, 2, o[2], o[3], o[4]);
        if (o[0] > 0) usm(setColors, o[0]);
        if (o[1] > 0) usm(setBySpeed, o[1]);
    }

    @Override public void driveModeColor(boolean on) throws Exception { send(setConfig, 9, on ? 2 : 1); }

    @Override public void brightness(int raw) throws Exception { send(setConfig, 5, raw); }

    @Override public void dimInDark(boolean on) throws Exception { send(setConfig, 8, on ? 2 : 1); }

    // ---- readings ----
    @Override public long clock() { return System.currentTimeMillis(); }

    @Override public double speed() {
        Number n = speed.read();
        double v = n == null ? -1 : n.doubleValue();
        return v >= 0 && v <= 400 ? v : -1;
    }

    private DriveModeListener driveMode;

    @Override public int driveMode() {
        if (driveMode == null) driveMode = new DriveModeListener();
        return driveMode.mode();
    }

    private final DrivePulses pulses = new DrivePulses();

    @Override public java.util.List<long[]> driveModes() { return pulses.take(); }

    /** when a line of logcat -v time was written, -1 for another kind of line */
    static long logTime(String line) {
        if (line.length() < 18) return -1;
        java.util.Date d = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", java.util.Locale.US)
                .parse(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) + "-" + line.substring(0, 18), new java.text.ParsePosition(0));
        return d == null ? -1 : d.getTime();
    }

    private static final String PICTURE = "status.mDriveModeImg";

    private volatile String picture;
    private volatile long pictureOf = -1;

    /** Reading the system's log takes seconds while driving, so nothing waits for it. */
    @Override public String drivePopup(final long since) {
        if (since != pictureOf) {
            pictureOf = since;
            picture = null;
            Thread t = new Thread() {
                @Override public void run() {
                    String p = findPicture(since);
                    if (since == pictureOf) picture = p == null ? "" : p;
                }
            };
            t.setDaemon(true);
            t.start();
        }
        return picture;
    }

    /** waits so long, or until the car reports a drive mode */
    void rest(long ms) throws InterruptedException { pulses.rest(ms); }

    /** the right part of the screen writes it to the system's log */
    private String findPicture(long since) {
        String last = null;
        try {
            long from = System.currentTimeMillis() - (SystemClock.elapsedRealtime() - since) - 300;
            Process p = new ProcessBuilder("/system/bin/logcat", "-d", "-v", "time", "-b", "system", "-b", "main", "-s", "SplitScreenViewDriveMode:D").redirectErrorStream(true).start();
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
                for (String l; (l = in.readLine()) != null; ) {
                    int at = l.indexOf(PICTURE);
                    if (at >= 18 && logTime(l) >= from) last = l.substring(at + PICTURE.length()).trim();
                }
                p.waitFor();
            } finally {
                p.destroy();
            }
        } catch (Exception e) {
            log("the drive mode popup can't be read: " + e);
        }
        return last;
    }

    @Override public int sign() { return sign.number(); }

    private static final String USM = "com.hkmc.micom.usm", USM_IF = "com.hkmc.usm.IUSMService";
    private int askOffset;
    private long offsetRestUntil;
    private String offsetWrong = "";

    /** as ccNC (github.com/JacobPantuso/ccnc-gen5w) reads it, by the same name */
    @Override public int offsetCode() {
        long now = SystemClock.elapsedRealtime();
        if (now < offsetRestUntil) return -1;
        Parcel d = Parcel.obtain(), r = Parcel.obtain();
        try {
            if (askOffset == 0) askOffset = number(USM_IF, "getAssistance_SpeedLimitOffset", int.class);
            d.writeInterfaceToken(USM_IF);
            if (!service(USM).transact(askOffset, d, r, 0)) throw new IOException("not answered");
            r.readException();
            offsetWrong = "";
            return r.readInt();
        } catch (Throwable t) {
            offsetWrong = " (" + t + ")";
            offsetRestUntil = now + REST_MS;
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    @Override public int miles() {
        int u = hev.read("TRIP_UNIT");
        return u == 2 ? 1 : u == 1 ? 0 : -1;
    }

    @Override public int ready() {
        int r = hev.read("EV_RDY");
        return r == 0 || r == 1 ? r : -1;
    }

    @Override public double odometerKm() {
        int o = hev.read("ODOMETER");
        return o > 0 && o < 20000000 ? o / 10.0 : -1;
    }

    /** AVG_FCI in tenths, 1023 for none; its unit 2 mi/kWh (seen on US EV6s), 1 kWh/100 km, 3 km/kWh (taken over from Ambient+) */
    @Override public double clusterAverage() { return average("AVG_FCI"); }

    @Override public double driveAverage() { return average("AVG_FCL_DRIVE_INFO"); }

    private double average(String flag) {
        int u = hev.read("AVG_FCU"), v = hev.read(flag);
        if (v <= 0 || v >= 1000) return Double.NaN;
        double x = v / 10.0;
        if (u < 0) u = miles() == 1 ? 2 : 1;        // the unit has another name on this unit's software
        return u == 2 ? x : u == 1 ? Levels.other(x) : u == 3 ? x / EfficiencyMode.KM_PER_MILE : Double.NaN;
    }

    @Override public int[] energy() {
        int m1 = hev.read("MCU_MG1MOTPOWER_WH"), m2 = hev.read("MCU_MG2MOTPOWER_WH"), c = hev.read("DATC_CLMTPWRSUM_W"),
            e = hev.read("LDC_LOADPWRSUMVAL"), h = hev.read("XEV_BATHEATPWRSUM_WH"), b = hev.read("DATC_BATTERYPOWSUM_WH");
        if (!count(c) || !count(e) || !count(m1) && !count(m2)) return null;
        return new int[] { count(m1) ? m1 : 0, count(m2) ? m2 : 0, c, e * 10, (h >= 0 && h <= 254 ? h * 100 : 0) + (count(b) ? b : 0) };
    }

    private static boolean count(int v) { return v >= 0 && v <= 65534; }

    /** for the report */
    String raw() {
        int[] e = energy();
        return "speed " + speed() + " km/h, sign " + sign() + ", offset code " + offsetCode() + offsetWrong + ", miles " + miles()
                + ", ready " + ready() + ", odometer known " + (odometerKm() > 0) + ", energy " + java.util.Arrays.toString(e) + "\ncluster average " + hev.read("AVG_FCI") + " unit " + hev.read("AVG_FCU") + " digit " + hev.read("AVG_FCL_DIGIT")
                + ", drive " + hev.read("AVG_FCL_DRIVE_INFO") + " digit " + hev.read("DRIVE_INFO_DIGIT") + " reset " + hev.read("AVG_FCL_DRIVE_INFO_RESET")
                + ", battery " + hev.read("XEV_BATPWRSUM_KWH") + ", term " + hev.read("TERM_AVG_FCI") + "\nproduct " + product() + ", drive mode " + pulses.told() + ", body " + (driveMode == null ? "not asked" : driveMode.told()) + ", lower light: " + lowerSaid + "\nsign frame " + sign.frame();
    }

    @Override public String kilowatchLog() { return read(new File(Kilowatch.LOG)); }

    // ---- files ----
    @Override public String kept() { return read(kept); }

    @Override public void keep(String s) throws Exception { put(kept, s); }

    @Override public String offset() { return read(offset); }

    @Override public void keepOffset(String s) throws Exception { put(offset, s); }

    @Override public String keptDriveMode() { return read(driveKept); }

    @Override public void keepDriveMode(String s) throws Exception { put(driveKept, s); }

    private static void put(File f, String s) throws IOException {
        if (s == null) {
            if (f.exists() && !f.delete()) throw new IOException("can't delete " + f);
            return;
        }
        File part = new File(f.getPath() + ".new");
        write(part, s, true);
        if (!part.renameTo(f)) throw new IOException("can't write " + f);
    }

    @Override public boolean page(String... values) {
        try {
            java.util.List<String> c = new java.util.ArrayList<String>(java.util.Arrays.asList("/system/xbin/nemesis", "setting", "set", "--quiet", "yaalm"));
            c.addAll(java.util.Arrays.asList(values));
            Process p = new ProcessBuilder(c).redirectErrorStream(true).start();
            p.getOutputStream().close();
            while (p.getInputStream().read() >= 0) { }
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    static void write(File f, String s, boolean sync) throws IOException {
        FileOutputStream o = new FileOutputStream(f);
        try {
            o.write(s.getBytes("UTF-8"));
            if (sync) o.getFD().sync();
        } finally {
            o.close();
        }
    }

    /** null without the file */
    static String read(File f) {
        try {
            InputStream in = new FileInputStream(f);
            try {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
                return b.toString("UTF-8");
            } finally {
                in.close();
            }
        } catch (IOException e) {
            return null;
        }
    }

    @Override public void log(String s) { System.out.println(new SimpleDateFormat("MM-dd HH:mm:ss").format(new Date()) + " " + s); }
}
