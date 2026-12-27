package coach.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** One drive's totals. Kept as one line of text. */
public final class Trip {
    /** the battery holds about this much (kWh) from 0 to 100% */
    public static final double PACK_KWH = 1.32;
    public static final int ACCEL = 0, HOLD = 1, HEAT = 2, BATTERY = 3;
    public static final String[] CAUSES = { "Accelerating", "Holding speed", "Heat or warm-up", "Low battery" };
    /** how much of the gas burnt for heat the score counts */
    public static final int IGNORE = 0, HALF = 1, FULL = 2;

    public long start, end;                 // ms since 1970, 0 when the car's clock wasn't set
    public double sec, km, evKm, longestEv; // evKm: with the engine off
    public double fuel, heatFuel, heatKm;   // litres; heat*: while the engine ran for heat
    public double used, recovered;          // battery %, with the engine off
    public double shared;                   // battery % gained slowing down while the engine charged too: whose is whose, the car doesn't say
    public double onSec, heatSec;           // the engine running; of that, for heat
    public double moveSec, top;             // time not standing still, km/h; 0 in drives kept before 1.2.0
    public double climateSec, acSec;        // the climate on; of that, with the A/C
    public double tempSec, tempSum;         // for the average temperature it was set to
    public final int[] starts = new int[4];
    public double v12 = -1;                 // the 12 V battery's charge when it started, %
    public double fuel0 = -1, fuel1 = -1;   // the tank gauge at the start and the end, in the car's own steps
    public double lat0, lon0, lat1, lon1;   // where it began and ended; 0 when that isn't kept. Never in what's exported

    public double brakes, hard;             // Wh the brakes took off the car's speed; of that, more at once than the motor can catch
    public double odo = -1;                 // the odometer at the end, km
    /** by the car's number for the drive mode: km, litres, km with the engine off */
    public final java.util.TreeMap<Integer, double[]> modes = new java.util.TreeMap<Integer, double[]>();
    double[] mode(int code) {
        double[] d = modes.get(code);
        if (d == null) modes.put(code, d = new double[3]);
        return d;
    }

    /** how much of the braking was gentle enough for the motor to turn it into electricity, %. An estimate: from the speed, not from the brakes */
    public double braking() { return brakes < 15 ? Double.NaN : Math.max(0, Math.min(100, 100 - hard / brakes * 100)); }
    public int startCount() { return starts[0] + starts[1] + starts[2] + starts[3]; }
    public double gas() { return km < 0.5 ? Double.NaN : fuel / km * 100; }
    public double evShare() { return km < 0.1 ? Double.NaN : Math.min(100, evKm / km * 100); }
    public double usedKwh() { return used / 100 * PACK_KWH; }
    public double recoveredKwh() { return recovered / 100 * PACK_KWH; }
    /** kWh/100 km while driving with the engine off, before what slowing down gave back: part of that was the engine's work */
    public double electric() { return evKm < 0.5 ? Double.NaN : usedKwh() / evKm * 100; }
    /** km/h, standing still left out */
    public double average() { return moveSec < 30 || km < 0.3 ? Double.NaN : km / moveSec * 3600; }
    public double topSpeed() { return top < 1 ? Double.NaN : top; }
    /** over half the gas went to heat, so there's no driving to judge */
    public boolean mostlyHeat(int heat) { return heat != FULL && km >= 0.5 && fuel > 0.02 && heatFuel > fuel / 2; }
    /** 100 at 2.5 L/100 km or less, 14 points off per litre more */
    public double score(int heat) {
        double out = heat == IGNORE ? 1 : heat == HALF ? 0.5 : 0, k = km - out * heatKm;
        if (km < 0.5 || k < 0.5 || mostlyHeat(heat)) return Double.NaN;
        return Math.max(0, Math.min(100, 100 - (Math.max(0, fuel - out * heatFuel) / k * 100 - 2.5) * 14));
    }

