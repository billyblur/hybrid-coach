package coach.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The tank, worked out from the drives: how much is left, how far that goes, and what the pump said. */
public final class Costs {
    /** a stop where the gauge went up */
    public static final class Fill {
        public long when;           // the start of the first drive after it
        public double before, after, km, fuel; // the gauge; driven and burnt since the fill before
        public double litres;       // what was typed in, 0 when nothing was
    }

    public final List<Fill> fills = new ArrayList<Fill>();
    public double full = 100;       // what the gauge reads with a full tank
    public double factor = 1;       // gas really pumped for each litre thought burnt
    public double level = -1;       // now
    public double kmSince, fuelSince;
    public double recent = 4.7;     // L/100 km over the last 150 km, the car's own rating until then
    public double tank = 42;

    /** drives as kept, the one under way last; typed: litres by the time of the fill; fullAt: the gauge when full, 0 when not told */
    public Costs(List<Trip> all, Map<Long, Double> typed, double fullAt, double tankLitres) {
        tank = tankLitres;
        double last = -1, top = 0, km = 0, fuel = 0;
        for (Trip t : all) {
            if (t.fuel0 >= 0) {
                if (last >= 0 && t.fuel0 - last >= 6) {
                    Fill f = new Fill();
                    f.when = t.start; f.before = last; f.after = t.fuel0; f.km = km; f.fuel = fuel;
                    Double l = typed.get(f.when);
                    f.litres = l == null ? 0 : l;
                    fills.add(f);
                    km = fuel = 0;
                }
                last = t.fuel1;
                top = Math.max(top, Math.max(t.fuel0, t.fuel1));
            }
            km += t.km;
            fuel += t.fuel;
        }
        level = last; kmSince = km; fuelSince = fuel;
        // a gauge that has read higher than "full" wasn't full then
        full = fullAt > 0 && top <= fullAt + 3 ? fullAt : Math.max(100, top);
        // filled to the same height twice: what went in is what was burnt
        double pumped = 0, thought = 0;
        for (int i = Math.max(1, fills.size() - 4); i < fills.size(); i++) {
            Fill a = fills.get(i - 1), b = fills.get(i);
            if (b.litres > 0 && b.fuel > 5 && Math.abs(a.after - b.after) <= 0.04 * full) { pumped += b.litres; thought += b.fuel; }
        }
        if (thought > 0) { double k = pumped / thought; if (k > 0.7 && k < 1.4) factor = k; }
        double rk = 0, rf = 0;
        for (int i = all.size() - 1; i >= 0 && rk < 150; i--) { rk += all.get(i).km; rf += all.get(i).fuel; }
        // the rating counts as 30 km, so the first drives don't swing it
        recent = (rf * factor + 0.047 * 30) / (rk + 30) * 100;
    }

    public double litres() { return level < 0 ? Double.NaN : Math.min(tank, level / full * tank); }
    public double range() { return Double.isNaN(litres()) ? Double.NaN : Math.max(0, (litres() * scale - reserve) / recent * 100); }

    // ---- the car's own range, which only its instrument screen knows
    public double scale = 1, reserve = 0; // how it sees the tank: times this, and litres it keeps to itself

    /** what the owner read there, the last one last: the gauge, km, and the L/100 km known here then */
    public void match(List<double[]> seen) {
        scale = 1; reserve = 0;
        if (seen.isEmpty()) return;
        double[] b = seen.get(seen.size() - 1);
        double lb = b[0] / full * tank, db = b[1] * b[2] / 100;
        if (seen.size() > 1) { // far enough apart they tell a reserve from a gauge that isn't even
            double[] a = seen.get(seen.size() - 2);
            double la = a[0] / full * tank, da = a[1] * a[2] / 100;
            if (Math.abs(la - lb) >= APART) {
                double k = (da - db) / (la - lb), r = k * lb - db;
                if (k >= 0.8 && k <= 1.2 && r >= -1 && r <= 8) { scale = k; reserve = r; return; }
            }
        }
        // one alone: fewer km are litres held back, which is the careful way on a low tank; more km are a better gauge
        if (db <= lb) reserve = Math.min(8, lb - db); else scale = Math.min(1.25, db / lb);
    }
    static final double APART = 6;

    /** adds one, in place of any for about the same tank; two are enough */
    public void saw(List<double[]> seen, double km) {
        double[] now = { level, km, recent };
        for (int i = seen.size() - 1; i >= 0; i--) if (Math.abs(seen.get(i)[0] - level) / full * tank < APART) seen.remove(i);
        while (seen.size() > 1) seen.remove(0);
        seen.add(now);
    }
    /** what the gauge says went in */
    public double guess(Fill f) { return (f.after - f.before) / full * tank; }
}
