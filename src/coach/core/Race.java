package coach.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * This drive against the best one on the same way: how much gas each had burnt at the same spot. Needs where the car is, so there's nothing
 * without that. The routes stay on the car and are never exported.
 */
public final class Race {
    private static final double STEP = 0.25, NEAR = 250;   // a point this often, km; and this close is the same road, m
    private static final int EACH = 3, ALL = 60;           // runs kept for one way, and altogether

    /** one drive along its road */
    public static final class Run {
        public long start;
        double[] km = new double[64], lat = new double[64], lon = new double[64], litres = new double[64];
        public int n;
        void add(double k, double a, double o, double l) {
            if (n == km.length) { int m = 2 * n; km = Arrays.copyOf(km, m); lat = Arrays.copyOf(lat, m); lon = Arrays.copyOf(lon, m); litres = Arrays.copyOf(litres, m); }
            km[n] = k; lat[n] = a; lon[n] = o; litres[n++] = l;
        }
        public double all() { return km[n - 1]; }
        public double burnt() { return litres[n - 1]; }
        boolean same(Run o) {
            return Math.abs(all() - o.all()) <= 0.2 * Math.max(all(), o.all()) && Trip.metres(lat[0], lon[0], o.lat[0], o.lon[0]) < 400 && Trip.metres(lat[n - 1], lon[n - 1], o.lat[o.n - 1], o.lon[o.n - 1]) < 400;
        }
        public String line() {
            StringBuilder b = new StringBuilder("r1 ").append(start);
            for (int i = 0; i < n; i++) b.append(String.format(Locale.US, " %.2f,%.4f,%.4f,%.4f", km[i], lat[i], lon[i], litres[i]));
            return b.toString();
        }
        public static Run parse(String s) {
            try {
                String[] p = s.trim().split(" ");
                if (!p[0].equals("r1") || p.length < 6) return null;
                Run r = new Run();
                r.start = Long.parseLong(p[1]);
                for (int i = 2; i < p.length; i++) { String[] v = p[i].split(","); r.add(Double.parseDouble(v[0]), Double.parseDouble(v[1]), Double.parseDouble(v[2]), Double.parseDouble(v[3])); }
                return r;
            } catch (RuntimeException e) {
                return null;
            }
        }
    }

    public final List<Run> runs = new ArrayList<Run>();
    /** litres burnt more than the best run at this spot, less is negative; NaN while there's none to race */
    public volatile double ahead = Double.NaN;

    private static final class Rival { Run r; int at, off; double burnt = Double.NaN; }
    private final List<Rival> rivals = new ArrayList<Rival>();
    private Run mine;
    private boolean lost;                   // began without knowing where
    private double lastLat, lastLon;

    /** each reading of a drive. lat: 0 when the place isn't known */
    public void step(Trip t, double lat, double lon) {
        if (t == null) { drop(); return; }
        if (lat == 0 || lost) { if (mine == null && t.km > 0.5) lost = true; return; }
        if (lat == lastLat && lon == lastLon) return; // no news
        lastLat = lat; lastLon = lon;
        if (mine == null) {
            if (t.km > 0.5) { lost = true; return; }
            mine = new Run();
            synchronized (runs) { for (Run r : runs) if (Trip.metres(lat, lon, r.lat[0], r.lon[0]) < 400) { Rival x = new Rival(); x.r = r; rivals.add(x); } }
            Collections.sort(rivals, new Comparator<Rival>() { @Override public int compare(Rival a, Rival b) { return Double.compare(a.r.burnt() / a.r.all(), b.r.burnt() / b.r.all()); } });
            mine.add(t.km, lat, lon, t.fuel);
        }
        boolean point = t.km - mine.all() >= STEP;
        if (point) mine.add(t.km, lat, lon, t.fuel);
        for (int i = 0; i < rivals.size(); i++) {
            Rival x = rivals.get(i);
            if (find(x, lat, lon)) x.off = 0;
            else if (point && ++x.off >= 3) rivals.remove(i--); // went another way
        }
        // the thriftiest that still goes the same way
        Rival best = rivals.isEmpty() ? null : rivals.get(0);
        ahead = best == null || mine.n < 5 || best.off > 0 || Double.isNaN(best.burnt) ? Double.NaN : t.fuel - best.burnt;
    }

    /** where on the other's road this is, a bit further than last time at most */
    private static boolean find(Rival x, double lat, double lon) {
        Run r = x.r;
        double least = NEAR;
        int at = -1;
        for (int i = x.at; i < r.n && i <= x.at + 12; i++) {
            double m = Trip.metres(lat, lon, r.lat[i], r.lon[i]);
            if (m < least) { least = m; at = i; }
        }
        if (at < 0) return false;
        x.at = at;
        // between two points: how far along the piece before or after
        double best = Double.MAX_VALUE;
        x.burnt = r.litres[at];
        for (int i = Math.max(0, at - 1); i <= at && i + 1 < r.n; i++) {
            double k = Math.cos(Math.toRadians(lat)), ax = (r.lon[i + 1] - r.lon[i]) * k, ay = r.lat[i + 1] - r.lat[i], bx = (lon - r.lon[i]) * k, by = lat - r.lat[i], l = ax * ax + ay * ay;
            double f = l == 0 ? 0 : Math.max(0, Math.min(1, (ax * bx + ay * by) / l)), dx = bx - f * ax, dy = by - f * ay, d = dx * dx + dy * dy;
            if (d < best) { best = d; x.burnt = r.litres[i] + f * (r.litres[i + 1] - r.litres[i]); }
        }
        return true;
    }

    /** the drive is over: kept when it's one of the best on its way. True when anything changed */
    public boolean finish(Trip t) {
        Run m = mine;
        double la = lastLat, lo = lastLon;
        drop();
        if (t == null || m == null || t.km < 2 || t.km - m.all() > 1) return false;
        m.start = t.start;
        if (t.km - m.all() > 0.02) m.add(t.km, la, lo, Math.max(m.burnt(), t.fuel)); // where it stopped
        synchronized (runs) {
            runs.add(m);
            List<Run> way = new ArrayList<Run>();
            for (Run r : runs) if (r.same(m)) way.add(r);
            Collections.sort(way, new Comparator<Run>() { @Override public int compare(Run a, Run b) { return Double.compare(a.burnt() / a.all(), b.burnt() / b.all()); } });
            for (int i = EACH; i < way.size(); i++) runs.remove(way.get(i));
            while (runs.size() > ALL) runs.remove(0);
        }
        return true;
    }

    private void drop() { mine = null; lost = false; lastLat = lastLon = 0; rivals.clear(); ahead = Double.NaN; }
}