    /** the two as one drive; the time between them isn't counted */
    public static Trip join(Trip a, Trip b) {
        Trip s = new Trip();
        s.start = a.start; s.end = b.end;
        s.sec = a.sec + b.sec; s.km = a.km + b.km; s.evKm = a.evKm + b.evKm; s.longestEv = Math.max(a.longestEv, b.longestEv);
        s.fuel = a.fuel + b.fuel; s.heatFuel = a.heatFuel + b.heatFuel; s.heatKm = a.heatKm + b.heatKm;
        s.used = a.used + b.used; s.recovered = a.recovered + b.recovered; s.shared = a.shared + b.shared; s.brakes = a.brakes + b.brakes; s.hard = a.hard + b.hard; s.onSec = a.onSec + b.onSec; s.heatSec = a.heatSec + b.heatSec;
        // an old drive has no speeds: its time moving isn't known, so the average would come out wrong
        s.moveSec = (a.moveSec == 0 && a.km > 0) || (b.moveSec == 0 && b.km > 0) ? 0 : a.moveSec + b.moveSec;
        s.top = Math.max(a.top, b.top);
        s.climateSec = a.climateSec + b.climateSec; s.acSec = a.acSec + b.acSec; s.tempSec = a.tempSec + b.tempSec; s.tempSum = a.tempSum + b.tempSum;
        for (int i = 0; i < 4; i++) s.starts[i] = a.starts[i] + b.starts[i];
        s.v12 = a.v12 >= 0 ? a.v12 : b.v12;
        s.fuel0 = a.fuel0 >= 0 ? a.fuel0 : b.fuel0; s.fuel1 = b.fuel1 >= 0 ? b.fuel1 : a.fuel1;
        s.odo = b.odo > 0 ? b.odo : a.odo;
        for (Trip t : new Trip[] { a, b }) for (java.util.Map.Entry<Integer, double[]> x : t.modes.entrySet()) { double[] d = s.mode(x.getKey()); for (int i = 0; i < 3; i++) d[i] += x.getValue()[i]; }
        boolean from = a.lat0 != 0 || a.km > 0, to = b.lat1 != 0 || b.km > 0;
        s.lat0 = from ? a.lat0 : b.lat0; s.lon0 = from ? a.lon0 : b.lon0; s.lat1 = to ? b.lat1 : a.lat1; s.lon1 = to ? b.lon1 : a.lon1;
        return s;
    }

    /** the same with the gas corrected by what the pump said */
    public Trip corrected(double factor) {
        if (factor == 1) return this;
        Trip t = parse(line());
        t.fuel = fuel * factor;
        t.heatFuel = heatFuel * factor;
        for (double[] d : t.modes.values()) d[1] *= factor;
        return t;
    }

    /** the same way between the same two places, give or take 400 m and a fifth of the distance */
    public static boolean sameWay(Trip a, Trip b) {
        return a.lat0 != 0 && b.lat0 != 0 && a.lat1 != 0 && b.lat1 != 0 && Math.abs(a.km - b.km) <= 0.2 * Math.max(a.km, b.km)
                && metres(a.lat0, a.lon0, b.lat0, b.lon0) < 400 && metres(a.lat1, a.lon1, b.lat1, b.lon1) < 400;
    }

    static double metres(double la, double lo, double lb, double lp) {
        double y = (lb - la) * 111320, x = (lp - lo) * 111320 * Math.cos(Math.toRadians(la));
        return Math.sqrt(x * x + y * y);
    }

    /** whether b goes on where a stopped, no more than this many minutes later */
    public static boolean continues(Trip a, Trip b, int minutes) {
        if (minutes <= 0 || a.end == 0 || b.start == 0) return false;
        long gap = b.start - a.end;
        return gap > -120000 && gap <= minutes * 60000L;
    }

    public static List<Trip> merge(List<Trip> all, int minutes) {
        List<Trip> out = new ArrayList<Trip>();
        for (Trip t : all) {
            int n = out.size() - 1;
            if (n >= 0 && continues(out.get(n), t, minutes)) out.set(n, join(out.get(n), t)); else out.add(t);
        }
        return out;
    }

