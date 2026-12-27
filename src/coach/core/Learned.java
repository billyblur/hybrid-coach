package coach.core;

import java.util.Locale;

/** What the car taught us: how much pedal starts the engine at each speed, and how much gas it burns per second running. */
public final class Learned {
    /** starting points, from a real Elantra Hybrid drive */
    public final double[] limit = { 30, 25, 24, 21, 18 };
    public double fuel = 0.42, on = 300; // litres burnt in this many seconds: 1.4 ml/s

    public static int band(double kmh) { return kmh < 25 ? 0 : kmh < 45 ? 1 : kmh < 65 ? 2 : kmh < 90 ? 3 : 4; }
    public double rate() { return fuel / on; }

    /** the limit between bands moves smoothly with speed */
    public double limitAt(double kmh) {
        double[] mid = { 12, 35, 55, 77, 105 };
        if (kmh <= mid[0]) return limit[0];
        for (int i = 1; i < 5; i++) if (kmh <= mid[i]) return limit[i - 1] + (limit[i] - limit[i - 1]) * (kmh - mid[i - 1]) / (mid[i] - mid[i - 1]);
        return limit[4];
    }
    void engineStarted(double kmh, double pedal) { int b = band(kmh); limit[b] = clamp(limit[b] + 0.15 * (pedal - limit[b])); }
    void stayedElectric(double kmh, double pedal) { int b = band(kmh); if (pedal > limit[b]) limit[b] = clamp(limit[b] + 0.05 * (pedal - limit[b])); }
    private static double clamp(double v) { return Math.max(10, Math.min(60, v)); }

    void burnt(double litres, double seconds) {
        double r = litres / seconds;
        if (seconds < 15 || r < 0.0005 || r > 0.005) return;
        fuel += litres; on += seconds;
        if (on > 3000) { fuel *= 3000 / on; on = 3000; }
    }

    public String line() {
        return String.format(Locale.US, "v1 %.5f %.1f %.2f %.2f %.2f %.2f %.2f", fuel, on, limit[0], limit[1], limit[2], limit[3], limit[4]);
    }
    public static Learned parse(String s) {
        Learned l = new Learned();
        try {
            String[] p = s.trim().split(" ");
            double f = Double.parseDouble(p[1]), o = Double.parseDouble(p[2]);
            double[] v = new double[5];
            for (int i = 0; i < 5; i++) { v[i] = Double.parseDouble(p[3 + i]); if (!(v[i] >= 10 && v[i] <= 60)) return l; }
            if (!p[0].equals("v1") || !(o >= 100) || !(f / o >= 0.0005 && f / o <= 0.005)) return l;
            l.fuel = f; l.on = o;
            System.arraycopy(v, 0, l.limit, 0, 5);
        } catch (RuntimeException e) { }
        return l;
    }
}
