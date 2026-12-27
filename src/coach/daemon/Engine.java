package coach.daemon;

import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * The engine's temperature and speed. The car's own Bluelink part gets them for its crash call and writes them to the log every 5 s. They're
 * read from there: asking for them would mean joining in on that call, and nothing here may ever get in its way. Only its lines are looked at.
 */
final class Engine {
    private static final String TAG = "TAS_HS", HEAT = "|EngineTemperature:", UNIT = "|EngineTemperatureUnit:", RPM = "|Rpm:";
    private static final long STALE = 16000;
    private volatile double coolant = Double.NaN;
    private volatile int rpm = -1;
    private volatile long at = -STALE;
    private boolean said;
    private final Check check;
    private int heard, least = 999, most = -999, quickest;
    private long told = -60000;

    Engine(Check c) { check = c; }

    double coolant() { return SystemClock.elapsedRealtime() - at < STALE ? coolant : Double.NaN; }
    int rpm() { return SystemClock.elapsedRealtime() - at < STALE ? rpm : -1; }

    /** the number after a name, or null */
    private static String after(String l, String name) {
        int i = l.indexOf(name);
        if (i < 0) return null;
        i += name.length();
        int e = l.indexOf('|', i);
        return (e < 0 ? l.substring(i) : l.substring(i, e)).trim();
    }

    /** true when it was such a line */
    boolean hear(String l) {
        try {
            String heat = after(l, HEAT), unit = after(l, UNIT), turns = after(l, RPM);
            if (heat == null || turns == null) return false;
            double c = Double.parseDouble(heat);
            if ("1".equals(unit)) c = (c - 32) / 1.8;
            int r = Integer.parseInt(turns);
            if (c == 0 && r == 0) return false; // before the first real one
            coolant = c > -45 && c < 150 ? c : Double.NaN;
            rpm = r >= 0 && r < 9000 ? r : -1;
            at = SystemClock.elapsedRealtime();
            if (!said) { said = true; System.out.println("engine: " + heat + " C, " + turns + " rpm"); }
            heard++;
            least = Math.min(least, (int) Math.round(c)); most = Math.max(most, (int) Math.round(c)); quickest = Math.max(quickest, r);
            if (check != null && at - told > 60000) { told = at; check.note("engine readings: " + heard + " since the car started, " + least + " to " + most + " C, up to " + quickest + " rpm"); }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    void start() {
        Thread t = new Thread("engine") {
            @Override public void run() {
                while (true) {
                    Process p = null;
                    try {
                        p = new ProcessBuilder("logcat", "-b", "main", "-v", "raw", "-s", TAG + ":V").redirectErrorStream(true).start();
                        p.getOutputStream().close();
                        long since = SystemClock.elapsedRealtime();
                        BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"), 1024);
                        for (String l; (l = in.readLine()) != null; ) if (SystemClock.elapsedRealtime() - since > 1500) hear(l); // what comes at once is from before
                    } catch (Exception e) {
                        System.out.println("engine: " + e);
                    } finally {
                        if (p != null) p.destroy();
                    }
                    SystemClock.sleep(15000);
                }
            }
        };
        t.setDaemon(true);
        t.start();
    }
}