    public String line() {
        StringBuilder m = new StringBuilder(); // these two came later; what came before them reads the rest
        for (java.util.Map.Entry<Integer, double[]> x : modes.entrySet()) m.append(m.length() == 0 ? "" : ",").append(String.format(Locale.US, "%d:%.3f:%.4f:%.3f", x.getKey(), x.getValue()[0], x.getValue()[1], x.getValue()[2]));
        return base() + " " + (m.length() == 0 ? "-" : m) + String.format(Locale.US, " %.1f %.1f %.1f", odo, brakes, hard);
    }
    private String base() {
        return String.format(Locale.US, "v4 %d %d %d %d %d %d %.1f %.3f %.3f %.3f %.4f %.4f %.3f %.2f %.2f %.1f %.1f %.1f %.1f %.1f %.1f %.1f %.1f %.2f"
                + " %.0f %.1f %.1f %.5f %.5f %.5f %.5f", start, end,
                starts[0], starts[1], starts[2], starts[3], sec, km, evKm, longestEv, fuel, heatFuel, heatKm, used, recovered, onSec, heatSec, moveSec, top,
                climateSec, acSec, tempSec, tempSum, shared, v12, fuel0, fuel1, lat0, lon0, lat1, lon1);
    }

    /** null for a line that isn't one */
    public static Trip parse(String line) {
        try {
            String[] p = line.trim().split(" ");
            Trip t = new Trip();
            boolean v4 = p[0].equals("v4") && p.length >= 32, v3 = v4 || (p[0].equals("v3") && p.length >= 25);
            if (v3 || (p[0].equals("v2") && p.length >= 24)) {
                t.start = Long.parseLong(p[1]); t.end = Long.parseLong(p[2]);
                for (int i = 0; i < 4; i++) t.starts[i] = Integer.parseInt(p[3 + i]);
                double[] d = numbers(p, 7, v4 ? 25 : v3 ? 18 : 17);
                if (v3) t.shared = d[17];
                if (v4) { t.v12 = d[18]; t.fuel0 = d[19]; t.fuel1 = d[20]; t.lat0 = d[21]; t.lon0 = d[22]; t.lat1 = d[23]; t.lon1 = d[24]; }
                t.sec = d[0]; t.km = d[1]; t.evKm = d[2]; t.longestEv = d[3]; t.fuel = d[4]; t.heatFuel = d[5]; t.heatKm = d[6]; t.used = d[7]; t.recovered = d[8];
                t.onSec = d[9]; t.heatSec = d[10]; t.moveSec = d[11]; t.top = d[12]; t.climateSec = d[13]; t.acSec = d[14]; t.tempSec = d[15]; t.tempSum = d[16];
                if (v4 && p.length >= 34) {
                    if (!p[32].equals("-")) for (String x : p[32].split(",")) {
                        String[] v = x.split(":");
                        double[] m = t.mode(Integer.parseInt(v[0]));
                        for (int i = 0; i < 3; i++) m[i] = Double.parseDouble(v[i + 1]);
                    }
                    t.odo = Double.parseDouble(p[33]);
                    if (p.length >= 36) { t.brakes = Double.parseDouble(p[34]); t.hard = Double.parseDouble(p[35]); }
                }
                return t;
            }
            if (p[0].equals("v1") && p.length >= 16) { // 1.0.0 and 1.1.0
                t.start = Long.parseLong(p[1]);
                double[] d = numbers(p, 2, 10);
                t.sec = d[0]; t.km = d[1]; t.evKm = d[2]; t.longestEv = d[3]; t.fuel = d[4]; t.heatFuel = d[5]; t.heatKm = d[6]; t.used = d[7]; t.recovered = d[8]; t.onSec = d[9];
                for (int i = 0; i < 4; i++) t.starts[i] = Integer.parseInt(p[i + 12]);
                t.end = t.start == 0 ? 0 : t.start + (long) (t.sec * 1000);
                t.heatSec = t.fuel > 0 ? Math.min(t.onSec, t.onSec * t.heatFuel / t.fuel) : 0;
                return t;
            }
            return null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static double[] numbers(String[] p, int from, int n) {
        double[] d = new double[n];
        for (int i = 0; i < n; i++) {
            d[i] = Double.parseDouble(p[from + i]);
            if (Double.isNaN(d[i]) || Double.isInfinite(d[i])) throw new NumberFormatException();
        }
        return d;
    }
}
