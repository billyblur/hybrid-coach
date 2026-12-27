package coach.daemon;

import android.os.IBinder;
import android.os.Parcel;
import coach.core.Sample;
import java.lang.reflect.Method;

/**
 * Asks the head unit's own services for readings. Only asks: nothing in here changes anything on the car.
 * HEV values are getHEVStatus(flag), the third call of com.hkmc.hev.IHEVService; the rest is the CAN service NDash also reads.
 */
final class Car {
    private static final String HEV = "com.hkmc.hev.IHEVService", CAN = "com.hkmc.telematics.hscan.tm_interface.ITM_HSCANService";
    private static final int SYSTEM_MODE = 0x06, MOTOR_USAGE = 0x05, SOC = 0x19, READY = 0x1a, TERM_FCI = 0x04, TERM_SYNC = 0x03, FCI_UNIT = 0x01;

    private static final String DATC = "com.hkmc.datc.IDATCService";
    private static final int CLIMATE_TEMP = 2, CLIMATE_FAN = 5, CLIMATE_AC = 9, CLIMATE_ON = 12;

    private Object cameras;
    private Method reverse, rearView, frontView;
    private long camerasRest;
    private Object gear;
    private Method inPark;
    private long gearRest;
    private Object climate;
    private Method climateStatus, climateUnit;
    private long climateRest;
    private IBinder hev;
    private Object can;
    private Method speed, pedal, accel, odometer, tank, small;
    private long hevRest, canRest;
    private int round;
    private final Sample kept = new Sample();
    private boolean litres;
    private int unitSaid = -2;

