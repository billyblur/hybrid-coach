package coach.core;

import java.util.List;
import java.util.Locale;

/** What has to be done to the car now and then. The owner says how often; nothing is on until then. */
public final class Service {
    public static final String[] NAMES = { "Engine oil", "Tire rotation", "Cabin filter", "Engine air filter" };
    private static final int[] KM = { 0, 6000, 8000, 10000, 12000, 13000, 15000, 20000, 24000, 30000, 45000 }, MI = { 0, 3000, 5000, 6000, 7500, 8000, 10000, 12000, 15000, 20000, 30000 };
    private static final boolean[] YEARLY = { true, true, false, false }; // also due after a year, whatever the distance
    private static final long YEAR = 365L * 86400000;

    public final double[] every = new double[4], at = new double[4]; // km; the odometer when it was last done
    public final long[] when = new long[4];

    public boolean on(int i) { return every[i] > 0; }
    public double left(int i, double odo) { return at[i] + every[i] - odo; }
    /** the day it's due whatever the distance, 0 when there's none */
    public long by(int i) { return YEARLY[i] && when[i] > 0 ? when[i] + YEAR : 0; }
    public boolean due(int i, double odo, long now) { return on(i) && (left(i, odo) <= 0 || by(i) > 0 && now >= by(i)); }

    /** the next one of the usual distances, off after the last */
    public void next(int i, double odo, long now) {
        int[] all = Unit.us ? MI : KM;
        double one = Unit.us ? Unit.MILE : 1, is = every[i] / one, to = 0;
        for (int k : all) if (k > is + 1) { to = k; break; }
        if (every[i] == 0) { at[i] = odo; when[i] = now; } // counted from today
        every[i] = to * one;
    }
    public void done(int i, double odo, long now) { at[i] = odo; when[i] = now; }
    /** when it was last done some way back: this much more or less is left */
    public void shift(int i, double km, double odo) { at[i] = Math.max(odo - every[i] - 5000, Math.min(odo, at[i] + km)); }

    /** of the km since then, how many had the engine running: { engine, all } */
    public double[] since(int i, List<Trip> drives) {
        double[] s = new double[2];
        for (Trip t : drives) if (t.start >= when[i]) { s[0] += Math.max(0, t.km - t.evKm); s[1] += t.km; }
        return s;
    }

    public String text() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 4; i++) b.append(String.format(Locale.US, "%.1f:%.1f:%d;", every[i], at[i], when[i]));
        return b.toString();
    }
    public void read(String s) {
        java.util.Arrays.fill(every, 0); java.util.Arrays.fill(at, 0); java.util.Arrays.fill(when, 0);
        String[] all = s.split(";");
        for (int i = 0; i < 4 && i < all.length; i++) {
            String[] v = all[i].split(":");
            try {
                if (v.length != 3) continue;
                double e = Double.parseDouble(v[0]), a = Double.parseDouble(v[1]);
                long w = Long.parseLong(v[2]);
                if (e >= 0 && e < 200000 && a >= 0) { every[i] = e; at[i] = a; when[i] = w; }
            } catch (NumberFormatException e) { }
        }
    }
}
