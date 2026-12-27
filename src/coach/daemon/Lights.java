package coach.daemon;

import android.os.IBinder;
import android.os.SystemClock;
import coach.core.Meter;
import coach.core.Style;
import coach.core.Wheel;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The ambient light in the colour of what the car does.  Or in colours of the owner's own.
 * The only thing in Hybrid Coach that changes something on the car, and only the
 * light: its colour (setSMLRGB of the head unit's own ISystemService, the call its light settings make) and, if wanted, its brightness
 * (setSMLConfiguration 5: the level + 1, 8: dimmed while driving, 1 no, 2 yes). Off until the owner turns it on.
 *
 * The owner's own colour and brightness are read and kept in the file "light" before the first change, and put back when the drive ends, when this is
 * turned off, when the package is removed, and at the next start if the power went. Without having read it, nothing is changed.
 *
 * What the light answers (SYS_SML_STATUS_M_RESP) and which colours it takes were learnt from Light Studio by DeFlight, LLC (MIT, NOTICE.txt).
 */
final class Lights extends Thread {
    private static final String SERVICE = "com.hkmc.micom.system", API = "com.hkmc.micom.ISystemService";
    private static final long HOLD = 400, STEP = 70, TRY = 3000; // a state has to last this long, and the steps of a change stay this far apart
    static final int[] RING = Wheel.RING;
    /** a flow of its own, only here */
    static final int HEATING = 8;

    /** how it's going, for the screen: off, ok, nolevel (the owner's brightness couldn't be read, so it's left alone), wait, linked (the car also changes it with the drive mode by itself), studio (Light Studio is running the light, so it is left to that), nolight (no such call here) or nocolor (the owner's colour couldn't be read) */
    volatile String state = "off";
    volatile int flow = Meter.OFF;
    volatile int drive = -1; // the car's number for its drive mode

    private final File dir;
    private volatile int pace = 1, level = 10; // level: 1 to 10, or 0 for the owner's own
    private volatile int[] want;    // gas, electric, recovering, or eco, sport, smart when it goes by the drive mode; each 0x1rrggbb for one of the car's named colours; null: off
    private volatile boolean byMode;
    private volatile Style own;     // instead of either
    private volatile int days;      // whose holidays, 0 none
    /** what Light Studio on this car is set to, see Style.fromStudio; "" when it isn't there */
    volatile String studio = "";
    private volatile Map<Integer, Integer> taught = new HashMap<Integer, Integer>();
    private volatile int tried = -1;
    private volatile long triedAt = -TRY;
    private Object car;
    private Method set, ask, config;
    private int bright = -1; // as last reported: the level + 1
    private final Set<Integer> known = new HashSet<Integer>(), refused = new HashSet<Integer>();

    Lights(File dir) {
        super("lights");
        this.dir = dir;
        setDaemon(true);
        pace = pace(read("lights"));
        level = level(read("lights"));
        byMode = byMode(read("lights"));
        taught = taught(read("lights"));
        own = own(read("lights"));
        days = days(read("lights"));
        want = parse(read("lights"));
    }

    /** "off", or the three colours in hex and how quickly they change and how bright; with a D in front the colours are for drive modes, and what the owner taught comes next; S and Y: see own and days, W: the colour for heat; kept, so it works before the app has been opened */
    void choose(String words) {
        if (words.startsWith("T ")) { // "T ff00": show this one for a moment, a finger is on it
            try { tried = Integer.parseInt(words.substring(2).trim(), 16) & 0x1ffffff; triedAt = SystemClock.elapsedRealtime(); } catch (NumberFormatException e) { }
            return;
        }
        int[] w = parse(words);
        if (w == null && !words.trim().equals("off")) return;
        pace = pace(words);
        level = level(words);
        want = null; // never the new colours with the old way of choosing
        byMode = byMode(words);
        taught = taught(words);
        own = own(words);
        days = days(words);
        want = w;
        write("lights", words.trim());
    }

    static boolean byMode(String s) { return s.trim().startsWith("D "); }
    private static String[] parts(String s) { return (byMode(s) ? s.trim().substring(2) : s.trim()).replaceAll(" [SYW][^ ]*", "").split(" "); }
    private static String after(String s, String letter) { for (String x : s.trim().split(" ")) if (x.startsWith(letter)) return x.substring(1); return ""; }
    /** "S2.1.ff030a.55ff": a light of the owner's own, null when it goes by the car */
    static Style own(String s) { return Style.read(after(s, "S")); }
    /** "Y1" or "Y2": the holidays of Canada or the US, else 0 */
    static int days(String s) { String y = after(s, "Y"); return y.equals("1") ? Style.CANADA : y.equals("2") ? Style.US : 0; }
    static Map<Integer, Integer> taught(String s) {
        Map<Integer, Integer> m = new HashMap<Integer, Integer>();
        String[] p = parts(s);
        if (p.length > 5) Wheel.read(p[5], m);
        return m;
    }

    static int[] parse(String s) {
        try {
            String[] p = parts(s);
            if (p.length < 3 || p.length > 6) return null;
            int[] c = new int[4];
            for (int i = 0; i < 3; i++) { c[i] = Integer.parseInt(p[i], 16); if (c[i] < 0 || c[i] > 0x1ffffff) return null; }
            String warm = after(s, "W"); // the engine only makes heat; without its own colour that's gas
            c[3] = warm.length() == 0 ? c[0] : Integer.parseInt(warm, 16) & 0x1ffffff;
            return c;
        } catch (RuntimeException e) {
            return null;
        }
    }

    static int pace(String s) {
        String[] p = parts(s);
        return p.length > 3 && p[3].equals("0") ? 0 : p.length > 3 && p[3].equals("2") ? 2 : 1;
    }

    static int level(String s) {
        String[] p = parts(s);
        try { return p.length > 4 ? Math.max(0, Math.min(10, Integer.parseInt(p[4]))) : 10; } catch (NumberFormatException e) { return 10; }
    }

    static int near(int c) { return Style.near(c); }
    static int[] path(int at, int from, int to) { return Style.places(at, from, to); }

    /** a whole change takes this long; colours close together are there sooner */
    static long takes(int steps, int pace) { return Style.takes(steps, pace); }

    /** stopped at a light it's as electric as it gets; when both charge, the wheels get the honour */
    static int pick(int flow, int[] c) {
        switch (flow) {
            case HEATING: return c[c.length - 1];
            case Meter.GAS: case Meter.BOTH: case Meter.CHARGING: return c[0];
            case Meter.BRAKING: case Meter.SHARED: return c[2];
            default: return c[1];
        }
    }

    /** by the drive mode, 0 when that isn't known */
    static int pickMode(int drive, int[] c, Map<Integer, Integer> taught) {
        switch (Wheel.mode(drive, taught)) {
            case Wheel.ECO: return c[0];
            case Wheel.SPORT: return c[1];
            case Wheel.SMART: return c[2];
            default: return 0;
        }
    }

    @Override public void run() {
        int shown = -1, next = -1, target = -1;
        int[] path = { };                   // the change under way, on the ring
        int at = -1, last = -1, trial = -1; // where the light is now, -1 before the first; the last colour it was given; the one a finger is on
        long since = 0, sent = -STEP, began = 0, lit = 0;
        int again = 0;                      // how often a colour was sent once more
        boolean linked = false;
        long asked = -30000;
        int lvl = 0;                        // the brightness given to the light, 0: the owner's
        boolean clean = false; // nothing of the owner's waits to be put back
        String styled = "";    // the style under way
        int painted = -1, dim = -1; // the colour and the brightness it gave last, -1 none
        long started = 0, dimmed = 0, looked = -60000, dated = -60000;
        boolean taken = false; // by Light Studio
        Style day = null;
        while (true) {
            SystemClock.sleep(target != shown && !styled.startsWith(Style.STATIC + ".") ? 30 : 150);
            long now = SystemClock.elapsedRealtime();
            try {
                int[] w = want;
                int f = flow;
                if (now - looked >= 15000) { looked = now; taken = studioRuns(); }
                if (taken && w != null) { // two at once would fight; and what the light shows now isn't the owner's own
                    state = "studio";
                    shown = next = target = at = last = trial = painted = dim = -1;
                    lvl = 0;
                    styled = "";
                    SystemClock.sleep(500);
                    continue;
                }
                if (w == null || f == Meter.OFF) {
                    painted = dim = -1;
                    styled = "";
                    if (!clean) clean = giveBack();
                    shown = next = target = at = last = trial = -1;
                    lvl = 0;
                    state = w == null ? "off" : "wait";
                    continue;
                }
                if (!find()) { state = "nolight"; SystemClock.sleep(5000); continue; }
                if (kept() == null) {
                    int own = own();
                    if (own < 0) { state = "nocolor"; SystemClock.sleep(10000); continue; }
                    clean = false;
                    write("light", Integer.toHexString(own) + " " + bright + " " + dimmed());
                    if (kept() == null) { state = "nocolor"; SystemClock.sleep(10000); continue; } // couldn't be written down: hands off
                }
                clean = false;
                int l = level, ownBright = keptAt(1);
                if (now - asked >= 30000) { asked = now; linked = usm("getLights_AmbientLightDependsOnDrivemode") == 2; }
                state = l > 0 && ownBright < 1 ? "nolevel" : linked ? "linked" : swapped ? "other" : "ok";
                int whose = days;
                if (now - dated >= 60000 || whose == 0) { dated = whose == 0 ? -60000 : now; day = whose == 0 ? null : Style.today(whose); }
                Style s = day != null ? day : own;
                boolean finger = now - triedAt < TRY, pulsing = s != null && s.pulses() && !finger && ownBright > 0;
                if (dim >= 0 && !pulsing) { dim = -1; lvl = -1; }
                if (ownBright > 0 && !pulsing && (l != lvl || (l > 0 && now - lit > 30000))) { // now and then again: the car can set it back by itself
                    if (l > 0) { config.invoke(car, 5, l + 1); if (keptAt(2) == 2) config.invoke(car, 8, 1); }
                    else ownBrightness();
                    lvl = l;
                    lit = now;
                }
                if (finger) {
                    int x = tried;
                    if (x != trial && now - sent >= STEP) { send(refused.contains(x) ? instead(x) : x); // asking whether it took it would hold up the finger
                        trial = x; sent = now; }
                    shown = -2;
                    painted = -1;
                    continue;
                }
                if (trial >= 0) { at = near(trial); last = trial; trial = next = target = -1; } // and from there back to what it should be
                if (s != null) {
                    if (!s.text().equals(styled)) { styled = s.text(); started = now; painted = -1; }
                    int x = s.color(now - started);
                    if (x != painted && now - sent >= STEP || now - sent >= 10000) { show(x); sent = now; painted = last = x; at = near(x); }
                    if (pulsing && now - dimmed >= 150) {
                        int b = (int) Math.round((l > 0 ? l : ownBright - 1) * s.dim(now - started));
                        if (dim < 0 && l > 0 && keptAt(2) == 2) config.invoke(car, 8, 1);
                        if (b != dim) { config.invoke(car, 5, b + 1); dim = b; dimmed = now; }
                    }
                    shown = -2;
                    next = target = -1;
                    continue;
                }
                if (painted >= 0) { painted = -1; styled = ""; }
                int c = byMode ? pickMode(drive, w, taught) : pick(f, w);
                if (c == 0) { if (target == -1) continue; c = target; } // a mode it doesn't know: as it was
                if (c != next) { next = c; since = now; }
                if (c != target && (target == -1 || now - since >= HOLD)) { // from wherever the light is, in the middle of a change too
                    if (at < 0) at = near(kept());
                    target = c;
                    path = path(at, last, c);
                    began = now;
                }
                if (target == shown) { // the car sets its own colour when the mode changes, so say it again a little later, and now and then
                    if (byMode && now - sent >= (again == 0 ? 1500 : again == 1 ? 4000 : 30000)) { show(target); sent = now; again++; }
                    continue;
                }
                if (now - sent < STEP) continue;
                long takes = takes(path.length, pace), gone = now - began;
                if (gone < takes) {
                    double part = gone / (double) takes;
                    part = part * part * (3 - 2 * part); // gently off, gently there
                    int far = (int) Math.round(path.length * part), here = far == 0 ? at : path[far - 1];
                    if (here == at) continue;
                    send(RING[here]);
                    at = here;
                    last = RING[here];
                    shown = -2; // somewhere in between
                    sent = now;
                    continue;
                }
                c = target;
                show(c);
                at = near(c);
                shown = last = c;
                sent = now;
                again = 0;
            } catch (Exception e) {
                System.out.println("light: " + e);
                car = null;
                SystemClock.sleep(3000);
            }
        }
    }

    /** Light Studio's own files, on its own and with HMG-API; its engine reads the same */
    private static final String[] STUDIO = { "/data/data/com.deflight.lightstudio/files/settings.json", "/data/hmgapi/settings/gen5w-light-studio.json" };
    /** true while it runs the light. Notes what it's set to, for who wants to bring that along */
    private boolean studioRuns() {
        String all = "";
        for (String f : STUDIO) if (all.length() == 0) all = whole(new File(System.getProperty("coach.root", "") + f));
        if (all.length() == 0) { studio = ""; return false; }
        studio = Style.fromStudio(all, profile());
        if (all.replace(" ", "").contains("\"on\":\"0\"")) return false; // switched off in there
        File[] all2 = new File(System.getProperty("coach.root", "") + "/proc").listFiles();
        if (all2 != null) for (File p : all2) if (Character.isDigit(p.getName().charAt(0)) && whole(new File(p, "cmdline")).contains("com.deflight.lightstudio.engine.Engine")) return true;
        return false;
    }
    private static String whole(File f) {
        try {
            FileInputStream in = new FileInputStream(f);
            try {
                java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                byte[] part = new byte[4096];
                for (int n; b.size() < 200000 && (n = in.read(part)) > 0; ) b.write(part, 0, n);
                return b.toString("UTF-8");
            } finally { in.close(); }
        } catch (IOException e) {
            return "";
        }
    }
    /** which of the car's profiles is in use, 0 to 2; Light Studio keeps lights for each */
    private static int profile() {
        try {
            IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "com.hkmc.userprofile");
            if (b == null) return 1;
            Object o = Class.forName("com.hkmc.userprofile.IUserProfileService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            Method m = Class.forName("com.hkmc.userprofile.IUserProfileService").getMethod("getUserId");
            m.setAccessible(true);
            int u = (Integer) m.invoke(o);
            return u >= 0 && u <= 2 ? u : 1;
        } catch (Throwable e) {
            return 1;
        }
    }

    private static boolean wheel(int c) { for (int k : RING) if (k == c) return true; return false; }

    /** a colour, or the nearest thing when the light doesn't take it: the first time it's asked */
    private void show(int c) throws Exception {
        swapped = refused.contains(c);
        while (refused.contains(c)) c = instead(c);
        send(c);
        if (wheel(c) || !known.add(c)) return;
        SystemClock.sleep(400);
        int is = own();
        if (is >= 0 && !same(is, c)) { SystemClock.sleep(600); is = own(); } // it can still be telling about the one before
        System.out.println("light: " + Integer.toHexString(c) + " asked, " + Integer.toHexString(is) + " shown");
        if (is >= 0 && !same(is, c)) { refused.add(c); show(instead(c)); swapped = true; }
    }
    /** the last colour asked for is one this light doesn't take */
    private volatile boolean swapped;
    /** the light may round a little */
    static boolean same(int a, int b) { if (a >> 24 != b >> 24) return false; for (int s = 0; s < 24; s += 8) if (Math.abs((a >> s & 255) - (b >> s & 255)) > 6) return false; return true; }

    /** one from the light's wheel for a colour it won't show */
    static int instead(int c) {
        switch (c) {
            case 0x17ed715: return Wheel.MINT;
            case 0x1b7e4fc: return 0x00d9f5;
            case 0x1188efd: return 0x00a1ff;
            case 0x103c7c0: return 0x0affeb;
            default: return 0xfeeda5;
        }
    }

    private boolean find() {
        if (car != null) return true;
        try {
            IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, SERVICE);
            if (b == null) return false;
            Class<?> c = Class.forName(API);
            set = c.getMethod("setSMLRGB", byte[].class, byte[].class, byte[].class);
            ask = c.getMethod("requestSMLStatus");
            config = c.getMethod("setSMLConfiguration", int.class, int.class);
            config.setAccessible(true);
            set.setAccessible(true);
            ask.setAccessible(true);
            car = Class.forName(API + "$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void send(int c) throws IllegalAccessException, InvocationTargetException {
        byte named = (byte) (c >> 24); // the car's named colours go with 256 added to each value
        set.invoke(car, new byte[] { named, (byte) (c >> 16) }, new byte[] { named, (byte) (c >> 8) }, new byte[] { named, (byte) c });
    }

    /** the colour the light says it has, or -1 */
    private int own() throws Exception {
        for (int i = 0; i < 3; i++) {
            ask.invoke(car);
            SystemClock.sleep(500);
            int c = answer();
            if (c >= 0) return c;
        }
        return -1;
    }

    /** the car's own "dimmed while driving": 1 no, 2 yes, -1 it doesn't say */
    private static int dimmed() { return usm("getLights_AmbientLightDimmedWhileDriving"); }
    /** a setting of the car that is 1 for no and 2 for yes */
    private static int usm(String what) {
        try {
            IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "com.hkmc.micom.usm");
            if (b == null) return -1;
            Object usm = Class.forName("com.hkmc.usm.IUSMService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            Method m = Class.forName("com.hkmc.usm.IUSMService").getMethod(what);
            m.setAccessible(true);
            int v = (Integer) m.invoke(usm);
            return v == 1 || v == 2 ? v : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    private void ownBrightness() throws IllegalAccessException, InvocationTargetException {
        if (keptAt(1) < 1) return;
        config.invoke(car, 5, keptAt(1));
        if (keptAt(2) == 2) config.invoke(car, 8, 2);
    }

    private int answer() {
        String last = null;
        try {
            Process p = new ProcessBuilder("logcat", "-d", "-v", "brief", "-s", "SystemService:D").redirectErrorStream(true).start();
            BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream()));
            for (String l; (l = in.readLine()) != null; ) if (l.contains("SYS_SML_STATUS_M_RESP: 0x")) last = l;
            p.waitFor();
        } catch (Exception e) {
            return -1;
        }
        if (last == null) return -1;
        last = last.substring(last.indexOf("M_RESP:") + 7);
        bright = bright(last);
        return color(last);
    }

    /** three numbers of 10 bits, packed; on some cars nine loose values, two for each colour */
    static int color(String s) {
        try {
            String[] v = s.trim().split(" +");
            int[] b = new int[v.length];
            for (int i = 0; i < v.length; i++) b[i] = Integer.parseInt(v[i].replace("0x", ""), 16);
            int r, g, l;
            if (b.length == 8) { r = b[0] << 2 | b[1] >> 6; g = (b[1] & 63) << 4 | b[2] >> 4; l = (b[2] & 15) << 6 | b[3] >> 2; }
            else if (b.length == 9) { r = b[0] << 8 | b[1]; g = b[2] << 8 | b[3]; l = b[4] << 8 | b[5]; }
            else return -1;
            if (r > 511 || g > 511 || l > 511 || (r > 255) != (g > 255) || (r > 255) != (l > 255)) return -1;
            return (r > 255 ? 1 << 24 : 0) | (r & 255) << 16 | (g & 255) << 8 | l & 255;
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /** the level + 1, 1 to 11, or -1 */
    static int bright(String s) {
        try {
            String[] v = s.trim().split(" +");
            int b = v.length == 8 ? Integer.parseInt(v[4].replace("0x", ""), 16) : v.length == 9 ? Integer.parseInt(v[6].replace("0x", ""), 16) : -1;
            return b >= 1 && b <= 11 ? b : -1;
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /** beside the owner's colour: 1 the brightness, 2 dimmed while driving; -1 unknown */
    private int keptAt(int i) {
        String[] p = read("light").trim().split(" ");
        try { return p.length > i ? Integer.parseInt(p[i]) : -1; } catch (NumberFormatException e) { return -1; }
    }

    private Integer kept() {
        String s = read("light").trim().split(" ")[0];
        try { return s.length() == 0 ? null : (Integer) Integer.parseInt(s, 16); } catch (NumberFormatException e) { return null; }
    }

    /** the owner's colour goes back, and is forgotten only once it was sent */
    boolean giveBack() throws Exception {
        Integer c = kept();
        if (c == null) return true;
        if (!find()) { SystemClock.sleep(2000); return false; }
        send(c);
        ownBrightness();
        SystemClock.sleep(300);
        send(c); // once more, in case the first came while the light was busy
        ownBrightness();
        new File(dir, "light").delete();
        System.out.println("light: the owner's colour and brightness are back");
        return true;
    }

    private String read(String name) {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(new File(dir, name)), "UTF-8"));
            try { String l = in.readLine(); return l == null ? "" : l; } finally { in.close(); }
        } catch (IOException e) {
            return "";
        }
    }

    private void write(String name, String text) {
        try {
            File tmp = new File(dir, name + ".new");
            FileOutputStream out = new FileOutputStream(tmp);
            try { out.write((text + "\n").getBytes("UTF-8")); out.getFD().sync(); } finally { out.close(); }
            tmp.renameTo(new File(dir, name));
        } catch (IOException e) {
            System.out.println("could not save " + name + ": " + e);
        }
    }
}