    private static IBinder service(String name) throws Exception {
        IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, name);
        if (b == null) throw new IllegalStateException("no " + name);
        return b;
    }

    private static Class<?> canClass(String name) throws Exception {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            return Class.forName(name, true, loader());
        }
    }

    private static ClassLoader loader;
    private static ClassLoader loader() throws Exception {
        if (loader == null) loader = (ClassLoader) Class.forName("dalvik.system.PathClassLoader").getConstructor(String.class, ClassLoader.class)
                .newInstance("/system/framework/com.hkmc.ext.hcan.jar", Car.class.getClassLoader());
        return loader;
    }

    private static Method method(Class<?> c, String name, Class<?>... types) {
        try {
            Method m = c.getMethod(name, types);
            m.setAccessible(true);
            return m;
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private int hevCall = 3;

    /** a call's number in this car's own software; the one from the car this was made on when it doesn't say */
    private static int number(String service, String call, int otherwise) {
        try {
            java.lang.reflect.Field f = Class.forName(service + "$Stub").getDeclaredField("TRANSACTION_" + call);
            f.setAccessible(true);
            return f.getInt(null);
        } catch (Exception e) {
            return otherwise;
        }
    }

    /** -1 when it can't be asked; services that aren't up yet are looked for again every 3 s */
    private int hev(int flag, long now) {
        if (now < hevRest) return -1;
        Parcel d = Parcel.obtain(), r = Parcel.obtain();
        try {
            if (hev == null) { hev = service("com.hkmc.micom.hev"); hevCall = number(HEV, "getHEVStatus", 3); }
            d.writeInterfaceToken(HEV);
            d.writeInt(flag);
            if (!hev.transact(hevCall, d, r, 0)) throw new IllegalStateException("unanswered");
            r.readException();
            return r.readInt();
        } catch (Exception e) {
            hev = null;
            hevRest = now + 3000;
            return -1;
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    private double can(Method m, Object... args) {
        if (can == null || m == null) return Double.NaN;
        try {
            return ((Number) m.invoke(can, args)).doubleValue();
        } catch (Exception e) {
            can = null;
            canRest = System.nanoTime() / 1000000 + 3000;
            return Double.NaN;
        }
    }

    private void findCan(long now) {
        if (can != null || now < canRest) return;
        try {
            IBinder b = service("tm_hscan_service");
            Class<?> c = canClass(CAN);
            Object o = canClass(CAN + "$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            speed = method(c, "getCarSpeed", byte.class);
            pedal = method(c, "getAccelPdlVal");
            accel = method(c, "getLongAccelVal");
            odometer = method(c, "getOdometer", byte.class);
            tank = method(c, "getFuelLevel");
            small = method(c, "getBatSoc");
            can = o;
        } catch (Exception e) {
            canRest = now + 3000;
        }
    }

    /** what the parking cameras' own service says, the one the head unit's status bar asks too: 1 in reverse, 2 a view is up without it, 0, or -1 */
    private int camera(long now) {
        if (now < camerasRest) return -1;
        try {
            if (cameras == null) {
                IBinder b = service("com.hkmc.micom.pgs");
                Class<?> c = Class.forName("com.hkmc.pgs.IPgsService");
                reverse = c.getMethod("isReverseStatus");
                rearView = c.getMethod("isDrivingRearViewOn");
                frontView = c.getMethod("isFrontViewOn");
                reverse.setAccessible(true); rearView.setAccessible(true); frontView.setAccessible(true);
                cameras = Class.forName("com.hkmc.pgs.IPgsService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            }
            if ((Boolean) reverse.invoke(cameras)) return 1;
            return (Boolean) rearView.invoke(cameras) || (Boolean) frontView.invoke(cameras) ? 2 : 0;
        } catch (Exception e) {
            cameras = null;
            camerasRest = now + 5000;
            return -1;
        }
    }

    /** 1 in Park, 0 in another gear, -1 when the car doesn't say */
    private int park(long now) {
        if (now < gearRest) return -1;
        try {
            if (gear == null) {
                IBinder b = service("com.hkmc.micom.system");
                inPark = Class.forName("com.hkmc.micom.ISystemService").getMethod("getGearPStatus");
                inPark.setAccessible(true);
                gear = Class.forName("com.hkmc.micom.ISystemService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            }
            int p = ((Number) inPark.invoke(gear)).intValue();
            return p == 0 || p == 1 ? p : -1;
        } catch (Exception e) {
            gear = null;
            gearRest = now + 5000;
            return -1;
        }
    }

    private Object micom, usm;
    private Method driveMode, clusterTheme, tail;
    private int night = -1, drive = -1;
    private java.lang.reflect.Field modeNow;
    private long micomRest, usmRest;
    private String lookSaid = "";

    /** which look the instrument screen has. It says so itself when one was picked; when it goes by the drive mode it says 15, and the mode tells */
    private int look(long now) {
        int theme = -1, mode = -1;
        if (now >= usmRest) try {
            if (usm == null) {
                IBinder b = service("com.hkmc.micom.usm");
                clusterTheme = Class.forName("com.hkmc.usm.IUSMService").getMethod("getCluster_ThemeStatusNew");
                clusterTheme.setAccessible(true);
                usm = Class.forName("com.hkmc.usm.IUSMService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            }
            theme = ((Number) clusterTheme.invoke(usm)).intValue();
        } catch (Exception e) {
            usm = null;
            usmRest = now + 5000;
        }
        if (now >= micomRest) try {
            if (micom == null) {
                IBinder b = service("com.hkmc.micom.system");
                driveMode = Class.forName("com.hkmc.micom.ISystemService").getMethod("getIndividualDriveMode");
                driveMode.setAccessible(true);
                tail = method(Class.forName("com.hkmc.micom.ISystemService"), "getAvTailStatus"); // the lights at the back: on after dark
                modeNow = Class.forName("com.hkmc.micom.DriveMode").getField("mCurrentDrviceMode"); // spelt like that in the car
                micom = Class.forName("com.hkmc.micom.ISystemService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            }
            night = tail == null ? -1 : (Boolean) tail.invoke(micom) ? 1 : 0;
            Object m = driveMode.invoke(micom);
            if (m != null) mode = modeNow.getByte(m) & 255;
        } catch (Exception e) {
            micom = null;
            night = -1;
            micomRest = now + 5000;
        }
        drive = mode >= 0 && mode < 15 ? mode : -1;
        String say = "cluster theme " + theme + ", drive mode " + mode + ", lights " + night;
        if (!say.equals(lookSaid)) { lookSaid = say; System.out.println(say); }
        return theme >= 1 && theme <= 4 ? 100 + theme : drive;
    }

    /** the climate as the car's own voice control sees it; NaN when it can't be asked */
    private double climate(int flag, long now) {
        if (now < climateRest) return Double.NaN;
        try {
            if (climate == null) {
                IBinder b = service("com.hkmc.micom.datc");
                Class<?> c = Class.forName(DATC);
                climateStatus = c.getMethod("getVRClimateStatus", int.class);
                climateUnit = c.getMethod("getTemperatureUnit");
                climateStatus.setAccessible(true);
                climateUnit.setAccessible(true);
                climate = Class.forName(DATC + "$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            }
            return ((Number) (flag < 0 ? climateUnit.invoke(climate) : climateStatus.invoke(climate, flag))).doubleValue();
        } catch (Exception e) {
            climate = null;
            climateRest = now + 5000;
            return Double.NaN;
        }
    }

    private void climate(Sample to, long now) {
        double on = climate(CLIMATE_ON, now), fan = climate(CLIMATE_FAN, now), ac = climate(CLIMATE_AC, now), t = climate(CLIMATE_TEMP, now);
        to.climate = on == 1 ? 1 : on == 2 ? 0 : -1;
        to.fan = fan >= 0 && fan <= 8 ? (int) fan : -1;
        to.ac = ac == 1 ? 1 : ac == 0 ? 0 : -1;
        double unit = climate(-1, now);
        // kept in C. A car set to F should answer in F; its own codes for LO and HI aren't known, so only real temperatures count there
        to.temp = to.climate != 1 ? Double.NaN : unit == 1 ? (t >= 14 && t <= 141 ? t : Double.NaN) : unit >= 0 && t >= 58 && t <= 90 ? (t - 32) / 1.8 : Double.NaN;
    }

    Sample read(long now) {
        findCan(now);
        Sample s = new Sample();
        s.t = now / 1000.0;
        s.ready = hev(READY, now) == 1;
        s.mode = hev(SYSTEM_MODE, now);
        s.motor = hev(MOTOR_USAGE, now);
        int c = hev(SOC, now);
        s.soc = c >= 0 && c <= 200 ? c / 2.0 : Double.NaN;
        s.speed = can(speed, (byte) 0);
        double p = can(pedal);
        s.pedal = p < 0 ? p + 256 * 100 / 255.0 : p; // over half it comes as a negative number
        s.accel = can(accel);
        if (round++ % 5 == 0) {
            int u = hev(FCI_UNIT, now);
            if (u >= 0) litres = u == 1;
            if (u != unitSaid) { unitSaid = u; System.out.println("fuel use unit " + u + ", " + kept.fci); } // for reports from other cars
            kept.sync = hev(TERM_SYNC, now);
            kept.fci = hev(TERM_FCI, now);
            kept.odo = can(odometer, (byte) 1);
            kept.level = can(tank);
            double b = can(small);
            kept.v12 = b > 0 && b <= 100 ? (int) b : -1;
            climate(kept, now);
            kept.look = look(now);
            kept.night = night;
            kept.drive = drive;
        }
        s.sync = kept.sync;
        s.fci = litres ? kept.fci : -1; // another unit chosen in the car: the engine's running time has to do
        s.odo = kept.odo;
        s.park = park(now);
        s.camera = camera(now);
        s.look = kept.look;
        s.night = kept.night;
        s.drive = kept.drive;
        s.level = kept.level; s.v12 = kept.v12;
        s.climate = kept.climate; s.fan = kept.fan; s.ac = kept.ac; s.temp = kept.temp;
        return s;
    }
}
