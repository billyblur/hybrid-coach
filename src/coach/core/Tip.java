package coach.core;

import java.util.List;

/** One thing worth saying about a drive. Short: it's read in passing. */
public final class Tip {
    private Tip() { }
    /** no longer than this */
    public static final int MOST = 96;

    /** null when there's nothing honest to say. before: the drives until then, t itself not among them; heatCost: like "$0.31" */
    public static String of(Trip t, List<Trip> before, int heat, String heatCost) {
        if (t == null || t.km < 2) return null;
        if (t.mostlyHeat(heat)) return "Most of the gas went to heat. Seat heaters warm you without the engine.";
        double hold = rate(t, Trip.HOLD), go = rate(t, Trip.ACCEL), score = t.score(heat);
        // better than you usually do comes first
        double km = 0, holds = 0, goes = 0;
        for (int i = Math.max(0, before.size() - 20); i < before.size(); i++) { Trip b = before.get(i); if (b.km < 2) continue; km += b.km; holds += b.starts[Trip.HOLD]; goes += b.starts[Trip.ACCEL]; }
        if (km >= 30) {
            double usual = (holds + goes) / km * 10, now = hold + go;
            if (usual >= 4 && now <= usual * 0.7) return "The engine started " + (int) Math.round((1 - now / usual) * 100) + "% less often than usual. Keep it up.";
        }
        if (score >= 88) return "About as good as it gets. Nothing to fix.";
        if (t.fuel > 0.05 && t.heatFuel > t.fuel * 0.28) return "Heat used " + heatCost + " of gas. Seat heaters warm you without the engine.";
        if (t.brakes > 60 && t.braking() < 85) return "Hard braking wasted about " + Math.round(100 - t.braking()) + "% of what slowing down can give back. Brake earlier and softer.";
        if (t.average() > 75 && t.evShare() < 40) return "Mostly fast roads, so the engine did the work. That's normal.";
        int n = t.starts[Trip.HOLD], m = t.starts[Trip.ACCEL];
        if (hold >= 4 && hold >= go * 0.8) return "Holding speed started the engine " + n + " times. Ease off a little when cruising.";
        if (go >= 4) return "Speeding up started the engine " + m + " times. Stop just before the mark when you can.";
        if (t.evShare() >= 55) return "The engine was off for " + Math.round(t.evShare()) + "% of the way. Nice.";
        return null;
    }

    /** engine starts for this in 10 km */
    private static double rate(Trip t, int cause) { return t.starts[cause] / t.km * 10; }
}
